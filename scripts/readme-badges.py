#!/usr/bin/env python3
"""Writes the README's badges (artwork/readme/*-light.svg and *-dark.svg). Development tool, not part of the app.

    python3 scripts/readme-badges.py [--apk-mb 2.6]      (needs fontTools: pip install fonttools)

Shapes, sizes and text positions are those of the owner's LLM Central badges (whose design follows the Flow app's):
  * "Get it on …" pills: 60 tall, fully round; the store's logo on Material 3's 9-lobed "cookie"; "Get it on" small,
    the store's name big.
  * Info chips: two joined segments, 32 tall: round outer ends, 5-unit inner corners, 3 apart.
Colours are this app's own fixed green Material scheme (core/designsystem/.../theme/FallbackColors.kt), so the
badges match the app. Text is Inter (OFL), turned into outlines, because GitHub shows README SVGs as images that
cannot load fonts. Minimum Android and the version come from gradle/libs.versions.toml; the APK size from
--apk-mb, else the last release build.
"""
import argparse, math, os, re, sys
from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "artwork", "readme")
FONTS = "/usr/share/fonts/opentype/inter"

# Simple Icons (CC0): GitHub, F-Droid, Obtainium, Android. Material icons (Apache-2.0, 24 x 24): tag, download, balance.
ICONS = {
    'github': 'M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04-3.338.724-4.042-1.61-4.042-1.61C4.422 18.07 3.633 17.7 3.633 17.7c-1.087-.744.084-.729.084-.729 1.205.084 1.838 1.236 1.838 1.236 1.07 1.835 2.809 1.305 3.495.998.108-.776.417-1.305.76-1.605-2.665-.3-5.466-1.332-5.466-5.93 0-1.31.465-2.38 1.235-3.22-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.91 1.23 3.22 0 4.61-2.805 5.625-5.475 5.92.42.36.81 1.096.81 2.22 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.565 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12',
    'fdroid': 'M20.472,10.081H3.528c-0.877,0-1.589,0.711-1.589,1.589v10.59c0,0.877,0.711,1.589,1.589,1.589h16.944 c0.877,0,1.589-0.711,1.589-1.589V11.67C22.061,10.792,21.349,10.081,20.472,10.081z M12,22.525c-3.066,0-5.56-2.494-5.56-5.56 s2.494-5.56,5.56-5.56c3.066,0,5.56,2.494,5.56,5.56S15.066,22.525,12,22.525z M12,12.411c-2.511,0-4.554,2.043-4.554,4.554 S9.489,21.519,12,21.519s4.554-2.043,4.554-4.554S14.511,12.411,12,12.411z M12,20.274c-1.563,0-2.881-1.103-3.221-2.568h1.67 c0.275,0.581,0.859,0.979,1.551,0.979c0.96,0,1.721-0.761,1.721-1.721c0-0.96-0.761-1.721-1.721-1.721 c-0.649,0-1.2,0.352-1.493,0.874H8.805c0.378-1.412,1.669-2.462,3.195-2.462c1.818,0,3.309,1.491,3.309,3.309 C15.309,18.783,13.818,20.274,12,20.274z M23.849,0.396c-0.001,0.001-0.002,0.002-0.002,0.003 c-0.002-0.002-0.004-0.003-0.006-0.005c0.001-0.001,0.002-0.003,0.004-0.004c-0.116-0.137-0.279-0.231-0.519-0.238 c-0.202,0.005-0.391,0.097-0.512,0.259l-1.818,2.353c-0.164-0.058-0.339-0.095-0.523-0.095H3.528c-0.184,0-0.358,0.038-0.523,0.095 L1.187,0.41c-0.121-0.162-0.31-0.253-0.512-0.259c-0.24,0.006-0.403,0.1-0.519,0.238c0.001,0.001,0.002,0.003,0.004,0.004 C0.157,0.395,0.155,0.397,0.153,0.399C0.153,0.398,0.152,0.397,0.151,0.396C0.085,0.474-0.146,0.822,0.139,1.22l1.909,2.471 C1.981,3.867,1.94,4.057,1.94,4.257v3.707c0,0.877,0.711,1.589,1.589,1.589h16.944c0.877,0,1.589-0.711,1.589-1.589V4.257 c0-0.2-0.041-0.39-0.109-0.566l1.909-2.471C24.146,0.822,23.915,0.474,23.849,0.396z M6.904,8.228c-0.987,0-1.787-0.8-1.787-1.787 s0.8-1.787,1.787-1.787s1.787,0.8,1.787,1.787S7.891,8.228,6.904,8.228z M17.229,8.228c-0.987,0-1.787-0.8-1.787-1.787 s0.8-1.787,1.787-1.787c0.987,0,1.787,0.8,1.787,1.787S18.216,8.228,17.229,8.228z',
    'obtainium': 'M16.85.97c-.269.004-.77.17-2.751.899-.668.245-1.291.48-1.758.658a40 40 0 0 0-.737.292 1 1 0 0 0-.083.04.526.526 0 0 0-.218.6c.026.092.143.429.308.89a262 262 0 0 0 1.383 3.781q.081.211.104.259a.6.6 0 0 0 .168.226c.07.05.162.07.288.06.252-.02.656-.154 1.395-.415.745-.263 1.112-.394 1.31-.44a.4.4 0 0 1 .188-.018c.037.01.062.03.103.063.058.048.082.073.09.11a.6.6 0 0 1-.031.206c-.03.121-.198.582-.43 1.197a192 192 0 0 1-1.663 4.227 41 41 0 0 1-.38.897l-.028.058-.014.023-.08.09a.14.14 0 0 1-.077.041c-.063.013-.175-.012-.4-.113-.45-.202-1.349-.702-3.246-1.75-.68-.373-1.31-.727-1.782-.996a41 41 0 0 1-.74-.433l-.073-.05c-.086-.079-.117-.163-.104-.243s.074-.16.185-.224c.044-.026.217-.1.451-.193.234-.092.53-.205.835-.315s.599-.222.829-.312l.289-.117q.113-.048.153-.07a.5.5 0 0 0 .191-.172.45.45 0 0 0 .044-.278c-.023-.238-.147-.604-.385-1.247-.207-.56-.583-1.588-.836-2.283-.126-.347-.253-.69-.357-.962a11 11 0 0 0-.216-.542.65.65 0 0 0-.266-.303.5.5 0 0 0-.369-.042q-.053.013-.278.092A280 280 0 0 0 3.371 5.8q-.108.041-.176.069-.065.025-.086.036c-.206.107-.41.354-.537.644-.03.067-.191.482-.433 1.104s-.562 1.45-.902 2.333a131 131 0 0 0-.943 2.501q-.15.418-.222.648a1.3 1.3 0 0 0-.072.297c0 .157.04.279.196.416s.423.296.886.55c.407.225 2.627 1.455 4.932 2.735 8.284 4.598 10.051 5.577 10.356 5.738l.043.023v-.008c.16.082.29.138.397.143.118.005.215-.04.315-.128a.2.2 0 0 0 .036-.048q.02-.035.048-.093.057-.116.154-.345c.13-.307.32-.777.589-1.456a903 903 0 0 0 2.687-6.944c.924-2.405 1.763-4.61 2.372-6.224a272 272 0 0 0 .919-2.474q.034-.097.05-.15.01-.027.014-.044c.003-.011.006-.015.006-.028 0-.123-.061-.248-.174-.37a2 2 0 0 0-.488-.362C20.29 2.678 18.755 1.83 17.94 1.401a8 8 0 0 0-.784-.376.7.7 0 0 0-.306-.055',
    'android': 'M18.4395 5.5586c-.675 1.1664-1.352 2.3318-2.0274 3.498-.0366-.0155-.0742-.0286-.1113-.043-1.8249-.6957-3.484-.8-4.42-.787-1.8551.0185-3.3544.4643-4.2597.8203-.084-.1494-1.7526-3.021-2.0215-3.4864a1.1451 1.1451 0 0 0-.1406-.1914c-.3312-.364-.9054-.4859-1.379-.203-.475.282-.7136.9361-.3886 1.5019 1.9466 3.3696-.0966-.2158 1.9473 3.3593.0172.031-.4946.2642-1.3926 1.0177C2.8987 12.176.452 14.772 0 18.9902h24c-.119-1.1108-.3686-2.099-.7461-3.0683-.7438-1.9118-1.8435-3.2928-2.7402-4.1836a12.1048 12.1048 0 0 0-2.1309-1.6875c.6594-1.122 1.312-2.2559 1.9649-3.3848.2077-.3615.1886-.7956-.0079-1.1191a1.1001 1.1001 0 0 0-.8515-.5332c-.5225-.0536-.9392.3128-1.0488.5449zm-.0391 8.461c.3944.5926.324 1.3306-.1563 1.6503-.4799.3197-1.188.0985-1.582-.4941-.3944-.5927-.324-1.3307.1563-1.6504.4727-.315 1.1812-.1086 1.582.4941zM7.207 13.5273c.4803.3197.5506 1.0577.1563 1.6504-.394.5926-1.1038.8138-1.584.4941-.48-.3197-.5503-1.0577-.1563-1.6504.4008-.6021 1.1087-.8106 1.584-.4941z',
    'tag': 'm21.41 11.58-9-9C12.05 2.22 11.55 2 11 2H4c-1.1 0-2 .9-2 2v7c0 .55.22 1.05.59 1.42l9 9c.36.36.86.58 1.41.58.55 0 1.05-.22 1.41-.59l7-7c.37-.36.59-.86.59-1.41 0-.55-.23-1.06-.59-1.42zM5.5 7C4.67 7 4 6.33 4 5.5S4.67 4 5.5 4 7 4.67 7 5.5 6.33 7 5.5 7z',
    'download': 'M5,20h14v-2H5V20z M19,9h-4V3H9v6H5l7,7L19,9z',
    'balance': 'M13,7.83c0.85-0.3,1.53-0.98,1.83-1.83H18l-3,7c0,1.66,1.57,3,3.5,3s3.5-1.34,3.5-3l-3-7h2V4h-6.17 C14.42,2.83,13.31,2,12,2S9.58,2.83,9.17,4L3,4v2h2l-3,7c0,1.66,1.57,3,3.5,3S9,14.66,9,13L6,6h3.17c0.3,0.85,0.98,1.53,1.83,1.83 V19H2v2h20v-2h-9V7.83z M20.37,13h-3.74l1.87-4.36L20.37,13z M7.37,13H3.63L5.5,8.64L7.37,13z M12,6c-0.55,0-1-0.45-1-1 c0-0.55,0.45-1,1-1s1,0.45,1,1C13,5.55,12.55,6,12,6z',
}

# Parts of each badge -> colours of the app's fixed scheme (FallbackColors.kt), light and dark.
COLOURS = {
    "light": dict(pill="#EBEBE4", cookie="#386A20", cookieIcon="#FFFFFF", small="#44483E", big="#1A1C18",
                  labelBg="#386A20", label="#FFFFFF", valueBg="#D9E7CB", value="#131F0D"),
    "dark": dict(pill="#292B26", cookie="#9DD67D", cookieIcon="#0B3900", small="#C4C8BA", big="#E3E3DC",
                 labelBg="#9DD67D", label="#0B3900", valueBg="#3E4A35", value="#D9E7CB"),
}
ANDROID = {24: "7.0", 25: "7.1", 26: "8.0", 27: "8.1", 28: "9", 29: "10", 30: "11", 31: "12", 33: "13", 34: "14"}


def catalog(key):
    text = open(os.path.join(ROOT, "gradle", "libs.versions.toml"), encoding="utf-8").read()
    m = re.search(r'^' + re.escape(key) + r'\s*=\s*"([^"]+)"', text, re.M)
    if not m:
        sys.exit(key + " not found in gradle/libs.versions.toml")
    return m.group(1)


class Font:
    def __init__(self, file):
        self.tt = TTFont(os.path.join(FONTS, file))
        self.glyphs = self.tt.getGlyphSet()
        self.cmap = self.tt.getBestCmap()
        self.upm = self.tt["head"].unitsPerEm

    def names(self, s):
        return [self.cmap[ord(c)] for c in s]

    def width(self, s, size):
        return sum(self.glyphs[g].width for g in self.names(s)) * size / self.upm

    def ink_height(self, s):
        top, bottom = -1e9, 1e9
        for g in self.names(s):
            pen = BoundsPen(self.glyphs)
            self.glyphs[g].draw(pen)
            if pen.bounds:
                bottom, top = min(bottom, pen.bounds[1]), max(top, pen.bounds[3])
        return (top - bottom) / self.upm

    def path(self, s, size, x, baseline, fill):
        pen = SVGPathPen(self.glyphs, ntos=lambda v: ("%.2f" % v).rstrip("0").rstrip("."))
        k = size / self.upm
        for g in self.names(s):
            self.glyphs[g].draw(TransformPen(pen, (k, 0, 0, -k, x, baseline)))
            x += self.glyphs[g].width * k
        return '<path fill="%s" d="%s"/>' % (fill, pen.getCommands())


MEDIUM, BOLD = Font("Inter-Medium.otf"), Font("Inter-Bold.otf")
r1 = lambda n: ("%.1f" % n).rstrip("0").rstrip(".")
r2 = lambda n: ("%.2f" % n).rstrip("0").rstrip(".")


def icon(d, x, y, size, fill):
    return '<path fill="%s" transform="translate(%s %s) scale(%s)" d="%s"/>' % (fill, r1(x), r1(y), size / 24, d)


def cookie(cx, cy, R, A, fill):
    """Material 3's 9-lobed cookie: r(t) = R + A cos(9t), as a smooth curve (Catmull-Rom through 90 points)."""
    n = 90
    pts = [(cx + (R + A * math.cos(9 * t)) * math.cos(t), cy + (R + A * math.cos(9 * t)) * math.sin(t))
           for t in (2 * math.pi * i / n for i in range(n))]
    p = lambda i: pts[i % n]
    d = "M%s %s" % (r2(pts[0][0]), r2(pts[0][1]))
    for i in range(n):
        p0, p1, p2, p3 = p(i - 1), p(i), p(i + 1), p(i + 2)
        d += "C%s %s %s %s %s %s" % (r2(p1[0] + (p2[0] - p0[0]) / 6), r2(p1[1] + (p2[1] - p0[1]) / 6),
                                     r2(p2[0] - (p3[0] - p1[0]) / 6), r2(p2[1] - (p3[1] - p1[1]) / 6),
                                     r2(p2[0]), r2(p2[1]))
    return '<path fill="%s" d="%sZ"/>' % (fill, d)


def segment(x, w, h, left, right, fill):
    return ('<path fill="%s" d="M%s 0H%sA%s %s 0 0 1 %s %sV%sA%s %s 0 0 1 %s %sH%sA%s %s 0 0 1 %s %sV%sA%s %s 0 0 1 %s 0Z"/>'
            % (fill, r1(x + left), r1(x + w - right), right, right, r1(x + w), right, h - right, right, right,
               r1(x + w - right), h, r1(x + left), left, left, r1(x), h - left, left, left, left, r1(x + left)))


def svg(w, h, label, body):
    return ('<svg xmlns="http://www.w3.org/2000/svg" width="%s" height="%s" viewBox="0 0 %s %s" role="img" '
            'aria-label="%s"><title>%s</title>%s</svg>\n' % (r1(w), h, r1(w), h, label, label, body))


PILL_SMALL = 9.8 / MEDIUM.ink_height("Get it on")   # ink heights and baselines as measured on the original badges
PILL_BIG = 16.6 / BOLD.ink_height("GitHub")
CHIP_TEXT = 10.6 / MEDIUM.ink_height("Android")


def pill(small, big, d, c):
    h, text_x = 60, 64.7
    w = text_x + max(MEDIUM.width(small, PILL_SMALL), BOLD.width(big, PILL_BIG)) + 26.7
    return svg(w, h, small + " " + big,
               '<rect width="%s" height="%s" rx="%s" fill="%s"/>' % (r1(w), h, h // 2, c["pill"])
               + cookie(30, 30, 20.48, 1.57, c["cookie"]) + icon(d, 19, 19, 22, c["cookieIcon"])
               + MEDIUM.path(small, PILL_SMALL, text_x, 25.7, c["small"])
               + BOLD.path(big, PILL_BIG, text_x, 46.4, c["big"]))


def chip(label, value, d, c):
    h, size, inner, split, baseline = 32, 18, 5, 3, 21.2
    left_w = 34.5 + MEDIUM.width(label, CHIP_TEXT) + 13
    right_w = 12.4 + BOLD.width(value, CHIP_TEXT) + 14.7
    return svg(left_w + split + right_w, h, label + ": " + value,
               segment(0, left_w, h, h // 2, inner, c["labelBg"]) + icon(d, 10, (h - size) / 2, size, c["label"])
               + MEDIUM.path(label, CHIP_TEXT, 34.5, baseline, c["label"])
               + segment(left_w + split, right_w, h, inner, h // 2, c["valueBg"])
               + BOLD.path(value, CHIP_TEXT, left_w + split + 12.4, baseline, c["value"]))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--apk-mb", type=float, help="APK size in MB; default: the last release build, rounded up")
    args = ap.parse_args()
    min_sdk, version = int(catalog("android-minSdk")), catalog("app-versionName")
    if min_sdk not in ANDROID:
        sys.exit("Add minSdk %d to the ANDROID table" % min_sdk)
    apk = os.path.join(ROOT, "app/build/outputs/apk/release/app-release-unsigned.apk")
    mb = args.apk_mb or (math.ceil(os.path.getsize(apk) / 1e5) / 10 if os.path.exists(apk) else None)
    if not mb:
        sys.exit("No release APK: run ./gradlew :app:assembleRelease first, or pass --apk-mb")
    pills = [("get-github", "Get it on", "GitHub", "github"), ("get-fdroid", "Get it on", "F-Droid", "fdroid"),
             ("get-obtainium", "Get it on", "Obtainium", "obtainium")]
    chips = [("chip-android", "Android", ANDROID[min_sdk] + "+", "android"),
             ("chip-release", "Release", "v" + version, "tag"),
             ("chip-apk", "APK", "~%s MB" % r1(mb), "download"),
             ("chip-license", "License", "GPL-3.0", "balance")]
    os.makedirs(OUT, exist_ok=True)
    for mode, c in COLOURS.items():
        for f, small, big, i in pills:
            open(os.path.join(OUT, "%s-%s.svg" % (f, mode)), "w").write(pill(small, big, ICONS[i], c))
        for f, label, value, i in chips:
            open(os.path.join(OUT, "%s-%s.svg" % (f, mode)), "w").write(chip(label, value, ICONS[i], c))
    print("Android %s+, v%s, ~%s MB: wrote %d files to artwork/readme/"
          % (ANDROID[min_sdk], version, r1(mb), 2 * (len(pills) + len(chips))))


if __name__ == "__main__":
    main()
