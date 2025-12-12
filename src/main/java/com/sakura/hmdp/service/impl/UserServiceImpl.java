package com.sakura.hmdp.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sakura.hmdp.entity.User;
import com.sakura.hmdp.mapper.UserMapper;
import com.sakura.hmdp.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Default placeholder implementation for user operations.
 */
@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Override
    public void getUserInfo(Long userId) {
        log.debug("getUserInfo not implemented, userId={}", userId);
        throw new UnsupportedOperationException("查询用户详情功能暂未实现");
    }

    @Override
    public void getUserById(Long userId) {
        log.debug("getUserById not implemented, userId={}", userId);
        throw new UnsupportedOperationException("查询用户基本信息功能暂未实现");
    }

    @Override
    public void getLoginUser() {
        log.debug("getLoginUser not implemented");
        throw new UnsupportedOperationException("获取当前登录用户功能暂未实现");
    }

    @Override
    public void logout() {
        log.debug("logout not implemented");
        throw new UnsupportedOperationException("退出登录功能暂未实现");
    }
}
