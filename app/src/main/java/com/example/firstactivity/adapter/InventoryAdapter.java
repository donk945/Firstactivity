// ==============================
// InventoryAdapter.java
// 功能：用户库存列表的RecyclerView适配器
// 关系：连接UserInventory数据与item_inventory布局，处理物品上架逻辑
// ==============================

package com.example.firstactivity.adapter;

import android.app.Activity;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.example.firstactivity.AppDatabase;
import com.example.firstactivity.ItemMarket;
import com.example.firstactivity.R;
import com.example.firstactivity.TradeDao;
import com.example.firstactivity.UserInventory;

import java.util.List;

public class InventoryAdapter extends RecyclerView.Adapter<InventoryAdapter.ViewHolder> {
    // ==============================
    // 1. 成员变量声明
    // ==============================
    private List<UserInventory> itemList;  // 库存物品数据列表
    private Activity activity;             // 上下文Activity，用于UI操作和资源访问
    private int currentUserId;             // 当前用户ID，用于标识物品所有者
    private TradeDao tradeDao;             // 交易数据访问对象，用于数据库操作

    // ==============================
    // 2. 构造函数
    // 功能：初始化适配器所需的所有参数
    // ==============================
    public InventoryAdapter(List<UserInventory> itemList, Activity activity, int currentUserId, TradeDao tradeDao) {
        this.itemList = itemList;
        this.activity = activity;
        this.currentUserId = currentUserId;
        this.tradeDao = tradeDao;
    }

    // ==============================
    // 3. 数据更新方法
    // 功能：刷新整个列表数据并通知UI更新
    // ==============================
    public void updateData(List<UserInventory> newItems) {
        this.itemList = newItems;
        notifyDataSetChanged();  // 通知RecyclerView重新绑定所有数据
    }

    // ==============================
    // 4. ViewHolder创建方法
    // 功能：创建并返回ViewHolder，inflate单个item的布局
    // ==============================
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_inventory, parent, false);  // 加载item_inventory布局
        return new ViewHolder(view);
    }

    // ==============================
    // 5. 数据绑定方法
    // 功能：将数据绑定到ViewHolder的具体视图控件上
    // ==============================
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        UserInventory item = itemList.get(position);  // 获取当前位置的数据

        // 设置基本物品信息
        holder.itemName.setText(item.getItemName());
        holder.itemPrice.setText(String.format("购买价：￥%.2f", item.getPurchasePrice()));
        holder.itemDescription.setText(item.getItemDescription());

        // 设置类型和稀有度（空安全检查）
        if (holder.itemType != null) {
            holder.itemType.setText("类型：" + item.getItemType());
        }
        if (holder.itemRarity != null) {
            holder.itemRarity.setText("稀有度：" + item.getItemRarity());
            setRarityColor(holder.itemRarity, item.getItemRarity());  // 根据稀有度设置颜色
        }

        // 配置上架销售按钮
        holder.sellButton.setText("上架销售");
        holder.sellButton.setEnabled(true);
        holder.sellButton.setBackgroundColor(0xFFE74C3C);  // 红色背景

        // 设置按钮点击监听器
        holder.sellButton.setOnClickListener(v -> {
            sellItem(item, position);  // 调用上架方法
        });
    }

    // ==============================
// 6. 上架销售方法（添加自定义售价弹窗）
// ==============================
    private void sellItem(UserInventory inventoryItem, int position) {
        // ✅ 弹出输入售价的对话框
        showPriceInputDialog(inventoryItem, position);
    }

    // ✅ 新增：显示售价输入对话框
    private void showPriceInputDialog(UserInventory inventoryItem, int position) {
        // 创建AlertDialog
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle("设置售价");
        builder.setMessage("请输入商品售价（原价：￥" +
                String.format("%.2f", inventoryItem.getPurchasePrice()) + "）");

        // 创建输入框
        final EditText input = new EditText(activity);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("例如：359.99");

        // 计算推荐售价（原价的1.2倍）
        double recommendedPrice = inventoryItem.getPurchasePrice() * 1.2;
        input.setText(String.format("%.2f", recommendedPrice));

        // 选中文本，方便用户修改
        input.selectAll();

        builder.setView(input);

        // 确定按钮
        builder.setPositiveButton("确定上架", (dialog, which) -> {
            String priceStr = input.getText().toString().trim();
            if (priceStr.isEmpty()) {
                Toast.makeText(activity, "请输入售价", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                double sellPrice = Double.parseDouble(priceStr);

                // 验证售价合理性
                if (sellPrice <= 0) {
                    Toast.makeText(activity, "售价必须大于0", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (sellPrice < inventoryItem.getPurchasePrice() * 0.8) {
                    // 如果售价低于原价的80%，提示用户确认
                    showConfirmLowPriceDialog(inventoryItem, position, sellPrice);
                } else {
                    // 正常执行上架
                    executeSellItem(inventoryItem, position, sellPrice);
                }

            } catch (NumberFormatException e) {
                Toast.makeText(activity, "请输入有效的价格", Toast.LENGTH_SHORT).show();
            }
        });

        // 取消按钮
        builder.setNegativeButton("取消", (dialog, which) -> dialog.cancel());

        // 显示对话框
        AlertDialog dialog = builder.create();
        dialog.show();

        // 自动弹出键盘
        input.requestFocus();
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
    }

    // ✅ 新增：确认低价上架对话框
    private void showConfirmLowPriceDialog(UserInventory inventoryItem, int position, double sellPrice) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle("确认低价上架");
        builder.setMessage("您设置的售价（￥" + String.format("%.2f", sellPrice) +
                "）低于购买价（￥" + String.format("%.2f", inventoryItem.getPurchasePrice()) +
                "）的80%，确定要低价上架吗？");

        builder.setPositiveButton("确定低价上架", (dialog, which) -> {
            executeSellItem(inventoryItem, position, sellPrice);
        });

        builder.setNegativeButton("重新设置", (dialog, which) -> {
            // 重新打开价格输入对话框
            showPriceInputDialog(inventoryItem, position);
        });

        builder.show();
    }

    // ✅ 新增：执行上架操作（原来的sellItem逻辑）
    private void executeSellItem(UserInventory inventoryItem, int position, double sellPrice) {
        new Thread(() -> {
            AppDatabase db = AppDatabase.getInstance(activity);
            TradeDao tradeDao = db.tradeDao();

            try {
                // 创建市场商品对象
                ItemMarket marketItem = new ItemMarket(
                        inventoryItem.getItemName(),
                        inventoryItem.getItemDescription(),
                        sellPrice,  // 使用用户输入的价格
                        inventoryItem.getItemType(),
                        inventoryItem.getItemRarity(),
                        currentUserId
                );

                // 添加到市场表
                tradeDao.addItemToMarket(marketItem);

                // 从库存表删除
                tradeDao.removeFromInventory(inventoryItem.getId());

                activity.runOnUiThread(() -> {
                    safelyRemoveItem(position, sellPrice);
                });

            } catch (Exception e) {
                e.printStackTrace();
                activity.runOnUiThread(() -> {
                    Toast.makeText(activity, "上架失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    // ==============================
    // 7. 新增：安全的删除方法（修复EGL错误）
    // 功能：安全地从列表中删除项目，避免RecyclerView动画问题
    // ==============================
    private void safelyRemoveItem(int position, double sellPrice) {
        // 先记录是否是最后一个
        boolean wasLastItem = (position == itemList.size() - 1);
        boolean willBeEmpty = (itemList.size() == 1);  // 删除后是否变空

        // 从列表中移除
        itemList.remove(position);

        // ✅ 根据情况选择不同的更新策略
        if (willBeEmpty) {
            // 情况1：删除后列表变空
            notifyDataSetChanged();  // 使用notifyDataSetChanged，不带动画
        } else if (wasLastItem) {
            // 情况2：删除的是最后一个，但列表还有其他元素
            // 先更新数据，再通知范围变化
            notifyItemRemoved(position);
            // 更新受影响的项目
            int updateFrom = Math.max(0, position - 1);
            int updateCount = Math.min(2, itemList.size() - updateFrom);
            if (updateCount > 0) {
                notifyItemRangeChanged(updateFrom, updateCount);
            }
        } else {
            // 情况3：正常删除中间的元素
            notifyItemRemoved(position);
            // 更新后续项目的位置
            if (position < itemList.size()) {
                notifyItemRangeChanged(position, itemList.size() - position);
            }
        }

        // 显示成功消息
        Toast.makeText(activity,
                String.format("商品已上架销售，售价：￥%.2f", sellPrice),
                Toast.LENGTH_SHORT).show();
    }

    // ==============================
    // 8. 稀有度颜色设置方法
    // 功能：根据稀有度级别设置不同的文本颜色
    // ==============================
    private void setRarityColor(TextView textView, String rarity) {
        if (textView == null) return;

        switch (rarity.toLowerCase()) {  // 统一转为小写比较
            case "common": // 普通 - 灰色
                textView.setTextColor(0xFF808080);
                break;
            case "rare": // 稀有 - 蓝色
                textView.setTextColor(0xFF4A90E2);
                break;
            case "epic": // 史诗 - 紫色
                textView.setTextColor(0xFF9B30FF);
                break;
            case "legendary": // 传说 - 金色
                textView.setTextColor(0xFFFFD700);
                break;
            case "mythic": // 神话 - 橙红色
                textView.setTextColor(0xFFFF4500);
                break;
            default: // 默认 - 黑色
                textView.setTextColor(0xFF000000);
        }
    }

    // ==============================
    // 9. 数据数量方法
    // 功能：返回列表中的物品数量
    // ==============================
    @Override
    public int getItemCount() {
        return itemList == null ? 0 : itemList.size();  // 空安全检查
    }

    // ==============================
    // 10. ViewHolder内部类
    // 功能：缓存item布局中的视图控件引用
    // ==============================
    public static class ViewHolder extends RecyclerView.ViewHolder {
        // 视图控件声明
        ImageView itemImage;
        TextView itemName;
        TextView itemDescription;
        TextView itemType;
        TextView itemRarity;
        TextView itemPrice;
        Button sellButton;  // 注意：使用R.id.buyButton，可能布局复用

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            // 初始化所有视图控件
            itemImage = itemView.findViewById(R.id.itemImage);
            itemName = itemView.findViewById(R.id.itemName);
            itemDescription = itemView.findViewById(R.id.itemDescription);
            itemType = itemView.findViewById(R.id.itemType);
            itemRarity = itemView.findViewById(R.id.itemRarity);
            itemPrice = itemView.findViewById(R.id.itemPrice);
            sellButton = itemView.findViewById(R.id.buyButton);  // 使用buyButton的ID，实际是上架功能
        }
    }

    // ==============================
    // 11. 新增：设置TradeDao的方法（可选）
    // ==============================
    public void setTradeDao(TradeDao tradeDao) {
        this.tradeDao = tradeDao;
    }
}