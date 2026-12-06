package org.example;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * ============================================================================
 * 应用启动类 —— 整个后端程序的"总电源开关"
 * ----------------------------------------------------------------------------
 * @SpringBootApplication 一个注解干了三件事：
 *   1. @Configuration      声明"我是一个配置类"（能往里注册 Bean）
 *   2. @EnableAutoConfiguration  自动装配：检测到 classpath 里有 Tomcat/MyBatis，
 *      就自动帮你把它们配置好 —— 这就是"约定大于配置"，框架猜你想要什么
 *   3. @ComponentScan      自动扫描本包及子包下所有带 @Component/@Service/
 *      @Controller 等注解的类，把它们实例化并管理起来（IoC 容器）
 *
 * @MapperScan 告诉 MyBatis："mapper 包下的接口都是数据库操作接口，
 *             请自动为它们生成实现类"（底层是动态代理，类似前端的 Proxy）
 * ============================================================================
 */
@SpringBootApplication
@MapperScan("org.example.mapper")
public class VitalApplication {

    public static void main(String[] args) {
        // 这行代码做的事：启动 IoC 容器 → 扫描所有组件 → 拉起内嵌 Tomcat → 监听 8080
        // 前端类比：相当于 vite dev server 启动，只不过它顺便把整个"后端世界"都点亮了
        SpringApplication.run(VitalApplication.class, args);
    }
}
