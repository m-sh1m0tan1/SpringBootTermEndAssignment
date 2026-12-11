package com.example.springboottermendassignment.repository;

import com.example.springboottermendassignment.entity.User;
import com.example.springboottermendassignment.mapper.UserMapper;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {
    private final UserMapper userMapper;

    public UserRepository(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public void insertUser(User user) {
        userMapper.insertUser(user);
    }

    public boolean selectExistsUserByMail(String mail) {
        return userMapper.selectExistsUserByMail(mail);
    }

    public User selectUserByMail(String mail) {
        return userMapper.selectUserByMail(mail);
    }

    public User selectUserById(int id) {
        return userMapper.selectUserById(id);
    }
}
