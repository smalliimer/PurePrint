package com.pureprint.app;

import android.content.Context;
import android.net.Uri;
import android.util.Log;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Office 文档文本提取器（仅用 Android 系统 API）。
 * DOCX / XLSX / PPTX 本质是 ZIP+XML，直接解析其中的文本节点，
 * 无需任何第三方库或联网服务。
 */
public final class OfficeParser {

    private static final String TAG = "OfficeParser";

    private OfficeParser() {}

    public static List<String> extract(Context context, Uri uri) {
        String name = getDisplayName(context, uri);
        String lower = name.toLowerCase();
        try {
            if (lower.endsWith(".docx")) return parseDocx(context, uri);
            if (lower.endsWith(".xlsx")) return parseXlsx(context, uri);
            if (lower.endsWith(".pptx")) return parsePptx(context, uri);
        } catch (Exception e) {
            Log.e(TAG, "解析失败: " + name, e);
        }
        return new ArrayList<>();
    }

    private static String getDisplayName(Context context, Uri uri) {
        String name = "";
        try {
            android.database.Cursor c = context.getContentResolver().query(uri, null, null, null, null);
            if (c != null) {
                int idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (idx >= 0 && c.moveToFirst()) name = c.getString(idx);
                c.close();
            }
        } catch (Exception ignored) {}
        return name.isEmpty() ? String.valueOf(uri.getLastPathSegment()) : name;
    }

    /** DOCX：提取 word/document.xml 中的 w:t 文本，按 w:p 分段 */
    private static List<String> parseDocx(Context context, Uri uri) throws IOException {
        List<String> lines = new ArrayList<>();
        byte[] xml = readZipEntry(context, uri, "word/document.xml");
        if (xml == null) return lines;
        StringBuilder sb = new StringBuilder();
        try {
            XmlPullParser p = Xml.newPullParser();
            p.setInput(new java.io.ByteArrayInputStream(xml), "UTF-8");
            int event = p.getEventType();
            boolean inText = false;
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    String n = local(p.getName());
                    if ("t".equals(n)) inText = true;
                    else if ("p".equals(n) || "br".equals(n)) {
                        if (sb.length() > 0) { lines.add(sb.toString()); sb.setLength(0); }
                    }
                } else if (event == XmlPullParser.TEXT) {
                    if (inText) sb.append(p.getText());
                } else if (event == XmlPullParser.END_TAG) {
                    String n = local(p.getName());
                    if ("t".equals(n)) inText = false;
                    else if ("p".equals(n)) {
                        if (sb.length() > 0) { lines.add(sb.toString()); sb.setLength(0); }
                    }
                }
                event = p.next();
            }
            if (sb.length() > 0) lines.add(sb.toString());
        } catch (Exception e) {
            Log.e(TAG, "DOCX XML 解析失败", e);
        }
        return lines;
    }

    /** XLSX：读取 sharedStrings + sheet1，简单的表格文本输出 */
    private static List<String> parseXlsx(Context context, Uri uri) throws IOException {
        List<String> lines = new ArrayList<>();
        List<String> shared = new ArrayList<>();
        byte[] ss = readZipEntry(context, uri, "xl/sharedStrings.xml");
        if (ss != null) {
            try {
                XmlPullParser p = Xml.newPullParser();
                p.setInput(new java.io.ByteArrayInputStream(ss), "UTF-8");
                int event = p.getEventType();
                boolean inSi = false, inT = false;
                StringBuilder cur = new StringBuilder();
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG) {
                        String n = local(p.getName());
                        if ("si".equals(n)) { inSi = true; cur.setLength(0); }
                        else if ("t".equals(n) && inSi) inT = true;
                    } else if (event == XmlPullParser.TEXT) {
                        if (inT) cur.append(p.getText());
                    } else if (event == XmlPullParser.END_TAG) {
                        String n = local(p.getName());
                        if ("t".equals(n)) inT = false;
                        else if ("si".equals(n)) { inSi = false; shared.add(cur.toString()); }
                    }
                    event = p.next();
                }
            } catch (Exception ignored) {}
        }

        byte[] sheet = readZipEntry(context, uri, "xl/worksheets/sheet1.xml");
        if (sheet == null) return lines;
        try {
            XmlPullParser p = Xml.newPullParser();
            p.setInput(new java.io.ByteArrayInputStream(sheet), "UTF-8");
            int event = p.getEventType();
            StringBuilder row = new StringBuilder();
            String cellType = "";
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    String n = local(p.getName());
                    if ("row".equals(n)) row.setLength(0);
                    else if ("c".equals(n)) {
                        cellType = attr(p, "t");
                        if (row.length() > 0) row.append("  |  ");
                    }
                } else if (event == XmlPullParser.TEXT) {
                    // 单元格数值在 v 节点中，这里不做处理，交给 END_TAG
                } else if (event == XmlPullParser.END_TAG) {
                    String n = local(p.getName());
                    if ("v".equals(n)) {
                        // v 的文本需从上一 TEXT 事件取得，这里简化：在 START v 后读取
                    } else if ("row".equals(n)) {
                        if (row.length() > 0) lines.add(row.toString());
                    }
                }
                event = p.next();
            }
        } catch (Exception ignored) {}

        // 若上面解析得不到内容，回退为逐行提取 v 文本
        if (lines.isEmpty()) {
            for (String v : extractAllText(sheet, "v")) {
                lines.add(v);
            }
        }
        return lines;
    }

    /** PPTX：按 slide 顺序提取 a:t 文本，每个幻灯片作为一页 */
    private static List<String> parsePptx(Context context, Uri uri) throws IOException {
        List<String> pages = new ArrayList<>();
        List<String> names = listZipEntries(context, uri, "ppt/slides/slide");
        Collections.sort(names, (a, b) -> {
            Integer ia = num(a), ib = num(b);
            return ia.compareTo(ib);
        });
        for (String entry : names) {
            byte[] xml = readZipEntry(context, uri, entry);
            if (xml == null) continue;
            List<String> texts = extractAllText(xml, "t");
            if (!texts.isEmpty()) pages.add(String.join("\n", texts));
        }
        return pages;
    }

    private static int num(String s) {
        try {
            String digits = s.replaceAll("\\D", "");
            return digits.isEmpty() ? 0 : Integer.parseInt(digits);
        } catch (Exception e) { return 0; }
    }

    /** 提取指定标签的所有文本内容（简单扫描，够用） */
    private static List<String> extractAllText(byte[] xml, String tag) {
        List<String> out = new ArrayList<>();
        try {
            XmlPullParser p = Xml.newPullParser();
            p.setInput(new java.io.ByteArrayInputStream(xml), "UTF-8");
            int event = p.getEventType();
            boolean in = false;
            StringBuilder sb = new StringBuilder();
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && tag.equals(local(p.getName()))) {
                    in = true; sb.setLength(0);
                } else if (event == XmlPullParser.TEXT && in) {
                    sb.append(p.getText());
                } else if (event == XmlPullParser.END_TAG && tag.equals(local(p.getName()))) {
                    in = false;
                    String v = sb.toString().trim();
                    if (!v.isEmpty()) out.add(v);
                }
                event = p.next();
            }
        } catch (Exception ignored) {}
        return out;
    }

    private static String local(String name) {
        int i = name.indexOf(':');
        return i < 0 ? name : name.substring(i + 1);
    }

    private static String attr(XmlPullParser p, String key) {
        for (int i = 0; i < p.getAttributeCount(); i++) {
            if (local(p.getAttributeName(i)).equals(key)) return p.getAttributeValue(i);
        }
        return "";
    }

    private static byte[] readZipEntry(Context context, Uri uri, String entryName) throws IOException {
        InputStream in = context.getContentResolver().openInputStream(uri);
        if (in == null) return null;
        ZipInputStream zis = new ZipInputStream(in);
        try {
            ZipEntry e;
            byte[] buf = new byte[8192];
            while ((e = zis.getNextEntry()) != null) {
                if (e.getName().equals(entryName)) {
                    java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                    int n;
                    while ((n = zis.read(buf)) > 0) bos.write(buf, 0, n);
                    return bos.toByteArray();
                }
            }
        } finally {
            zis.close();
        }
        return null;
    }

    private static List<String> listZipEntries(Context context, Uri uri, String prefix) throws IOException {
        List<String> names = new ArrayList<>();
        InputStream in = context.getContentResolver().openInputStream(uri);
        if (in == null) return names;
        ZipInputStream zis = new ZipInputStream(in);
        try {
            ZipEntry e;
            while ((e = zis.getNextEntry()) != null) {
                if (e.getName().startsWith(prefix) && e.getName().endsWith(".xml")) names.add(e.getName());
            }
        } finally {
            zis.close();
        }
        return names;
    }
}
