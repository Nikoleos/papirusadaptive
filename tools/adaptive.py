"""Convert flat Papirus SVG icons (192x192) into Android adaptive icon layers.

A Papirus icon is a stack: drop shadow, plate, top highlight, glyph shadow, glyph.
The plate becomes a full-bleed background (the launcher draws the shape), the
glyph becomes the foreground, and the plate's own shadow/highlight are dropped.
Artwork reaching the plate's edge goes to the background and is extended outward.
Icons without a plate are shrunk onto a plain background.
"""
import copy, io, math
import numpy as np
import resvg_py
from lxml import etree
from PIL import Image, ImageDraw
from scipy import ndimage
from scipy.spatial import ConvexHull, QhullError

CANVAS, MASK_R, UNIT = 432, 144, 288 / 160   # 108dp @xxxhdpi, 72dp visible, px per SVG unit
SVG = '{http://www.w3.org/2000/svg}'
SHAPES = {SVG + t for t in 'path rect circle ellipse polygon polyline line text use image'.split()}
SKIP = {SVG + t for t in 'defs metadata title desc style'.split()}
LIGHT, DARK = (242, 242, 242), (79, 79, 79)


def _leaves(node, out):
    for ch in node:
        if not isinstance(ch.tag, str) or ch.tag in SKIP or not ch.tag.startswith(SVG): continue
        plain = not (set(ch.attrib) & {'style', 'opacity', 'filter', 'mask', 'clip-path'}) 
        if ch.tag == SVG + 'g' and plain and len(ch): _leaves(ch, out)
        elif ch.tag in SHAPES or ch.tag == SVG + 'g': out.append(ch)


def _pick(node, keep):
    new = etree.Element(node.tag, dict(node.attrib), nsmap=node.nsmap)
    new.text = node.text
    for ch in node:
        d = ch.get('data-i') if isinstance(ch.tag, str) else None
        if d is not None and d not in keep: continue
        new.append(copy.deepcopy(ch) if d is not None or ch.tag != SVG + 'g' else _pick(ch, keep))
    return new


class Icon:
    def __init__(self, path):
        self.root = etree.parse(str(path), etree.XMLParser(resolve_entities=False, no_network=True)).getroot()
        self.leaves = []; _leaves(self.root, self.leaves)
        # pixel-art icons hold thousands of rects: number them in chunks past the first few
        step = max(1, math.ceil((len(self.leaves) - 6) / 60)); self.n = 0
        for i, e in enumerate(self.leaves):
            g = i if i < 6 else 6 + (i - 6) // step
            e.set('data-i', str(g)); self.n = g + 1
        for e in self.root.xpath('//*[local-name()="metadata" or local-name()="namedview"]'): e.getparent().remove(e)
        vb = (self.root.get('viewBox') or '0 0 192 192').replace(',', ' ').split()
        self.vb = [float(v) for v in vb]
        w = (self.root.get('width') or '192').replace('px', '')
        if not self.root.get('viewBox'): self.vb[2] = self.vb[3] = float(w)

    def render(self, idx, box=None, px=192):
        """Render the given leaves; box = (x, y, size) in 192-unit space."""
        keep = {str(i) for i in idx}
        r = _pick(self.root, keep)
        x, y, s = box or (0, 0, 192); k = self.vb[2] / 192
        r.set('viewBox', f'{self.vb[0]+x*k} {self.vb[1]+y*k} {s*k} {s*k}')
        r.set('width', str(px)); r.set('height', str(px)); r.set('overflow', 'visible')
        b = resvg_py.svg_to_bytes(svg_string=etree.tostring(r, encoding='unicode'), width=px, height=px)
        return np.asarray(Image.open(io.BytesIO(bytes(b))).convert('RGBA'))


def bbox(m):
    ys, xs = np.nonzero(m)
    return (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1) if len(xs) else None


def is_plate(m):
    b = bbox(m)
    if not b: return False
    w, h = b[2] - b[0], b[3] - b[1]
    if w < 140 or h < 126 or w / h > 1.35 or h / w > 1.35: return False
    f = ndimage.binary_fill_holes(m); a = f.sum()
    pts = np.argwhere(f ^ ndimage.binary_erosion(f))
    try: hull = ConvexHull(np.vstack([pts, pts + 1])).volume
    except QhullError: return False
    return a / hull > .965 and a / (w * h) > .765


def convert(path, plain=False):
    """-> (background: (r,g,b) | RGBA image, foreground RGBA image, kind)

    plain=True forces the "shrunk on a plain background" treatment."""
    ic = Icon(path); n = ic.n
    solo = [ic.render([i]) for i in range(n)]
    al = [s[..., 3] / 255 for s in solo]
    soft = [a.max() < .55 for a in al]
    solid = [i for i in range(n) if not soft[i]]
    if not solid: raise ValueError('nothing opaque')

    if plain: return _plain(ic, al, solo, solid)

    # plate: a single leaf, otherwise the silhouette of the first few leaves together
    base = plate = None; acc = np.zeros((192, 192), bool)
    for i in solid[:3]:
        m = al[i] > .5
        if is_plate(m) and (acc & ~m).sum() < 40: base, plate = i, m; break
        acc |= m
    if plate is None:
        acc[:] = False
        for i in solid:
            acc |= al[i] > .5
            if is_plate(acc): base, plate = solid[0], ndimage.binary_fill_holes(acc.copy()); break
    if plate is None: return _plain(ic, al, solo, solid)

    px0, py0, px1, py1 = bbox(plate); pw, ph = px1 - px0, py1 - py0; area = plate.sum()
    first = next(i for i in solid)
    keep = []
    for i in range(first, n):
        a = al[i]; b = bbox(a > .02)
        if not b: continue
        if soft[i] and i != base:
            rgb = solo[i][..., :3][a > .02].mean()
            if rgb > 200 and (a > .02).sum() < .07 * area and b[2] - b[0] > .85 * pw and b[1] <= py0 + 3: continue  # highlight
            if rgb < 60 and (a > .02).sum() > .97 * area and i < base: continue
        keep.append(i)

    ring = plate & ~ndimage.binary_erosion(plate, iterations=3)
    out = ~ndimage.binary_dilation(plate, iterations=1)
    touch = [i for i in keep if ((al[i] > .06) & ring).sum() > 10 and not (al[i] > .5)[out].sum() > 30]
    last = max(touch + [base])
    fg = [i for i in keep if i > last]; bgl = [i for i in keep if i <= last]

    cx, cy = (px0 + px1) / 2, (py0 + py1) / 2
    k = UNIT * 160 / max(pw, ph)
    corner = plate[py0 + 8:py0 + 11, px0 + 8:px0 + 11].any()    # squarish plate
    inner = np.zeros((192, 192), bool)
    for i in fg:
        if not soft[i]: inner |= al[i] > .5
    if last != base:                                           # loose detail inside the background, too
        for i in bgl:
            if i not in touch and i != base and not soft[i]: inner |= al[i] > .5
    if inner.any():
        ys, xs = np.nonzero(inner)
        r = np.hypot(xs + .5 - cx, ys + .5 - cy).max() * k
        k *= max(.7, min(1, (.86 if corner else .95) * MASK_R / r))

    size = CANVAS / k; box = (cx - size / 2, cy - size / 2, size)
    bg = ic.render(bgl, box, CANVAS)
    pm = Image.fromarray((plate * 255).astype('uint8')).transform((CANVAS, CANVAS), Image.AFFINE,
        (1 / k, 0, box[0], 0, 1 / k, box[1]), Image.BILINEAR)
    good = ndimage.binary_erosion(np.asarray(pm) > 128, iterations=4) & (bg[..., 3] > 128)
    bg = _opaque(bg)
    ix = ndimage.distance_transform_edt(~good, return_distances=False, return_indices=True)
    rgb = bg[..., :3][tuple(ix)]
    med = np.median(rgb.reshape(-1, 3), axis=0)
    if (np.abs(rgb.astype(int) - med).max(axis=2) > 3).sum() < 60: back = tuple(int(v) for v in med)
    else: back = Image.fromarray(np.dstack([rgb, np.full(rgb.shape[:2], 255, 'uint8')]), 'RGBA')
    fore = Image.fromarray(ic.render(fg, box, CANVAS), 'RGBA') if fg else Image.new('RGBA', (CANVAS, CANVAS))
    return back, fore, 'split' if last != base else 'plate'


def _opaque(px):
    white = Image.new('RGBA', (px.shape[1], px.shape[0]), 'white')
    white.alpha_composite(Image.fromarray(px, 'RGBA')); return np.asarray(white)


def _plain(ic, al, solo, solid):
    sil = np.zeros((192, 192), bool)
    for i in solid: sil |= al[i] > .5
    b = bbox(sil); cx, cy = (b[0] + b[2]) / 2, (b[1] + b[3]) / 2
    ys, xs = np.nonzero(sil); r = np.hypot(xs + .5 - cx, ys + .5 - cy).max()
    k = min(.76 * MASK_R / r, .64 * 2 * MASK_R / max(b[2] - b[0], b[3] - b[1]))
    size = CANVAS / k; box = (cx - size / 2, cy - size / 2, size)
    fore = ic.render(range(ic.n), box, CANVAS)
    flat = ic.render(range(ic.n))
    edge = ndimage.binary_erosion(sil, iterations=2) ^ ndimage.binary_erosion(sil, iterations=5)
    lum = flat[..., :3][edge] @ np.array([.299, .587, .114]) if edge.any() else np.array([0])
    if (lum > 205).mean() > .3: back = _tone(flat[sil][:, :3])
    else: back = LIGHT
    return back, Image.fromarray(fore, 'RGBA'), 'plain'


def _tone(px):
    """Dark companion colour for artwork that would vanish on a light background."""
    px = px.astype(float); sat = px.max(1) - px.min(1); c = px[sat > 70]
    if len(c) < .08 * len(px): return DARK
    m = np.median(c, axis=0); m = m * min(1, 95 / max(1, m @ np.array([.299, .587, .114])))
    return tuple(int(v) for v in m)


def compose(back, fore):
    im = Image.new('RGBA', (CANVAS, CANVAS), back) if isinstance(back, tuple) else back.copy()
    im.alpha_composite(fore); return im
