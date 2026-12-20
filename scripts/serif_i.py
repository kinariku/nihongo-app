"""まわるサンズ（まる）の大文字 I に、丸い端の上下の横棒を付ける（小文字 l と見分けるため）。
使い方: python3 serif_i.py 入力.ttf 出力.ttf"""
import sys
from fontTools.ttLib import TTFont
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.pens.transformPen import TransformPen

src, dst = sys.argv[1], sys.argv[2]
f = TTFont(src)
cmap = f.getBestCmap()
name = cmap[ord("I")]
glyf = f["glyf"]
old = glyf[name]
old.recalcBounds(glyf)
stem = old.xMax - old.xMin
top, bottom = old.yMax, old.yMin
bar_w = round(stem + 2 * (100 + stem * 0.15))  # 横棒の長さ
bar_t = round(stem * 0.86)          # 横棒の太さ
side = 60                           # 左右のあき
adv = bar_w + side * 2
dx = side + (bar_w - stem) / 2 - old.xMin

pen = TTGlyphPen(f.getGlyphSet())
old.draw(TransformPen(pen, (1, 0, 0, 1, dx, 0)), glyf)

def rounded_rect(p, x0, y0, x1, y1, r):
    # 時計回り（TrueType の外側の輪郭）。角は2次曲線で丸める
    p.moveTo((x0 + r, y0))
    p.lineTo((x0, y0 + 0)) if False else None
    p.qCurveTo((x0, y0), (x0, y0 + r))
    p.lineTo((x0, y1 - r))
    p.qCurveTo((x0, y1), (x0 + r, y1))
    p.lineTo((x1 - r, y1))
    p.qCurveTo((x1, y1), (x1, y1 - r))
    p.lineTo((x1, y0 + r))
    p.qCurveTo((x1, y0), (x1 - r, y0))
    p.closePath()

r = bar_t / 2
rounded_rect(pen, side, top - bar_t, side + bar_w, top, r)
rounded_rect(pen, side, bottom, side + bar_w, bottom + bar_t, r)
new = pen.glyph()
glyf[name] = new
new.recalcBounds(glyf)
f["hmtx"][name] = (adv, new.xMin)
f.save(dst)
print(dst, "stem", stem, "bar", bar_w, bar_t, "adv", adv)
