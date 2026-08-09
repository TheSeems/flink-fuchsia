from fontTools.ttLib import TTFont
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import os

FONTS = "flink-fuchsia-web/frontend/node_modules/@fontsource"
os.makedirs("/tmp/ttf", exist_ok=True)

def ttf(rel, name):
    out = f"/tmp/ttf/{name}.ttf"
    if not os.path.exists(out):
        f = TTFont(f"{FONTS}/{rel}")
        f.flavor = None
        f.save(out)
    return out

display = ttf("space-grotesk/files/space-grotesk-latin-600-normal.woff2", "sg600")
body = ttf("inter/files/inter-latin-400-normal.woff2", "inter400")
body_med = ttf("inter/files/inter-latin-500-normal.woff2", "inter500")

W, H = 1280, 640
CANVAS, INK, INK2, PINK = (15, 17, 21), (232, 234, 237), (166, 173, 184), (236, 64, 122)
X, RIGHT = 470, 1220

img = Image.new("RGB", (W, H), CANVAS)
glow = Image.new("RGB", (W, H), CANVAS)
g = ImageDraw.Draw(glow)
g.ellipse((40, 120, 560, 620), fill=(70, 22, 60))
g.ellipse((120, 60, 520, 420), fill=(46, 24, 84))
img = Image.blend(img, glow.filter(ImageFilter.GaussianBlur(120)), 0.85)

logo = Image.open("docs/logo.png").convert("RGBA").resize((300, 300), Image.LANCZOS)
img.paste(logo, (100, (H - 300) // 2), logo)

def fit(path, text, size):
    """Shrink until the line clears the right margin — copy changes shouldn't overflow the card."""
    while size > 12:
        f = ImageFont.truetype(path, size)
        if X + f.getlength(text) <= RIGHT:
            return f
        size -= 1
    return ImageFont.truetype(path, 12)

d = ImageDraw.Draw(img)
d.text((X, 214), "Flink Fuchsia", font=ImageFont.truetype(display, 82), fill=INK)
sub = "The Apache Flink dashboard, reskinned and extensible"
d.text((X, 318), sub, font=fit(body, sub, 32), fill=INK2)
chips = "authorization  ·  UI plugins  ·  endpoints  ·  no fork"
d.text((X, 380), chips, font=fit(body_med, chips, 26), fill=PINK)

img.save("docs/social-preview.png", optimize=True)
print("ok")
