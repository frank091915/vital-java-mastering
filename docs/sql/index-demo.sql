-- ============================================================================
-- index-demo.sql —— MySQL 索引原理实验场
-- ----------------------------------------------------------------------------
-- 用法：mysql -u root vital < docs/sql/index-demo.sql
-- 或在 IDEA 的 Database 工具窗口里逐段执行（推荐，可以边看边改）。
--
-- 实验设计：造一张 10 万行的 article 表，字段刻意包含三种典型情况：
--   title     高区分度（每行都不同）→ 适合建索引
--   category  低区分度（只有 5 个值）→ 单独建索引效果差
--   user_id   中等区分度（1000 个用户）→ 联合索引的主角
-- ============================================================================

-- 递归 CTE 默认最多 1000 层，造 10 万行数据要先放宽限制
SET SESSION cte_max_recursion_depth = 200000;

DROP TABLE IF EXISTS article;

CREATE TABLE article (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,                 -- 作者 id（1000 个用户）
    category    VARCHAR(20)  NOT NULL,                 -- 分类（只有 5 种，低区分度）
    title       VARCHAR(100) NOT NULL,                 -- 标题（基本每行唯一，高区分度）
    content     VARCHAR(200),                          -- 正文（演示"回表"用）
    view_count  INT          NOT NULL,                 -- 浏览量
    create_time DATETIME     NOT NULL
    -- 注意：除了主键，故意一个索引都不建，后面实验逐个加
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 一次性插入 10 万行：WITH RECURSIVE 生成 1~100000 的序列，逐行变形
INSERT INTO article (user_id, category, title, content, view_count, create_time)
WITH RECURSIVE seq AS (
    SELECT 1 AS n
    UNION ALL
    SELECT n + 1 FROM seq WHERE n < 100000
)
SELECT
    1 + (n % 1000),                                             -- user_id：1~1000 循环
    ELT(1 + (n % 5), 'tech', 'life', 'sport', 'music', 'food'), -- category：5 种循环
    CONCAT('文章标题-', n),                                      -- title：唯一
    CONCAT('这是第 ', n, ' 篇文章的正文内容，用于演示回表查询。'),
    n % 10000,                                                  -- view_count：0~9999
    DATE_ADD('2025-01-01', INTERVAL (n % 365) DAY)              -- create_time：一年内分布
FROM seq;

SELECT COUNT(*) AS total_rows FROM article;   -- 应该是 100000
