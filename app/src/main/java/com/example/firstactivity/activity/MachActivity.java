package com.example.firstactivity.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.example.firstactivity.AppDatabase;
import com.example.firstactivity.ItemMarket;
import com.example.firstactivity.R;
import com.example.firstactivity.TradeDao;
import com.example.firstactivity.adapter.MachAdapter;
import com.example.firstactivity.adapter.NavPagerAdapter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
/**
 * MachActivity - 市场交易主页面
 * 功能：通过ViewPager2滑动切换展示不同分类的商品数据
 */
public class MachActivity extends BaseActivity {

    // ==============================
    // 成员变量
    // ==============================
    private RecyclerView recyclerView;          // 商品列表
    private MachAdapter adapter;                // 商品适配器
    private AppDatabase db;                     // 数据库实例
    private TradeDao tradeDao;                  // 数据访问对象
    private int currentUserId;                  // 当前用户ID

    private ViewPager2 navPager;                // 滑动导航栏
    private NavPagerAdapter navAdapter;         // 导航适配器


    // 页面初始化
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mach);
        setCurrentNavItem(R.id.nav_cart);

        // 用户登录检查
        currentUserId = getCurrentUserId();
        if (currentUserId == -1) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        // 初始化组件
        initProductList();     // 商品列表
        initNavigation();      // 滑动导航
        initDatabase();        // 数据库
    }

    // 初始化滑动导航
    // 配置ViewPager2，监听滑动事件来切换数据
    private void initNavigation() {
        navPager = findViewById(R.id.navPager);

        // 导航分类标题
        List<String> navItems = Arrays.asList(
                "首页", "推荐", "收藏", "急售", "最新上架", "预售专区"
        );

        // 创建导航适配器
        navAdapter = new NavPagerAdapter(navItems);

        // 配置ViewPager2
        navPager.setAdapter(navAdapter);
        navPager.setOrientation(ViewPager2.ORIENTATION_HORIZONTAL);

        // 监听滑动事件
        navPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                // 滑动到新位置时：更新选中状态 + 加载对应数据
                navAdapter.setSelectedPosition(position);
                loadDataByPosition(position);
            }
        });

        // 初始选中首页
        navAdapter.setSelectedPosition(0);
    }

    //初始化商品列表
    private void initProductList() {
        recyclerView = findViewById(R.id.recyclerView);

        // 网格布局，每行2个商品
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));

        // 添加间距
        recyclerView.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(Rect outRect, View view, RecyclerView parent, RecyclerView.State state) {
                int spacing = 8;
                outRect.left = spacing;
                outRect.right = spacing;
                outRect.top = spacing;
                outRect.bottom = spacing;
            }
        });

        // 初始空适配器
        adapter = new MachAdapter(new ArrayList<>(), this, currentUserId, null);
        recyclerView.setAdapter(adapter);
    }


    // 初始化数据库
    private void initDatabase() {
        new Thread(() -> {
            try {
                db = AppDatabase.getInstance(this);
                tradeDao = db.tradeDao();

                // 初始加载首页数据
                List<ItemMarket> items = tradeDao.getAvailableItems();

                if (items == null) {
                    items = new ArrayList<>();
                }

                final List<ItemMarket> finalItems = items;
                runOnUiThread(() -> {
                    if (adapter != null) {
                        adapter.updateData(finalItems);
                        adapter.notifyDataSetChanged();
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }


    // 滑动到不同位置时加载对应分类的商品,  根据位置加载数据
    private void loadDataByPosition(int position) {
        if (tradeDao == null) return;

        new Thread(() -> {
            try {
                List<ItemMarket> items;

                // 根据滑动位置决定加载哪种数据
                switch (position) {
                    case 0: // 首页 - 所有可用商品
                        items = tradeDao.getAvailableItems();
                        break;
                    /*case 1: // 推荐商品
                        items = tradeDao.getRecommendedItems();
                        break;
                    case 2: // 收藏商品
                        items = tradeDao.getFavoriteItems(currentUserId);
                        break;
                    case 3: // 急售商品
                        items = tradeDao.getUrgentItems();
                        break;
                    case 4: // 最新上架
                        items = tradeDao.getNewItems();
                        break;
                    case 5: // 预售专区
                        items = tradeDao.getPreSaleItems();
                        break;*/
                    default:
                        items = tradeDao.getAvailableItems();
                }

                if (items == null) {
                    items = new ArrayList<>();
                }

                final List<ItemMarket> finalItems = items;
                runOnUiThread(() -> {
                    if (adapter != null) {
                        adapter.updateData(finalItems);
                        adapter.notifyDataSetChanged();
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    //  获取用户ID
    private int getCurrentUserId() {
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        return prefs.getInt("user_id", -1);
    }


    //  页面恢复时刷新数据
    @Override
    protected void onResume() {
        super.onResume();
        // 返回页面时刷新当前分类数据
        if (tradeDao != null && adapter != null && navPager != null) {
            int currentPosition = navPager.getCurrentItem();
            loadDataByPosition(currentPosition);
        }
    }
}