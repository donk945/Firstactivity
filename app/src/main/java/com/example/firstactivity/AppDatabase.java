package com.example.firstactivity;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

// @Database 注解：声明这是一个Room数据库类
@Database(
        // entities参数：指定数据库包含哪些表（实体类）
        entities = {
                User.class,           // 用户表 - 存储用户账户信息（如用户名、密码、余额等）
                ItemMarket.class,     // 市场商品表 - 存储市场上正在出售的商品信息
                UserInventory.class,  // 用户库存表 - 存储用户拥有的物品
        },
        version = 10,            // ★ 数据库版本号，每次修改数据库结构（如表结构变化）都需要增加版本号 ★
        exportSchema = false    // 不导出数据库架构文件（简化配置，生产环境建议设为true并处理架构文件）
)
// AppDatabase类：继承RoomDatabase，是整个应用的数据存储管理中心
public abstract class AppDatabase extends RoomDatabase {
    // 使用volatile修饰单例实例，确保多线程环境下的可见性
    private static volatile AppDatabase instance;

    // 声明抽象方法，Room框架会自动生成具体的DAO实现类
    public abstract UserDao userDao();     // 用户数据访问对象，操作用户表
    public abstract TradeDao tradeDao();   // 交易数据访问对象，操作市场和库存表



    // 获取数据库单例的静态方法（双重检查锁定模式）
    public static synchronized AppDatabase getInstance(Context context) {
        // 第一次检查：避免每次调用都进入同步块，提高性能
        if (instance == null) {
            // 同步锁：确保多线程环境下只创建一个实例
            synchronized (AppDatabase.class) {
                // 第二次检查：防止多个线程同时通过第一次检查后重复创建实例
                if (instance == null) {
                    // 使用Room的databaseBuilder创建数据库实例
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(), // 应用上下文
                                    AppDatabase.class,               // 数据库类
                                    "app_database"                   // 数据库文件名（存储在设备上的实际文件）
                            )
                            .build(); // 构建数据库实例
                }
            }
        }
        return instance; // 返回数据库单例
    }
}