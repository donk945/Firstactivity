package com.example.firstactivity.adapter;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.firstactivity.R;

import java.util.List;

/**
 * NavPagerAdapter - 滑动导航适配器（简化版）
 * 功能：只显示导航按钮，不需要点击事件
 */
public class NavPagerAdapter extends RecyclerView.Adapter<NavPagerAdapter.ViewHolder> {

    private List<String> navItems;
    private int selectedPosition = 0;

    // 简化：不需要点击监听接口
    public NavPagerAdapter(List<String> navItems) {
        this.navItems = navItems;
    }


    //创建viewholder对象
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_nav_button, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        //获取当前位置的标题
        String title = navItems.get(position);
        //将标题绑定到按钮上
        holder.navButton.setText(title);
        // 设置选中与未选择样式
      if(position==selectedPosition){
          // 选中状态：显示横线，文字加粗
          holder.bottomLine.setVisibility(View.VISIBLE);
          holder.navButton.setTypeface(null, Typeface.BOLD);  // 文字加粗
          holder.navButton.setTextColor(0xFFFFFFFF);  // 白色
      }else {
          // 未选中状态：隐藏横线，文字正常
          holder.bottomLine.setVisibility(View.GONE);
          holder.navButton.setTypeface(null, Typeface.NORMAL);  // 文字正常
          holder.navButton.setTextColor(0xFF9E9E9E);  // 浅蓝色
      }
    }

    @Override
    public int getItemCount() {
        //获取标题个数
        return navItems.size();
    }

    public void setSelectedPosition(int position) {
        int oldPosition = selectedPosition;
        selectedPosition = position;
        //通知更改选择状态
        notifyItemChanged(oldPosition);
        notifyItemChanged(position);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        Button navButton;
        View bottomLine;
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            navButton = itemView.findViewById(R.id.navButton);
            bottomLine = itemView.findViewById(R.id.bottomLine);
        }
    }
}