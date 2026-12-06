package org.example.common;

/**
 * ============================================================================
 * 当前登录用户上下文 —— ThreadLocal 的经典应用
 * ----------------------------------------------------------------------------
 * 解决的问题：拦截器验完 JWT 拿到了 userId，Service 层需要用它，
 * 但总不能每层方法都多传一个 userId 参数吧？（参数污染，改一处动全身）
 *
 * ThreadLocal 的原理：每个线程都有自己独立的一份存储空间。
 * Tomcat 处理一个请求时，从头到尾用的是同一个线程 ——
 * 所以拦截器存进去的 userId，后面 Controller、Service 随时能取到，
 * 而且多个请求并发时互相看不见对方的值（线程隔离）。
 *
 * 前端类比：相当于"请求级别的全局变量"，类似 React 中
 * 一次渲染周期内共享的 Context，但作用域是一次 HTTP 请求。
 *
 * 关键纪律：用完必须 clear()！Tomcat 的线程是池化复用的，
 * 不清理的话，下一个复用该线程的请求会读到上一个用户的数据 ——
 * 这是生产事故级别的 bug（已在拦截器 afterCompletion 中清理）。
 * ============================================================================
 */
public class UserContext {

    private static final ThreadLocal<Long> USER_ID_HOLDER = new ThreadLocal<>();

    /** 登录用户 id 存进来（拦截器验签成功后调用） */
    public static void setUserId(Long userId) {
        USER_ID_HOLDER.set(userId);
    }

    /** 取当前登录用户 id（Service 层做数据归属判断时调用） */
    public static Long getUserId() {
        return USER_ID_HOLDER.get();
    }

    /** 请求结束必须清理（拦截器 afterCompletion 调用），防止线程复用导致数据串号 */
    public static void clear() {
        USER_ID_HOLDER.remove();
    }

    /** 工具类禁止实例化 */
    private UserContext() {
    }
}
