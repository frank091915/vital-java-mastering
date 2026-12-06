package org.example.service;

/**
 * ============================================================================
 * 登录态服务 —— 用 Redis 补上 JWT"无法主动作废"的短板
 * ----------------------------------------------------------------------------
 * 纯 JWT 的痛点：token 签发后在过期前一直有效，服务端说了不算 ——
 * 用户点"退出登录"、管理员想踢人下线，都做不到（token 本身还合法）。
 *
 * 解决思路（Redis + JWT 混合方案，生产环境主流）：
 *   登录时：把签发的 token 存进 Redis，key = login:token:{userId}
 *   每次请求：验签通过后，再比对 Redis 里存的 token 是否还是这一个
 *   登出时：删掉 Redis 里的 key → 旧 token 立即作废
 *   再次登录：新 token 覆盖旧值 → 旧设备上的 token 失效（单点登录互踢）
 *
 * 代价：每次请求多一次 Redis 查询（毫秒级），换来对登录态的完全掌控。
 * "无状态 JWT"与"有状态 Redis"不是二选一，组合使用各取所长。
 * ============================================================================
 */
public interface TokenService {

    /** 登录成功后登记 token（value 为 token 字符串，TTL 与 JWT 过期时间一致） */
    void saveToken(Long userId, String token);

    /** 校验请求携带的 token 是否仍是"当前有效的那一个"（防登出后重用、防多端挤号） */
    boolean isTokenValid(Long userId, String token);

    /** 登出：删除登录态，该用户的所有已签发 token 立即失效 */
    void removeToken(Long userId);
}
