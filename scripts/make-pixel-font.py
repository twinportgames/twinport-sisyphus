"""Builds the app's UI font from the bitmap glyphs in the vendored PuzzleScript engine (MIT, increpare).

Run from the repo root:
    uvx --with fonttools python -I scripts/make-pixel-font.py

Each glyph is 5 x 12 font pixels; one font pixel is 100 units, so the em (1200 units) is 12 font pixels. Text is crisp
when its size in px is a whole multiple of 12 and anti-aliasing is off.
"""
import re
import sys
from pathlib import Path

from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / 'puzzlescript/src/main/assets/puzzlescript/player_template.html'
OUT = ROOT / 'core/src/main/assets/fonts/puzzlescript-pixel.ttf'
PX, ROWS, ADVANCE, BASE_ROW = 100, 12, 6, 10  # rows 0-9 sit above the baseline, rows 10-11 below

src = SRC.read_text(encoding='utf-8')
start = src.index('let font = {')
body = src[start:src.index('};', start)]
glyphs = {}
for m in re.finditer(r"""(['"])(\\.|.)\1\s*:\s*`([01\s]*)`""", body):
    key = m.group(2)
    key = key[1:] if key.startswith('\\') else key
    rows = [r.strip() for r in m.group(3).strip('\n').split('\n')]
    if len(rows) == ROWS - 1:
        rows = ['0' * 5] + rows
    glyphs[key] = rows
if len(glyphs) < 95:
    sys.exit(f'only {len(glyphs)} glyphs found; has the engine changed?')


def draw(rows):
    pen = TTGlyphPen(None)
    for r, row in enumerate(rows):
        top = (BASE_ROW - r) * PX
        c = 0
        while c < len(row):  # merge each row's runs into one rectangle
            if row[c] != '1':
                c += 1
                continue
            e = c
            while e < len(row) and row[e] == '1':
                e += 1
            x0, x1, y0, y1 = c * PX, e * PX, top - PX, top
            pen.moveTo((x0, y0)); pen.lineTo((x0, y1)); pen.lineTo((x1, y1)); pen.lineTo((x1, y0)); pen.closePath()
            c = e
    return pen.glyph()


order = ['.notdef', 'space']
cmap = {32: 'space'}
outlines = {'.notdef': draw(['11111'] + ['10001'] * 9 + ['11111', '00000']), 'space': TTGlyphPen(None).glyph()}
for ch, rows in sorted(glyphs.items(), key=lambda kv: ord(kv[0])):
    if ch == ' ':
        continue
    name = f'uni{ord(ch):04X}'
    order.append(name)
    cmap[ord(ch)] = name
    outlines[name] = draw(rows)

fb = FontBuilder(ROWS * PX, isTTF=True)
fb.setupGlyphOrder(order)
fb.setupCharacterMap(cmap)
fb.setupGlyf(outlines)
fb.setupHorizontalMetrics({n: (ADVANCE * PX, outlines[n].xMin if hasattr(outlines[n], 'xMin') else 0) for n in order})
fb.setupHorizontalHeader(ascent=BASE_ROW * PX, descent=-(ROWS - BASE_ROW) * PX)
fb.setupOS2(sTypoAscender=BASE_ROW * PX, sTypoDescender=-(ROWS - BASE_ROW) * PX, sTypoLineGap=0,
            usWinAscent=BASE_ROW * PX, usWinDescent=(ROWS - BASE_ROW) * PX, sCapHeight=7 * PX, sxHeight=5 * PX)
fb.setupNameTable({'familyName': 'Twinport PuzzleScript Pixel', 'styleName': 'Regular',
                   'copyright': 'Glyphs from PuzzleScript by Stephen Lavelle (increpare), MIT licence'})
fb.setupPost()
OUT.parent.mkdir(parents=True, exist_ok=True)
fb.save(str(OUT))
print(f'{len(order) - 2} glyphs -> {OUT.relative_to(ROOT)}')
