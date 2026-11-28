package com.pureprint.app;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** 文档打印：支持 PDF、图片、DOCX/XLSX/PPTX 文本提取 */
public class DocPrintActivity extends BaseActivity {

    private static final int REQ_PICK = 101;
    private TextView status;
    private List<Bitmap> pages = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addHeader("文档打印");
        addHint("支持 PDF / Word / Excel / PPT / 图片，全部本地处理");

        status = new TextView(this);
        status.setText("尚未选择文件");
        status.setTextColor(Color.parseColor("#666666"));
        status.setTextSize(14);
        status.setPadding(dp(16), dp(20), dp(16), dp(12));
        root.addView(status);

        Button btnPick = primaryButton("📁 选择文档");
        btnPick.setOnClickListener(v -> pickFile());
        root.addView(btnPick, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button btnPreview = secondaryButton("👁 预览并打印");
        btnPreview.setOnClickListener(v -> {
            if (pages.isEmpty()) { toast("请先选择文档"); return; }
            PreviewActivity.pages = new ArrayList<>(pages);
            PreviewActivity.jobName = "文档打印";
            startActivity(new Intent(this, PreviewActivity.class));
        });
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        previewParams.topMargin = dp(10);
        root.addView(btnPreview, previewParams);
    }

    private void pickFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[] {
                "application/pdf", "image/*",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        });
        try {
            startActivityForResult(intent, REQ_PICK);
        } catch (Exception e) {
            toast("无法打开文件选择器");
        }
    }

    @Override
    protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (req == REQ_PICK && result == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                int flags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
                getContentResolver().takePersistableUriPermission(uri, flags);
            } catch (Exception ignored) {}
            new Thread(() -> {
                try {
                    List<Bitmap> resultPages = parse(uri);
                    runOnUiThread(() -> {
                        if (resultPages.isEmpty()) {
                            status.setText("解析失败：该格式暂不支持，请转换为 PDF 或图片后重试");
                            toast("暂不支持该格式");
                        } else {
                            pages = resultPages;
                            status.setText("已载入 " + pages.size() + " 页，点击预览并打印");
                            toast("成功载入 " + pages.size() + " 页");
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> {
                        status.setText("解析失败：" + e.getMessage());
                        toast("解析失败");
                    });
                }
            }).start();
        }
    }

    private List<Bitmap> parse(Uri uri) throws Exception {
        String type = getContentResolver().getType(uri);
        String name = String.valueOf(uri.getLastPathSegment()).toLowerCase();

        if (name.endsWith(".pdf") || (type != null && type.equals("application/pdf"))) {
            return renderPdf(uri);
        }
        if (type != null && type.startsWith("image/")) {
            List<Bitmap> list = new ArrayList<>();
            list.add(ImageUtils.load(this, uri));
            return list;
        }
        if (name.endsWith(".docx") || name.endsWith(".xlsx") || name.endsWith(".pptx")) {
            List<String> lines = OfficeParser.extract(this, uri);
            if (lines.isEmpty()) return new ArrayList<>();
            List<Bitmap> list = new ArrayList<>();
            int[] sizes = {40, 32, 26};
            for (int size : sizes) {
                Bitmap bmp = ImageUtils.textToBitmap(lines, size, false);
                list.add(bmp);
                // 简化：只生成一页，文本过多时由 textToBitmap 截断
                break;
            }
            return list;
        }
        return new ArrayList<>();
    }

    @SuppressLint("NewApi")
    private List<Bitmap> renderPdf(Uri uri) throws IOException {
        List<Bitmap> pages = new ArrayList<>();
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return pages;
        ParcelFileDescriptor fd = getContentResolver().openFileDescriptor(uri, "r");
        if (fd == null) return pages;
        PdfRenderer renderer = new PdfRenderer(fd);
        try {
            for (int i = 0; i < renderer.getPageCount(); i++) {
                PdfRenderer.Page page = renderer.openPage(i);
                int scale = 2;
                Bitmap bmp = Bitmap.createBitmap(
                        page.getWidth() * scale, page.getHeight() * scale, Bitmap.Config.ARGB_8888);
                bmp.eraseColor(Color.WHITE);
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
                page.close();
                pages.add(bmp);
            }
        } finally {
            renderer.close();
            fd.close();
        }
        return pages;
    }
}
