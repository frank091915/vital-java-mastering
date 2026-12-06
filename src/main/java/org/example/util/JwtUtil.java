package org.example.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

/**
 * ============================================================================
 * JWT 工具类 —— "电子通行证"的签发与验票窗口
 * ----------------------------------------------------------------------------
 * JWT 长这样（三段，用 . 分隔）：
 *   eyJhbGciOi...  .  eyJzdWIiOiIxIi...  .  SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c
 *   └ 头部(算法)      └ 载荷(用户id等)      └ 签名(防伪印章)
 *
 * 核心原理（务必理解，面试必问）：
 *   签发：服务端用【密钥】对"头部+载荷"做 HMAC-SHA256 运算，得到签名。
 *   验票：收到 token 后用同一个密钥重新算一遍签名，和 token 里的签名比对：
 *     - 一致 → 内容没被篡改，可信（载荷里的 userId 就是真的）
 *     - 不一致 → 有人改过内容（比如把 userId 从 1 改成 2），直接拒绝
 *   注意：载荷只是 Base64 编码，不是加密！谁都能解码看到内容，
 *   所以 JWT 里绝不放密码等敏感信息，它的安全靠的是"不可篡改"而非"不可见"。
 *
 * "无状态"的价值：服务端不用存 session，不用查库验票，
 * 天然支持多实例水平扩展（每台服务器拿同一个密钥验签即可）。
 * ============================================================================
 */
@Component
public class JwtUtil {

    /** HMAC-SHA256 签名密钥（从 application.yml 的 vital.jwt.secret 注入） */
    private final SecretKey key;

    /** token 有效期（毫秒） */
    private final long expireMillis;

    public JwtUtil(@Value("${vital.jwt.secret}") String secret,
                   @Value("${vital.jwt.expire-hours}") long expireHours) {
        // HS256 要求密钥至少 256 位（32 字节），太短 jjwt 会直接报错 —— 这是好事，逼你用强密钥
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMillis = expireHours * 3600_000L;
    }

    /**
     * 签发 token：登录成功后调用。
     * subject 放用户 id（JWT 规范里的标准字段），username 放自定义 claim。
     *
     * 踩坑实录：JWT 的 iat/exp 时间精度是【秒】，同一用户在同一秒内两次登录
     * 会签出完全相同的 token —— Redis 互踢就失效了（旧 token 和新 token 一模一样）。
     * 解法：加入 jti（JWT ID）随机串，保证每张"票"全球唯一。
     */
    public String generateToken(Long userId, String username) {
        Date now = new Date();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())           // jti：唯一票据号，防止同秒签出相同 token
                .subject(String.valueOf(userId))            // 主题：用户 id
                .claim("username", username)                // 自定义信息
                .issuedAt(now)                              // 签发时间
                .expiration(new Date(now.getTime() + expireMillis))  // 过期时间
                .signWith(key)                              // 用密钥盖章
                .compact();                                 // 压缩成三段式字符串
    }

    /**
     * 验票 + 取用户 id。
     * 验签失败、token 过期、格式非法时 jjwt 会抛 JwtException 家族的异常，
     * 由拦截器捕获并转成 401 —— 这里不用 try-catch，让异常自然上抛。
     */
    public Long parseUserId(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)               // 指定验签密钥
                .build()
                .parseSignedClaims(token)      // 解析 + 验签 + 检查过期，一步完成
                .getPayload();
        return Long.valueOf(claims.getSubject());
    }
}
