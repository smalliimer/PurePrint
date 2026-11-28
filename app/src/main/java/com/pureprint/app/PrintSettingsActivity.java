package com.pureprint.app;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.print.PrintManager;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 打印设置：纸张、方向、边距、系统打印服务状态 */
public class PrintSettingsActivity extends BaseActivity {

    private static final String[] PAPERS = {"A4", "Letter", "B5"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addHeader("打印设置");

        addSection("纸张尺寸");
        LinearLayout paperRow = row();
        for (String p : PAPERS) {
            Button b = secondaryButton(p);
            final String paper = p;
            b.setOnClickListener(v -> {
                PrintSettings.setPaper(this, paper);
                toast("纸张已设为 " + paper);
                renderStates();
            });
            b.setTag("paper_" + p);
            paperRow.addView(b);
        }
        root.addView(paperRow);

        addSection("方向");
        LinearLayout orientRow = row();
        Button portrait = secondaryButton("纵向");
        portrait.setTag("portrait");
        portrait.setOnClickListener(v -> { PrintSettings.setLandscape(this, false); renderStates(); });
        orientRow.addView(portrait);
        Button landscape = secondaryButton("横向");
        landscape.setTag("landscape");
        landscape.setOnClickListener(v -> { PrintSettings.setLandscape(this, true); renderStates(); });
        orientRow.addView(landscape);
        root.addView(orientRow);

        addSection("页边距");
        LinearLayout marginRow = row();
        Button withMargin = secondaryButton("标准边距");
        withMargin.setTag("margin_yes");
        withMargin.setOnClickListener(v -> { PrintSettings.setMargins(this, true); renderStates(); });
        marginRow.addView(withMargin);
        Button noMargin = secondaryButton("无边距");
        noMargin.setTag("margin_no");
        noMargin.setOnClickListener(v -> { PrintSettings.setMargins(this, false); renderStates(); });
        marginRow.addView(noMargin);
        root.addView(marginRow);

        addSection("打印服务");
        TextView service = new TextView(this);
        service.setTextColor(Color.parseColor("#555555"));
        service.setTextSize(14);
        service.setPadding(dp(16), dp(8), dp(16), dp(8));
        service.setTag("service");
        root.addView(service);

        TextView note = new TextView(this);
        note.setText("打印时系统会弹出打印对话框，可选择已配置的打印机或保存为 PDF。\n所有设置仅保存在本机，不会上传。");
        note.setTextColor(Color.parseColor("#999999"));
        note.setTextSize(12);
        note.setPadding(dp(16), dp(16), dp(16), dp(16));
        root.addView(note);

        renderStates();
    }

    private void addSection(String title) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextColor(Color.parseColor("#2E7D32"));
        tv.setTextSize(15);
        tv.setPadding(dp(16), dp(18), dp(16), dp(4));
        root.addView(tv);
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setPadding(dp(16), dp(4), dp(16), dp(4));
        return l;
    }

    private void renderStates() {
        String paper = PrintSettings.getPaperName(this);
        highlight("paper_" + paper, paper.equals(PrintSettings.getPaperName(this)));
        highlight("portrait", !PrintSettings.isLandscape(this));
        highlight("landscape", PrintSettings.isLandscape(this));
        highlight("margin_yes", PrintSettings.hasMargins(this));
        highlight("margin_no", !PrintSettings.hasMargins(this));

        TextView service = root.findViewWithTag("service");
        if (service != null) {
            try {
                PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                List<?> services = pm == null ? null : pm.getPrintServices();
                int count = services == null ? 0 : services.size();
                service.setText(count > 0
                        ? "检测到 " + count + " 个打印服务，打印时可直接选择。"
                        : "未检测到打印服务，仍可导出 PDF 后自行打印。");
            } catch (Exception e) {
                service.setText("打印服务状态获取失败，可在打印对话框中配置。");
            }
        }
    }

    private void highlight(String tag, boolean active) {
        for (int i = 0; i < root.getChildCount(); i++) {
            android.view.View child = root.getChildAt(i);
            if (child instanceof LinearLayout) {
                LinearLayout l = (LinearLayout) child;
                for (int j = 0; j < l.getChildCount(); j++) {
                    android.view.View b = l.getChildAt(j);
                    if (b.getTag() != null && b.getTag().equals(tag) && b instanceof Button) {
                        ((Button) b).setBackgroundColor(active
                                ? Color.parseColor("#2E7D32") : Color.parseColor("#E8F5E9"));
                        ((Button) b).setTextColor(active
                                ? Color.WHITE : Color.parseColor("#2E7D32"));
                    }
                }
            }
        }
    }
}
