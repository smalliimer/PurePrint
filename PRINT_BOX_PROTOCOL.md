# 打印盒子 HTTP 协议（v1）

纯净打印 APP 通过开放的 HTTP 协议与打印盒子通信。盒子端只需实现一个极简 HTTP 服务即可接入。
这样设计是为了兼容任意自建盒子（树莓派、旧手机、NAS、Windows 服务均可），无需厂商私有协议或云服务。

## 网络拓扑

```
手机 APP ──局域网 IP─────────────> 打印盒子（HTTP 服务 :8080）──> 打印机
   │                                        ▲
   └──外网：域名/公网IP + 端口映射───────────┘
```

- **同一 WiFi**：APP 里填盒子的内网 IP（如 `192.168.1.50`），端口 `8080`。
- **外网远程**：给盒子配置公网 IP 或 DDNS 域名（如 `print.example.com`），在路由器把某端口映射到盒子的 8080，APP 里填域名+映射端口。APP 会带访问码鉴权。

## 接口定义

### 1. 连通性测试

```
GET /ping
Header（可选）: X-Access-Code: <访问码>
```

响应 `200`，JSON：

```json
{"device": "客厅打印机", "model": "Box-v1", "version": "1.0"}
```

（任意 200 响应也视为在线；非 JSON 响应体会作为设备名显示。）

### 2. 提交打印任务

```
POST /print
Content-Type: multipart/form-data; boundary=...
Header（可选）: X-Access-Code: <访问码>

字段:
  copies = 1            （份数，字符串）
  paper  = A4           （纸张：A4/Letter/B5/6寸照片）
  color  = 1            （1 彩色 / 0 黑白）
  pdf    = <job.pdf>    （PDF 文件二进制）
```

响应 `200`，JSON：

```json
{"jobId": "20261128143000", "status": "queued", "message": "ok"}
```

盒子收到后把 PDF 送入打印队列即可（例如调用 CUPS/LPR 或厂商 SDK）。

### 3. 鉴权

若 APP 中填写了访问码，所有请求都会带 `X-Access-Code` 头。盒子端校验不一致时返回 `401` 即可拒绝。

## 参考实现（Python，可运行于树莓派/NAS/电脑）

依赖：`pip install flask`，打印用系统 `lp` 命令（CUPS）。

```python
from flask import Flask, request, jsonify
import subprocess, os, tempfile

app = Flask(__name__)
ACCESS_CODE = "123456"  # 与 APP 中填写一致；留空则不校验

def check():
    if ACCESS_CODE and request.headers.get("X-Access-Code") != ACCESS_CODE:
        return False
    return True

@app.route("/ping")
def ping():
    if not check(): return jsonify(error="unauthorized"), 401
    return jsonify(device="客厅打印机", model="Box-v1", version="1.0")

@app.route("/print", methods=["POST"])
def do_print():
    if not check(): return jsonify(error="unauthorized"), 401
    f = request.files.get("pdf")
    if not f: return jsonify(error="no pdf"), 400
    copies = int(request.form.get("copies", "1"))
    color = request.form.get("color", "1") == "1"
    paper = request.form.get("paper", "A4")

    tmp = tempfile.NamedTemporaryFile(delete=False, suffix=".pdf")
    f.save(tmp.name); tmp.close()
    # 用 CUPS 打印；按需要调整参数
    cmd = ["lp", "-n", str(copies), "-o", "media=" + paper, tmp.name]
    subprocess.Popen(cmd)
    return jsonify(jobId=os.path.basename(tmp.name), status="queued", message="ok")

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=8080)
```

## 安全建议

- 外网访问务必设置访问码，并尽量用 HTTPS 反向代理（APP 允许明文 HTTP 仅为兼容局域网设备）。
- 端口映射时改用非标准端口（如 18080）降低被扫描风险。
- DDNS 推荐花生壳、No-IP 等动态域名服务。
