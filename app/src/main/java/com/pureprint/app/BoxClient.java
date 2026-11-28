package com.pureprint.app;

import android.content.Context;

import org.json.JSONObject;

import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.URL;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * 打印盒子网络客户端（开放 HTTP 协议）。
 * 局域网：填盒子内网 IP；外网：填盒子公网 IP 或 DDNS 域名 + 端口映射。
 * 所有连接仅访问用户主动配置的盒子地址，无广告/统计/云上传。
 */
public final class BoxClient {

    private static final String TAG = "BoxClient";
    public static final int DEFAULT_PORT = 8080;

    private BoxClient() {}

    /** 通用结果 */
    public static class Result {
        public boolean ok;
        public String message;
        public JSONObject data;
        Result(boolean ok, String message) { this.ok = ok; this.message = message; }
    }

    /** 连通性测试结果 */
    public static class PingResult extends Result {
        public String deviceName;
        public String model;
        PingResult(boolean ok, String message) { super(ok, message); }
    }

    /**
     * 测试盒子连通性：GET /ping
     * 期望返回 JSON：{"device":"...","model":"...","version":"..."}，或任意 200 响应均视为在线。
     */
    public static PingResult ping(BoxDevice box, int timeoutMs) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(box.getUrl() + "/ping");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            applyAuth(conn, box);

            int code = conn.getResponseCode();
            String body = readString(conn.getInputStream());

            PingResult r = new PingResult(code >= 200 && code < 300,
                    code >= 200 && code < 300 ? "连接成功" : "响应码 " + code);
            try {
                JSONObject o = new JSONObject(body);
                r.deviceName = o.optString("device", "");
                r.model = o.optString("model", "");
                r.data = o;
            } catch (Exception ignored) {
                // 非 JSON 响应也算在线
                if (body != null && !body.trim().isEmpty()) r.deviceName = body.trim().substring(0, Math.min(40, body.trim().length()));
            }
            return r;
        } catch (Exception e) {
            return new PingResult(false, friendlyError(e));
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * 提交打印任务：POST /print（multipart，字段 pdf=文件，copies/paper/color）
     * 盒子端收到后直接送入打印机队列。
     */
    public static Result submitPrint(BoxDevice box, File pdf, int copies,
                                     String paper, boolean color, int timeoutMs) {
        HttpURLConnection conn = null;
        String boundary = "----PurePrintBoundary" + System.currentTimeMillis();
        try {
            URL url = new URL(box.getUrl() + "/print");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(Math.max(timeoutMs, 30000)); // 文件上传给更长读取时间
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            applyAuth(conn, box);

            DataOutputStream out = new DataOutputStream(conn.getOutputStream());
            addField(out, boundary, "copies", String.valueOf(copies));
            addField(out, boundary, "paper", paper == null ? "A4" : paper);
            addField(out, boundary, "color", color ? "1" : "0");

            out.writeBytes("--" + boundary + "\r\n");
            out.writeBytes("Content-Disposition: form-data; name=\"pdf\"; filename=\"job.pdf\"\r\n");
            out.writeBytes("Content-Type: application/pdf\r\n\r\n");
            FileInputStream fis = new FileInputStream(pdf);
            byte[] buf = new byte[8192];
            int n;
            while ((n = fis.read(buf)) > 0) out.write(buf, 0, n);
            fis.close();
            out.writeBytes("\r\n");
            out.writeBytes("--" + boundary + "--\r\n");
            out.flush();
            out.close();

            int code = conn.getResponseCode();
            String body = readString(code < 400 ? conn.getInputStream() : conn.getErrorStream());
            Result r = new Result(code >= 200 && code < 300,
                    code >= 200 && code < 300 ? "任务已发送到盒子" : "盒子返回错误 " + code);
            try { r.data = new JSONObject(body); } catch (Exception ignored) {}
            return r;
        } catch (Exception e) {
            return new Result(false, friendlyError(e));
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static void addField(DataOutputStream out, String boundary, String name, String value) throws Exception {
        out.writeBytes("--" + boundary + "\r\n");
        out.writeBytes("Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n");
        out.writeBytes(value + "\r\n");
    }

    private static void applyAuth(HttpURLConnection conn, BoxDevice box) {
        if (box.accessCode != null && !box.accessCode.trim().isEmpty()) {
            conn.setRequestProperty("X-Access-Code", box.accessCode.trim());
        }
    }

    private static String readString(InputStream in) {
        if (in == null) return "";
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            return bos.toString("UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    private static String friendlyError(Exception e) {
        String m = e.getMessage();
        if (m == null) return "连接失败";
        if (m.toLowerCase().contains("failed to connect") || m.contains("ECONNREFUSED")) return "无法连接，请检查地址/端口";
        if (m.toLowerCase().contains("timeout") || m.contains("timed out")) return "连接超时";
        if (m.toLowerCase().contains("unknown host")) return "域名解析失败";
        return "连接失败：" + m;
    }

    /** 获取本机在局域网中的 IPv4 地址 */
    public static String getLocalIp(Context context) {
        try {
            Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
            while (nis.hasMoreElements()) {
                NetworkInterface ni = nis.nextElement();
                if (ni.isLoopback() || !ni.isUp()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                        return a.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    /** 扫描进度回调 */
    public interface ScanCallback {
        void onProgress(int done, int total);
        void onFound(BoxDevice box);
    }

    /**
     * 局域网扫描发现：探测本机 IP 段 1~254 的指定端口 /ping（并发）。
     * 仅扫描局域网，外网需手动添加盒子。
     */
    public static List<BoxDevice> scan(final int port, final int timeoutMs, final ScanCallback cb) {
        final List<BoxDevice> found = new ArrayList<>();
        final Object lock = new Object();
        // 使用 Activity 启动时缓存的本机 IP
        String ip = sLocalIp;
        if (ip == null || ip.isEmpty()) return found;
        final String prefix = ip.substring(0, ip.lastIndexOf('.') + 1);

        ExecutorService pool = Executors.newFixedThreadPool(24);
        final CountDownLatch latch = new CountDownLatch(254);
        for (int i = 1; i <= 254; i++) {
            final int host = i;
            pool.execute(() -> {
                try {
                    BoxDevice probe = new BoxDevice("scan", "", prefix + host, port, "", false);
                    PingResult r = ping(probe, timeoutMs);
                    if (r.ok) {
                        BoxDevice b = new BoxDevice(
                                java.util.UUID.randomUUID().toString(),
                                r.deviceName != null && !r.deviceName.isEmpty() ? r.deviceName : ("盒子 " + prefix + host),
                                prefix + host, port, "", false);
                        synchronized (lock) { found.add(b); }
                        if (cb != null) cb.onFound(b);
                    }
                } finally {
                    latch.countDown();
                    if (cb != null) cb.onProgress(254 - (int) latch.getCount(), 254);
                }
            });
        }
        try {
            latch.await(60, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        pool.shutdownNow();
        return found;
    }

    /** 由 Activity 在启动时缓存本机 IP，供扫描使用 */
    private static String sLocalIp;
    public static void setLocalIp(Context context) { sLocalIp = getLocalIp(context); }
    public static String getCachedLocalIp() { return sLocalIp; }
}
