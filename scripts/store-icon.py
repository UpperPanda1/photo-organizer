# Renders the adaptive launcher icon (app/src/main/res) as F-Droid's 512x512 store icon.
# Usage: python3 scripts/store-icon.py fastlane/metadata/android/en-US/images/icon.png   (needs Pillow)
# The shapes and colours are copied from drawable/ic_launcher_foreground.xml and values/colors.xml: change them
# here too when the launcher icon changes. Corners rounded at 22.5 %, like a rounded-square launcher.
import sys
from PIL import Image, ImageDraw
OUT, S = sys.argv[1], 4          # supersampling
N = 512 * S
k = N / 72.0                     # the visible 72 dp of the 108 dp layer fill the icon
def p(x, y): return ((x - 18) * k, (y - 18) * k)
BG, FG = (0xB8, 0xF3, 0x97, 255), (0x04, 0x21, 0x00)
def rect(d, x0, y0, x1, y1, r, fill):
    a, b = p(x0, y0), p(x1, y1)
    d.rounded_rectangle([a, b], radius=r * k, fill=fill)
img = Image.new("RGBA", (N, N), BG)
back = Image.new("RGBA", (N, N), (0, 0, 0, 0))
rect(ImageDraw.Draw(back), 35, 34, 73, 74, 4, FG + (round(0.45 * 255),))
back = back.rotate(14, resample=Image.BICUBIC, center=p(54, 54))   # android:rotation="-14"
img = Image.alpha_composite(img, back)
d = ImageDraw.Draw(img)
rect(d, 37, 35, 75, 75, 4, FG + (255,))
d.polygon([p(42, 68), p(51, 56), p(57, 63), p(62, 57), p(70, 68)], fill=BG)
cx, cy = p(64, 46); r = 3.5 * k
d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=BG)
mask = Image.new("L", (N, N), 0)
ImageDraw.Draw(mask).rounded_rectangle([0, 0, N - 1, N - 1], radius=round(N * 0.225), fill=255)
img.putalpha(mask)
img.resize((512, 512), Image.LANCZOS).save(OUT, optimize=True)
