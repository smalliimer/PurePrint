package com.pureprint.app;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Collections;

/** 文字速印：输入文字，自定义字号，实时预览 */
public class TextPrintActivity extends BaseActivity {

    private EditText input;
    private ImageView preview;
    private TextView sizeLabel;
    private int textSize = 40;
    private boolean grid = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addHeader("文字速印");
        addHint("输入文字后自动生成排版，可直接打印");

        input = new EditText(this);
        input.setHint("在此输入要打印的文字，例如：\n\n        通知\n\n本周五下午三点召开班会，请全体同学准时参加。");
        input.setMinLines(4);
        input.setGravity(Gravity.TOP);
        input.setTextColor(Color.parseColor("#1B1B1B"));
        input.setBackgroundColor(Color.WHITE);
        input.setPadding(dp(12), dp(12), dp(12), dp(12));
        root.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(140)));

        LinearLayout sliders = new LinearLayout(this);
        sliders.setOrientation(LinearLayout.VERTICAL);
        sliders.setPadding(dp(16), dp(8), dp(16), dp(4));
        sizeLabel = new TextView(this);
        sizeLabel.setText("字号：" + textSize);
        sizeLabel.setTextColor(Color.parseColor("#555555"));
        sizeLabel.setTextSize(13);
        sliders.addView(sizeLabel);
        SeekBar sb = new SeekBar(this);
        sb.setMax(80); sb.setMin(16); sb.setProgress(textSize);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean f) { textSize = v; sizeLabel.setText("字号：" + v); render(); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        sliders.addView(sb);
        root.addView(sliders);

        Button btnGrid = secondaryButton("切换横线纸 / 纯文字");
        btnGrid.setOnClickListener(v -> { grid = !grid; render(); toast(grid ? "已切换为横线纸" : "已切换为纯文字"); });
        root.addView(btnGrid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackgroundColor(Color.parseColor("#E0E0E0"));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        p.setMargins(0, dp(8), 0, dp(8));
        root.addView(preview, p);

        Button btnPrint = primaryButton("🖨 预览并打印");
        btnPrint.setOnClickListener(v -> {
            String text = input.getText().toString();
            if (text.trim().isEmpty()) { toast("请输入文字"); return; }
            Bitmap bmp = buildBitmap();
            PreviewActivity.pages = Collections.singletonList(bmp);
            PreviewActivity.jobName = "文字速印";
            startActivity(new Intent(this, PreviewActivity.class));
        });
        root.addView(btnPrint, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { render(); }
        });
        render();
    }

    private Bitmap buildBitmap() {
        String text = input.getText().toString();
        java.util.List<String> lines = new java.util.ArrayList<>();
        for (String line : text.split("\n")) lines.add(line);
        return ImageUtils.textToBitmap(lines, textSize, grid);
    }

    private void render() {
        try { preview.setImageBitmap(buildBitmap()); } catch (Exception ignored) {}
    }
}
