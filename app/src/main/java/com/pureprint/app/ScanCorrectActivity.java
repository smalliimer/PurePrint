package com.pureprint.app;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 文档校正：拍照后手动拖动四角，做梯形透视校正 */
public class ScanCorrectActivity extends BaseActivity {

    private static final int REQ_CAMERA = 301, REQ_PICK = 302;
    private Bitmap source, corrected;
    private CornerView cornerView;
    private TextView tip;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addHeader("文档校正");
        addHint("拍照或从相册选择文档，拖动四个角点框选区域后校正");

        LinearLine btns = new LinearLine(this);
        Button camera = primaryButton("📷 拍照");
        camera.setOnClickListener(v -> {
            Intent i = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
            try { startActivityForResult(i, REQ_CAMERA); }
            catch (Exception e) { toast("相机不可用"); }
        });
        btns.addView(camera, 1f);
        Button pick = secondaryButton("🖼 相册");
        pick.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            startActivityForResult(i, REQ_PICK);
        });
        btns.addView(pick, 1f);
        root.addView(btns, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        tip = new TextView(this);
        tip.setText("尚未载入图片");
        tip.setTextColor(Color.parseColor("#888888"));
        tip.setTextSize(13);
        tip.setPadding(dp(16), dp(8), dp(16), dp(4));
        root.addView(tip);

        cornerView = new CornerView(this);
        cornerView.setBackgroundColor(Color.parseColor("#E0E0E0"));
        root.addView(cornerView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Button btnCorrect = primaryButton("✅ 校正并预览");
        btnCorrect.setOnClickListener(v -> doCorrect());
        root.addView(btnCorrect, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void load(Bitmap bmp) {
        source = bmp;
        corrected = null;
        cornerView.setBitmap(bmp);
        tip.setText("拖动四个圆点框住文档区域，然后点击校正");
    }

    private void doCorrect() {
        if (source == null) { toast("请先载入图片"); return; }
        float[] pts = cornerView.getPoints();
        // 目标矩形：以原图尺寸为基准的规整矩形
        int w = source.getWidth(), h = source.getHeight();
        float[] dst = {0, 0, w, 0, w, h, 0, h};
        try {
            corrected = ImageUtils.perspective(source, pts, dst, w, h);
            PreviewActivity.pages = new ArrayList<>();
            PreviewActivity.pages.add(corrected);
            PreviewActivity.jobName = "文档校正";
            startActivity(new Intent(this, PreviewActivity.class));
        } catch (Exception e) {
            toast("校正失败：" + e.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (result != RESULT_OK || data == null) return;
        if (req == REQ_CAMERA && data.getExtras() != null) {
            Bitmap b = (Bitmap) data.getExtras().get("data");
            if (b != null) load(b);
        } else if (req == REQ_PICK && data.getData() != null) {
            try { load(ImageUtils.load(this, data.getData())); }
            catch (Exception e) { toast("读取失败：" + e.getMessage()); }
        }
    }

    /** 简易线性布局，子控件等宽 */
    private static class LinearLine extends LinearLayout {
        LinearLine(android.content.Context c) { super(c); setOrientation(HORIZONTAL); }
        void addView(android.view.View v, float weight) {
            LayoutParams p = new LayoutParams(0, LayoutParams.WRAP_CONTENT, weight);
            p.setMargins(4, 0, 4, 0);
            super.addView(v, p);
        }
    }

    /** 可拖动四角的图片视图 */
    private static class CornerView extends View {
        private Bitmap bitmap;
        private final float[] pts = new float[8];
        private int drag = -1;
        private float scale, offsetX, offsetY;

        CornerView(android.content.Context c) {
            super(c);
            setOnTouchListener((v, event) -> onTouch(event));
        }

        void setBitmap(Bitmap b) {
            bitmap = b;
            float w = b.getWidth(), h = b.getHeight();
            pts[0] = w * 0.1f; pts[1] = h * 0.1f;
            pts[2] = w * 0.9f; pts[3] = h * 0.1f;
            pts[4] = w * 0.9f; pts[5] = h * 0.9f;
            pts[6] = w * 0.1f; pts[7] = h * 0.9f;
            invalidate();
        }

        float[] getPoints() { return pts.clone(); }

        private boolean onTouch(MotionEvent e) {
            if (bitmap == null) return true;
            float x = e.getX(), y = e.getY();
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                drag = -1;
                float best = 60f;
                for (int i = 0; i < 4; i++) {
                    float px = offsetX + pts[i * 2] * scale;
                    float py = offsetY + pts[i * 2 + 1] * scale;
                    float d = (float) Math.hypot(px - x, py - y);
                    if (d < best) { best = d; drag = i; }
                }
                invalidate();
            } else if (e.getAction() == MotionEvent.ACTION_MOVE && drag >= 0) {
                pts[drag * 2] = (x - offsetX) / scale;
                pts[drag * 2 + 1] = (y - offsetY) / scale;
                invalidate();
            } else if (e.getAction() == MotionEvent.ACTION_UP) {
                drag = -1;
            }
            return true;
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            if (bitmap == null) return;
            scale = Math.min((float) getWidth() / bitmap.getWidth(),
                    (float) getHeight() / bitmap.getHeight());
            offsetX = (getWidth() - bitmap.getWidth() * scale) / 2;
            offsetY = (getHeight() - bitmap.getHeight() * scale) / 2;
            c.save();
            c.translate(offsetX, offsetY);
            c.scale(scale, scale);
            c.drawBitmap(bitmap, 0, 0, null);
            c.restore();

            Paint line = new Paint();
            line.setColor(Color.parseColor("#FF5722"));
            line.setStrokeWidth(4);
            for (int i = 0; i < 4; i++) {
                int j = (i + 1) % 4;
                c.drawLine(offsetX + pts[i * 2] * scale, offsetY + pts[i * 2 + 1] * scale,
                        offsetX + pts[j * 2] * scale, offsetY + pts[j * 2 + 1] * scale, line);
            }
            Paint dot = new Paint();
            dot.setColor(Color.parseColor("#FF5722"));
            for (int i = 0; i < 4; i++) {
                c.drawCircle(offsetX + pts[i * 2] * scale, offsetY + pts[i * 2 + 1] * scale, 14, dot);
            }
        }
    }
}
