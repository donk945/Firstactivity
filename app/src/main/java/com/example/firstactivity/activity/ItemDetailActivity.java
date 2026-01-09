package com.example.firstactivity.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.firstactivity.AppDatabase;
import com.example.firstactivity.ItemMarket;
import com.example.firstactivity.R;
import com.example.firstactivity.TradeDao;
import com.example.firstactivity.User;
import com.example.firstactivity.UserDao;
import com.example.firstactivity.UserInventory;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ItemDetailActivity extends AppCompatActivity {
    // ==============================
    // 1. 成员变量声明
    // ==============================
    private ItemMarket currentItem;          // 当前查看的商品
    private AppDatabase db;                 // 数据库实例
    private int currentUserId;              // 当前登录用户的ID
    private TradeDao tradeDao;              // 交易数据访问对象
    private Button buyButton;               // 购买按钮
    private ImageView itemImage;            // 商品图片
    private TextView itemName;              // 商品名称
    private TextView itemDescription;       // 商品描述
    private TextView itemType;              // 商品类型
    private TextView itemRarity;            // 商品稀有度
    private TextView itemPrice;             // 商品价格
    private TextView sellerInfo;            // 卖家信息

    private ExecutorService executorService = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_item_detail);

        // 初始化视图
        initializeViews();

        //用户登录状态检查
        currentUserId = getCurrentUserId();
        if (currentUserId == -1) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        // 初始化数据库
        db = AppDatabase.getInstance(this);
        tradeDao = db.tradeDao();

        // 接收并显示商品数据
        receiveAndDisplayItem();

        // 设置购买按钮点击事件
        setupBuyButton();
    }


    // 初始化视图控件
    private void initializeViews() {
        itemImage = findViewById(R.id.detail_item_image);
        itemName = findViewById(R.id.detail_item_name);
        itemDescription = findViewById(R.id.detail_item_description);
        itemType = findViewById(R.id.detail_item_type);
        itemRarity = findViewById(R.id.detail_item_rarity);
        itemPrice = findViewById(R.id.detail_item_price);
        buyButton = findViewById(R.id.detail_buy_button);
    }


    // 接收并显示商品数据
    private void receiveAndDisplayItem() {
        // 从Intent中获取完整的ItemMarket对象
        currentItem = getIntent().getParcelableExtra("item_object");

        if (currentItem == null) {
            Toast.makeText(this, "商品信息加载失败", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // 显示商品信息
        itemName.setText(currentItem.getName());
        itemDescription.setText(currentItem.getDescription());
        itemType.setText("类型: " + currentItem.getType());
        itemRarity.setText("稀有度: " + currentItem.getRarity());
        itemPrice.setText(String.format("价格: ¥%.2f", currentItem.getPrice()));

        // 根据稀有度设置文本颜色
        setRarityColor(itemRarity, currentItem.getRarity());

        // 设置购买按钮状态
        if (!currentItem.isAvailable()) {
            buyButton.setText("已售出");
            buyButton.setEnabled(false);
            buyButton.setBackgroundColor(0xFF95A5A6);
        } else {
            buyButton.setText("立即购买");
            buyButton.setEnabled(true);
            setButtonColorByRarity(buyButton, currentItem.getRarity());
        }

        // 异步加载卖家信息
        loadSellerInfo();
    }

    // 设置购买按钮点击事件
    private void setupBuyButton() {
        buyButton.setOnClickListener(v -> {
            if (currentItem == null) return;

            // 检查商品是否仍然可用
            if (!currentItem.isAvailable()) {
                Toast.makeText(this, "商品已售出", Toast.LENGTH_SHORT).show();
                return;
            }

            // 检查是否是购买自己的商品
            if (currentItem.getSellerId() == currentUserId) {
                Toast.makeText(this, "不能购买自己的商品", Toast.LENGTH_SHORT).show();
                return;
            }

            // 执行购买操作
            purchaseCurrentItem();
        });
    }

    // 购买当前商品
    private void purchaseCurrentItem() {
        executorService.execute(() -> {
            try {
                // 重新从数据库获取最新商品状态
                ItemMarket freshItem = tradeDao.getItemById(currentItem.getId());

                if (freshItem == null || !freshItem.isAvailable()) {
                    runOnUiThread(() -> {
                        buyButton.setText("已售出");
                        buyButton.setEnabled(false);
                        Toast.makeText(this, "商品已售出", Toast.LENGTH_SHORT).show();
                    });
                    return;
                }

                // 购买事务处理

                // 1. 从市场下架商品
                freshItem.setAvailable(false);
                tradeDao.updateItem(freshItem);

                // 2. 添加到买家库存
                UserInventory inventoryItem = new UserInventory(
                        currentUserId,
                        freshItem.getName(),
                        freshItem.getDescription(),
                        freshItem.getType(),
                        freshItem.getRarity(),
                        freshItem.getPrice()
                );
                tradeDao.addToInventory(inventoryItem);

                // 3. 更新UI
                runOnUiThread(() -> {
                    currentItem = freshItem; // 更新本地对象
                    buyButton.setText("已售出");
                    buyButton.setEnabled(false);
                    buyButton.setBackgroundColor(0xFF95A5A6);

                    Toast.makeText(this, "购买成功！已添加到库存", Toast.LENGTH_SHORT).show();

                    // 发送广播通知MachActivity刷新列表
                    sendBroadcast(new Intent("ITEM_PURCHASED"));
                });

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    Toast.makeText(this, "购买失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    // 异步加载卖家信息
    private void loadSellerInfo() {
        executorService.execute(() -> {
            UserDao userDao = db.userDao();
            User seller = userDao.getUserById(currentItem.getSellerId());

            if (seller != null && sellerInfo != null) {
                runOnUiThread(() -> {
                    sellerInfo.setText("卖家: " +seller);
                });
            }
        });
    }

    // ==============================
    // 根据稀有度设置文本颜色
    // ==============================
    private void setRarityColor(TextView textView, String rarity) {
        if (textView == null) return;

        switch (rarity.toLowerCase()) {
            case "common":
                textView.setTextColor(0xFF808080);
                break;
            case "rare":
                textView.setTextColor(0xFF4A90E2);
                break;
            case "epic":
                textView.setTextColor(0xFF9B30FF);
                break;
            case "legendary":
                textView.setTextColor(0xFFFFD700);
                break;
            case "mythic":
                textView.setTextColor(0xFFFF4500);
                break;
            default:
                textView.setTextColor(0xFF000000);
        }
    }

    // ==============================
    // 根据稀有度设置按钮颜色
    // ==============================
    private void setButtonColorByRarity(Button button, String rarity) {
        switch (rarity.toLowerCase()) {
            case "common":
                button.setBackgroundColor(0xFF808080);
                break;
            case "rare":
                button.setBackgroundColor(0xFF4A90E2);
                break;
            case "epic":
                button.setBackgroundColor(0xFF9B30FF);
                break;
            case "legendary":
                button.setBackgroundColor(0xFFFFD700);
                break;
            case "mythic":
                button.setBackgroundColor(0xFFFF4500);
                break;
            default:
                button.setBackgroundColor(0xFF3498DB);
        }
    }

    // 获取当前用户ID
    private int getCurrentUserId() {
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        return prefs.getInt("user_id", -1);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
