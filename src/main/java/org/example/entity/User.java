package org.example.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * ============================================================================
 * 用户实体 —— 对应 sys_user 表
 * ----------------------------------------------------------------------------
 * 安全红线：password 字段存的是 BCrypt 哈希，不是明文！
 *   明文：123456        → 数据库泄露 = 所有用户账号裸奔
 *   哈希：$2y$10$f1HW... → 不可逆，泄露了黑客也还原不出密码
 * BCrypt 的特点：同一个密码每次加密结果都不同（内置随机盐），
 * 所以验证时不能用 equals 比对，要用 BCryptPasswordEncoder.matches()。
 * ============================================================================
 */
@TableName("sys_user")   // 表名避开保留字 user，见 schema.sql 注释
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** BCrypt 哈希值，永远不返回给前端（所以 Controller 不直接返回 User 对象） */
    private String password;

    private LocalDateTime createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
