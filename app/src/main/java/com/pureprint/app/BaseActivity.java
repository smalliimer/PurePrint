package com.pureprint.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** 通用基类：统一页面样式、通用控件工厂 */
public abstract class BaseActivity extends Activity {

    protected LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F5F7F5"));
        setContentView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    protected int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    protected void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    /** 添加带返回按钮的标题栏 */
    protected void addHeader(String title) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(Color.parseColor("#2E7D32"));
        bar.setPadding(dp(12), dp(14), dp(12), dp(14));
        bar.setGravity(Gravity.CENTER_VERTICAL);

        TextView back = new TextView(this);
        back.setText("‹ 返回");
        back.setTextColor(Color.WHITE);
        back.setTextSize(17);
        back.setPadding(0, 0, dp(20), 0);
        back.setOnClickListener(v -> finish());
        bar.addView(back);

        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(19);
        tv.setTypeface(null, Typeface.BOLD);
        bar.addView(tv);
        root.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    /** 添加说明文字 */
    protected TextView addHint(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor("#666666"));
        tv.setTextSize(13);
        tv.setPadding(dp(16), dp(12), dp(16), dp(6));
        root.addView(tv);
        return tv;
    }

    /** 创建主操作按钮 */
    protected Button primaryButton(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setBackgroundColor(Color.parseColor("#2E7D32"));
        btn.setAllCaps(false);
        return btn;
    }

    /** 创建次级按钮 */
    protected Button secondaryButton(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.parseColor("#2E7D32"));
        btn.setBackgroundColor(Color.parseColor("#E8F5E9"));
        btn.setAllCaps(false);
        return btn;
    }
}
