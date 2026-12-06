package org.example.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.example.common.ResultCode;
import org.example.dto.RegisterRequest;
import org.example.entity.User;
import org.example.exception.BizException;
import org.example.mapper.UserMapper;
import org.example.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * ============================================================================
 * 用户服务实现 —— 密码安全的示范课堂
 * ----------------------------------------------------------------------------
 * 两条铁律：
 *   1. 存储：只存 BCrypt 哈希，任何情况下不存/不打印明文密码
 *   2. 验证：用 encoder.matches(明文, 哈希) 比对，绝不自己解码（BCrypt 不可逆）
 * ============================================================================
 */
@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    /**
     * BCrypt 加密器。它不依赖 Spring 容器，直接 new 一个用即可。
     * 底层自带随机盐 + 多轮哈希，能有效对抗彩虹表和暴力破解。
     */
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private final UserMapper userMapper;

    public UserServiceImpl(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    @Transactional
    public User register(RegisterRequest request) {
        // 先查重：给用户友好提示
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, request.getUsername()));
        if (count > 0) {
            throw new BizException(ResultCode.USERNAME_EXISTS);
        }

        User user = new User();
        user.setUsername(request.getUsername());
        // 关键一步：明文密码 → 哈希后再入库。数据库里从始至终不出现明文
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setCreateTime(LocalDateTime.now());

        userMapper.insert(user);
        // 日志里只记用户名，绝不记密码（任何形态都不行）
        log.info("新用户注册: id={}, username={}", user.getId(), user.getUsername());
        return user;
    }

    @Override
    public User verifyLogin(String username, String rawPassword) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));

        // 用户不存在 和 密码错误 返回同一个提示 ——
        // 防止黑客通过差异提示探测"哪些用户名已注册"（用户枚举攻击）
        if (user == null || !passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new BizException(ResultCode.LOGIN_FAILED);
        }
        return user;
    }
}
