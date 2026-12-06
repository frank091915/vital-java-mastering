package org.example.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.common.Result;
import org.example.common.ResultCode;
import org.example.common.UserContext;
import org.example.service.TokenService;
import org.example.util.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * ============================================================================
 * 鉴权拦截器 —— JWT 的"检票口"，所有 /api/** 请求的必经之路
 * ----------------------------------------------------------------------------
 * 工作流程：
 *   1. 从请求头取 token：Authorization: Bearer eyJhbGciOi...
 *      （Bearer 是业界约定俗成的写法，意思是"持有即授权"）
 *   2. 用 JwtUtil 验签 + 检查过期，取出 userId
 *   3. userId 存入 UserContext（ThreadLocal），后面 Service 层随时可取
 *   4. 任何一步失败 → 401，请求到此为止
 *
 * 与旧版（固定 token）的本质区别：
 *   旧版：所有人共用一张"通用门票"，无法区分你是谁。
 *   现在：每张票都写着持票人（userId），且自带防伪签名和有效期 ——
 *   服务端不用查库就知道"你是谁、票有没有效"，这就是无状态鉴权。
 * ============================================================================
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AuthInterceptor.class);

    /** 请求头里 token 的标准前缀，例如 "Bearer eyJhbGciOi..." */
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;
    private final TokenService tokenService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AuthInterceptor(JwtUtil jwtUtil, TokenService tokenService) {
        this.jwtUtil = jwtUtil;
        this.tokenService = tokenService;
    }

    /**
     * 请求到达 Controller 之前调用。
     * @return true = 放行；false = 拦截（由我们手动写 401 响应）
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行 CORS 预检请求（OPTIONS）—— 浏览器跨域时会先发一个不带 token 的"探路"请求，
        // 拦截它会导致前端跨域调用直接失败，这是一个非常隐蔽的坑
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 第一步：从 Authorization 头里取出 token
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return reject(response, request, "缺少 Authorization 请求头");
        }
        String token = header.substring(BEARER_PREFIX.length());

        // 第二步：验签 + 检查过期（签名被篡改、token 过期、格式非法都会抛 JwtException）
        try {
            Long userId = jwtUtil.parseUserId(token);

            // 第三步：比对 Redis 登录态 —— JWT 验签只能证明"票是真的"，
            // 还不能证明"票没作废"。登出/被踢后 token 本身仍合法，
            // 必须再查一次 Redis，双重验证才能放行（这就是"主动失效"的原理）
            if (!tokenService.isTokenValid(userId, token)) {
                return reject(response, request, "登录态已失效（已登出或在其他设备登录）");
            }

            // 第四步：把"当前登录人"放进上下文，Controller/Service 随取随用
            UserContext.setUserId(userId);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return reject(response, request, "token 无效或已过期");
        }
    }

    /**
     * 请求处理完毕后清理 ThreadLocal。
     * 注意不能用 preHandle 里清理（那时业务还没执行），afterCompletion 是"请求彻底结束"的时机。
     * 不清理的后果：线程池复用线程时，下一个请求会读到上一个用户的 id —— 严重安全事故。
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    /** 统一拒绝：写 401 JSON 响应并返回 false（没进 Controller，全局异常处理器管不到这里） */
    private boolean reject(HttpServletResponse response, HttpServletRequest request, String reason) throws Exception {
        log.warn("鉴权失败: {} {} —— {}", request.getMethod(), request.getRequestURI(), reason);
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(ResultCode.UNAUTHORIZED)));
        return false;
    }
}
