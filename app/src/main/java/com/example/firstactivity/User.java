package com.example.firstactivity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class User {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String username;
    public String email;
    public String password; // 简化：实际要加密
    public String avatarUri;//头像


    // ✅ 新增：带头像URI的构造函数（可选）
    public User(String username, String email, String password, String avatarUri) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.avatarUri = avatarUri;
    }
}