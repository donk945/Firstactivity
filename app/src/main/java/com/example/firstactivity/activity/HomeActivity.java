package com.example.firstactivity.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.firstactivity.AppDatabase;
import com.example.firstactivity.R;
import com.example.firstactivity.TradeDao;
import com.example.firstactivity.UserInventory;

import java.util.Random;

/**
 * 主界面活动类 - 用户登录后的主页
 * 功能：随机获取物品、跳转市场、查看库存
 */
public class HomeActivity extends BaseActivity {
    // ==============================
    // 1. UI控件声明
    // ==============================
    private Button btnGetRandomItem;    // 获取随机物品按钮
    private Button btnViewMarket;       // 查看市场按钮
    private Button btnViewInventory;    // 查看库存按钮
    private TextView tvStatus;          // 状态显示文本

    // ==============================
    // 2. 数据层组件声明
    // ==============================
    private AppDatabase db;             // 数据库实例（Room）
    private TradeDao tradeDao;          // 数据访问对象（DAO）
    private int currentUserId;          // 当前登录用户ID
    private Random random;              // 随机数生成器

    // ==============================
    // 3. 随机物品数据池（硬编码配置）
    // ==============================

    // 物品名称数组 - CS:GO皮肤风格
    private final String[] itemNames = {
            "AK47 | 火蛇", "M4A1 | 咆哮", "AWP | 巨龙传说", "沙漠之鹰 | 印花集",
            "爪子刀 | 伽玛多普勒", "蝴蝶刀 | 大理石", "手套 | 潘多拉", "M4A4 | 皇帝",
            "USP-S | 猎户", "格洛克 | 水灵", "P90 | 二西莫夫", "法玛斯 | 机械工业",
            "加利尔AR | 经济型", "刺刀 | 深红之网", "折叠刀 | 屠夫", "猎杀者匕首 | 自动化",
            "手套 | 驾驶员", "手套 | 运动手套", "贴纸 | iBUYPOWER", "贴纸 | Team LDLC"
    };

    // 物品描述数组 - 对应每个物品的简要描述
    private final String[] itemDescriptions = {
            "传说级武器皮肤", "稀有武器皮肤", "神话级武器皮肤", "精美武器皮肤",
            "稀有刀具皮肤", "豪华刀具皮肤", "稀有手套皮肤", "帝王级武器皮肤",
            "经典手枪皮肤", "水灵灵的手枪", "科幻风格武器", "工业风格武器",
            "经济实惠的步枪", "经典刀具皮肤", "血腥风格刀具", "机械风格刀具",
            "赛车手套", "运动风格手套", "传奇战队贴纸", "经典战队贴纸"
    };

    // 物品类型数组 - 分类：weapon(武器)、knife(刀具)、glove(手套)、sticker(贴纸)
    private final String[] itemTypes = {
            "weapon", "weapon", "weapon", "weapon", "knife", "knife",
            "glove", "weapon", "weapon", "weapon", "weapon", "weapon",
            "weapon", "knife", "knife", "knife", "glove", "glove",
            "sticker", "sticker"
    };

    // 物品稀有度数组 - 等级：common(普通)、rare(稀有)、epic(史诗)、legendary(传说)、mythic(神话)
    private final String[] itemRarities = {
            "legendary", "epic", "mythic", "rare", "legendary", "epic",
            "legendary", "epic", "common", "rare", "epic", "common",
            "common", "rare", "rare", "common", "epic", "rare",
            "legendary", "epic"
    };

    // 物品基础价格数组 - 单位为人民币
    private final double[] basePrices = {
            299.99, 199.99, 999.99, 99.99, 1999.99, 1599.99, 1299.99, 399.99,
            49.99, 79.99, 149.99, 89.99, 29.99, 899.99, 699.99, 499.99,
            399.99, 299.99, 499.99, 199.99
    };

    // ==============================
    // 4. 生命周期方法
    // ==============================

    /**
     * Activity创建时的初始化方法
     * 主要工作：
     * 1. 设置布局
     * 2. 设置导航菜单选中状态
     * 3. 验证用户登录状态
     * 4. 初始化视图和数据库
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);  // 加载布局文件

        // 设置当前导航菜单项为"首页"
        setCurrentNavItem(R.id.nav_home);

        // 获取当前登录用户ID
        currentUserId = getCurrentUserId();

        // 用户未登录，跳转到登录页并结束当前Activity
        if (currentUserId == -1) {
            startActivity(new Intent(this, MainActivity.class));
            finish();  // 结束当前Activity，防止用户按返回键返回
            return;    // 提前返回，不执行后续初始化
        }

        // 初始化视图控件
        initViews();

        // 初始化数据库连接（异步）
        initDatabase();
    }

    // ==============================
    // 5. 工具方法
    // ==============================

    /**
     * 从SharedPreferences获取当前登录用户ID
     * @return 用户ID，未登录返回-1
     */
    private int getCurrentUserId() {
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        return prefs.getInt("user_id", -1);  // 默认值-1表示未登录
    }

    /**
     * 初始化所有视图控件并设置事件监听器
     */
    private void initViews() {
        // 通过ID绑定视图控件
        btnGetRandomItem = findViewById(R.id.btnGetRandomItem);
        btnViewMarket = findViewById(R.id.btnViewMarket);
        btnViewInventory = findViewById(R.id.btnViewInventory);
        tvStatus = findViewById(R.id.tvStatus);

        // 初始化随机数生成器
        random = new Random();

        // 设置按钮点击事件监听器

        // 1. 获取随机物品按钮
        btnGetRandomItem.setOnClickListener(v -> getRandomItem());

        // 2. 查看市场按钮 - 跳转到市场页面
        btnViewMarket.setOnClickListener(v -> {
            startActivity(new Intent(HomeActivity.this, MachActivity.class));
        });

        // 3. 查看库存按钮 - 跳转到库存页面
        btnViewInventory.setOnClickListener(v -> {
            startActivity(new Intent(HomeActivity.this, InventoryActivity.class));
        });
    }

    /**
     * 初始化数据库连接（在子线程中执行，避免阻塞UI）
     * 注意：这里只是获取实例，真正的数据库操作在后续线程中执行
     */
    private void initDatabase() {
        new Thread(() -> {
            // 获取AppDatabase单例实例
            db = AppDatabase.getInstance(HomeActivity.this);

            // 获取TradeDao数据访问对象
            tradeDao = db.tradeDao();
        }).start();
    }

    // ==============================
    // 6. 核心业务方法
    // ==============================

    /**
     * 获取随机物品到库存的核心业务方法
     * 流程：
     * 1. 从数据池中随机选择物品
     * 2. 生成随机价格（±20%浮动）
     * 3. 创建库存实体对象
     * 4. 插入数据库
     * 5. 更新UI显示结果
     */
    private void getRandomItem() {
        // 开启子线程执行数据库操作（避免在主线程操作数据库导致ANR）
        new Thread(() -> {
            try {
                // 步骤1：随机选择一个物品索引
                int index = random.nextInt(itemNames.length);

                // 步骤2：计算随机价格（基础价格 × 80%~120%）
                double price = basePrices[index] * (0.8 + random.nextDouble() * 0.4);

                // 步骤3：创建UserInventory实体对象
                UserInventory inventoryItem = new UserInventory(
                        currentUserId,           // 所有者：当前用户ID
                        itemNames[index],        // 物品名称
                        itemDescriptions[index], // 物品描述
                        itemTypes[index],        // 物品类型
                        itemRarities[index],     // 物品稀有度
                        price                    // 计算后的价格
                );

                // 步骤4：将物品添加到用户库存（数据库插入操作）
                tradeDao.addToInventory(inventoryItem);

                // 步骤5：切回主线程更新UI显示
                runOnUiThread(() -> {
                    // 格式化显示信息
                    String message = String.format("获得物品：%s\n类型：%s | 稀有度：%s\n价格：￥%.2f",
                            itemNames[index], itemTypes[index], itemRarities[index], price);

                    // 在状态文本框中显示详细信息
                    tvStatus.setText(message);

                    // 弹出Toast提示用户操作成功
                    Toast.makeText(HomeActivity.this, "物品已添加到库存！", Toast.LENGTH_LONG).show();
                });

            } catch (Exception e) {
                // 异常处理：打印堆栈信息并提示用户
                e.printStackTrace();
                runOnUiThread(() -> {
                    Toast.makeText(HomeActivity.this, "获取失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();  // 启动线程
    }

    // ==============================
    // 7. 可选功能方法（已注释，可按需启用）
    // ==============================

    /**
     * 检查今日是否还可以获取物品（每日限制功能）
     * 实现24小时冷却机制
     * @return true表示可以获取，false表示需要等待
     */
    private boolean canGetItemToday() {
        SharedPreferences prefs = getSharedPreferences("daily_limit", MODE_PRIVATE);
        long lastGetTime = prefs.getLong("last_get_time", 0);    // 上次获取时间
        long currentTime = System.currentTimeMillis();           // 当前时间

        // 检查是否在24小时冷却期内
        if (currentTime - lastGetTime < 24 * 60 * 60 * 1000) {
            // 计算剩余等待时间（小时）
            long hoursLeft = 24 - ((currentTime - lastGetTime) / (60 * 60 * 1000));

            runOnUiThread(() -> {
                Toast.makeText(this, String.format("请等待%d小时后再获取", hoursLeft), Toast.LENGTH_SHORT).show();
            });
            return false;  // 还在冷却期，不允许获取
        }

        // 更新最后获取时间为当前时间
        prefs.edit().putLong("last_get_time", currentTime).apply();
        return true;  // 可以获取
    }

    // 注意：如需启用每日限制功能，请在getRandomItem()方法开始时调用：
    // if (!canGetItemToday()) return;
}