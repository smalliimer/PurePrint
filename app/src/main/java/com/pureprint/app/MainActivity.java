package com.pureprint.app;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 主菜单：六大基础功能入口，界面清爽无广告位 */
public class MainActivity extends BaseActivity {

    private static final String[] TITLES = {
            "文档打印", "照片打印", "文字速印",
            "文档校正", "学习模板", "打印盒子", "打印设置"
    };
    private static final String[] DESCS = {
            "PDF / Word / Excel / PPT / 图片",
            "裁剪 · 亮度 · 多张排版",
            "输入文字，自定义字号排版",
            "拍照梯形校正，还原文档",
            "田字格 · 课程表 · 稿纸",
            "局域网 / 外网远程打印",
            "纸张 · 方向 · 打印服务"
    };
    private static final String[] ICONS = {"📄", "🖼️", "✏️", "🔍", "📐", "📡", "⚙️"};
    private static final Class<?>[] TARGETS = {
            DocPrintActivity.class, PhotoPrintActivity.class, TextPrintActivity.class,
            ScanCorrectActivity.class, TemplateActivity.class, BoxActivity.class,
            PrintSettingsActivity.class
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setBackgroundColor(Color.parseColor("#2E7D32"));
        top.setPadding(dp(20), dp(28), dp(20), dp(24));

        TextView appName = new TextView(this);
        appName.setText("纯净打印");
        appName.setTextColor(Color.WHITE);
        appName.setTextSize(26);
        appName.setTypeface(null, Typeface.BOLD);
        top.addView(appName);

        TextView slogan = new TextView(this);
        slogan.setText("无广告 · 无会员 · 基础打印全免费");
        slogan.setTextColor(Color.parseColor("#C8E6C9"));
        slogan.setTextSize(13);
        slogan.setPadding(0, dp(6), 0, 0);
        top.addView(slogan);
        root.addView(top, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView hint = new TextView(this);
        hint.setText("选择功能开始使用");
        hint.setTextColor(Color.parseColor("#555555"));
        hint.setTextSize(15);
        hint.setTypeface(null, Typeface.BOLD);
        hint.setPadding(dp(18), dp(18), dp(18), dp(8));
        root.addView(hint);

        GridView grid = new GridView(this);
        grid.setNumColumns(2);
        grid.setVerticalSpacing(dp(12));
        grid.setHorizontalSpacing(dp(12));
        grid.setPadding(dp(14), dp(4), dp(14), dp(14));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setAdapter(new FeatureAdapter());
        root.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView footer = new TextView(this);
        footer.setText("完全免费 · 无内购 · 无广告 · 隐私本地处理");
        footer.setTextColor(Color.parseColor("#999999"));
        footer.setTextSize(11);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(6), 0, dp(14));
        root.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private class FeatureAdapter extends BaseAdapter {
        @Override public int getCount() { return TITLES.length; }
        @Override public Object getItem(int i) { return TITLES[i]; }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout card = new LinearLayout(MainActivity.this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundColor(Color.WHITE);
            card.setPadding(dp(16), dp(20), dp(16), dp(18));
            card.setGravity(Gravity.CENTER_HORIZONTAL);

            TextView icon = new TextView(MainActivity.this);
            icon.setText(ICONS[position]);
            icon.setTextSize(34);
            icon.setGravity(Gravity.CENTER);
            card.addView(icon);

            TextView title = new TextView(MainActivity.this);
            title.setText(TITLES[position]);
            title.setTextColor(Color.parseColor("#1B1B1B"));
            title.setTextSize(16);
            title.setTypeface(null, Typeface.BOLD);
            title.setGravity(Gravity.CENTER);
            title.setPadding(0, dp(10), 0, dp(4));
            card.addView(title);

            TextView desc = new TextView(MainActivity.this);
            desc.setText(DESCS[position]);
            desc.setTextColor(Color.parseColor("#888888"));
            desc.setTextSize(11);
            desc.setGravity(Gravity.CENTER);
            card.addView(desc);

            final int pos = position;
            card.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, TARGETS[pos])));
            return card;
        }
    }
}
