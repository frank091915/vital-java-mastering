-- ============================================================================
-- data.sql —— 示例数据（前端类比：seed 文件）
-- 每次启动先清表再插入，保证你随时重启都能回到"初始教学现场"。
-- ============================================================================

DELETE FROM task;
DELETE FROM sys_user;

-- 内置账号 admin / 123456
-- password 字段是 123456 的 BCrypt 哈希（$2y$10$ 开头那串），
-- 你可以用 UserService 里的 matches 逻辑验证它，但永远无法从哈希反推出 123456。
INSERT INTO sys_user (id, username, password, create_time) VALUES
(1, 'admin', '$2y$10$f1HWBhYG3XnPF6P2HUfkae3CTRlGf6b//cneGeFKJiZ9ulnWPAG5u', CURRENT_TIMESTAMP);

-- admin 的示例任务（user_id = 1，体现"数据归属"）
INSERT INTO task (user_id, title, description, status, priority, create_time, update_time) VALUES
(1, '学习 Spring Boot 分层架构', '搞懂 Controller / Service / Mapper 各自负责什么', 1, 2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(1, '跑通第一个接口', '浏览器访问 http://localhost:8080/api/tasks 看到 JSON 数据', 2, 2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(1, '理解 JWT 鉴权流程', '登录拿 token → 请求带 token → 拦截器验签放行', 0, 2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(1, '注册一个新账号试试', '体会"只能看到自己的任务"—— 数据隔离', 0, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(1, '阅读 docs/开发文档.md', '建立后端开发的整体脉络', 0, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
