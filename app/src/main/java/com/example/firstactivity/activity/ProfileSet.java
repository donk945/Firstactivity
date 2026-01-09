package com.example.firstactivity.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.firstactivity.AppDatabase;
import com.example.firstactivity.R;
import com.example.firstactivity.User;
import com.example.firstactivity.UserDao;

import java.io.InputStream;

/**
 * 用户个人资料设置页面Activity
 * 功能：显示和编辑用户信息，支持头像更换和保存
 */
public class ProfileSet extends AppCompatActivity {

    // ==== 常量定义 ====
    private static final int REQUEST_CODE_PICK_IMAGE = 100;  // 请求码：用于标识从图库选择图片的请求
    private int currentUserId;  // 当前用户ID

    // ==== UI控件声明 ====
    private ImageView avatarImageView;        // 头像显示区域
    private TextView textViewUsername;        // 用户名显示
    private TextView textViewMail;            // 邮箱显示

    // ==== 数据库相关 ====
    private AppDatabase db;                   // 数据库实例
    private UserDao userDao;                  // 用户数据访问对象

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_set);

        // ==== 初始化流程 ====
        initViews();            // 1. 初始化UI控件引用
        setupClickListeners();  // 2. 设置点击事件监听

        // 获取用户ID（必须在其他操作之前）
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        currentUserId = prefs.getInt("user_id", -1);

        // 初始化数据库（异步）
        initDatabase();

        // 3. 显示用户信息
        displayUserInfo();

        // 4. 加载已保存的头像
        loadSavedAvatar();
    }

    /**
     * 初始化数据库连接
     * 注意：在子线程中执行，避免阻塞UI线程
     */
    private void initDatabase() {
        new Thread(() -> {
            try {
                db = AppDatabase.getInstance(ProfileSet.this);
                userDao = db.userDao();
                Log.d("PROFILE_SET", "数据库初始化成功，userId=" + currentUserId);
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    Toast.makeText(ProfileSet.this, "数据库初始化失败", Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    /**
     * 初始化所有UI控件
     */
    private void initViews() {
        avatarImageView = findViewById(R.id.avatarImageView);
        textViewUsername = findViewById(R.id.nicknameTextView);
        textViewMail = findViewById(R.id.emailTextView);
    }

    /**
     * 设置点击事件监听器
     */
    private void setupClickListeners() {
        avatarImageView.setOnClickListener(v -> openGalleryWithoutPermission());
    }

    /**
     * 无需申请存储权限的图库打开方法
     */
    private void openGalleryWithoutPermission() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            Intent chooser = Intent.createChooser(intent, "选择头像");
            startActivityForResult(chooser, REQUEST_CODE_PICK_IMAGE);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "无法打开文件选择器", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && requestCode == REQUEST_CODE_PICK_IMAGE && data != null) {
            handleSelectedImage(data.getData());
        }
    }

    /**
     * 显示用户信息
     */
    private void displayUserInfo() {
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        String username = prefs.getString("username", "");
        String email = prefs.getString("email", "");

        textViewUsername.setText(username);
        textViewMail.setText(email);
    }

    /**
     * 处理用户选择的图片
     */
    private void handleSelectedImage(Uri selectedImageUri) {
        if (selectedImageUri == null) {
            Toast.makeText(this, "选择图片失败", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            InputStream inputStream = getContentResolver().openInputStream(selectedImageUri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);

            if (bitmap != null && inputStream != null) {
                inputStream.close();  // ✅ 关闭流，避免资源泄漏

                // 压缩图片
                Bitmap compressedBitmap = compressBitmap(bitmap);

                // 更新UI显示
                avatarImageView.setImageBitmap(compressedBitmap);

                // 获取URI字符串
                String imageUriString = selectedImageUri.toString();

                // ✅ 1. 保存到SharedPreferences
                saveAvatarUriToPrefs(imageUriString);

                // ✅ 2. 保存到Room数据库
                updateAvatarUri(imageUriString);

                Toast.makeText(this, "头像更换成功", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "图片格式不支持", Toast.LENGTH_SHORT).show();
            }

        } catch (OutOfMemoryError e) {
            // 内存溢出处理
            Toast.makeText(this, "图片太大，请选择较小的图片", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            // 其他异常处理
            Toast.makeText(this, "处理图片时出错", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * ✅ 新增：保存头像URI到Room数据库
     * 步骤：1. 验证用户ID 2. 更新数据库 3. 处理结果
     */
    private void updateAvatarUri(String imageUriString) {
        if (currentUserId == -1) {
            Toast.makeText(this, "用户未登录，无法保存头像", Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {
            try {
                // 确保数据库已初始化
                if (db == null) {
                    db = AppDatabase.getInstance(ProfileSet.this);
                }
                if (userDao == null) {
                    userDao = db.userDao();
                }

                // 使用@Query注解更新（推荐，不需要获取整个对象）
                userDao.updateAvatarUri(currentUserId, imageUriString);

            } finally {

            }
        }).start();
    }

    /**
     * 保存头像URI到SharedPreferences
     */
    private void saveAvatarUriToPrefs(String imageUri) {
        getSharedPreferences("user_prefs", MODE_PRIVATE)
                .edit()
                .putString("avatar_uri", imageUri)
                .apply();
        Log.d("AVATAR_PREFS", "头像URI已保存到SharedPreferences");
    }

    /**
     * 图片压缩方法
     */
    private Bitmap compressBitmap(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int maxSize = 400;

        if (width <= maxSize && height <= maxSize) {
            return bitmap;
        }

        float scale = Math.min((float) maxSize / width, (float) maxSize / height);
        int newWidth = (int) (width * scale);
        int newHeight = (int) (height * scale);

        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);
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
                    db = AppDatabase.getInstance(ProfileSet.this);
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
}