package com.zhima.modules.user.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;

@Data
public class UserRegisterDTO {
    private Integer id; // 新增，允许前端传入id
    @NotBlank(message = "用户名不能为空")
    private String username;
    @NotBlank(message = "密码不能为空")
    private String password;
    private String role; // 新增，允许前端传入角色
    private String email; // 新增，允许前端传入邮箱
}
