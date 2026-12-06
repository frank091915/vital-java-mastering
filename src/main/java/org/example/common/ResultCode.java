package org.example.common;

/**
 * ============================================================================
 * 错误码枚举 —— 全项目的"暗号字典"
 * ----------------------------------------------------------------------------
 * 为什么用枚举而不是到处写魔法数字？
 *   如果代码里散落着 400、401、500，改一个要全局搜索，还会写错。
 *   枚举把"数字 + 含义"绑定在一处，前端也能对照这张表做提示。
 *
 * 业界惯例：
 *   0      成功
 *   4xx    客户端的锅（参数错、没登录、没权限）
 *   5xx    服务端的锅（代码 bug、数据库挂了）
 *   1xxx   业务自定义错误（比如"用户名已存在"）
 * ============================================================================
 */
public enum ResultCode {

    SUCCESS(0, "success"),

    // ---- 4xx：请求本身有问题 ----
    PARAM_ERROR(400, "参数校验失败"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权操作他人的数据"),
    NOT_FOUND(404, "资源不存在"),

    // ---- 5xx：服务端内部错误 ----
    SYSTEM_ERROR(500, "系统繁忙，请稍后再试"),

    // ---- 1xxx：业务错误（按模块分段，方便定位） ----
    TASK_NOT_FOUND(1001, "任务不存在"),
    USERNAME_EXISTS(1002, "用户名已被注册"),
    // 登录失败用独立业务码而不是 401：401 留给"token 失效"，
    // 前端对 401 的统一动作是跳登录页，若登录接口本身返回 401 会把错误提示吞掉
    LOGIN_FAILED(1003, "用户名或密码错误");

    /** 错误码，会放进响应 JSON 的 code 字段 */
    private final int code;

    /** 默认错误提示，可被具体异常覆盖 */
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
