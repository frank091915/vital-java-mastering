package org.example.controller;

import jakarta.validation.Valid;
import org.example.common.Result;
import org.example.common.UserContext;
import org.example.dto.LoginRequest;
import org.example.dto.RegisterRequest;
import org.example.entity.User;
import org.example.service.TokenService;
import org.example.service.UserService;
import org.example.util.JwtUtil;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * ============================================================================
 * 认证控制器 —— 注册、登录、登出，JWT + Redis 的"发证/销证窗口"
 * ----------------------------------------------------------------------------
 * 完整鉴权流程（三个接口 + 一个拦截器配合完成）：
 *
 *   ① POST /api/auth/register   注册：密码 BCrypt 加密入库
 *   ② POST /api/auth/login      登录：验密码 → 签发 JWT → token 登记到 Redis
 *   ③ 前端之后每个请求带 Authorization: Bearer <token>
 *   ④ AuthInterceptor：验签 JWT + 比对 Redis 登录态 → 取出 userId 放行
 *   ⑤ POST /api/auth/logout     登出：删除 Redis 登录态 → token 立即作废
 *
 * 本类负责 ①②⑤（发证与销证），③④ 是"查票"的事，见 AuthInterceptor。
 * ============================================================================
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final TokenService tokenService;

    public AuthController(UserService userService, JwtUtil jwtUtil, TokenService tokenService) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
        this.tokenService = tokenService;
    }

    /**
     * 注册：POST /api/auth/register
     * body: { "username": "zhangsan", "password": "abc123" }
     */
    @PostMapping("/register")
    public Result<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request) {
        User user = userService.register(request);
        // 只返回 id 和用户名 —— password 哈希绝不能出现在任何响应里
        return Result.ok(Map.of("id", user.getId(), "username", user.getUsername()));
    }

    /**
     * 登录：POST /api/auth/login
     * body: { "username": "admin", "password": "123456" }
     * 成功返回 JWT，前端存起来（localStorage），之后每个请求放在 Authorization 头里。
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        // 第一步：验明正身（密码比对在 Service 里用 BCrypt 完成，失败抛 1003）
        User user = userService.verifyLogin(request.getUsername(), request.getPassword());
        // 第二步：签发通行证
        String token = jwtUtil.generateToken(user.getId(), user.getUsername());
        // 第三步：把 token 登记到 Redis —— 这一步让"登出失效、单点互踢"成为可能。
        // 同一账号在新设备登录时，新 token 会覆盖旧值，旧设备的 token 立刻作废
        tokenService.saveToken(user.getId(), token);
        return Result.ok(Map.of(
                "token", token,
                "username", user.getUsername()
        ));
    }

    /**
     * 登出：POST /api/auth/logout
     * 注意这个接口【需要携带 token】访问（不在拦截器白名单里），
     * 因为要先验明"你是谁"，才能删掉你的登录态。
     * 删除 Redis 登录态后，即使有人拿着旧 token 也过不了拦截器的比对。
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        tokenService.removeToken(UserContext.getUserId());
        return Result.ok();
    }
}
