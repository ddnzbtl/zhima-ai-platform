package com.zhima.modules.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhima.common.JwtUtil;
import com.zhima.modules.user.dto.LoginDTO;
import com.zhima.modules.user.dto.LoginResponse;
import com.zhima.modules.user.dto.UserRegisterDTO;
import com.zhima.modules.user.entity.User;
import com.zhima.modules.user.mapper.UserMapper;
import com.zhima.modules.user.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);

    /** BCrypt 前缀，用于区分历史 SHA-256 哈希 */
    private static final String BCRYPT_PREFIX = "$2";

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    @Transactional
    public void register(UserRegisterDTO dto) {
        // 检查用户名唯一性
        if (userMapper.selectOne(new QueryWrapper<User>().eq("username", dto.getUsername())) != null) {
            throw new DuplicateKeyException("用户名已存在");
        }
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole("STUDENT"); // 注册固定为普通学生，忽略前端传入的角色
        user.setEmail(dto.getEmail());
        userMapper.insert(user);
    }

    /**
     * 登录并返回JWT Token
     */
    public LoginResponse login(LoginDTO dto) {
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", dto.getUsername()));
        if (user == null || !matchesPassword(dto.getPassword(), user.getPassword())) {
            return null;
        }
        upgradePasswordIfLegacy(user, dto.getPassword());

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        return LoginResponse.builder()
                .token(token)
                .userId(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .email(user.getEmail())
                .build();
    }

    @Override
    public boolean login(UserRegisterDTO dto) {
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", dto.getUsername()));
        if (user == null || !matchesPassword(dto.getPassword(), user.getPassword())) {
            return false;
        }
        upgradePasswordIfLegacy(user, dto.getPassword());
        return true;
    }

    @Override
    public User getByUsername(String username) {
        return userMapper.selectOne(new QueryWrapper<User>().eq("username", username));
    }

    @Override
    public User getById(Integer id) {
        return userMapper.selectById(id);
    }

    @Override
    public List<User> getAllUsers() {
        return userMapper.selectList(null);
    }

    @Override
    public boolean updateUser(UserRegisterDTO dto) {
        if (dto.getId() == null) {
            logger.warn("更新用户失败：id为空");
            return false;
        }
        User user = userMapper.selectById(dto.getId());
        if (user == null) {
            logger.warn("更新用户失败：id={} 的用户不存在", dto.getId());
            return false;
        }
        // 只更新非空字段
        if (dto.getUsername() != null) user.setUsername(dto.getUsername());
        if (dto.getPassword() != null && !dto.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }
        if (dto.getRole() != null) user.setRole(dto.getRole());
        if (dto.getEmail() != null) user.setEmail(dto.getEmail());
        int rows = userMapper.updateById(user);
        logger.info("更新用户：id={}, 影响行数={}", dto.getId(), rows);
        return rows > 0;
    }

    /**
     * 校验密码：兼容 BCrypt 与历史 SHA-256 哈希
     */
    private boolean matchesPassword(String rawPassword, String storedPassword) {
        if (rawPassword == null || storedPassword == null) {
            return false;
        }
        if (storedPassword.startsWith(BCRYPT_PREFIX)) {
            return passwordEncoder.matches(rawPassword, storedPassword);
        }
        // 历史数据：无盐 SHA-256
        return MessageDigest.isEqual(
                storedPassword.getBytes(StandardCharsets.UTF_8),
                sha256(rawPassword).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 登录成功后，将历史 SHA-256 密码自动升级为 BCrypt
     */
    private void upgradePasswordIfLegacy(User user, String rawPassword) {
        String stored = user.getPassword();
        if (stored == null || stored.startsWith(BCRYPT_PREFIX)) {
            return;
        }
        try {
            user.setPassword(passwordEncoder.encode(rawPassword));
            userMapper.updateById(user);
            logger.info("用户 {} 的密码已从 SHA-256 升级为 BCrypt", user.getUsername());
        } catch (Exception e) {
            // 升级失败不影响本次登录
            logger.warn("用户 {} 密码升级失败: {}", user.getUsername(), e.getMessage());
        }
    }

    /**
     * 历史 SHA-256 密码加密（仅用于兼容旧数据）
     */
    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256算法不可用", e);
        }
    }

    @Override
    public boolean deleteUserById(Integer id) {
        int rows = userMapper.deleteById(id);
        logger.info("删除用户：id={}, 影响行数={}", id, rows);
        return rows > 0;
    }

    @Override
    @Transactional
    public void updateSelfProfile(Integer userId, String email, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        if (email != null) {
            String trimmedEmail = email.trim();
            if (!trimmedEmail.isEmpty() && !trimmedEmail.contains("@")) {
                throw new IllegalArgumentException("邮箱格式不正确");
            }
            user.setEmail(trimmedEmail);
        }
        if (newPassword != null && !newPassword.isEmpty()) {
            if (oldPassword == null || !matchesPassword(oldPassword, user.getPassword())) {
                throw new IllegalArgumentException("原密码不正确");
            }
            if (newPassword.length() < 6) {
                throw new IllegalArgumentException("新密码长度不能少于 6 位");
            }
            user.setPassword(passwordEncoder.encode(newPassword));
        }
        userMapper.updateById(user);
    }
}
