// ==============================
// UserInventory.java
// 功能：用户库存实体类，映射user_inventory表
// 关系：存储用户拥有的物品信息，与User表关联
// ==============================

package com.example.firstactivity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import static androidx.room.ForeignKey.CASCADE; // 级联删除

// ==============================
// 1. 实体类注解配置
// ==============================                                                                                                                                                                                                  
@Entity(
        tableName = "user_inventory", // 指定数据库表名
        foreignKeys = {
                @ForeignKey(
                        entity = User.class,        // 关联的父表
                        parentColumns = "id",       // 父表主键
                        childColumns = "userId",    // 本表外键
                        onDelete = CASCADE          // 级联删除：用户删除时其库存也删除
                )
        },
        indices = {
                @Index(value = "userId"),  // 为userId创建索引，加速查询用户库存
                @Index(value = {"itemType", "itemRarity"}) // 组合索引，加速按类型和稀有度筛选
        }
)
public class UserInventory {
    // ==============================
    // 2. 字段定义
    // ==============================
    @PrimaryKey(autoGenerate = true) // 主键，自动生成
    private int id;

    private int userId;            // 外键：关联用户ID
    private String itemName;       // 物品名称
    private String itemDescription;// 物品描述
    private String itemType;       // 物品类型（如：武器、护甲等）
    private String itemRarity;     // 稀有度（如：普通、稀有、史诗等）
    private double purchasePrice;  // 购买价格
    private long purchaseTime;     // 购买时间（时间戳）

    // ==============================
    // 3. 构造函数
    // 功能：创建库存记录时自动设置购买时间
    // ==============================
    public UserInventory(int userId, String itemName, String itemDescription,
                         String itemType, String itemRarity, double purchasePrice) {
        this.userId = userId;
        this.itemName = itemName;
        this.itemDescription = itemDescription;
        this.itemType = itemType;
        this.itemRarity = itemRarity;
        this.purchasePrice = purchasePrice;
        this.purchaseTime = System.currentTimeMillis(); // 自动设置当前时间为购买时间
    }

    // ==============================
    // 4. Getter和Setter方法
    // Room框架通过这些方法访问字段
    // ==============================
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getItemDescription() { return itemDescription; }
    public void setItemDescription(String itemDescription) { this.itemDescription = itemDescription; }

    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }

    public String getItemRarity() { return itemRarity; }
    public void setItemRarity(String itemRarity) { this.itemRarity = itemRarity; }

    public double getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(double purchasePrice) { this.purchasePrice = purchasePrice; }

    public long getPurchaseTime() { return purchaseTime; }
    public void setPurchaseTime(long purchaseTime) { this.purchaseTime = purchaseTime; }
}