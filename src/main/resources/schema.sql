-- ============================================================================
-- schema.sql —— 建表脚本（前端类比：migration 文件）
-- 项目每次启动时执行。CREATE TABLE IF NOT EXISTS 保证重复执行不报错。
-- 字段命名用下划线（数据库惯例），Java 实体类用驼峰，MyBatis-Plus 自动转换。
-- ============================================================================

-- 用户表
-- 踩坑预警：表名不能用 "user"！USER 是 H2（以及 Oracle/PostgreSQL）的保留关键字，
-- 直接建表会报语法错误。国内项目常用 sys_user / t_user 这类前缀规避。
CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,  -- 主键，自增
    username    VARCHAR(50)  NOT NULL UNIQUE,             -- 用户名，唯一约束（数据库层面的最后一道防线）
    password    VARCHAR(100) NOT NULL,                    -- BCrypt 哈希（60字符），绝不存明文！
    create_time TIMESTAMP                                 -- 注册时间
);

-- 任务表
CREATE TABLE IF NOT EXISTS task (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,  -- 主键，自增
    user_id     BIGINT       NOT NULL,                    -- 数据归属：这条任务属于哪个用户（关联 sys_user.id）
    title       VARCHAR(100) NOT NULL,                    -- 任务标题
    description VARCHAR(500),                             -- 任务描述
    status      INT          NOT NULL DEFAULT 0,          -- 状态：0=待办 1=进行中 2=已完成
    priority    INT          NOT NULL DEFAULT 1,          -- 优先级：0=低 1=中 2=高
    create_time TIMESTAMP,                                -- 创建时间
    update_time TIMESTAMP,                                -- 更新时间
    -- 索引：所有查询都带 WHERE user_id = ?（数据归属过滤），必须为它建索引！
    -- 这是"索引跟着查询走"原则的直接体现，原理见 docs/开发文档.md 第 15 章
    INDEX idx_task_user (user_id)
);
