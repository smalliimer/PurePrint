package com.pureprint.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/**
 * 打印核心工具：基于 Android 系统打印框架，将 Bitmap 列表打印或导出为 PDF。
 * 完全免费，无广告，无会员限制。
 */
public final class PrintHelper {

    private static final String TAG = "PrintHelper";

    private PrintHelper() {}

    /** A4 纸张尺寸（PostScript points, 1/72 inch） */
    public static final int A4_WIDTH = 595;
    public static final int A4_HEIGHT = 842;

    /**
     * 调用系统打印对话框，把多页图片发送到打印机或保存为 PDF。
     */
    public static void print(Context context, List<Bitmap> pages, String jobName) {
        PrintManager pm = (PrintManager) context.getSystemService(Context.PRINT_SERVICE);
        if (pm == null) {
            throw new IllegalStateException("打印服务不可用");
        }
        PrintAttributes.Builder builder = new PrintAttributes.Builder()
                .setMediaSize(PrintSettings.getMediaSize(context))
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .setResolution(new PrintAttributes.Resolution("default", "default", 300, 300));
        if (PrintSettings.hasMargins(context)) {
            builder.setMinMargins(PrintSettings.getMargins(context));
        } else {
            builder.setMinMargins(PrintAttributes.Margins.NO_MARGINS);
        }
        if (PrintSettings.isLandscape(context)) {
            builder.setMediaSize(swapSize(PrintSettings.getMediaSize(context)));
        }
        pm.print(jobName, new BitmapPrintAdapter(pages, jobName), builder.build());
    }

    private static PrintAttributes.MediaSize swapSize(PrintAttributes.MediaSize size) {
        return size.asLandscape();
    }

    /**
     * 把多页图片导出为 PDF 文件。
     */
    public static File exportPdf(Context context, List<Bitmap> pages, String fileName) throws IOException {
        File dir = new File(context.getExternalFilesDir(null), "pdf");
        if (!dir.exists() && !dir.mkdirs()) {
            dir = new File(context.getFilesDir(), "pdf");
            dir.mkdirs();
        }
        File out = new File(dir, sanitize(fileName) + ".pdf");
        OutputStream os = new FileOutputStream(out);
        try {
            writePdf(os, pages, 0, pages.size() - 1);
        } finally {
            os.close();
        }
        return out;
    }

    private static void writePdf(OutputStream os, List<Bitmap> pages, int start, int end) throws IOException {
        PdfDocument document = new PdfDocument();
        try {
            for (int i = start; i <= end; i++) {
                Bitmap src = pages.get(i);
                PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, i + 1).create();
                PdfDocument.Page page = document.startPage(info);
                Canvas canvas = page.getCanvas();
                canvas.drawColor(Color.WHITE);
                drawFit(canvas, src, A4_WIDTH, A4_HEIGHT, 16);
                document.finishPage(page);
            }
            document.writeTo(os);
        } finally {
            document.close();
        }
    }

    /** 按比例居中绘制 Bitmap 到画布，保持宽高比 */
    private static void drawFit(Canvas canvas, Bitmap src, int w, int h, int padding) {
        if (src == null) return;
        int availW = w - padding * 2;
        int availH = h - padding * 2;
        float scale = Math.min((float) availW / src.getWidth(), (float) availH / src.getHeight());
        int dw = Math.round(src.getWidth() * scale);
        int dh = Math.round(src.getHeight() * scale);
        int left = (w - dw) / 2;
        int top = (h - dh) / 2;
        android.graphics.Rect dst = new android.graphics.Rect(left, top, left + dw, top + dh);
        canvas.drawBitmap(src, null, dst, null);
    }

    private static String sanitize(String name) {
        return name == null ? "print" : name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    /** 系统打印适配器 */
    private static class BitmapPrintAdapter extends PrintDocumentAdapter {
        private final List<Bitmap> pages;
        private final String jobName;
        private PageRange[] writtenPages;

        BitmapPrintAdapter(List<Bitmap> pages, String jobName) {
            this.pages = pages;
            this.jobName = jobName;
        }

        @Override
        public void onLayout(PrintAttributes oldAttributes, PrintAttributes newAttributes,
                             CancellationSignal cancellationSignal,
                             LayoutResultCallback callback, Bundle extras) {
            if (cancellationSignal.isCanceled()) {
                callback.onLayoutCancelled();
                return;
            }
            PrintDocumentInfo info = new PrintDocumentInfo.Builder(jobName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(pages.size())
                    .build();
            callback.onLayoutFinished(info, true);
        }

        /** 兼容 API 33 以下设备：保留 onDraw 实现（新版 SDK 已移除此方法，故不加 @Override） */
        @SuppressWarnings("deprecation")
        public void onDraw(PageRange[] pages, ParcelFileDescriptor fd,
                           PrintAttributes attributes, CancellationSignal cancellationSignal,
                           WriteResultCallback callback) {
            writePages(pages, fd, cancellationSignal, callback);
        }

        /** API 33 及以上使用的新方法 */
        @Override
        public void onWrite(PageRange[] pages, ParcelFileDescriptor fd,
                            CancellationSignal cancellationSignal, WriteResultCallback callback) {
            writePages(pages, fd, cancellationSignal, callback);
        }

        /** 实际写入 PDF 内容 */
        private void writePages(PageRange[] pages, ParcelFileDescriptor fd,
                                CancellationSignal cancellationSignal, WriteResultCallback callback) {
            if (cancellationSignal.isCanceled()) {
                callback.onWriteCancelled();
                return;
            }
            try {
                int start = 0, end = this.pages.size() - 1;
                for (PageRange range : pages) {
                    start = range.getStart();
                    end = range.getEnd();
                    break;
                }
                OutputStream os = new FileOutputStream(fd.getFileDescriptor());
                writePdf(os, this.pages, start, end);
                os.flush();
                writtenPages = pages;
                callback.onWriteFinished(pages);
            } catch (Exception e) {
                Log.e(TAG, "写入 PDF 失败", e);
                callback.onWriteFailed(e.getMessage());
            }
        }

        @Override
        public void onFinish() {
            writtenPages = null;
        }
    }
}
