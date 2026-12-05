package com.zhima.modules.user.service;

import com.zhima.modules.user.dto.LoginDTO;
import com.zhima.modules.user.dto.LoginResponse;
import com.zhima.modules.user.dto.UserRegisterDTO;
import com.zhima.modules.user.entity.User;

import java.util.List;

public interface UserService {
    void register(UserRegisterDTO dto);
    LoginResponse login(LoginDTO dto);
    boolean login(UserRegisterDTO dto);
    User getByUsername(String username);
    User getById(Integer id);
    List<User> getAllUsers();
    boolean updateUser(UserRegisterDTO dto);
    boolean deleteUserById(Integer id);
    void updateSelfProfile(Integer userId, String email, String oldPassword, String newPassword);
}
