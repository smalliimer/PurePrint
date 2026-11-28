package com.pureprint.app;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 学习模板：田字格、拼音格、作文稿纸、课程表、计划表、方格纸 */
public class TemplateActivity extends BaseActivity {

    private static final String[] TYPES = {
            "田字格", "拼音四线格", "作文稿纸", "课程表", "学习计划表", "方格纸", "英语四线格"
    };
    private Spinner spinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addHeader("学习模板");
        addHint("选择模板后生成 A4 打印页，全部免费无水印");

        TextView label = new TextView(this);
        label.setText("选择模板类型");
        label.setTextColor(Color.parseColor("#555555"));
        label.setTextSize(14);
        label.setPadding(dp(16), dp(12), dp(16), dp(4));
        root.addView(label);

        spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, TYPES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        root.addView(spinner, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button btnGen = primaryButton("📄 生成并预览");
        btnGen.setOnClickListener(v -> {
            Bitmap bmp = generate(spinner.getSelectedItemPosition());
            PreviewActivity.pages = new ArrayList<>(Collections.singletonList(bmp));
            PreviewActivity.jobName = TYPES[spinner.getSelectedItemPosition()];
            startActivity(new Intent(this, PreviewActivity.class));
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(16), 0, 0);
        root.addView(btnGen, p);

        TextView note = new TextView(this);
        note.setText("提示：生成的模板为标准 A4 版式，可在打印设置中调整纸张与方向。");
        note.setTextColor(Color.parseColor("#999999"));
        note.setTextSize(12);
        note.setPadding(dp(16), dp(16), dp(16), dp(16));
        root.addView(note);
    }

    private Bitmap generate(int type) {
        int w = 1240, h = 1754;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(Color.WHITE);
        Paint p = new Paint();
        p.setAntiAlias(true);

        switch (type) {
            case 0: drawTianzige(c, p, w, h); break;
            case 1: drawPinyin(c, p, w, h); break;
            case 2: drawManuscript(c, p, w, h); break;
            case 3: drawSchedule(c, p, w, h); break;
            case 4: drawPlan(c, p, w, h); break;
            case 5: drawGrid(c, p, w, h); break;
            case 6: drawEnglish(c, p, w, h); break;
            default: drawTianzige(c, p, w, h);
        }
        return bmp;
    }

    private void drawTianzige(Canvas c, Paint p, int w, int h) {
        p.setColor(Color.parseColor("#E57373"));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        int size = 110, margin = 80;
        for (int y = margin; y + size <= h - margin; y += size) {
            for (int x = margin; x + size <= w - margin; x += size) {
                c.drawRect(x, y, x + size, y + size, p);
                p.setColor(Color.parseColor("#EF9A9A"));
                p.setStrokeWidth(1);
                c.drawLine(x + size / 2f, y, x + size / 2f, y + size, p);
                c.drawLine(x, y + size / 2f, x + size, y + size / 2f, p);
                c.drawLine(x, y, x + size, y + size, p);
                c.drawLine(x + size, y, x, y + size, p);
                p.setColor(Color.parseColor("#E57373"));
                p.setStrokeWidth(3);
            }
        }
    }

    private void drawPinyin(Canvas c, Paint p, int w, int h) {
        p.setColor(Color.parseColor("#90A4AE"));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        int margin = 90;
        for (int y = margin; y < h - margin; y += 120) {
            c.drawLine(margin, y, w - margin, y, p);
            c.drawLine(margin, y + 30, w - margin, y + 30, p);
            c.drawLine(margin, y + 60, w - margin, y + 60, p);
            c.drawLine(margin, y + 90, w - margin, y + 90, p);
            p.setColor(Color.parseColor("#EF9A9A"));
            p.setStrokeWidth(1);
            for (int x = margin; x < w - margin; x += 120) {
                c.drawLine(x, y, x, y + 90, p);
            }
            p.setColor(Color.parseColor("#90A4AE"));
            p.setStrokeWidth(2);
        }
    }

    private void drawManuscript(Canvas c, Paint p, int w, int h) {
        p.setColor(Color.parseColor("#90A4AE"));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        int margin = 90;
        for (int y = margin; y < h - margin; y += 68) {
            c.drawLine(margin, y, w - margin, y, p);
        }
        p.setColor(Color.parseColor("#EF9A9A"));
        p.setStrokeWidth(2);
        c.drawLine(w / 2f, margin, w / 2f, h - margin, p);
    }

    private void drawSchedule(Canvas c, Paint p, int w, int h) {
        p.setColor(Color.parseColor("#37474F"));
        p.setStyle(Paint.Style.FILL);
        p.setTextSize(44);
        c.drawText("课程表", w / 2f - 70, 90, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Color.parseColor("#78909C"));
        p.setStrokeWidth(3);
        int left = 70, top = 140, cols = 6, rows = 8;
        float cw = (w - 2f * left) / cols, ch = (h - top - 80f) / rows;
        for (int r = 0; r <= rows; r++) c.drawLine(left, top + r * ch, w - left, top + r * ch, p);
        for (int col = 0; col <= cols; col++) c.drawLine(left + col * cw, top, left + col * cw, top + rows * ch, p);
        String[] heads = {"", "周一", "周二", "周三", "周四", "周五"};
        p.setStyle(Paint.Style.FILL);
        p.setTextSize(30);
        for (int col = 0; col < cols; col++) {
            c.drawText(heads[col], left + col * cw + 12, top + 42, p);
        }
        String[] periods = {"第1节", "第2节", "第3节", "第4节", "第5节", "第6节", "第7节"};
        for (int r = 1; r <= rows - 1; r++) {
            p.setTextSize(24);
            c.drawText(r <= periods.length ? periods[r - 1] : "", left + 8, top + r * ch + 38, p);
        }
    }

    private void drawPlan(Canvas c, Paint p, int w, int h) {
        p.setColor(Color.parseColor("#37474F"));
        p.setStyle(Paint.Style.FILL);
        p.setTextSize(44);
        c.drawText("学习计划表", w / 2f - 120, 90, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Color.parseColor("#78909C"));
        p.setStrokeWidth(3);
        int left = 70, top = 140, rows = 12;
        float ch = (h - top - 80f) / rows;
        for (int r = 0; r <= rows; r++) c.drawLine(left, top + r * ch, w - left, top + r * ch, p);
        c.drawLine(left, top, left, top + rows * ch, p);
        c.drawLine(w - left, top, w - left, top + rows * ch, p);
        c.drawLine(left + 260, top, left + 260, top + rows * ch, p);
    }

    private void drawGrid(Canvas c, Paint p, int w, int h) {
        p.setColor(Color.parseColor("#B0BEC5"));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        int size = 55, margin = 60;
        for (int x = margin; x <= w - margin; x += size) c.drawLine(x, margin, x, h - margin, p);
        for (int y = margin; y <= h - margin; y += size) c.drawLine(margin, y, w - margin, y, p);
    }

    private void drawEnglish(Canvas c, Paint p, int w, int h) {
        p.setColor(Color.parseColor("#5C6BC0"));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        int margin = 90;
        for (int y = margin; y < h - margin; y += 140) {
            c.drawLine(margin, y, w - margin, y, p);
            c.drawLine(margin, y + 45, w - margin, y + 45, p);
            c.drawLine(margin, y + 90, w - margin, y + 90, p);
            c.drawLine(margin, y + 135, w - margin, y + 135, p);
            p.setColor(Color.parseColor("#EF9A9A"));
            p.setStrokeWidth(1);
            c.drawLine(margin, y + 67, w - margin, y + 67, p);
            p.setColor(Color.parseColor("#5C6BC0"));
            p.setStrokeWidth(2);
        }
    }
}
