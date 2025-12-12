package com.sakura.hmdp.dto;

import lombok.Data;

/**
 * Minimal user info returned to the frontend after login.
 */
@Data
public class LoginUserDTO {

    private Long id;
    private String nickName;
    private String icon;
    private String email;
    private String token;
}
