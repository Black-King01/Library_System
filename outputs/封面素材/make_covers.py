# -*- coding: utf-8 -*-
"""批量生成 30 张教材风封面：600x800 JPEG，文件名 = md5(32hex).jpg"""
import hashlib
import json
import os

from PIL import Image, ImageDraw, ImageFont

OUT = os.environ.get("COVERS_OUT") or os.path.join(
    os.path.dirname(os.path.abspath(__file__)), "covers"
)
FONT_DIR = r"C:\Windows\Fonts"
F_BOLD = os.path.join(FONT_DIR, "msyhbd.ttc")
F_BODY = os.path.join(FONT_DIR, "msyh.ttc")
W, H = 600, 800

CATS = {
    "Java与Web开发": "#B03A2E",
    "数据库与数据管理": "#1F6FB2",
    "算法与数据结构": "#2E7D6B",
    "计算机网络": "#34495E",
    "操作系统与Linux": "#6C3483",
    "前端与交互设计": "#CB6125",
    "Python与人工智能": "#137A63",
    "软件工程": "#96622F",
    "数学与统计": "#1F618D",
    "物理与天文": "#2C3E50",
    "化学与材料": "#7D6608",
    "生命与环境": "#1E6F42",
    "中国文学": "#8E3B46",
    "世界文学": "#5B3A8E",
    "历史与文化": "#7B4B23",
    "哲学与心理": "#4A4A8A",
    "经济与金融": "#146B4F",
    "管理与公共服务": "#2E5A87",
    "外语学习": "#A1461F",
    "艺术与体育": "#A33E6B",
    "综合科普": "#3E5B57",
}

BOOKS = [
    (1, "Java语言基础", "陈可欣", "Java与Web开发"),
    (6, "HTML与CSS基础", "王可欣", "Java与Web开发"),
    (23, "Java Web程序设计", "宋可欣", "Java与Web开发"),
    (45, "Servlet与JSP实战", "高泽宇", "Java与Web开发"),
    (2, "关系数据库基础", "林可欣", "数据库与数据管理"),
    (46, "SQL查询与优化", "梁泽宇", "数据库与数据管理"),
    (68, "数据库设计方法", "吴语彤", "数据库与数据管理"),
    (3, "数据结构基础", "黄可欣", "算法与数据结构"),
    (47, "图论算法入门", "何泽宇", "算法与数据结构"),
    (91, "动态规划方法", "陈佳宁", "算法与数据结构"),
    (4, "计算机网络基础", "张可欣", "计算机网络"),
    (48, "网络编程实践", "郭泽宇", "计算机网络"),
    (70, "网络安全基础", "周语彤", "计算机网络"),
    (49, "Shell脚本编程", "马泽宇", "操作系统与Linux"),
    (50, "响应式页面设计", "罗泽宇", "前端与交互设计"),
    (29, "机器学习基础", "曹可欣", "Python与人工智能"),
    (8, "软件工程导论", "吴可欣", "软件工程"),
    (9, "高等数学基础", "赵可欣", "数学与统计"),
    (10, "大学物理导论", "周可欣", "物理与天文"),
    (11, "普通化学", "徐可欣", "化学与材料"),
    (12, "普通生物学", "孙可欣", "生命与环境"),
    (13, "中国文学导读", "胡可欣", "中国文学"),
    (14, "世界文学概论", "朱可欣", "世界文学"),
    (15, "中国通史读本", "高可欣", "历史与文化"),
    (16, "哲学导论", "梁可欣", "哲学与心理"),
    (17, "经济学原理", "何可欣", "经济与金融"),
    (18, "管理学基础", "郭可欣", "管理与公共服务"),
    (19, "大学英语阅读", "马可欣", "外语学习"),
    (20, "艺术概论", "罗可欣", "艺术与体育"),
    (43, "技术与社会", "胡泽宇", "综合科普"),
]


def hex2rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def shade(rgb, factor):
    if factor >= 0:
        return tuple(int(c + (255 - c) * factor) for c in rgb)
    return tuple(int(c * (1 + factor)) for c in rgb)


def gradient(base):
    top, bottom = shade(base, -0.52), shade(base, 0.06)
    img = Image.new("RGB", (W, H), top)
    d = ImageDraw.Draw(img)
    for y in range(H):
        t = y / (H - 1)
        d.line([(0, y), (W, y)], fill=tuple(
            int(top[i] + (bottom[i] - top[i]) * t) for i in range(3)))
    return img


def wrap(text, font, max_width, draw):
    lines, cur = [], ""
    for ch in text:
        trial = cur + ch
        if draw.textlength(trial, font=font) <= max_width or not cur:
            cur = trial
        else:
            lines.append(cur)
            cur = ch
    if cur:
        lines.append(cur)
    return lines


def fit_title(title, draw, max_width=480):
    for size in range(62, 39, -2):
        font = ImageFont.truetype(F_BOLD, size)
        if draw.textlength(title, font=font) <= max_width:
            return font, [title], size
    for size in range(58, 33, -2):
        font = ImageFont.truetype(F_BOLD, size)
        lines = wrap(title, font, max_width, draw)
        if len(lines) == 2 and len(lines[1]) >= 3:
            return font, lines, size
    font = ImageFont.truetype(F_BOLD, 34)
    return font, wrap(title, font, max_width, draw), 34


def build(book, display=None, display_author=None):
    bid, title, author, cat = book
    shown_title = display or title
    shown_author = display_author or author
    base = hex2rgb(CATS[cat])
    img = gradient(base)
    overlay = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)

    d.ellipse([W - 300, H - 340, W + 160, H + 120], outline=(255, 255, 255, 26), width=2)
    d.ellipse([W - 240, H - 280, W + 100, H + 60], outline=(255, 255, 255, 20), width=2)
    for i in range(5):
        y = 150 + i * 26
        d.line([(W - 210 + i * 12, 40), (W - 60 + i * 12, 40)], fill=(255, 255, 255, 18), width=1)

    label_font = ImageFont.truetype(F_BODY, 21)
    label = cat
    lw = d.textlength(label, font=label_font)
    d.rounded_rectangle([48, 82, 48 + lw + 34, 82 + 46], radius=23, fill=(255, 255, 255, 30))
    d.text((48 + 17, 82 + 23), label, font=label_font, fill=(255, 255, 255, 235), anchor="lm")
    d.rectangle([0, 0, 14, H], fill=(0, 0, 0, 38))
    d.line([48, 168, 168, 168], fill=(255, 255, 255, 130), width=2)

    font, lines, size = fit_title(shown_title, d)
    lh = int(size * 1.42)
    block_h = lh * len(lines)
    top = 262 + (240 - block_h) // 2
    for idx, line in enumerate(lines):
        d.text((W // 2, top + idx * lh + lh // 2), line, font=font,
               fill=(255, 255, 255, 255), anchor="mm")

    d.line([W // 2 - 40, top + block_h + 30, W // 2 + 40, top + block_h + 30],
           fill=(255, 255, 255, 150), width=2)

    a_font = ImageFont.truetype(F_BODY, 26)
    d.text((W // 2, top + block_h + 72), "著 / " + shown_author, font=a_font,
           fill=(255, 255, 255, 225), anchor="mm")

    f_font = ImageFont.truetype(F_BODY, 19)
    d.text((W // 2, H - 74), "馆藏 · 图书借阅管理系统", font=f_font,
           fill=(255, 255, 255, 165), anchor="mm")

    img = Image.alpha_composite(img.convert("RGBA"), overlay).convert("RGB")
    name = hashlib.md5(f"{bid}:{title}".encode("utf-8")).hexdigest() + ".jpg"
    path = os.path.join(OUT, name)
    img.save(path, "JPEG", quality=86, optimize=True)
    return {"id": bid, "title": title, "author": author, "category": cat,
            "cover_name": name, "bytes": os.path.getsize(path)}


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    rows = [build(b) for b in BOOKS]
    with open(os.path.join(os.path.dirname(os.path.abspath(__file__)),
                           "covers-manifest.json"), "w", encoding="utf-8") as f:
        json.dump(rows, f, ensure_ascii=False, indent=2)
    big = [r for r in rows if r["bytes"] > 2 * 1024 * 1024]
    print(f"生成 {len(rows)} 张，最大 {max(r['bytes'] for r in rows) / 1024:.1f} KB，超 2MB 的 {len(big)} 张")
    for r in rows[:3]:
        print(r["id"], r["title"], r["cover_name"], f"{r['bytes'] / 1024:.0f}KB")
