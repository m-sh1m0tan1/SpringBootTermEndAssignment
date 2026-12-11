package com.example.springboottermendassignment.mapper;

import com.example.springboottermendassignment.entity.User;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper {
    @Insert("INSERT INTO users (name, mail, password) VALUES (#{name}, #{mail}, #{password})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertUser(User user);

    @Select("SELECT * FROM users where id = #{id}")
    User selectUserById(int id);

    @Select("SELECT * FROM users where mail = #{mail}")
    User selectUserByMail(String mail);

    @Select("SELECT EXISTS(SELECT * FROM users WHERE mail = #{mail})")
    Boolean selectExistsUserByMail(String mail);

}
