package org.example.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * ============================================================================
 * 实体类（Entity）—— Java 对象和数据库表的"翻译官"
 * ----------------------------------------------------------------------------
 * ORM 的核心思想：数据库的一行 = 一个 Java 对象，一列 = 对象的一个字段。
 *
 * 对应关系：
 *   @TableName("task")   → 这个类对应数据库的 task 表
 *   @TableId             → 这个字段是主键，idType=AUTO 表示自增（交给数据库生成）
 *   title 字段           → 自动对应表里的 title 列
 *   createTime 字段      → 自动对应 create_time 列（驼峰 ↔ 下划线自动转换）
 *
 * 命名惯例（重要！）：
 *   Entity 层对象和数据库表一一对应，不应该直接暴露给前端
 *   （比如用户表的 password 字段就不能返回）。所以项目里通常还有
 *   DTO（接收前端入参）和 VO（返回给前端的视图对象），见 dto 包。
 * ============================================================================
 */
@TableName("task")
public class Task {

    /** 状态常量：把魔法数字变成有名字的含义，代码可读性的基本功 */
    public static final int STATUS_TODO = 0;        // 待办
    public static final int STATUS_DOING = 1;       // 进行中
    public static final int STATUS_DONE = 2;        // 已完成

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 数据归属：这条任务属于哪个用户（对应 sys_user.id）。
     * 所有查询和写操作都必须带上它过滤 —— 否则用户 A 能看到/改到用户 B 的数据，
     * 这叫"越权漏洞"（IDOR），是 OWASP 安全榜单的常客。
     */
    private Long userId;

    private String title;

    private String description;

    /** 状态：0=待办 1=进行中 2=已完成 */
    private Integer status;

    /** 优先级：0=低 1=中 2=高 */
    private Integer priority;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    // ---- getter/setter：Java 的"标准动作"，字段私有化 + 公开访问方法 ----
    // （真实项目常用 Lombok 的 @Data 注解自动生成这些，本项目手写是为了让代码透明可见）

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getPriority() {
        return priority;
    }

    public void setPriority(Integer priority) {
        this.priority = priority;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
