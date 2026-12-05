package com.zhima.common;

import java.lang.annotation.*;

/**
 * 接口角色权限注解
 * 标注在 Controller 方法上，声明访问所需角色，由 RoleInterceptor 统一校验
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {
    /**
     * 允许访问的角色列表，如 ADMIN、TEACHER
     */
    String[] value();
}
