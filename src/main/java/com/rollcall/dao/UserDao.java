package com.rollcall.dao;

import com.rollcall.model.User;

/**
 * 用户数据访问接口
 *
 * @version 2.0
 */
public interface UserDao {
    User findByUsername(String username);
    User findByPhone(String phone);
    User findById(int id);
    int insert(User user);
}
