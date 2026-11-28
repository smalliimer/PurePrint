package com.pureprint.app;

/** 打印盒子设备信息 */
public class BoxDevice {
    public String id;
    public String name;
    public String address;      // IP 或域名（外网可用 DDNS / 公网 IP）
    public int port;            // 端口
    public String accessCode;   // 访问码（可选）
    public boolean isDefault;   // 默认盒子

    public BoxDevice() {}

    public BoxDevice(String id, String name, String address, int port,
                     String accessCode, boolean isDefault) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.port = port;
        this.accessCode = accessCode;
        this.isDefault = isDefault;
    }

    public String getUrl() {
        return "http://" + address + ":" + port;
    }

    /** 显示用的简短标识 */
    public String getDisplay() {
        return name + "  (" + address + ":" + port + ")";
    }
}
