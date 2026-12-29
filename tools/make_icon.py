#!/usr/bin/env python3
"""세일 & 환율 계산기 (SaleRateCalc) 런처 아이콘 생성 스크립트.

- 계산기 본체에 %, ₩, $ 기호를 크게 그린 미래형 네온 아이콘
- 적응형 아이콘(mipmap-anydpi-v26)용 투명 전경 PNG (mdpi~xxxhdpi)
- 레거시 ic_launcher.png / ic_launcher_round.png (mdpi~xxxhdpi)
- 미리보기 512x512 → downloads/saleratecalc-icon.png
"""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")
PREVIEW = "/workspace/downloads/saleratecalc-icon.png"

FONT_BOLD = "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"

NEON_CYAN = (77, 227, 255, 255)
NEON_MINT = (98, 240, 181, 255)


def make_background(size):
    y, x = np.mgrid[0:size, 0:size].astype(np.float32) / size
    t = np.clip((x + y) / 2.0, 0, 1)
    c0 = np.array([11, 18, 48], dtype=np.float32)
    c1 = np.array([27, 42, 107], dtype=np.float32)
    c2 = np.array([58, 30, 110], dtype=np.float32)
    m1 = np.clip(t / 0.58, 0, 1)[..., None]
    m2 = np.clip((t - 0.58) / 0.42, 0, 1)[..., None]
    col = c0 * (1 - m1) + c1 * m1
    col = col * (1 - m2) + c2 * m2
    # cyan glow top-left
    d = np.sqrt((x - 0.22) ** 2 + (y - 0.18) ** 2)
    col = col + np.array([77, 227, 255], dtype=np.float32) * (np.clip(1 - d / 0.6, 0, 1) ** 2 * 0.35)[..., None]
    # violet glow bottom-right
    d2 = np.sqrt((x - 0.85) ** 2 + (y - 0.9) ** 2)
    col = col + np.array([160, 80, 255], dtype=np.float32) * (np.clip(1 - d2 / 0.55, 0, 1) ** 2 * 0.25)[..., None]
    img = Image.fromarray(np.clip(col, 0, 255).astype(np.uint8), "RGB").convert("RGBA")

    overlay = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)
    step = size / 10.0
    for i in range(1, 10):
        p = int(i * step)
        d.line([(p, 0), (p, size)], fill=(77, 227, 255, 18), width=max(1, size // 512))
        d.line([(0, p), (size, p)], fill=(77, 227, 255, 18), width=max(1, size // 512))
    return Image.alpha_composite(img, overlay)


def draw_centered(draw, text, center, font, fill):
    box = draw.textbbox((0, 0), text, font=font)
    w = box[2] - box[0]
    h = box[3] - box[1]
    draw.text((center[0] - w / 2 - box[0], center[1] - h / 2 - box[1]), text, font=font, fill=fill)


def gradient_rect(size, box, top_color, bottom_color, radius):
    x0, y0, x1, y1 = [int(v) for v in box]
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    arr = np.zeros((size, size, 4), dtype=np.uint8)
    yy = np.arange(size)
    t = np.clip((yy - y0) / max(1, (y1 - y0)), 0, 1)[:, None]
    top = np.array(top_color[:3], dtype=np.float32)
    bot = np.array(bottom_color[:3], dtype=np.float32)
    col = (top * (1 - t) + bot * t).astype(np.uint8)
    arr[:, :, :3] = col[:, None, :]
    arr[:, :, 3] = 255
    grad = Image.fromarray(arr, "RGBA")
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle([x0, y0, x1, y1], radius=int(radius), fill=255)
    layer.paste(grad, (0, 0), mask)
    return layer


def draw_calculator(base, cx, cy, bh):
    """bh = 계산기 본체 높이(px). 비율은 모두 bh 기준."""
    size = base.size[0]
    bw = bh * 0.737
    x0, y0 = cx - bw / 2, cy - bh / 2
    x1, y1 = cx + bw / 2, cy + bh / 2
    radius = bh * 0.158

    # 1) 네온 글로우
    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(glow).rounded_rectangle([x0 - 6, y0 - 6, x1 + 6, y1 + 6], radius=int(radius), fill=(77, 227, 255, 130))
    glow = glow.filter(ImageFilter.GaussianBlur(bh * 0.045))
    img = Image.alpha_composite(base, glow)

    # 2) 본체 (위→아래 그라데이션 + 시안 테두리)
    img = Image.alpha_composite(img, gradient_rect(size, (x0, y0, x1, y1), (36, 50, 108), (13, 20, 50), radius))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([x0, y0, x1, y1], radius=int(radius), outline=NEON_CYAN, width=max(2, int(bh * 0.014)))

    # 3) 디스플레이 창과 %
    dx0, dy0 = x0 + bw * 0.107, y0 + bh * 0.092
    dx1, dy1 = x1 - bw * 0.107, y0 + bh * 0.482
    dr = bh * 0.074
    d.rounded_rectangle([dx0, dy0, dx1, dy1], radius=int(dr), fill=(4, 10, 24, 255), outline=NEON_CYAN, width=max(2, int(bh * 0.008)))
    font_pct = ImageFont.truetype(FONT_BOLD, int(bh * 0.31))
    pct_layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw_centered(ImageDraw.Draw(pct_layer), "%", ((dx0 + dx1) / 2, (dy0 + dy1) / 2 + bh * 0.005), font_pct, (95, 242, 255, 255))
    img = Image.alpha_composite(img, pct_layer.filter(ImageFilter.GaussianBlur(max(1, bh * 0.022))))
    img = Image.alpha_composite(img, pct_layer)

    # 4) 두 개의 큰 키: ₩ / $
    ky0, ky1 = y0 + bh * 0.545, y1 - bh * 0.092
    gap = bw * 0.075
    side = bw * 0.107
    kw = (bw - side * 2 - gap) / 2.0
    k1 = (x0 + side, ky0, x0 + side + kw, ky1)
    k2 = (x0 + side + kw + gap, ky0, x1 - side, ky1)
    kr = min(kw, (ky1 - ky0)) * 0.24

    # 왼쪽 키: ₩ (시안)
    img = Image.alpha_composite(img, gradient_rect(size, k1, (52, 229, 255), (24, 132, 255), kr))
    # 오른쪽 키: $ (앰버 골드)
    img = Image.alpha_composite(img, gradient_rect(size, k2, (255, 219, 110), (255, 150, 52), kr))

    # 키 하이라이트
    d = ImageDraw.Draw(img)
    d.rounded_rectangle(k1, radius=int(kr), outline=(190, 248, 255, 170), width=max(1, int(bh * 0.006)))
    d.rounded_rectangle(k2, radius=int(kr), outline=(255, 245, 200, 170), width=max(1, int(bh * 0.006)))

    font_key = ImageFont.truetype(FONT_BOLD, int(bh * 0.215))
    draw_centered(d, "₩", ((k1[0] + k1[2]) / 2, (k1[1] + k1[3]) / 2 - bh * 0.005), font_key, (3, 16, 30, 255))
    draw_centered(d, "$", ((k2[0] + k2[2]) / 2, (k2[1] + k2[3]) / 2 - bh * 0.005), font_key, (28, 16, 0, 255))
    return img


def make_foreground(size=1024):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    return draw_calculator(img, size / 2, size / 2, size * 0.585)


def make_legacy_master(size=1024):
    bg = make_background(size)
    # 라운드 스퀘어 마스크 (레거시 아이콘 모양)
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, size - 1, size - 1], radius=int(size * 0.225), fill=255)
    icon = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    icon.paste(bg, (0, 0), mask)
    # 테두리 하이라이트
    d = ImageDraw.Draw(icon)
    d.rounded_rectangle([2, 2, size - 3, size - 3], radius=int(size * 0.225), outline=(120, 235, 255, 90), width=int(size * 0.008))
    return draw_calculator(icon, size / 2, size / 2, size * 0.66)


def make_round_master(size=1024):
    bg = make_background(size)
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse([0, 0, size - 1, size - 1], fill=255)
    icon = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    icon.paste(bg, (0, 0), mask)
    d = ImageDraw.Draw(icon)
    d.ellipse([3, 3, size - 4, size - 4], outline=(120, 235, 255, 90), width=int(size * 0.008))
    return draw_calculator(icon, size / 2, size / 2, size * 0.62)


def save_resized(master, target_px, path):
    out = master.resize((target_px, target_px), Image.LANCZOS)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    out.save(path, "PNG", optimize=True)
    return out


def main():
    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    fg_densities = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}

    legacy = make_legacy_master(1024)
    round_icon = make_round_master(1024)
    fg = make_foreground(1024)

    for d, px in densities.items():
        folder = os.path.join(RES, f"mipmap-{d}")
        save_resized(legacy, px, os.path.join(folder, "ic_launcher.png"))
        save_resized(round_icon, px, os.path.join(folder, "ic_launcher_round.png"))
    for d, px in fg_densities.items():
        folder = os.path.join(RES, f"mipmap-{d}")
        save_resized(fg, px, os.path.join(folder, "ic_launcher_foreground.png"))

    os.makedirs(os.path.dirname(PREVIEW), exist_ok=True)
    preview = legacy.resize((512, 512), Image.LANCZOS)
    # 미리보기는 어두운 바탕 위에 올린 모습 그대로 (투명 모서리 유지)
    preview.save(PREVIEW, "PNG", optimize=True)
    print("saved", PREVIEW)


if __name__ == "__main__":
    main()
