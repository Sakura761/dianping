package com.sakura.hmdp.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sakura.hmdp.entity.User;

/**
 * Business abstraction for user related operations.
 */
public interface UserService extends IService<User> {

    void getUserInfo(Long userId);

    void getUserById(Long userId);

    void getLoginUser();

    void logout();
}
