package com.example.firstactivity.activity;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.firstactivity.AppDatabase;
import com.example.firstactivity.R;
import com.example.firstactivity.User;
import com.example.firstactivity.UserDao;

/**
 * 登录注册主界面Activity
 * 功能：用户登录、注册、登录状态检查
 */
public class MainActivity extends AppCompatActivity {

    // ==============================
    // 1. 成员变量声明
    // ==============================
    private EditText editTextEmail, editTextPassword;  // 邮箱和密码输入框
    private UserDao userDao;                           // 用户数据访问对象

    // ==============================
    // 2. 生命周期方法 - onCreate
    // ==============================
    /**
     * Activity创建时的初始化方法
     * 主要工作：
     * 1. 设置全屏边缘到边缘显示
     * 2. 初始化数据库连接
     * 3. 初始化UI控件
     * 4. 检查用户登录状态
     * 5. 设置按钮点击事件
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 启用边缘到边缘显示（全屏沉浸式体验）
        EdgeToEdge.enable(this);

        // 设置布局文件
        setContentView(R.layout.activity_main);

        // 处理系统窗口边距（避免内容被状态栏/导航栏遮挡）
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 初始化数据库连接
        userDao = AppDatabase.getInstance(this).userDao();

        // 初始化视图控件
        editTextEmail = findViewById(R.id.edit_text1);     // 邮箱输入框
        editTextPassword = findViewById(R.id.edit_text2);  // 密码输入框
        Button button1 = findViewById(R.id.button_1);      // 登录按钮
        Button button2 = findViewById(R.id.button_2);      // 注册按钮

        // 检查用户是否已登录，如果已登录则直接跳转
        checkLoginStatus();

        // 登录按钮点击事件监听器
        button1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                login();  // 执行登录操作
            }
        });

        // 注册按钮点击事件监听器
        button2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                register();  // 执行注册操作
            }
        });
    }

    // ==============================
    // 3. 登录状态检查方法
    // ==============================
    /**
     * 检查用户是否已登录
     * 从SharedPreferences读取登录状态，如果已登录则直接跳转到主页面
     */
    private void checkLoginStatus() {
        // 获取SharedPreferences实例（用户偏好设置）
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);

        // 检查"is_logged_in"键值，默认值为false（未登录）
        if (prefs.getBoolean("is_logged_in", false)) {
            // 已登录，直接跳转到MachActivity（市场页面）
            startActivity(new Intent(MainActivity.this, MachActivity.class));
            finish();  // 结束当前登录页面，避免用户按返回键返回登录页
        }
    }

    // ==============================
    // 4. 登录功能方法
    // ==============================
    /**
     * 用户登录功能
     * 流程：
     * 1. 验证输入有效性
     * 2. 在子线程中查询数据库验证账号密码
     * 3. 登录成功后保存状态并跳转
     */
    private void login() {
        // 获取用户输入的邮箱和密码，并去除首尾空格
        String email = editTextEmail.getText().toString().trim();
        String password = editTextPassword.getText().toString().trim();

        // 输入验证：邮箱和密码不能为空
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "请填写邮箱和密码", Toast.LENGTH_SHORT).show();
            return;  // 输入无效，提前返回
        }

        // 开启子线程执行数据库操作（避免在主线程操作数据库导致ANR）
        new Thread(() -> {
            // 通过UserDao验证登录信息
            User user = userDao.login(email, password);

            // 切回主线程更新UI
            runOnUiThread(() -> {
                if (user != null) {
                    // 登录成功
                    saveLoginState(user.id, user.username);  // 保存登录状态
                    Toast.makeText(MainActivity.this, "登录成功！欢迎 " + user.username, Toast.LENGTH_SHORT).show();

                    // 跳转到MachActivity（市场页面）
                    Intent intent = new Intent(MainActivity.this, MachActivity.class);
                    startActivity(intent);
                    finish();  // 结束登录页面
                } else {
                    // 登录失败：邮箱或密码错误
                    Toast.makeText(MainActivity.this, "邮箱或密码错误", Toast.LENGTH_SHORT).show();
                }
            });
        }).start();  // 启动线程
    }

    // ==============================
    // 5. 注册功能方法
    // ==============================
    /**
     * 用户注册功能入口
     * 弹出注册对话框让用户填写注册信息
     */
    private void register() {
        // 弹出注册对话框
        showRegisterDialog();
    }

    /**
     * 显示注册对话框
     * 使用AlertDialog创建包含自定义布局的注册表单
     */
    private void showRegisterDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("用户注册");  // 设置对话框标题

        // 加载自定义注册布局
        View view = getLayoutInflater().inflate(R.layout.dialog_register, null);

        // 获取布局中的输入框
        EditText etUsername = view.findViewById(R.id.et_username);  // 用户名输入框
        EditText etEmail = view.findViewById(R.id.et_email);        // 邮箱输入框
        EditText etPassword = view.findViewById(R.id.et_password);  // 密码输入框

        builder.setView(view);  // 将自定义布局设置到对话框

        // 设置"注册"按钮点击事件
        builder.setPositiveButton("注册", (dialog, which) -> {
            // 获取用户输入的注册信息
            String username = etUsername.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            // 输入验证：所有字段都不能为空
            if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "请填写完整信息", Toast.LENGTH_SHORT).show();
                return;  // 输入不完整，提前返回
            }

            // 执行注册逻辑
            performRegister(username, email, password);
        });

        // 设置"取消"按钮
        builder.setNegativeButton("取消", null);

        builder.show();  // 显示对话框
    }

    /**
     * 执行注册逻辑
     * @param username 用户名
     * @param email 邮箱
     * @param password 密码
     */
    private void performRegister(String username, String email, String password) {
        // 开启子线程执行数据库操作
        new Thread(() -> {
            // 步骤1：检查邮箱是否已被注册
            if (userDao.isEmailExists(email) > 0) {
                runOnUiThread(() ->
                        Toast.makeText(MainActivity.this, "邮箱已被注册", Toast.LENGTH_SHORT).show());
                return;  // 邮箱已存在，提前返回
            }

            // 步骤2：创建新用户对象
            User newUser = new User(username, email, password,"");

            // 步骤3：插入用户到数据库
            userDao.register(newUser);

            // 步骤4：注册成功，更新UI
            runOnUiThread(() -> {
                Toast.makeText(MainActivity.this, "注册成功！请登录", Toast.LENGTH_SHORT).show();

                // 自动填充邮箱到登录框，方便用户直接登录
                editTextEmail.setText(email);
                editTextPassword.requestFocus();  // 将焦点移到密码输入框
            });
        }).start();
    }

    // ==============================
    // 6. 登录状态保存方法
    // ==============================
    /**
     * 保存用户登录状态到SharedPreferences
     * @param userId 用户ID
     * @param username 用户名
     */
    private void saveLoginState(int userId, String username) {
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        prefs.edit()
                .putInt("user_id", userId)                 // 保存用户ID
                .putString("username", username)          // 保存用户名
                .putString("email", editTextEmail.getText().toString().trim())  // 保存邮箱
                .putBoolean("is_logged_in", true)         // 标记为已登录状态
                .apply();  // 异步提交保存
    }

    // ==============================
    // 7. 静态工具方法
    // ==============================
    /**
     * 退出登录（可在设置页面或其他地方调用）
     * 清除所有保存的登录信息
     * @param context 上下文对象
     */
    public static void logout(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("user_prefs", MODE_PRIVATE);
        prefs.edit().clear().apply();  // 清除所有保存的数据
    }
}