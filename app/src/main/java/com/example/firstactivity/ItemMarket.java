package com.example.firstactivity;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

// ==============================
// ItemMarket.java - 市场商品实体类
// 功能：定义市场商品的数据结构和数据库表映射
// 关系：代表市场上正在出售的商品，与User表关联
// ==============================

// @Entity注解：声明这是一个Room数据库实体类
@Entity(
        tableName = "items_market",  // 指定数据库表名为"items_market"
        foreignKeys = {
                // 外键约束：定义与User表的关联关系
                @ForeignKey(
                        entity = User.class,         // 关联的父表是User表
                        parentColumns = "id",        // 父表的主键是id字段
                        childColumns = "sellerId",   // 本表的外键是sellerId字段
                        onDelete = ForeignKey.CASCADE  // 级联删除：卖家被删除时，其商品也删除
                )
        },
        indices = {
                // 索引1：为sellerId字段创建索引，加速按卖家查询
                @Index(value = "sellerId"),
                // 索引2：为type和rarity字段创建组合索引，加速按类型和稀有度筛选
                @Index(value = {"type", "rarity"})
        }
)
public class ItemMarket implements Parcelable {
    @PrimaryKey(autoGenerate = true)
    private int id;

    private String name;
    private String description;
    private double price;
    private String type;
    private String rarity;
    private int sellerId;
    private boolean isAvailable;
    private long listTime;

    public ItemMarket(String name, String description, double price,
                      String type, String rarity, int sellerId) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.type = type;
        this.rarity = rarity;
        this.sellerId = sellerId;
        this.isAvailable = true;
        this.listTime = System.currentTimeMillis();
    }
    // 从 Parcel 重建对象
    protected ItemMarket(Parcel in) {
        id = in.readInt();
        name = in.readString();
        description = in.readString();
        price = in.readDouble();
        type = in.readString();
        rarity = in.readString();
        sellerId = in.readInt();
        isAvailable = in.readByte() != 0;
        listTime = in.readLong();
    }
    // 这是 Parcelable 协议的核心，系统通过它重建对象
    public static final Creator<ItemMarket> CREATOR = new Creator<ItemMarket>() {
        @Override
        public ItemMarket createFromParcel(Parcel in) {
            return new ItemMarket(in);
        }

        @Override
        public ItemMarket[] newArray(int size) {
            return new ItemMarket[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }
    // 将对象数据写入 Parcel
    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(id);
        dest.writeString(name);
        dest.writeString(description);
        dest.writeDouble(price);
        dest.writeString(type);
        dest.writeString(rarity);
        dest.writeInt(sellerId);
        dest.writeByte((byte) (isAvailable ? 1 : 0));
        dest.writeLong(listTime);
    }
    // ==============================
    // 3. Getter和Setter方法
    // Room框架通过这些方法访问和设置字段值
    // ==============================

    // ID的Getter和Setter
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    // 商品名称的Getter和Setter
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    // 商品描述的Getter和Setter
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    // 商品价格的Getter和Setter
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    // 商品类型的Getter和Setter
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    // 稀有度的Getter和Setter
    public String getRarity() { return rarity; }
    public void setRarity(String rarity) { this.rarity = rarity; }

    // 卖家ID的Getter和Setter
    public int getSellerId() { return sellerId; }
    public void setSellerId(int sellerId) { this.sellerId = sellerId; }

    // 商品可用状态的Getter和Setter
    // 注意：boolean类型的Getter方法命名通常是isXxx()而不是getXxx()
    public boolean isAvailable() { return isAvailable; }
    public void setAvailable(boolean available) { isAvailable = available; }

    // 上架时间的Getter和Setter
    public long getListTime() { return listTime; }
    public void setListTime(long listTime) { this.listTime = listTime; }
}
