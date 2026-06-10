package com.rollcall.service;

import com.rollcall.dao.UserDao;
import com.rollcall.dao.UserDaoJDBCImpl;
import com.rollcall.model.User;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 用户认证业务逻辑
 *
 * @version 2.0
 */
public class UserService {

    private final UserDao userDao = new UserDaoJDBCImpl();

    /**
     * 密码登录
     */
    public Map<String, Object> login(String username, String password) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (username == null || username.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "请输入用户名");
            return result;
        }
        if (password == null || password.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "请输入密码");
            return result;
        }

        // 支持用户名或手机号登录
        User user = userDao.findByUsername(username.trim());
        if (user == null) {
            user = userDao.findByPhone(username.trim());
        }
        if (user == null) {
            result.put("success", false);
            result.put("message", "用户名或手机号不存在");
            return result;
        }

        String hashed = sha256(password.trim());
        if (!hashed.equals(user.getPassword())) {
            result.put("success", false);
            result.put("message", "密码错误");
            return result;
        }

        // 不返回密码
        user.setPassword(null);
        result.put("success", true);
        result.put("user", user);
        result.put("message", "登录成功");
        return result;
    }

    /**
     * 注册
     */
    public Map<String, Object> register(String username, String phone, String password) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (username == null || username.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "请输入用户名");
            return result;
        }
        if (password == null || password.trim().length() < 4) {
            result.put("success", false);
            result.put("message", "密码至少4位");
            return result;
        }

        // 检查用户名唯一
        if (userDao.findByUsername(username.trim()) != null) {
            result.put("success", false);
            result.put("message", "用户名已存在");
            return result;
        }
        // 检查手机号唯一
        if (phone != null && !phone.trim().isEmpty()) {
            if (userDao.findByPhone(phone.trim()) != null) {
                result.put("success", false);
                result.put("message", "手机号已被注册");
                return result;
            }
        }

        User user = new User(username.trim(),
                phone != null ? phone.trim() : "",
                sha256(password.trim()));
        int rows = userDao.insert(user);
        if (rows > 0) {
            result.put("success", true);
            result.put("message", "注册成功，请登录");
        } else {
            result.put("success", false);
            result.put("message", "注册失败，请重试");
        }
        return result;
    }

    /**
     * SHA-256 哈希
     */
    public static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
