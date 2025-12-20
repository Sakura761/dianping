package com.sakura.hmdp.dto;

import lombok.Data;

/**
 * Lightweight user projection exposed to clients.
 */
@Data
public class UserSummaryDTO {

    private Long id;
    private String nickName;
    private String icon;
    private String email;
}
