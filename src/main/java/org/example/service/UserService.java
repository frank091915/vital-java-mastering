package org.example.service;

import org.example.dto.RegisterRequest;
import org.example.entity.User;

/**
 * 用户服务接口 —— 注册与登录认证
 */
public interface UserService {

    /** 注册新用户（用户名重复则抛业务异常），返回创建的用户 */
    User register(RegisterRequest request);

    /** 校验用户名密码，通过则返回用户，不通过抛 401 业务异常 */
    User verifyLogin(String username, String rawPassword);
}
