package com.pureprint.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.print.PrintAttributes;

/** 打印偏好设置（纸张、方向、边距），保存在本地，无任何云端上传 */
public final class PrintSettings {
    private static final String PREF = "pureprint_settings";
    private static final String KEY_PAPER = "paper";
    private static final String KEY_LANDSCAPE = "landscape";
    private static final String KEY_MARGIN = "margin";
    private static final String KEY_COLOR = "color";

    private PrintSettings() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static PrintAttributes.MediaSize getMediaSize(Context c) {
        String paper = prefs(c).getString(KEY_PAPER, "A4");
        if ("Letter".equals(paper)) return PrintAttributes.MediaSize.NA_LETTER;
        if ("B5".equals(paper)) return PrintAttributes.MediaSize.ISO_B5;
        if ("6寸照片".equals(paper)) return new PrintAttributes.MediaSize("photo_6", "photo", 7200, 4800);
        return PrintAttributes.MediaSize.ISO_A4;
    }

    public static void setPaper(Context c, String paper) {
        prefs(c).edit().putString(KEY_PAPER, paper).apply();
    }

    public static String getPaperName(Context c) {
        return prefs(c).getString(KEY_PAPER, "A4");
    }

    public static boolean isLandscape(Context c) {
        return prefs(c).getBoolean(KEY_LANDSCAPE, false);
    }

    public static void setLandscape(Context c, boolean landscape) {
        prefs(c).edit().putBoolean(KEY_LANDSCAPE, landscape).apply();
    }

    public static boolean hasMargins(Context c) {
        return prefs(c).getBoolean(KEY_MARGIN, true);
    }

    public static void setMargins(Context c, boolean has) {
        prefs(c).edit().putBoolean(KEY_MARGIN, has).apply();
    }

    public static PrintAttributes.Margins getMargins(Context c) {
        return new PrintAttributes.Margins(100000, 100000, 100000, 100000); // 约 10mm
    }

    /** 彩色模式（远程打印到盒子时作为 color 参数） */
    public static boolean getColorMode(Context c) {
        return prefs(c).getBoolean(KEY_COLOR, true);
    }

    public static void setColorMode(Context c, boolean color) {
        prefs(c).edit().putBoolean(KEY_COLOR, color).apply();
    }
}
