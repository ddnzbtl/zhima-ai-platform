package com.zhima.modules.user.controller;

import com.zhima.common.ApiResponse;
import com.zhima.common.RequireRole;
import com.zhima.modules.user.dto.LoginDTO;
import com.zhima.modules.user.dto.LoginResponse;
import com.zhima.modules.user.dto.UserInfoDTO;
import com.zhima.modules.user.dto.UserRegisterDTO;
import com.zhima.modules.user.entity.User;
import com.zhima.modules.user.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/user")
@Validated
public class UserController {

    @Autowired
    private UserService userService;

    /**
     * 用户注册接口
     *
     * @param dto 用户注册信息，包含用户名、密码、邮箱等字段，需通过@Valid验证
     * @return 注册成功返回成功响应，失败则抛出异常
     */
    @PostMapping("/register")
    public ApiResponse<?> register(@Valid @RequestBody UserRegisterDTO dto) {
        userService.register(dto);
        return ApiResponse.success(null);
    }

    /**
     * 用户登录，返回JWT Token
     */
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginDTO dto) {
        LoginResponse result = userService.login(dto);
        if (result == null) {
            return ApiResponse.fail("用户名或密码错误");
        }
        return ApiResponse.success(result);
    }

    /**
     * 获取当前登录用户个人资料
     */
    @GetMapping("/me")
    public ApiResponse<UserInfoDTO> getCurrentUser(jakarta.servlet.http.HttpServletRequest request) {
        Integer userId = (Integer) request.getAttribute("userId");
        if (userId == null) {
            return ApiResponse.fail(401, "未登录");
        }
        User user = userService.getById(userId);
        if (user == null) {
            return ApiResponse.fail("用户不存在");
        }
        UserInfoDTO dto = new UserInfoDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole());
        return ApiResponse.success(dto);
    }

    /**
     * 当前登录用户更新个人资料（邮箱 / 密码）
     */
    @PutMapping("/me")
    public ApiResponse<UserInfoDTO> updateCurrentUser(
            jakarta.servlet.http.HttpServletRequest request,
            @RequestBody java.util.Map<String, String> body) {
        Integer userId = (Integer) request.getAttribute("userId");
        if (userId == null) {
            return ApiResponse.fail(401, "未登录");
        }
        userService.updateSelfProfile(
                userId,
                body.get("email"),
                body.get("oldPassword"),
                body.get("newPassword")
        );
        User updated = userService.getById(userId);
        UserInfoDTO dto = new UserInfoDTO();
        dto.setId(updated.getId());
        dto.setUsername(updated.getUsername());
        dto.setEmail(updated.getEmail());
        dto.setRole(updated.getRole());
        return ApiResponse.success(dto);
    }

    /**
     * 查询指定用户信息（仅教师/管理员，且不返回密码）
     */
    @RequireRole({"ADMIN", "TEACHER"})
    @GetMapping("/info/{username}")
    public ApiResponse<UserInfoDTO> getUserInfo(@PathVariable String username) {
        User user = userService.getByUsername(username);
        if (user == null) return ApiResponse.fail("用户不存在");
        UserInfoDTO dto = new UserInfoDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole());
        return ApiResponse.success(dto);
    }

    /**
     * 按 ID 查询用户信息（仅教师/管理员）
     */
    @RequireRole({"ADMIN", "TEACHER"})
    @GetMapping("/{id}")
    public ApiResponse<UserInfoDTO> getUserById(@PathVariable Integer id) {
        User user = userService.getById(id);
        if (user == null) return ApiResponse.fail("用户不存在");
        UserInfoDTO dto = new UserInfoDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole());
        return ApiResponse.success(dto);
    }

    /**
     * 用户列表（仅管理员）
     */
    @RequireRole({"ADMIN"})
    @GetMapping
    public ApiResponse<List<UserInfoDTO>> getAllUsers() {
        List<User> users = userService.getAllUsers();
        List<UserInfoDTO> dtos = users.stream().map(user -> {
            UserInfoDTO dto = new UserInfoDTO();
            dto.setId(user.getId());
            dto.setUsername(user.getUsername());
            dto.setEmail(user.getEmail());
            dto.setRole(user.getRole());
            return dto;
        }).collect(Collectors.toList());
        return ApiResponse.success(dtos);
    }

    /**
     * 更新用户（仅管理员）
     */
    @RequireRole({"ADMIN"})
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> updateUser(@PathVariable Integer id, @RequestBody UserRegisterDTO dto) {
        dto.setId(id); // 确保id一致
        boolean success = userService.updateUser(dto);
        if (success) {
            return ResponseEntity.ok(ApiResponse.success(null));
        } else {
            return ResponseEntity.status(404).body(ApiResponse.fail("用户不存在或更新失败"));
        }
    }

    /**
     * 删除用户（仅管理员）
     */
    @RequireRole({"ADMIN"})
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<?>> deleteUser(@PathVariable Integer id) {
        boolean success = userService.deleteUserById(id);
        if (success) {
            return ResponseEntity.ok(ApiResponse.success(null));
        } else {
            return ResponseEntity.status(404).body(ApiResponse.fail("用户不存在或删除失败"));
        }
    }
}
