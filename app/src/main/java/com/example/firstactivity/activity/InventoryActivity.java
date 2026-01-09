// ==============================
// InventoryActivity.java
// 功能：用户库存展示页面Activity
// 关系：继承BaseActivity，使用RecyclerView展示用户库存物品
// ==============================

package com.example.firstactivity.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.firstactivity.AppDatabase;
import com.example.firstactivity.R;
import com.example.firstactivity.TradeDao;
import com.example.firstactivity.UserInventory;
import com.example.firstactivity.adapter.InventoryAdapter;

import java.util.ArrayList;
import java.util.List;

public class InventoryActivity extends BaseActivity {  // 继承BaseActivity获取导航栏功能
    // ==============================
    // 1. 成员变量声明
    // ==============================
    private RecyclerView recyclerView;      // 列表容器
    private InventoryAdapter adapter;       // 适配器，连接数据和视图
    private AppDatabase db;                 // 数据库实例
    private TradeDao tradeDao;              // 交易数据访问对象
    private int currentUserId;              // 当前用户ID

    // ==============================
    // 2. onCreate生命周期方法
    // 功能：初始化Activity界面和基础数据
    // ==============================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // ✅ 建议：使用正确的库存布局文件，如果存在的话
        // setContentView(R.layout.activity_inventory);
        // 暂时保持原样，使用activity_mach布局
        setContentView(R.layout.activity_category);
        setCurrentNavItem(R.id.nav_category);    // 设置当前导航项高亮

        currentUserId = getCurrentUserId();      // 获取当前登录用户ID
        if (currentUserId == -1) {               // 未登录处理
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        recyclerView = findViewById(R.id.recyclerView1);  // 获取RecyclerView控件
        GridLayoutManager layoutManager = new GridLayoutManager(this, 2);  // 网格布局，每行2列

        // ✅ 关键修复：先创建空适配器并设置
        adapter = new InventoryAdapter(new ArrayList<>(), this, currentUserId, null);
        recyclerView.setLayoutManager(layoutManager);    // 设置布局管理器
        recyclerView.setAdapter(adapter);                // ✅ 必须设置适配器！



        loadInventory();  // 异步加载库存数据
        refreshInventoryData();
    }

    // ==============================
    // 3. 获取当前用户ID
    // 功能：从SharedPreferences读取登录状态
    // ==============================
    private int getCurrentUserId() {
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        return prefs.getInt("user_id", -1);  // 获取user_id，默认值-1表示未登录
    }

    // ==============================
    // 4. 加载库存数据（核心修复）
    // 功能：从数据库异步获取用户库存并更新UI
    // ==============================
    private void loadInventory() {
        new Thread(() -> {  // 开启新线程执行数据库操作（避免主线程阻塞）
            try {
                db = AppDatabase.getInstance(this);  // 获取数据库单例
                tradeDao = db.tradeDao();            // 获取TradeDao实例

                List<UserInventory> inventoryItems = tradeDao.getUserInventory(currentUserId);  // 查询用户库存

                runOnUiThread(() -> {  // 切回主线程更新UI
                    // ✅ 双重检查 Activity 状态
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    // ✅ 关键修复：重新创建适配器并传入真实的tradeDao
                    // 方法1：重新创建适配器（推荐，确保tradeDao正确传递）
                    adapter = new InventoryAdapter(inventoryItems, InventoryActivity.this,
                            currentUserId, tradeDao);
                    recyclerView.setAdapter(adapter);

                    // 方法2：使用updateData方法（如果适配器有setTradeDao方法）
                    // adapter.setTradeDao(tradeDao);  // 需要在适配器中添加此方法
                    // adapter.updateData(inventoryItems);

                    // 检查是否有数据
                    if (inventoryItems.isEmpty()) {
                        Toast.makeText(InventoryActivity.this,
                                "库存空空如也，快去首页获取物品吧！",
                                Toast.LENGTH_SHORT).show();
                    }

                });

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(InventoryActivity.this,
                                "加载库存失败: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }).start();
    }

    // ==============================
    // 5. onResume生命周期方法
    // 功能：页面恢复时重新加载数据
    // ==============================
    @Override
    protected void onResume() {
        super.onResume();
        // 只有当用户已登录时重新加载数据
        if (currentUserId != -1) {
            loadInventory();  // 重新加载库存数据（保持数据最新）
        }
    }

    // ==============================
    // 6. 新增：数据刷新方法（供适配器调用）
    // 功能：当物品上架后，重新从数据库加载最新数据
    // ==============================
    public void refreshInventoryData() {
        if (currentUserId != -1) {
            loadInventory();
        }
    }

    // ==============================
    // 7. 新增：获取TradeDao方法（供适配器使用）
    // 功能：如果适配器需要获取TradeDao，可以通过此方法
    // ==============================
    public TradeDao getTradeDao() {
        if (tradeDao == null) {
            // 如果tradeDao为空，重新获取
            new Thread(() -> {
                db = AppDatabase.getInstance(this);
                tradeDao = db.tradeDao();
            }).start();
        }
        return tradeDao;
    }
}