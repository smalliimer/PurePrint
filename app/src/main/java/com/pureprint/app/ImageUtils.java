package com.pureprint.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.Uri;

import java.io.InputStream;
import java.util.List;

/** 图片处理工具：亮度对比度、裁剪、透视校正、文本排版 */
public final class ImageUtils {

    private ImageUtils() {}

    public static Bitmap load(Context context, Uri uri) throws Exception {
        InputStream in = context.getContentResolver().openInputStream(uri);
        if (in == null) throw new Exception("无法读取图片");
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = 1;
        Bitmap bmp = BitmapFactory.decodeStream(in, null, opts);
        in.close();
        if (bmp == null) throw new Exception("图片解码失败");
        return bmp;
    }

    /** 调整亮度和对比度，brightness: -100~100, contrast: -100~100 */
    public static Bitmap adjust(Bitmap src, int brightness, int contrast) {
        Bitmap out = Bitmap.createBitmap(src.getWidth(), src.getHeight(), src.getConfig());
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint();
        ColorMatrix cm = new ColorMatrix();
        float b = brightness * 1.28f;
        cm.set(new float[] {
                contrast / 100f + 1, 0, 0, 0, b,
                0, contrast / 100f + 1, 0, 0, b,
                0, 0, contrast / 100f + 1, 0, b,
                0, 0, 0, 1, 0
        });
        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        canvas.drawBitmap(src, 0, 0, paint);
        return out;
    }

    /** 中心裁剪到指定宽高比 */
    public static Bitmap cropToRatio(Bitmap src, float ratio) {
        int sw = src.getWidth(), sh = src.getHeight();
        int targetW, targetH;
        if ((float) sw / sh > ratio) {
            targetH = sh;
            targetW = Math.round(sh * ratio);
        } else {
            targetW = sw;
            targetH = Math.round(sw / ratio);
        }
        int left = (sw - targetW) / 2;
        int top = (sh - targetH) / 2;
        return Bitmap.createBitmap(src, left, top, targetW, targetH);
    }

    /**
     * 四点透视变换（梯形校正）。srcPts / dstPts 各 8 个 float，顺序：左上、右上、右下、左下 (x,y)。
     * 用 3x3 单应矩阵 + 双线性插值实现，纯 Java 无依赖。
     */
    public static Bitmap perspective(Bitmap src, float[] srcPts, float[] dstPts, int outW, int outH) {
        float[] H = homography(srcPts, dstPts);
        Bitmap out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
        int[] srcPixels = new int[src.getWidth() * src.getHeight()];
        src.getPixels(srcPixels, 0, src.getWidth(), 0, 0, src.getWidth(), src.getHeight());
        int[] dstPixels = new int[outW * outH];

        for (int y = 0; y < outH; y++) {
            for (int x = 0; x < outW; x++) {
                float w = H[6] * x + H[7] * y + H[8];
                float sx = (H[0] * x + H[1] * y + H[2]) / w;
                float sy = (H[3] * x + H[4] * y + H[5]) / w;
                if (sx >= 0 && sy >= 0 && sx < src.getWidth() - 1 && sy < src.getHeight() - 1) {
                    int x0 = (int) sx, y0 = (int) sy;
                    float fx = sx - x0, fy = sy - y0;
                    int i00 = srcPixels[y0 * src.getWidth() + x0];
                    int i10 = srcPixels[y0 * src.getWidth() + x0 + 1];
                    int i01 = srcPixels[(y0 + 1) * src.getWidth() + x0];
                    int i11 = srcPixels[(y0 + 1) * src.getWidth() + x0 + 1];
                    dstPixels[y * outW + x] = bilinear(i00, i10, i01, i11, fx, fy);
                } else {
                    dstPixels[y * outW + x] = Color.WHITE;
                }
            }
        }
        out.setPixels(dstPixels, 0, outW, 0, 0, outW, outH);
        return out;
    }

    private static int bilinear(int c00, int c10, int c01, int c11, float fx, float fy) {
        int a = ch((Color.alpha(c00)), Color.alpha(c10), Color.alpha(c01), Color.alpha(c11), fx, fy);
        int r = ch(Color.red(c00), Color.red(c10), Color.red(c01), Color.red(c11), fx, fy);
        int g = ch(Color.green(c00), Color.green(c10), Color.green(c01), Color.green(c11), fx, fy);
        int b = ch(Color.blue(c00), Color.blue(c10), Color.blue(c01), Color.blue(c11), fx, fy);
        return Color.argb(a, r, g, b);
    }

    private static int ch(int c00, int c10, int c01, int c11, float fx, float fy) {
        float top = c00 + (c10 - c00) * fx;
        float bot = c01 + (c11 - c01) * fx;
        return Math.round(top + (bot - top) * fy);
    }

    /** 8 点求解 3x3 单应矩阵（高斯消元） */
    private static float[] homography(float[] src, float[] dst) {
        double[][] A = new double[8][9];
        for (int i = 0; i < 4; i++) {
            double x = src[i * 2], y = src[i * 2 + 1];
            double u = dst[i * 2], v = dst[i * 2 + 1];
            A[i * 2] = new double[] {x, y, 1, 0, 0, 0, -u * x, -u * y, u};
            A[i * 2 + 1] = new double[] {0, 0, 0, x, y, 1, -v * x, -v * y, v};
        }
        for (int col = 0; col < 8; col++) {
            int pivot = col;
            for (int row = col + 1; row < 8; row++) {
                if (Math.abs(A[row][col]) > Math.abs(A[pivot][col])) pivot = row;
            }
            double[] tmp = A[col]; A[col] = A[pivot]; A[pivot] = tmp;
            double d = A[col][col];
            if (Math.abs(d) < 1e-12) continue;
            for (int j = col; j < 9; j++) A[col][j] /= d;
            for (int row = 0; row < 8; row++) {
                if (row == col) continue;
                double factor = A[row][col];
                for (int j = col; j < 9; j++) A[row][j] -= factor * A[col][j];
            }
        }
        float[] H = new float[9];
        for (int i = 0; i < 8; i++) H[i] = (float) A[i][8];
        H[8] = 1f;
        return H;
    }

    /** 将文本行渲染到 A4 比例的位图，支持自动换行 */
    public static Bitmap textToBitmap(List<String> lines, int textSize, boolean grid) {
        int w = 1240, h = 1754;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(Color.WHITE);
        Paint p = new Paint();
        p.setColor(Color.BLACK);
        p.setTextSize(textSize);
        p.setTypeface(Typeface.DEFAULT);
        p.setAntiAlias(true);
        int margin = 90;
        int x = margin, y = margin + textSize;
        int lineHeight = textSize + 12;
        for (String line : lines) {
            String[] parts = wrap(p, line, w - margin * 2);
            for (String part : parts) {
                if (y > h - margin) return bmp;
                c.drawText(part, x, y, p);
                y += lineHeight;
            }
        }
        if (grid) drawGrid(c, w, h);
        return bmp;
    }

    private static String[] wrap(Paint p, String text, int maxWidth) {
        if (text == null || text.isEmpty()) return new String[] {""};
        java.util.List<String> out = new java.util.ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (char ch : text.toCharArray()) {
            cur.append(ch);
            if (p.measureText(cur.toString()) > maxWidth) {
                cur.deleteCharAt(cur.length() - 1);
                if (cur.length() > 0) out.add(cur.toString());
                cur.setLength(0);
                cur.append(ch);
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out.toArray(new String[0]);
    }

    private static void drawGrid(Canvas c, int w, int h) {
        Paint p = new Paint();
        p.setColor(Color.parseColor("#CCCCCC"));
        p.setStrokeWidth(2);
        for (int y = 120; y < h - 90; y += 60) c.drawLine(90, y, w - 90, y, p);
    }
}
