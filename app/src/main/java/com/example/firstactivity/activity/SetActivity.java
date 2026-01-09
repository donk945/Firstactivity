package com.example.firstactivity.activity;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.firstactivity.R;

public class SetActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_set);

        // 处理边缘到边缘显示
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        setupClickListeners();
    }

    private void setupClickListeners() {
        // 账号与安全 - 跳转到个人资料页面
        findViewById(R.id.account_set).setOnClickListener(v -> {
            Intent intent = new Intent(SetActivity.this, ProfileSet.class);
            startActivity(intent);
        });

        // 通知设置
        findViewById(R.id.notification_set).setOnClickListener(v -> {
            // 这里可以跳转到通知设置页面
            // Intent intent = new Intent(SetActivity.this, NotificationActivity.class);
            // startActivity(intent);

            // 暂时显示一个Toast
            android.widget.Toast.makeText(this, "通知设置", android.widget.Toast.LENGTH_SHORT).show();
        });

        // 隐私设置
        findViewById(R.id.privacy_set).setOnClickListener(v -> {
            // 这里可以跳转到隐私设置页面
            android.widget.Toast.makeText(this, "隐私设置", android.widget.Toast.LENGTH_SHORT).show();
        });

        // 关于我们
        findViewById(R.id.about_set).setOnClickListener(v -> {
            // 这里可以跳转到关于我们页面
            android.widget.Toast.makeText(this, "关于我们", android.widget.Toast.LENGTH_SHORT).show();
        });

        // 帮助与反馈
        findViewById(R.id.help_set).setOnClickListener(v -> {
            // 这里可以跳转到帮助与反馈页面
            android.widget.Toast.makeText(this, "帮助与反馈", android.widget.Toast.LENGTH_SHORT).show();
        });

        // 退出登录
        findViewById(R.id.btn_logout).setOnClickListener(v -> {
            // 调用MainActivity的logout方法
            MainActivity.logout(SetActivity.this);

            // 跳转到MainActivity
            startActivity(new Intent(SetActivity.this, MainActivity.class));
            finish();
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        // 返回键导航
        onBackPressed();
        return true;
    }
}