package org.example.service.impl;

import org.example.service.TokenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * ============================================================================
 * 登录态服务实现 —— Redis 基础操作示范
 * ----------------------------------------------------------------------------
 * StringRedisTemplate vs RedisTemplate 的选择（新手必纠结的点）：
 *   RedisTemplate<Object> 默认用 JDK 序列化，存进去的值在 redis-cli 里
 *   看是一堆乱码（\xac\xed\x00...），排查问题极其痛苦。
 *   StringRedisTemplate 键和值都是纯字符串，redis-cli 里肉眼可读，
 *   复杂对象自己用 Jackson 转成 JSON 字符串存 —— 简单可控，教学和生产都推荐。
 *
 * Redis key 设计规范（重要习惯）：
 *   格式：业务名:用途:标识，如 login:token:1、cache:task-stats:1
 *   冒号分隔是社区惯例，Redis Desktop Manager 等工具会按冒号分层展示。
 * ============================================================================
 */
@Service
public class TokenServiceImpl implements TokenService {

    private static final Logger log = LoggerFactory.getLogger(TokenServiceImpl.class);

    /** Redis key 前缀：login:token:{userId} */
    private static final String KEY_PREFIX = "login:token:";

    private final StringRedisTemplate redisTemplate;

    /** token 有效期与 JWT 保持一致（application.yml 的 vital.jwt.expire-hours） */
    private final Duration tokenTtl;

    public TokenServiceImpl(StringRedisTemplate redisTemplate,
                            @Value("${vital.jwt.expire-hours}") long expireHours) {
        this.redisTemplate = redisTemplate;
        this.tokenTtl = Duration.ofHours(expireHours);
    }

    @Override
    public void saveToken(Long userId, String token) {
        // SET key value EX seconds —— 一条命令完成"写入 + 设置过期时间"
        // 务必设置 TTL！没有过期时间的 key 会永久驻留内存，是 Redis 内存泄漏的头号原因
        redisTemplate.opsForValue().set(KEY_PREFIX + userId, token, tokenTtl);
        log.info("登录态已登记: userId={}, TTL={}h", userId, tokenTtl.toHours());
    }

    @Override
    public boolean isTokenValid(Long userId, String token) {
        String savedToken = redisTemplate.opsForValue().get(KEY_PREFIX + userId);
        // savedToken 为 null 有两种可能：已登出，或 Redis 里的 TTL 先到期了 —— 都视为无效
        boolean valid = token.equals(savedToken);
        if (!valid) {
            log.warn("登录态校验失败: userId={}, 原因={}", userId,
                    savedToken == null ? "已登出或已过期" : "已在其他设备登录");
        }
        return valid;
    }

    @Override
    public void removeToken(Long userId) {
        redisTemplate.delete(KEY_PREFIX + userId);
        log.info("登录态已删除（登出）: userId={}", userId);
    }
}
