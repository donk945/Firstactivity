package com.example.firstactivity.activity;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.content.SharedPreferences;
import android.widget.TextView;
import android.widget.ImageButton;
import android.widget.ImageView;

import com.example.firstactivity.AppDatabase;
import com.example.firstactivity.R;
import com.example.firstactivity.User;
import com.example.firstactivity.UserDao;

import java.io.InputStream;

public class ProfileActivity extends BaseActivity {
    private static final int REQUEST_CODE_PICK_IMAGE = 100;
    private ImageView avatarImageView;
    private TextView textViewUsername;
    private SharedPreferences sharedPreferences;
    private int currentUserId;  // 当前用户ID
    private AppDatabase db;                   // 数据库实例
    private UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        setCurrentNavItem(R.id.nav_profile);
        initViews();
        displayUserInfo();  // 包括头像
        setupClickListeners();
        SharedPreferences prefs=getSharedPreferences("user_prefs",MODE_PRIVATE);
        currentUserId=prefs.getInt("user_id",-1);
    }

    private void initViews() {
        avatarImageView = findViewById(R.id.imageView);
        textViewUsername = findViewById(R.id.name_profile);
    }

    private void setupClickListeners() {
        ImageButton settingsBtn = findViewById(R.id.button2);
        if (settingsBtn != null) {
            settingsBtn.setOnClickListener(v -> {
                startActivity(new Intent(this, SetActivity.class));
            });
        }
    }

    private void displayUserInfo() {
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);

        // 1. 显示用户名
        String username = prefs.getString("username", "");
        if (!username.isEmpty()) {
            textViewUsername.setText(username);
        }

        // 2. ✅ 新增：加载头像
        loadSavedAvatar();
    }

    /**
     * 加载已保存的头像
     * 优先从数据库加载，失败时从SharedPreferences加载
     */
    private void loadSavedAvatar() {
        if (currentUserId == -1) {
            return;  // 未登录，不加载头像
        }

        // ✅ 优先从数据库加载
        loadAvatarFromDatabase();
    }

    /**
     * ✅ 新增：从数据库加载头像
     */
    private void loadAvatarFromDatabase() {
        new Thread(() -> {
            try {
                if (db == null) {
                    db = AppDatabase.getInstance(ProfileActivity.this);
                }
                if (userDao == null) {
                    userDao = db.userDao();
                }

                // 从数据库查询用户信息（包含avatarUri）
                User user = userDao.getUserById(currentUserId);

                if (user != null && user.avatarUri != null && !user.avatarUri.isEmpty()) {
                    // 从数据库加载成功
                    String avatarUri = user.avatarUri;
                    runOnUiThread(() -> displayAvatarFromUri(avatarUri, "数据库"));
                } else {
                    // 数据库没有，从SharedPreferences加载
                    runOnUiThread(() -> loadAvatarFromSharedPreferences());
                }

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> loadAvatarFromSharedPreferences());
            }
        }).start();
    }

    /**
     * ✅ 新增：从SharedPreferences加载头像（备用）
     */
    private void loadAvatarFromSharedPreferences() {
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        String savedUri = prefs.getString("avatar_uri", null);

        if (savedUri != null) {
            displayAvatarFromUri(savedUri, "SharedPreferences");
        }
    }

    /**
     * ✅ 新增：根据URI显示头像
     * @param source 来源标识，用于日志记录
     */
    private void displayAvatarFromUri(String uriString, String source) {
        try {
            Uri uri = Uri.parse(uriString);
            InputStream inputStream = getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);

            if (bitmap != null && inputStream != null) {
                inputStream.close();
                Bitmap compressedBitmap = compressBitmap(bitmap);
                avatarImageView.setImageBitmap(compressedBitmap);
                Log.d("AVATAR_LOAD", "从" + source + "加载头像成功: " + uriString);
            }
        } catch (Exception e) {
            e.printStackTrace();
            Log.e("AVATAR_LOAD", "从" + source + "加载头像失败: " + e.getMessage());
        }
    }

    // ✅ 新增方法：压缩图片（复用ProfileSet中的逻辑）
    private Bitmap compressBitmap(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int maxSize = 400; // 最大400px

        if (width <= maxSize && height <= maxSize) {
            return bitmap;
        }

        float scale = Math.min((float) maxSize / width, (float) maxSize / height);
        int newWidth = (int) (width * scale);
        int newHeight = (int) (height * scale);

        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);
    }

    // ✅ 新增：当从设置页面返回时刷新头像
    @Override
    protected void onResume() {
        super.onResume();
        displayUserInfo(); // 重新加载用户信息（包括头像）
    }
}