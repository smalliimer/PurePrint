package com.pureprint.app;

import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.UUID;

/** 打印盒子管理：添加/编辑、测试连通、局域网扫描、设默认、删除 */
public class BoxActivity extends BaseActivity {

    private LinearLayout listContainer;
    private TextView scanStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        BoxClient.setLocalIp(this);
        addHeader("打印盒子");
        addHint("连接家里的打印盒子，可局域网直连，也可外网通过公网 IP / DDNS 域名远程打印");

        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(8), dp(16), dp(16));

        // 说明卡
        TextView intro = new TextView(this);
        intro.setText("协议：盒子端提供 HTTP 服务（GET /ping 与 POST /print）。\n"
                + "• 同一 WiFi：填盒子内网 IP（如 192.168.1.50）\n"
                + "• 外网远程：填盒子公网 IP 或 DDNS 域名，并在路由器做端口映射\n"
                + "• 访问码可选，将随请求以 X-Access-Code 发送");
        intro.setTextColor(Color.parseColor("#555555"));
        intro.setTextSize(12);
        intro.setBackgroundColor(Color.WHITE);
        intro.setPadding(dp(14), dp(12), dp(14), dp(12));
        content.addView(intro);

        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(listContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.setPadding(dp(16), dp(8), dp(16), dp(16));

        Button btnAdd = primaryButton("＋ 添加打印盒子");
        btnAdd.setOnClickListener(v -> showEditDialog(null));
        LinearLayout.LayoutParams addP = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addP.topMargin = dp(14);
        content.addView(btnAdd, addP);

        Button btnScan = secondaryButton("🔍 扫描局域网盒子");
        btnScan.setOnClickListener(v -> startScan());
        LinearLayout.LayoutParams scanP = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scanP.topMargin = dp(8);
        content.addView(btnScan, scanP);

        scanStatus = new TextView(this);
        scanStatus.setTextColor(Color.parseColor("#888888"));
        scanStatus.setTextSize(12);
        scanStatus.setGravity(Gravity.CENTER);
        scanStatus.setPadding(0, dp(6), 0, dp(4));
        content.addView(scanStatus);

        scroll.addView(content, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        refreshList();
    }

    private void refreshList() {
        listContainer.removeAllViews();
        List<BoxDevice> boxes = BoxStore.load(this);
        if (boxes.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("暂无盒子，点击上方添加或扫描发现");
            empty.setTextColor(Color.parseColor("#999999"));
            empty.setTextSize(13);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(26), 0, dp(26));
            listContainer.addView(empty);
            return;
        }
        for (BoxDevice box : boxes) listContainer.addView(buildBoxCard(box));
    }

    private LinearLayout buildBoxCard(final BoxDevice box) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(Color.WHITE);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.bottomMargin = dp(10);
        card.setLayoutParams(cp);

        TextView title = new TextView(this);
        String mark = box.isDefault ? "  [默认]" : "";
        title.setText((box.name == null || box.name.isEmpty() ? "打印盒子" : box.name) + mark);
        title.setTextColor(Color.parseColor("#2E7D32"));
        title.setTextSize(15);
        title.setPadding(0, 0, 0, dp(4));
        card.addView(title);

        TextView addr = new TextView(this);
        addr.setText("地址：" + box.address + ":" + box.port
                + (box.accessCode != null && !box.accessCode.isEmpty() ? "  ·  有访问码" : ""));
        addr.setTextColor(Color.parseColor("#666666"));
        addr.setTextSize(12);
        card.addView(addr);

        LinearLayout ops = new LinearLayout(this);
        ops.setOrientation(LinearLayout.HORIZONTAL);
        ops.setPadding(0, dp(8), 0, 0);
        addOp(ops, opButton("测试", v -> testBox(box)));
        if (!box.isDefault) addOp(ops, opButton("设默认", v -> {
            BoxStore.setDefault(this, box.id); refreshList(); toast("已设为默认盒子");
        }));
        addOp(ops, opButton("编辑", v -> showEditDialog(box)));
        addOp(ops, opButton("删除", v -> confirmDelete(box)));
        card.addView(ops, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private Button opButton(String text, android.view.View.OnClickListener l) {
        Button b = secondaryButton(text);
        b.setTextSize(12);
        b.setMinWidth(0);
        b.setPadding(4, 6, 4, 6);
        b.setOnClickListener(l);
        return b;
    }

    private void addOp(LinearLayout row, Button b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.setMargins(3, 0, 3, 0);
        row.addView(b, p);
    }

    private void showEditDialog(final BoxDevice existing) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(12), dp(20), dp(4));

        final EditText name = new EditText(this);
        final EditText addr = new EditText(this);
        final EditText port = new EditText(this);
        final EditText code = new EditText(this);
        form.addView(field("名称（如：家里打印机）", name, "打印盒子", existing == null ? "打印盒子" : existing.name, false));
        form.addView(field("IP 或域名", addr, "局域网: 192.168.1.50  |  外网: print.example.com",
                existing == null ? "" : existing.address, false));
        form.addView(field("端口", port, "", existing == null ? String.valueOf(BoxClient.DEFAULT_PORT)
                : String.valueOf(existing.port), true));
        form.addView(field("访问码（可选）", code, "", existing == null ? "" : existing.accessCode, false));

        AlertDialog.Builder dlg = new AlertDialog.Builder(this);
        dlg.setTitle(existing == null ? "添加打印盒子" : "编辑盒子");
        dlg.setView(form);
        dlg.setPositiveButton("保存", (d, w) -> {
            String a = addr.getText().toString().trim();
            if (a.isEmpty()) { toast("请填写地址"); return; }
            int p;
            try { p = Integer.parseInt(port.getText().toString().trim()); }
            catch (Exception e) { p = BoxClient.DEFAULT_PORT; }
            if (p <= 0 || p > 65535) p = BoxClient.DEFAULT_PORT;

            BoxDevice b = existing == null
                    ? new BoxDevice(UUID.randomUUID().toString(), "", "", p, "", false) : existing;
            b.name = name.getText().toString().trim();
            b.address = a;
            b.port = p;
            b.accessCode = code.getText().toString().trim();
            if (BoxStore.load(this).isEmpty()) b.isDefault = true;
            BoxStore.addOrUpdate(this, b);
            refreshList();
            toast("已保存");
        });
        dlg.setNegativeButton("取消", null);
        if (existing != null) {
            dlg.setNeutralButton("删除", (d, w) -> confirmDelete(existing));
        }
        dlg.show();
    }

    private LinearLayout field(String label, EditText et, String hint, String value, boolean number) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.parseColor("#555555"));
        tv.setTextSize(12);
        wrap.addView(tv);
        et.setText(value == null ? "" : value);
        if (hint != null && !hint.isEmpty()) et.setHint(hint);
        et.setTextSize(15);
        et.setBackgroundColor(Color.parseColor("#F5F5F5"));
        et.setPadding(dp(10), dp(10), dp(10), dp(10));
        if (number) et.setInputType(InputType.TYPE_CLASS_NUMBER);
        wrap.addView(et, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(10);
        wrap.setLayoutParams(p);
        return wrap;
    }

    private void confirmDelete(final BoxDevice box) {
        new AlertDialog.Builder(this)
                .setTitle("删除盒子")
                .setMessage("确定删除「" + box.name + "」吗？")
                .setPositiveButton("删除", (d, w) -> { BoxStore.remove(this, box.id); refreshList(); toast("已删除"); })
                .setNegativeButton("取消", null)
                .show();
    }

    private void testBox(final BoxDevice box) {
        toast("正在测试 " + box.address + " ...");
        new Thread(() -> {
            final BoxClient.PingResult r = BoxClient.ping(box, 3000);
            runOnUiThread(() -> {
                String msg = r.ok
                        ? "✓ 连接成功" + (r.deviceName != null && !r.deviceName.isEmpty() ? "：" + r.deviceName : "")
                        : "✗ " + r.message;
                toast(msg);
            });
        }).start();
    }

    private void startScan() {
        final String ip = BoxClient.getCachedLocalIp();
        if (ip == null || ip.isEmpty()) {
            scanStatus.setText("无法获取本机局域网 IP，请手动添加盒子");
            return;
        }
        final int port = BoxClient.DEFAULT_PORT;
        scanStatus.setText("正在扫描 " + ip.substring(0, ip.lastIndexOf('.') + 1) + "x 网段（约需数十秒）...");
        new Thread(() -> {
            final List<BoxDevice> found = BoxClient.scan(port, 350, new BoxClient.ScanCallback() {
                @Override public void onProgress(int done, int total) {}
                @Override public void onFound(BoxDevice b) {
                    runOnUiThread(() -> {
                        BoxStore.addOrUpdate(BoxActivity.this, b);
                        refreshList();
                        toast("发现盒子：" + b.name);
                    });
                }
            });
            runOnUiThread(() -> scanStatus.setText(
                    found.isEmpty() ? "扫描完成，未发现盒子（默认端口 " + port + "）。外网盒子请手动添加。"
                            : "扫描完成，发现 " + found.size() + " 个盒子"));
        }).start();
    }
}
