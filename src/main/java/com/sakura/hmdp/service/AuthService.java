package com.sakura.hmdp.service;

import com.sakura.hmdp.dto.LoginUserDTO;

public interface AuthService {

    void sendEmailCode(String email);

    LoginUserDTO loginWithEmailCode(String email, String code);

    LoginUserDTO loginWithPassword(String account, String password);

    LoginUserDTO registerWithEmail(String email, String password, String nickName);
}
