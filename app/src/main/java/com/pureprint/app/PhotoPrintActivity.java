package com.pureprint.app;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 照片打印：多张选择、尺寸比例、亮度对比度调节、排版 */
public class PhotoPrintActivity extends BaseActivity {

    private static final int REQ_PICK = 201;
    private List<Bitmap> originals = new ArrayList<>();
    private Bitmap working;
    private ImageView preview;
    private int brightness = 0, contrast = 0;
    private float ratio = 6f / 4f; // 6寸照片比例

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addHeader("照片打印");
        addHint("选择照片后可调节亮度/对比度，并排版打印");

        Button btnPick = primaryButton("🖼 从相册选择照片");
        btnPick.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(Intent.createChooser(intent, "选择照片"), REQ_PICK);
        });
        root.addView(btnPick, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackgroundColor(Color.parseColor("#E0E0E0"));
        preview.setImageBitmap(placeholder());
        root.addView(preview, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout sliders = new LinearLayout(this);
        sliders.setOrientation(LinearLayout.VERTICAL);
        sliders.setPadding(dp(16), dp(8), dp(16), dp(8));
        sliders.addView(label("亮度"));
        SeekBar sbBright = seekBar(v -> { brightness = v - 100; apply(); });
        sbBright.setProgress(100);
        sliders.addView(sbBright);
        sliders.addView(label("对比度"));
        SeekBar sbContrast = seekBar(v -> { contrast = v - 100; apply(); });
        sbContrast.setProgress(100);
        sliders.addView(sbContrast);
        root.addView(sliders);

        LinearLayout ratios = new LinearLayout(this);
        ratios.setOrientation(LinearLayout.HORIZONTAL);
        ratios.setPadding(dp(16), dp(4), dp(16), dp(8));
        ratios.addView(ratioButton("6寸", 6f / 4f));
        ratios.addView(ratioButton("7寸", 7f / 5f));
        ratios.addView(ratioButton("A4", 210f / 297f));
        ratios.addView(ratioButton("原图", 0f));
        root.addView(ratios);

        Button btnPreview = primaryButton("👁 预览并打印");
        btnPreview.setOnClickListener(v -> {
            if (originals.isEmpty()) { toast("请先选择照片"); return; }
            List<Bitmap> pages = new ArrayList<>();
            Bitmap current = ImageUtils.adjust(working, brightness, contrast);
            if (ratio > 0) current = ImageUtils.cropToRatio(current, ratio);
            pages.add(current);
            PreviewActivity.pages = pages;
            PreviewActivity.jobName = "照片打印";
            startActivity(new Intent(this, PreviewActivity.class));
        });
        root.addView(btnPreview, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private TextView label(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor("#555555"));
        tv.setTextSize(13);
        return tv;
    }

    @FunctionalInterface
    private interface ProgressListener { void onChanged(int value); }

    private SeekBar seekBar(ProgressListener listener) {
        SeekBar sb = new SeekBar(this);
        sb.setMax(200);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean f) { listener.onChanged(v); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        return sb;
    }

    private Button ratioButton(String text, float r) {
        Button b = secondaryButton(text);
        b.setMinWidth(0);
        b.setOnClickListener(v -> {
            ratio = r;
            toast("比例已设为 " + text);
            apply();
        });
        return b;
    }

    private void apply() {
        if (originals.isEmpty()) return;
        working = ImageUtils.adjust(originals.get(0), brightness, contrast);
        preview.setImageBitmap(working);
    }

    private Bitmap placeholder() {
        Bitmap b = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888);
        b.eraseColor(Color.parseColor("#EEEEEE"));
        return b;
    }

    @Override
    protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (req != REQ_PICK || result != RESULT_OK || data == null) return;
        List<Uri> uris = new ArrayList<>();
        if (data.getClipData() != null) {
            for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                uris.add(data.getClipData().getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }
        if (uris.isEmpty()) return;
        try {
            originals.clear();
            for (Uri uri : uris) originals.add(ImageUtils.load(this, uri));
            brightness = 0; contrast = 0;
            working = originals.get(0);
            preview.setImageBitmap(working);
            toast("已选择 " + originals.size() + " 张照片");
        } catch (Exception e) {
            toast("读取照片失败：" + e.getMessage());
        }
    }
}
