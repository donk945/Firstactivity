package com.example.firstactivity.adapter;

import android.app.Activity;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.firstactivity.AppDatabase;
import com.example.firstactivity.activity.ItemDetailActivity;
import com.example.firstactivity.ItemMarket;
import com.example.firstactivity.R;
import com.example.firstactivity.TradeDao;
import com.example.firstactivity.UserInventory;

import java.util.List;

// ==============================
// MachAdapter.java - 市场商品列表适配器
// 功能：用于显示市场上出售的商品列表，处理购买逻辑
// 关系：连接ItemMarket数据与item_mach布局，是用户浏览和购买商品的界面
// ==============================

public class MachAdapter extends RecyclerView.Adapter<MachAdapter.ViewHolder> {
    // ==============================
    // 1. 成员变量声明
    // ==============================
    private List<ItemMarket> itemList;      // 市场商品数据列表
    private Activity activity;              // 上下文Activity（可能是MachActivity）
    private int currentUserId;              // 当前登录用户的ID，用于标识购买者
    private TradeDao tradeDao;              // 交易数据访问对象，用于数据库操作

    // ==============================
    // 2. 构造函数
    // ==============================
    public MachAdapter(List<ItemMarket> itemList, Activity activity, int currentUserId, TradeDao tradeDao) {
        this.itemList = itemList;
        this.activity = activity;
        this.currentUserId = currentUserId;
        this.tradeDao = tradeDao;
    }

    // ==============================
    // 3. 数据更新方法
    // ==============================
    public void updateData(List<ItemMarket> newItems) {
        this.itemList = newItems;          // 更新数据列表
        notifyDataSetChanged();            // 通知RecyclerView刷新所有项
    }

    // ==============================
    // 4. 异步刷新数据方法
    // 功能：从数据库重新加载可用商品并更新UI
    // ==============================
    public void refreshData(TradeDao dao, int userId) {
        new Thread(() -> {                  // 开启子线程执行数据库查询
            List<ItemMarket> availableItems = dao.getAvailableItems();  // 查询所有可用商品
            activity.runOnUiThread(() -> {  // 切回主线程更新UI
                this.itemList = availableItems;
                notifyDataSetChanged();    // 刷新列表显示
            });
        }).start();
    }

    // ==============================
    // 5. ViewHolder创建方法
    // 功能：创建列表项的视图容器
    // ==============================
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // 加载单个商品项的布局文件
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_mach, parent, false);
        return new ViewHolder(view);
    }

    // ==============================
    // 6. 数据绑定方法（核心）
    // 功能：将数据绑定到具体的视图控件，并设置交互逻辑
    // ==============================
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ItemMarket item = itemList.get(position);  // 获取当前位置的商品
        // 显示商品基本信息
        holder.itemName.setText(item.getName());                     // 商品名称
        holder.itemPrice.setText(String.format("￥%.2f", item.getPrice()));  // 价格（格式化显示）
        holder.itemDescription.setText(item.getDescription());       // 商品描述

        // 显示类型和稀有度（带有空值安全检查）
        if (holder.itemType != null) {
            holder.itemType.setText("类型：" + item.getType());      // 商品类型
        }
        if (holder.itemRarity != null) {
            holder.itemRarity.setText("稀有度：" + item.getRarity()); // 稀有度
            setRarityColor(holder.itemRarity, item.getRarity());    // 根据稀有度设置文本颜色
        }

        // ★ 商品状态判断逻辑 ★
        // 只检查商品是否可用，不再检查是否是自己的商品（允许用户购买自己上架的商品）
        if (item.isAvailable()) {
            // 商品可用：显示"立即购买"按钮
            holder.buyButton.setText("立即购买");
            holder.buyButton.setEnabled(true);  // 启用按钮
            holder.buyButton.setBackgroundColor(getRarityButtonColor(item.getRarity()));  // 根据稀有度设置按钮颜色

            // 设置购买按钮点击事件
            holder.buyButton.setOnClickListener(v -> {
                purchaseItem(item, position);  // 调用购买方法
            });
        } else {
            // 商品不可用：显示"已售出"按钮
            holder.buyButton.setText("已售出");
            holder.buyButton.setEnabled(false);  // 禁用按钮
            holder.buyButton.setBackgroundColor(0xFF95A5A6);  // 灰色背景
        }
        // 为商品图片添加点击事件
        holder.itemImage.setOnClickListener(v -> {
            Intent intent = new Intent(activity, ItemDetailActivity.class);
            intent.putExtra("item_object", item);
            activity.startActivity(intent);
        });
    }

    // ==============================
    // 7. 购买商品方法（核心业务逻辑）
    // 功能：处理商品购买的完整流程，包含并发控制和数据一致性保证
    // ==============================
    private void purchaseItem(ItemMarket item, int position) {
        new Thread(() -> {  // 开启子线程执行数据库操作
            AppDatabase db = AppDatabase.getInstance(activity);
            TradeDao dao = db.tradeDao();

            // ★ 重要：重新检查商品状态，防止并发购买导致的数据不一致 ★
            // 从数据库获取最新的商品信息
            ItemMarket freshItem = dao.getItemById(item.getId());
            // 双重检查：商品是否仍然存在且可用
            if (freshItem == null || !freshItem.isAvailable()) {
                activity.runOnUiThread(() -> {
                    Toast.makeText(activity, "商品已售出", Toast.LENGTH_SHORT).show();  // 提示用户
                    refreshData(dao, currentUserId);  // 刷新列表数据
                });
                return;  // 提前返回，不执行购买操作
            }

            try {
                // ====== 购买事务处理（三个步骤） ======

                // 1. 从市场下架商品：将商品标记为不可用
                freshItem.setAvailable(false);  // 修改状态
                dao.updateItem(freshItem);      // 更新到数据库

                // 2. 添加到买家库存：创建新的库存记录
                UserInventory inventoryItem = new UserInventory(
                        currentUserId,          // 买家ID（当前用户）
                        freshItem.getName(),    // 商品名称
                        freshItem.getDescription(),  // 商品描述
                        freshItem.getType(),    // 商品类型
                        freshItem.getRarity(),  // 商品稀有度
                        freshItem.getPrice()    // 购买价格
                );
                dao.addToInventory(inventoryItem);  // 插入到库存表

                // 3. 更新UI：显示购买成功，刷新列表
                activity.runOnUiThread(() -> {
                    // 从当前列表中移除已购买的商品
                    itemList.remove(position);
                    notifyItemRemoved(position);  // 通知列表该项已移除（带动画效果）
                    updateData(itemList);
                    Toast.makeText(activity, "购买成功！已添加到库存", Toast.LENGTH_SHORT).show();

                });

            } catch (Exception e) {
                e.printStackTrace();  // 打印异常堆栈
                activity.runOnUiThread(() -> {
                    Toast.makeText(activity, "购买失败", Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    // ==============================
    // 8. 稀有度颜色设置方法（文本）
    // 功能：根据稀有度设置文本颜色，视觉区分不同稀有度的商品
    // ==============================
    private void setRarityColor(TextView textView, String rarity) {
        if (textView == null) return;  // 空值安全检查

        switch (rarity.toLowerCase()) {  // 统一转为小写进行比较
            case "common":    // 普通 - 灰色
                textView.setTextColor(0xFF808080);
                break;
            case "rare":      // 稀有 - 蓝色
                textView.setTextColor(0xFF4A90E2);
                break;
            case "epic":      // 史诗 - 紫色
                textView.setTextColor(0xFF9B30FF);
                break;
            case "legendary": // 传说 - 金色
                textView.setTextColor(0xFFFFD700);
                break;
            case "mythic":    // 神话 - 橙红色
                textView.setTextColor(0xFFFF4500);
                break;
            default:          // 默认 - 黑色
                textView.setTextColor(0xFF000000);
        }
    }

    // ==============================
    // 9. 稀有度按钮颜色获取方法
    // 功能：根据稀有度返回对应的按钮背景颜色
    // 注意：与setRarityColor方法颜色方案保持一致
    // ==============================
    private int getRarityButtonColor(String rarity) {
        switch (rarity.toLowerCase()) {
            case "common":    // 普通 - 灰色
                return 0xFF808080;
            case "rare":      // 稀有 - 蓝色
                return 0xFF4A90E2;
            case "epic":      // 史诗 - 紫色
                return 0xFF9B30FF;
            case "legendary": // 传说 - 金色
                return 0xFFFFD700;
            case "mythic":    // 神话 - 橙红色
                return 0xFFFF4500;
            default:          // 默认 - 蓝色
                return 0xFF3498DB;
        }
    }

    // ==============================
    // 10. 数据数量方法
    // ==============================
    @Override
    public int getItemCount() {
        return itemList == null ? 0 : itemList.size();  // 空值安全检查
    }

    // ==============================
    // 11. ViewHolder内部类
    // 功能：缓存列表项中的视图控件引用，避免频繁findViewById
    // ==============================
    public static class ViewHolder extends RecyclerView.ViewHolder {
        // 声明所有需要的视图控件
        ImageView itemImage;       // 商品图片
        TextView itemName;         // 商品名称
        TextView itemDescription;  // 商品描述
        TextView itemPrice;        // 商品价格
        Button buyButton;          // 购买按钮
        TextView itemType;         // 商品类型（可能为空）
        TextView itemRarity;       // 商品稀有度（可能为空）

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            // 初始化基础视图控件
            itemImage = itemView.findViewById(R.id.itemImage);
            itemName = itemView.findViewById(R.id.itemName);
            itemDescription = itemView.findViewById(R.id.itemDescription);
            itemPrice = itemView.findViewById(R.id.itemPrice);
            buyButton = itemView.findViewById(R.id.buyButton);

            // ★ 特殊处理：itemType和itemRarity可能不存在于布局中 ★
            // 使用try-catch避免因布局不一致导致的崩溃
            try {
                itemType = itemView.findViewById(R.id.itemType);
                itemRarity = itemView.findViewById(R.id.itemRarity);
            } catch (Exception e) {
                // 如果布局中没有这些控件，设置为null
                itemType = null;
                itemRarity = null;
            }
        }
    }
}