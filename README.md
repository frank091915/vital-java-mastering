# vital-maven · 前端转 Java 教学项目

一个为前端工程师量身打造的 Java 后端入门项目：用**任务管理系统**串联后端开发的核心技能，
每一行核心代码都配有"前端类比 + 生活比喻"的注释。

## 技术栈

Spring Boot 3 · MyBatis-Plus · MySQL（多环境可切 H2）· JWT 鉴权（jjwt + BCrypt）· Redis（登录态 + 缓存）· Maven · 原生 HTML/JS 演示页面

## 三分钟跑起来

```bash
# 前置：启动 MySQL 和 Redis（macOS）
brew install mysql redis && brew services start mysql && brew services start redis
mysql -u root -e "CREATE DATABASE IF NOT EXISTS vital DEFAULT CHARSET utf8mb4;"

# 克隆后用 IDEA 打开，直接运行 VitalApplication.main()
# 或命令行（需要 Maven）：
mvn spring-boot:run

# 没有 MySQL 也想跑？把 application.yml 的 spring.profiles.active 改成 h2 即可（零安装）
```

启动后：

| 地址 | 内容 |
|---|---|
| http://localhost:8080 | 前端演示页面（登录：admin / 123456） |
| http://localhost:8080/api/tasks | 任务列表 API |
| http://localhost:8080/h2-console | 数据库控制台（JDBC URL：`jdbc:h2:file:./data/vital`） |

## 学习路径

1. 打开页面玩一玩，感受完整的前后端闭环
2. 阅读 **[docs/开发文档.md](docs/开发文档.md)** —— 核心心法全在里面
3. 对照文档第 2 章"一个请求的旅程"读源码：`controller → service → mapper`
4. 跟着文档第 9 章，亲手新增一个模块

## 项目结构

```
controller/   控制层：接请求、回响应（薄）
service/      业务层：所有业务逻辑（厚）
mapper/       数据层：数据库操作
entity/       实体：对应数据库表
dto/          入参对象 + 参数校验
common/       统一返回 Result、错误码、UserContext（ThreadLocal 当前用户）
exception/    业务异常 + 全局异常处理
interceptor/  JWT 鉴权拦截器
util/         JwtUtil（签发/验签）
config/       CORS、分页插件等配置
```
