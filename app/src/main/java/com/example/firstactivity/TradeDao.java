package com.example.firstactivity;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

/**
 * TradeDao - 交易数据访问对象接口
 * 功能：负责市场和库存相关的所有数据库操作
 * 注意：Room框架会自动生成此接口的实现类
 */
@Dao
public interface TradeDao {

    // ========== 市场商品操作 ==========

    /**
     * 查询所有可用的市场商品（按上架时间倒序）
     * @return 可用商品列表，最新的在前
     */
    @Query("SELECT * FROM items_market WHERE isAvailable = 1 ORDER BY listTime DESC")
    List<ItemMarket> getAvailableItems();

    /**
     * 按类型查询可用市场商品（按价格排序）
     * @param type 商品类型，如 "weapon"、"knife"、"glove"、"sticker"
     * @return 指定类型的可用商品列表，价格低的在前
     */
    @Query("SELECT * FROM items_market WHERE isAvailable = 1 AND type = :type ORDER BY price")
    List<ItemMarket> getItemsByType(String type);

    /**
     * 按稀有度查询可用市场商品（按价格排序）
     * @param rarity 稀有度，如 "common"、"rare"、"epic"、"legendary"、"mythic"
     * @return 指定稀有度的可用商品列表，价格低的在前
     */
    @Query("SELECT * FROM items_market WHERE isAvailable = 1 AND rarity = :rarity ORDER BY price")
    List<ItemMarket> getItemsByRarity(String rarity);

    /**
     * 按类型和稀有度组合查询可用市场商品（按价格排序）
     * @param type 商品类型
     * @param rarity 商品稀有度
     * @return 指定类型和稀有度的可用商品列表，价格低的在前
     */
    @Query("SELECT * FROM items_market WHERE isAvailable = 1 AND type = :type AND rarity = :rarity ORDER BY price")
    List<ItemMarket> getItemsByTypeAndRarity(String type, String rarity);

    /**
     * 添加商品到市场（上架销售）
     * @param item 要上架的市场商品对象
     */
    @Insert
    void addItemToMarket(ItemMarket item);

    /**
     * 更新市场商品信息
     * 主要用于：购买后标记商品为不可用（isAvailable = false）
     * @param item 要更新的商品对象（必须包含有效的id）
     */
    @Update
    void updateItem(ItemMarket item);

    /**
     * 根据商品ID查询单个市场商品
     * 主要用于：购买前验证商品状态
     * @param itemId 商品ID
     * @return 商品对象，如果不存在返回null
     */
    @Query("SELECT * FROM items_market WHERE id = :itemId")
    ItemMarket getItemById(int itemId);

    /**
     * 查询指定用户上架的所有商品（包括已售出的）
     * @param userId 用户ID
     * @return 该用户上架的所有商品列表
     */
    @Query("SELECT * FROM items_market WHERE sellerId = :userId")
    List<ItemMarket> getUserListedItems(int userId);

    // ========== 库存操作 ==========

    /**
     * 添加物品到用户库存
     * 场景：1. 首页获取随机物品 2. 市场购买商品
     * @param item 要添加到库存的物品对象
     */
    @Insert
    void addToInventory(UserInventory item);

    /**
     * 查询指定用户的所有库存物品（按购买时间倒序）
     * @param userId 用户ID
     * @return 用户库存物品列表，最新的在前
     */
    @Query("SELECT * FROM user_inventory WHERE userId = :userId ORDER BY purchaseTime DESC")
    List<UserInventory> getUserInventory(int userId);

    /**
     * 按类型查询用户库存物品
     * @param userId 用户ID
     * @param type 物品类型，如 "weapon"、"knife"、"glove"、"sticker"
     * @return 指定类型的库存物品列表
     */
    @Query("SELECT * FROM user_inventory WHERE userId = :userId AND itemType = :type ORDER BY purchaseTime DESC")
    List<UserInventory> getUserInventoryByType(int userId, String type);

    /**
     * 按稀有度查询用户库存物品
     * @param userId 用户ID
     * @param rarity 物品稀有度
     * @return 指定稀有度的库存物品列表
     */
    @Query("SELECT * FROM user_inventory WHERE userId = :userId AND itemRarity = :rarity ORDER BY purchaseTime DESC")
    List<UserInventory> getUserInventoryByRarity(int userId, String rarity);

    /**
     * 获取用户库存物品数量
     * @param userId 用户ID
     * @return 该用户的库存物品总数
     */
    @Query("SELECT COUNT(*) FROM user_inventory WHERE userId = :userId")
    int getInventoryCount(int userId);

    /**
     * 从库存删除指定物品（按ID）
     * 场景：用户上架销售时，从库存移除
     * @param inventoryId 库存物品ID（不是物品本身的ID，是库存记录ID）
     */
    @Query("DELETE FROM user_inventory WHERE id = :inventoryId")
    void removeFromInventory(int inventoryId);

    /**
     * 检查指定物品是否在用户库存中
     * 场景：防止重复添加相同物品
     * @param userId 用户ID
     * @param itemName 物品名称
     * @return 如果存在返回大于0的值（实际是匹配的数量），不存在返回0
     */
    @Query("SELECT COUNT(*) FROM user_inventory WHERE userId = :userId AND itemName = :itemName")
    int isItemInInventory(int userId, String itemName);

    /**
     * 清空市场表（所有商品）
     * 警告：这会删除所有市场商品记录，慎用！
     * 场景：调试、重置数据
     */
    @Query("DELETE FROM items_market")
    void removeAllMarketItems();

    /**
     * 清空库存表（所有用户的库存）
     * 警告：这会删除所有库存记录，慎用！
     * 场景：调试、重置数据
     */
    @Query("DELETE FROM user_inventory")
    void removeAllInventoryItems();

}