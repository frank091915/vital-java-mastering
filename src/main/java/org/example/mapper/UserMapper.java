package org.example.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.entity.User;

/**
 * 用户表数据访问 —— 单表 CRUD 全部继承自 BaseMapper，无需手写
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
