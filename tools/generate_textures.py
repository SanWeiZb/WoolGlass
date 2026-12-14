"""生成 WoolGlass 的 16 张原创玻璃羊毛贴图和预览图。

贴图不是从游戏文件里提取的：全部由本脚本按 16 色表程序化绘制（16x16 像素画）。
用法：
    python tools/generate_textures.py

依赖 Pillow。运行后会覆盖 src/main/resources 里的贴图和 docs/preview.png。
"""
import os

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX_DIR = os.path.join(
    ROOT, "src", "main", "resources", "assets", "woolglass", "textures", "blocks"
)
PREVIEW = os.path.join(ROOT, "docs", "preview.png")

# 1.8.9 的 16 种羊毛颜色（silver 即新版 light_gray）
COLORS = [
    ("white", "FFFFFF"),
    ("orange", "D87F33"),
    ("magenta", "B24CD8"),
    ("light_blue", "6699D8"),
    ("yellow", "E5E533"),
    ("lime", "7FCC19"),
    ("pink", "F27FA5"),
    ("gray", "4C4C4C"),
    ("light_gray", "999999"),
    ("cyan", "4C7F99"),
    ("purple", "7F3FB2"),
    ("blue", "334CB2"),
    ("brown", "664C33"),
    ("green", "667F33"),
    ("red", "993333"),
    ("black", "191919"),
]

SIZE = 16
BORDER_ALPHA = 168
INNER_ALPHA = 126
FILL_ALPHA = 100
SHINE_ALPHA = 160
SPARK_ALPHA = 150

# 左上角一条斜向高光，右下角两格反光（坐标均为 0..15）
SHINE = {(3, 1), (4, 2), (5, 3)}
SPARK = {(11, 12), (12, 11)}


def rgb(hex_color):
    return tuple(int(hex_color[i:i + 2], 16) for i in (0, 2, 4))


def build_texture(hex_color):
    r, g, b = rgb(hex_color)
    im = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    px = im.load()

    for y in range(SIZE):
        for x in range(SIZE):
            edge = x in (0, SIZE - 1) or y in (0, SIZE - 1)
            inner = (not edge) and (x in (1, SIZE - 2) or y in (1, SIZE - 2))

            if (x, y) in SHINE or (x, y) in SPARK:
                alpha = SHINE_ALPHA if (x, y) in SHINE else SPARK_ALPHA
                # 高光更亮一点，像玻璃反光
                rr = min(255, r + 70)
                gg = min(255, g + 70)
                bb = min(255, b + 70)
                px[x, y] = (rr, gg, bb, alpha)
            elif edge:
                px[x, y] = (r, g, b, BORDER_ALPHA)
            elif inner:
                px[x, y] = (r, g, b, INNER_ALPHA)
            else:
                px[x, y] = (r, g, b, FILL_ALPHA)
    return im


def checker(size, cell=8, a=(34, 34, 40, 255), b=(45, 45, 53, 255)):
    im = Image.new("RGBA", (size, size), a)
    d = ImageDraw.Draw(im)
    for y in range(0, size, cell):
        for x in range(0, size, cell):
            if (x // cell + y // cell) % 2:
                d.rectangle([x, y, x + cell - 1, y + cell - 1], fill=b)
    return im


def build_preview(textures):
    cell = 128
    gap = 20
    margin = 28
    label_h = 28
    cols = 8
    rows = 2
    width = margin * 2 + cols * cell + (cols - 1) * gap
    height = margin * 2 + rows * (cell + label_h) + (rows - 1) * gap

    bg = (20, 20, 25, 255)
    im = Image.new("RGBA", (width, height), bg)
    d = ImageDraw.Draw(im)

    def font(size):
        for name in ("segoeui.ttf", "arial.ttf"):
            p = os.path.join(r"C:\Windows\Fonts", name)
            if os.path.exists(p):
                return ImageFont.truetype(p, size)
        return ImageFont.load_default()

    f = font(15)
    for i, (name, _) in enumerate(COLORS):
        r, c = divmod(i, cols)
        x = margin + c * (cell + gap)
        y = margin + r * (cell + label_h + gap)
        tile = checker(cell).copy()
        tex = textures[i].resize((cell, cell), Image.NEAREST)
        tile.alpha_composite(tex)
        im.alpha_composite(tile, (x, y))
        d.text((x + 2, y + cell + 6), name, font=f, fill=(228, 228, 234, 255))

    im.convert("RGB").save(PREVIEW)


def main():
    os.makedirs(TEX_DIR, exist_ok=True)
    os.makedirs(os.path.dirname(PREVIEW), exist_ok=True)
    textures = []
    for name, hex_color in COLORS:
        im = build_texture(hex_color)
        im.save(os.path.join(TEX_DIR, name + "_glass_wool.png"))
        textures.append(im)
        print("wrote", name + "_glass_wool.png")
    build_preview(textures)
    print("wrote docs/preview.png")


if __name__ == "__main__":
    main()
