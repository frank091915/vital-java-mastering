package org.example.config;

import org.example.interceptor.AuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * ============================================================================
 * Web MVC 配置 —— 前端同学最该关心的一个类：跨域（CORS）在这里解决！
 * ----------------------------------------------------------------------------
 * 什么是跨域：浏览器禁止"http://localhost:5173 的页面"调用
 * "http://localhost:8080 的接口"（协议/域名/端口任一不同就算跨域）。
 * 这是浏览器的安全策略，解决方式是让后端在响应头里声明"我允许你来调"。
 *
 * 本项目前端页面由 Spring Boot 直接托管（static 目录），同源不跨域；
 * 但当你用 Vite 起独立前端项目联调时，下面这段配置就是救命稻草。
 * ============================================================================
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    public WebConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    /** CORS 跨域配置：相当于给服务器贴上"准入白名单" */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")                    // 对哪些路径生效
                .allowedOriginPatterns("*")               // 允许哪些来源（学习阶段放开，生产要收敛成具体域名）
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")                      // 允许携带任意请求头（包括我们的 X-Token）
                .allowCredentials(true)                   // 允许携带 Cookie
                .maxAge(3600);                            // 预检请求(OPTIONS)的缓存时间，减少重复预检
    }

    /** 注册拦截器：指定它守哪些门、放哪些门 */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")               // 守卫所有 API
                // 白名单：只有注册和登录放行（logout 需要验明身份，不在白名单里！）
                .excludePathPatterns(
                        "/api/auth/login",
                        "/api/auth/register"
                );
    }
}
