package com.sakura.hmdp.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sakura.hmdp.dto.LoginUserDTO;
import com.sakura.hmdp.dto.UserSummaryDTO;
import com.sakura.hmdp.entity.User;
import com.sakura.hmdp.entity.UserInfo;

/**
 * Business abstraction for user related operations.
 */
public interface UserService extends IService<User> {

    UserInfo getUserInfo(Long userId);

    UserSummaryDTO getUserById(Long userId);

    LoginUserDTO getLoginUser();

    void logout();

    void sign();

    int signCount();
}
