package com.pureprint.app;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** 打印预览：左右翻页、打印、导出 PDF */
public class PreviewActivity extends BaseActivity {

    /** 通过静态列表传递待预览的页面（同进程内） */
    public static List<Bitmap> pages = new ArrayList<>();
    public static String jobName = "纯净打印";

    private ImageView imageView;
    private TextView pageLabel;
    private int index = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addHeader("打印预览");

        if (pages == null || pages.isEmpty()) {
            addHint("没有可预览的内容");
            return;
        }

        LinearLayout viewer = new LinearLayout(this);
        viewer.setOrientation(LinearLayout.HORIZONTAL);
        viewer.setGravity(Gravity.CENTER);
        viewer.setBackgroundColor(Color.parseColor("#E0E0E0"));
        viewer.setPadding(dp(8), dp(16), dp(8), dp(16));

        Button prev = secondaryButton("‹");
        prev.setWidth(dp(50));
        prev.setOnClickListener(v -> { if (index > 0) { index--; render(); } });
        viewer.addView(prev, new LinearLayout.LayoutParams(dp(50), dp(48)));

        imageView = new ImageView(this);
        imageView.setAdjustViewBounds(true);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams ivp = new LinearLayout.LayoutParams(0, dp(420), 1f);
        ivp.setMargins(dp(8), 0, dp(8), 0);
        viewer.addView(imageView, ivp);

        Button next = secondaryButton("›");
        next.setWidth(dp(50));
        next.setOnClickListener(v -> { if (index < pages.size() - 1) { index++; render(); } });
        viewer.addView(next, new LinearLayout.LayoutParams(dp(50), dp(48)));
        root.addView(viewer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        pageLabel = new TextView(this);
        pageLabel.setGravity(Gravity.CENTER);
        pageLabel.setTextColor(Color.parseColor("#555555"));
        pageLabel.setTextSize(13);
        pageLabel.setPadding(0, dp(8), 0, dp(8));
        root.addView(pageLabel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.VERTICAL);
        actions.setPadding(dp(24), dp(12), dp(24), dp(8));

        Button btnPrint = primaryButton("🖨 发送到打印机 / 系统打印");
        btnPrint.setOnClickListener(v -> {
            try {
                PrintHelper.print(this, pages, jobName);
            } catch (Exception e) {
                toast("打印失败：" + e.getMessage());
            }
        });
        actions.addView(btnPrint, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button btnPdf = secondaryButton("📄 导出 PDF 文件");
        btnPdf.setOnClickListener(v -> {
            try {
                File f = PrintHelper.exportPdf(this, pages, jobName);
                toast("PDF 已保存：" + f.getAbsolutePath());
            } catch (Exception e) {
                toast("导出失败：" + e.getMessage());
            }
        });
        LinearLayout.LayoutParams pdfParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pdfParams.topMargin = dp(10);
        actions.addView(btnPdf, pdfParams);
        root.addView(actions);

        render();
    }

    private void render() {
        imageView.setImageBitmap(pages.get(index));
        pageLabel.setText("第 " + (index + 1) + " / " + pages.size() + " 页");
    }

    @Override
    protected void onDestroy() {
        // 不在这里清空 pages，避免预览页重建时数据丢失
        super.onDestroy();
    }
}
