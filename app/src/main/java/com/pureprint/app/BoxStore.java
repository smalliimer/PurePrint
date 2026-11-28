package com.pureprint.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 打印盒子配置的本地持久化存储（仅保存在本机，不上传） */
public final class BoxStore {
    private static final String PREF = "pureprint_boxes";
    private static final String KEY_BOXES = "boxes";

    private BoxStore() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static List<BoxDevice> load(Context c) {
        List<BoxDevice> list = new ArrayList<>();
        try {
            String json = prefs(c).getString(KEY_BOXES, "[]");
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                BoxDevice b = new BoxDevice();
                b.id = o.optString("id", UUID.randomUUID().toString());
                b.name = o.optString("name", "打印盒子");
                b.address = o.optString("address", "");
                b.port = o.optInt("port", 8080);
                b.accessCode = o.optString("code", "");
                b.isDefault = o.optBoolean("default", false);
                list.add(b);
            }
        } catch (Exception ignored) {}
        return list;
    }

    public static void save(Context c, List<BoxDevice> list) {
        try {
            JSONArray arr = new JSONArray();
            for (BoxDevice b : list) {
                JSONObject o = new JSONObject();
                o.put("id", b.id);
                o.put("name", b.name);
                o.put("address", b.address);
                o.put("port", b.port);
                o.put("code", b.accessCode);
                o.put("default", b.isDefault);
                arr.put(o);
            }
            prefs(c).edit().putString(KEY_BOXES, arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    public static BoxDevice getDefault(Context c) {
        List<BoxDevice> list = load(c);
        for (BoxDevice b : list) if (b.isDefault) return b;
        return list.isEmpty() ? null : list.get(0);
    }

    public static void setDefault(Context c, String id) {
        List<BoxDevice> list = load(c);
        for (BoxDevice b : list) b.isDefault = b.id.equals(id);
        save(c, list);
    }

    public static void addOrUpdate(Context c, BoxDevice box) {
        List<BoxDevice> list = load(c);
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(box.id)) { list.set(i, box); found = true; break; }
        }
        if (!found) {
            if (box.isDefault) for (BoxDevice b : list) b.isDefault = false;
            list.add(box);
        }
        save(c, list);
    }

    public static void remove(Context c, String id) {
        List<BoxDevice> list = load(c);
        List<BoxDevice> out = new ArrayList<>();
        for (BoxDevice b : list) if (!b.id.equals(id)) out.add(b);
        if (!out.isEmpty() && !containsDefault(out)) out.get(0).isDefault = true;
        save(c, out);
    }

    private static boolean containsDefault(List<BoxDevice> list) {
        for (BoxDevice b : list) if (b.isDefault) return true;
        return false;
    }
}
