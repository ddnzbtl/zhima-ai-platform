package com.zhima.modules.user.dto;

import lombok.Data;

@Data
public class UserInfoDTO {
    private Integer id;
    private String username;
    private String email;
    private String role;
}
