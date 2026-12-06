package org.example.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * ============================================================================
 * MyBatis-Plus 配置 —— 给 ORM 装"插件"
 * ----------------------------------------------------------------------------
 * 分页插件的作用：拦截 selectPage 这类调用，自动做两件事：
 *   1. 在你的 SQL 后面拼上 LIMIT 0,10（物理分页，数据库只返回当前页）
 *   2. 额外执行一条 SELECT COUNT(*) 查出总条数（前端分页组件需要）
 *
 * 没有这个插件，selectPage 不会真正分页 —— 这是新手最常踩的坑之一。
 *
 * 不传 DbType 时插件会根据数据源【自动识别】数据库类型（MySQL/H2 皆可），
 * 这样项目在多环境（application-mysql.yml / application-h2.yml）间切换
 * 时无需改动任何 Java 代码。
 *
 * @Bean 注解：方法返回的对象交给 Spring 容器管理。
 * 这是"手动注册 Bean"的方式，和 @Service 的"自动扫描注册"互补：
 * 第三方库的类你加不了注解，就用 @Bean 方法注册。
 * ============================================================================
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }
}
