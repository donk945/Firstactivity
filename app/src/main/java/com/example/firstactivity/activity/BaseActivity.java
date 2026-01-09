package com.example.firstactivity.activity; // 替换为你的实际包名

import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.example.firstactivity.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class BaseActivity extends AppCompatActivity {

    protected BottomNavigationView bottomNav;
    protected int currentNavId;

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        setupBottomNavigation();
    }

    protected void setupBottomNavigation() {
        // 直接查找底部导航栏
        bottomNav = findViewById(R.id.bottom_navigation);

        if (bottomNav != null) {
            // 确保底部导航栏可以接收点击事件
            bottomNav.setClickable(true);
            bottomNav.setFocusable(true);
            bottomNav.setEnabled(true);

            // 设置选中监听器
            bottomNav.setOnNavigationItemSelectedListener(item -> {
                int itemId = item.getItemId();

                // 检查是否已经是当前页面
                if (itemId == currentNavId) {
                    return true;  // 已经在当前页面，不做跳转
                }

                // 简单的跳转逻辑
                if (itemId == R.id.nav_home) {
                    navigateTo(HomeActivity.class);
                } else if (itemId == R.id.nav_category) {
                    navigateTo(InventoryActivity.class);
                } else if (itemId == R.id.nav_cart) {
                    navigateTo(MachActivity.class);
                } else if (itemId == R.id.nav_profile) {
                    navigateTo(ProfileActivity.class);
                }
                return true;
            });
        }
    }

    private void navigateTo(Class<?> targetActivity) {
        if (!this.getClass().equals(targetActivity)) {
            startActivity(new Intent(this, targetActivity));
            overridePendingTransition(0, 0);
            finish();
        }
    }

    protected void setCurrentNavItem(int navId) {
        currentNavId = navId;
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(navId);
        }
    }
}