package com.example.firstactivity;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface UserDao {
    // 用户注册
    @Insert
    void register(User user);

    // 用户登录
    @Query("SELECT * FROM users WHERE email = :email AND password = :password")
    User login(String email, String password);

    // 检查邮箱是否已存在
    @Query("SELECT COUNT(*) FROM users WHERE email = :email")
    int isEmailExists(String email);

    // 根据ID获取用户
    @Query("SELECT * FROM users WHERE id = :id")
    User getUserById(int id);

    // 获取所有用户（在MachActivity的initMarketItems中需要）
    @Query("SELECT * FROM users")
    List<User> getAllUsers();

    // 可选：删除用户
    @Query("DELETE FROM users WHERE id = :id")
    void deleteUser(int id);

    // 可选：更新用户信息
    @Query("UPDATE users SET username = :username, email = :email WHERE id = :id")
    void updateUser(int id, String username, String email);

    //更新头像uri
    @Query("UPDATE users SET avatarUri = :avatarUri WHERE id = :userId")
    void updateAvatarUri(int userId, String avatarUri);

    //获取用户uri
    @Query("SELECT avatarUri FROM users WHERE id = :userId")
    String getUserAvatarUri(int userId);
}