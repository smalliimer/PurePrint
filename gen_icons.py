# -*- coding: utf-8 -*-
"""生成纯净打印 APP 图标：各密度 launcher 图标 + 自适应图标前景。纯 Pillow 绘制，无外部素材。"""
import os
from PIL import Image, ImageDraw

BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "app", "src", "main", "res")
S = 4  # 超采样倍数
CANVAS = 512 * S


def rounded(draw, box, radius, fill):
    draw.rounded_rectangle(box, radius=radius, fill=fill)


def gradient_bg(size):
    """绿色渐变圆角背景"""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    r = int(size * 0.195)
    # 逐行渐变
    top, bottom = (67, 160, 71), (27, 94, 32)  # #43A047 -> #1B5E20
    for y in range(size):
        t = y / (size - 1)
        c = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
        d.line([(0, y), (size, y)], fill=c + (255,))
    # 圆角遮罩
    mask = Image.new("L", (size, size), 0)
    md = ImageDraw.Draw(mask)
    md.rounded_rectangle([0, 0, size - 1, size - 1], radius=r, fill=255)
    img.putalpha(mask)
    return img


def draw_content(d, size, scale=1.0):
    """在画布上绘制打印机+纸张。scale=1 用于 launcher，<1 用于自适应前景。"""
    u = size / 512.0 * scale
    cx, cy = size / 2, size / 2

    def R(x1, y1, x2, y2):
        return [cx + (x1 - 256) * u, cy + (y1 - 256) * u,
                cx + (x2 - 256) * u, cy + (y2 - 256) * u]

    # 纸张
    rounded(d, R(170, 92, 342, 300), int(12 * u), (255, 255, 255, 255))
    # 纸张上的文字线条
    for i, yy in enumerate([138, 168, 198, 228, 258]):
        w = 118 if i % 2 == 0 else 88
        rounded(d, R(192, yy, 192 + w, yy + 9), int(4 * u), (176, 190, 197, 255))

    # 打印机机身
    rounded(d, R(126, 252, 386, 396), int(26 * u), (255, 255, 255, 255))
    # 进纸口阴影
    rounded(d, R(170, 268, 342, 282), int(6 * u), (207, 216, 220, 255))
    # 出纸托盘
    rounded(d, R(178, 396, 334, 420), int(8 * u), (224, 230, 233, 255))
    # 状态指示灯
    d.ellipse(R(348, 344, 368, 364), fill=(102, 187, 106, 255))
    # 机身装饰线
    rounded(d, R(150, 318, 250, 328), int(4 * u), (220, 226, 229, 255))


def build_launcher(round_icon=False):
    bg = gradient_bg(CANVAS)
    d = ImageDraw.Draw(bg)
    draw_content(d, CANVAS, scale=1.0)
    if round_icon:
        mask = Image.new("L", (CANVAS, CANVAS), 0)
        ImageDraw.Draw(mask).ellipse([0, 0, CANVAS - 1, CANVAS - 1], fill=255)
        bg.putalpha(mask)
    return bg


def build_foreground():
    img = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # 自适应图标前景需缩小到安全区(约2/3)
    draw_content(d, CANVAS, scale=0.62)
    return img


DENSITIES = {
    "mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192,
}
FG_DENSITIES = {
    "mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432,
}


def save_scaled(img, path, size):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.resize((size, size), Image.LANCZOS).save(path)


def main():
    launcher = build_launcher(False)
    launcher_round = build_launcher(True)
    fg = build_foreground()

    for den, sz in DENSITIES.items():
        save_scaled(launcher, os.path.join(BASE, "mipmap-" + den, "ic_launcher.png"), sz)
        save_scaled(launcher_round, os.path.join(BASE, "mipmap-" + den, "ic_launcher_round.png"), sz)
    for den, sz in FG_DENSITIES.items():
        save_scaled(fg, os.path.join(BASE, "mipmap-" + den, "ic_launcher_foreground.png"), sz)

    # 预览图
    preview = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "output", "app_icon_preview.png")
    os.makedirs(os.path.dirname(preview), exist_ok=True)
    launcher.resize((512, 512), Image.LANCZOS).save(preview)

    print("图标生成完成")
    print("Launcher 图标:", len(DENSITIES) * 2, "个")
    print("自适应前景:", len(FG_DENSITIES), "个")
    print("预览:", os.path.abspath(preview))


if __name__ == "__main__":
    main()
