import sys, math, random
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as ndi
import os
from concurrent.futures import ProcessPoolExecutor
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from lily import head_points, STAGES, KEYS
from raster import splat, cells, GLYPHS, GI, RAMP, lift, CW, CH
from species import GARDENS
from scenes import BOUQUETS, KINDS, SCENES
from pack import pack

# Usage : gen.py <jardin> [--final] ; --final ne calcule que les fleurs ouvertes, pour juger une composition en quelques secondes.
NAME = sys.argv[1] if len(sys.argv) > 1 else 'lys'
FINAL = '--final' in sys.argv
GARDEN = GARDENS.get(NAME)
SCENE = SCENES.get(NAME)
MAKE = GARDEN['make'] if GARDEN else head_points
COLS, ROWS = 176, 220
S = COLS / 132  # les tailles ci-dessous sont celles de l'ancienne grille de 132 colonnes
W, H = COLS * CW, ROWS * CH
rnd = random.Random(5)
BASE = (0.6 * W, H + 40 * S)

FLOWERS = [
    dict(mode='red', x=0.50, y=0.22, w=560, yaw=10, pitch=32, roll=8),
    dict(mode='pink', x=0.86, y=0.33, w=430, yaw=-58, pitch=24, roll=20),
    dict(mode='white', x=0.22, y=0.36, w=360, yaw=62, pitch=30, roll=-12, th1=110),
    dict(mode='yellow', x=0.72, y=0.55, w=500, yaw=-22, pitch=26, roll=35),
    dict(mode='orange', x=0.33, y=0.60, w=450, yaw=26, pitch=36, roll=-20, th1=140),
    dict(mode='pink', x=0.93, y=0.10, w=280, yaw=-70, pitch=40, roll=5, th1=115),
    dict(mode='cream', x=0.14, y=0.14, w=400, yaw=34, pitch=30, roll=15),
    dict(mode='magenta', x=0.58, y=0.77, w=420, yaw=-10, pitch=22, roll=-8),
    dict(mode='red', x=0.10, y=0.80, w=340, yaw=42, pitch=24, roll=28, th1=138),
    dict(mode='cream', x=0.55, y=0.42, w=260, yaw=-42, pitch=46, roll=0, th1=112),
    dict(mode='white', x=0.36, y=0.05, w=220, yaw=10, pitch=40, cap=2),
    dict(mode='pink', x=0.97, y=0.50, w=200, yaw=-20, pitch=30, cap=3),
    dict(mode='orange', x=0.04, y=0.47, w=210, yaw=30, pitch=30, cap=2),
    dict(mode='yellow', x=0.70, y=0.04, w=210, yaw=-10, pitch=40, cap=4),
    dict(mode='magenta', x=0.88, y=0.74, w=190, yaw=-25, pitch=30, cap=3),
]
if GARDEN:
    FLOWERS = GARDEN['flowers']
if SCENE:
    FLOWERS = [b for p in SCENE['plants'] for b in p['blooms']]
for i, f in enumerate(FLOWERS):
    f['L'] = f['w'] * 0.6 * S
    f['seed'] = i * 1.7
    f['bud_pitch'] = 62 + (i * 7) % 15


def bez(p0, p1, p2, t):
    u = 1 - t
    return (u * u * p0[0] + 2 * u * t * p1[0] + t * t * p2[0], u * u * p0[1] + 2 * u * t * p1[1] + t * t * p2[1])


class Layer:
    def __init__(self):
        self.rgb = np.zeros((H, W, 3), np.float32); self.alpha = np.zeros((H, W), np.float32); self.order = np.full((H, W), 9.0, np.float32)

    def paste(self, lr, la, lo, x0, y0):
        h, w = la.shape
        xa, ya, xb, yb = max(0, x0), max(0, y0), min(W, x0 + w), min(H, y0 + h)
        if xa >= xb or ya >= yb:
            return
        sa = la[ya - y0:yb - y0, xa - x0:xb - x0]
        d = self.rgb[ya:yb, xa:xb]; d[:] = d * (1 - sa[..., None]) + lr[ya - y0:yb - y0, xa - x0:xb - x0] * sa[..., None]
        a = self.alpha[ya:yb, xa:xb]; a[:] = a + sa * (1 - a)
        o = self.order[ya:yb, xa:xb]; o[:] = np.where(sa > 0.5, lo[ya - y0:yb - y0, xa - x0:xb - x0], o)

    def stroke(self, points, widths, colors, orders):
        xs = [p[0] for p in points]; ys = [p[1] for p in points]
        pad = int(max(widths)) + 4
        x0, y0 = int(min(xs)) - pad, int(min(ys)) - pad
        w, h = int(max(xs)) - x0 + pad, int(max(ys)) - y0 + pad
        img = Image.new('L', (w, h)); dr = ImageDraw.Draw(img)
        idx = Image.new('I', (w, h)); di = ImageDraw.Draw(idx)
        for i in range(len(points) - 1):
            a = (points[i][0] - x0, points[i][1] - y0); b = (points[i + 1][0] - x0, points[i + 1][1] - y0)
            wd = widths[i]; r = wd / 2
            dr.line([a, b], fill=255, width=max(1, int(round(wd)))); di.line([a, b], fill=i + 1, width=max(1, int(round(wd))))
            dr.ellipse([a[0] - r, a[1] - r, a[0] + r, a[1] + r], fill=255); di.ellipse([a[0] - r, a[1] - r, a[0] + r, a[1] + r], fill=i + 1)
        m = np.asarray(img).astype(np.float32) / 255
        k = np.asarray(idx).astype(np.int32) - 1
        valid = k >= 0; kk = np.clip(k, 0, len(points) - 1)
        lr = np.zeros((h, w, 3), np.float32); lo = np.full((h, w), 9.0, np.float32)
        lr[valid] = np.array(colors, np.float32)[kk[valid]]; lo[valid] = np.array(orders, np.float32)[kk[valid]]
        self.paste(lr, ndi.gaussian_filter(m, 0.6), lo, x0, y0)


def shade2(c1, c2, t):
    return tuple(c1[i] + (c2[i] - c1[i]) * t for i in range(3))


STEM_D = (0.12, 0.33, 0.12); STEM_L = (0.36, 0.62, 0.22)
LEAF_D = (0.08, 0.30, 0.10); LEAF_L = (0.42, 0.70, 0.25); LEAF_Y = (0.55, 0.72, 0.22)


def stem(layer, base, top, sway, t0, dur, width):
    ctrl = ((base[0] + top[0]) / 2 + sway, (base[1] + top[1]) / 2)
    n = 70
    pts = [bez(base, ctrl, top, i / n) for i in range(n + 1)]
    widths = [width * (1.15 - 0.35 * i / n) for i in range(n + 1)]
    colors = [shade2(STEM_D, STEM_L, 0.35 + 0.5 * rnd.random()) for _ in range(n + 1)]
    layer.stroke(pts, widths, colors, [t0 + dur * i / n for i in range(n + 1)])


def leaf(layer, at, angle, length, width, bend, t0, dur=0.16):
    n = 40
    ux, uy = math.cos(angle), math.sin(angle); px, py = -uy, ux
    tint = LEAF_L if rnd.random() < 0.7 else LEAF_Y
    for side in (-1, 1):
        pts, ws, cs, os_ = [], [], [], []
        for i in range(n + 1):
            s = i / n; off = bend * length * s * s
            half = width * math.sin(math.pi * s ** 0.7) ** 0.9 / 2
            cx = at[0] + ux * length * s + px * off; cy = at[1] + uy * length * s + py * off
            pts.append((cx + px * side * half / 2, cy + py * side * half / 2)); ws.append(max(1.5, half))
            cs.append(shade2(LEAF_D, tint, (0.75 if side > 0 else 0.4) + 0.2 * s)); os_.append(t0 + dur * s)
        layer.stroke(pts, ws, cs, os_)
    mid = [(at[0] + ux * length * i / n + px * bend * length * (i / n) ** 2, at[1] + uy * length * i / n + py * bend * length * (i / n) ** 2) for i in range(int(n * 0.85))]
    layer.stroke(mid, [1.6] * len(mid), [shade2(tint, (0.85, 0.95, 0.6), 0.4)] * len(mid), [t0 + dur * i / n for i in range(len(mid))])


def crop(ch, rgb, od):
    ys, xs = np.nonzero(ch)
    r0, r1, c0, c1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    return dict(gx=int(c0), gy=int(r0), w=int(c1 - c0), h=int(r1 - r0), ch=ch[r0:r1, c0:c1], rgb=rgb[r0:r1, c0:c1], od=od[r0:r1, c0:c1])


def shadows(P, C, part, L):
    """Ombre les creux : un point caché derrière des voisins plus proches de l'oeil s'assombrit, ce qui détache les pétales."""
    x0, y0 = P[:, 0].min() - 2, P[:, 1].min() - 2
    q = 2.0
    ix, iy = ((P[:, 0] - x0) / q).astype(int), ((P[:, 1] - y0) / q).astype(int)
    w, h = ix.max() + 3, iy.max() + 3
    front = np.full(h * w, -1e9); np.maximum.at(front, iy * w + ix, P[:, 2])
    front = front.reshape(h, w); m = front > -1e8
    z = np.where(m, front, 0.0)
    k = np.zeros(len(P))
    for sigma, weight in ((0.02 * L, 0.5), (0.07 * L, 0.5)):
        sg = max(0.8, sigma / q)
        blur = ndi.gaussian_filter(z, sg) / np.maximum(ndi.gaussian_filter(m.astype(float), sg), 1e-3)
        k += weight * np.clip((blur[iy, ix] - P[:, 2]) / (2.2 * sigma), 0, 1)
    k = np.where(part == 1, k, 0.4 * k)
    return C * (1 - 0.4 * k)[:, None]


def crisp(rgb, cov, L):
    """Accentue le relief à l'échelle d'un pétale : à taille réelle, un caractère ne garde que les écarts francs."""
    y = rgb @ np.array([0.3, 0.55, 0.15])
    out = rgb
    for sigma, gain in ((1.1 * CW, 0.9), (max(2.6 * CW, 0.09 * L), 0.55)):
        base = ndi.gaussian_filter(y * cov, sigma) / np.maximum(ndi.gaussian_filter(cov, sigma), 1e-3)
        out = out * np.clip(1 + gain * (y - base) / (base + 0.12), 0.35, 1.7)[..., None]
    out = np.where(cov[..., None] > 0, out, rgb)
    over = np.maximum(out.max(-1, keepdims=True), 1)  # une couleur trop vive garde sa teinte
    return out / over


def head_stage(job):
    """Une étape de la tête d'une plante : une fleur, ou plusieurs qui s'ouvrent avec un léger décalage (lag)."""
    blooms, s = job
    clouds = []
    for i, (f, ax, ay, make) in enumerate(blooms):
        lag = f.get('lag', 0)
        own = s if not lag else int(round(max(0.0, s / (STAGES - 1) - lag) / (1 - lag) * (STAGES - 1)))
        P, C, part, dirs = make(f, own)
        clouds.append((P + np.array([ax, ay, 4000.0 * i]), shadows(P, C, part, f['L']), part, dirs))
    P, C, part, dirs = (np.concatenate(x) for x in zip(*clouds))
    size = sum(b[0]['L'] for b in blooms) / len(blooms)
    c0 = max(-4, int(math.floor(P[:, 0].min() / CW)) - 1); c1 = min(COLS + 4, int(math.ceil(P[:, 0].max() / CW)) + 1)
    r0 = max(0, int(math.floor(P[:, 1].min() / CH)) - 1); r1 = min(ROWS, int(math.ceil(P[:, 1].max() / CH)) + 1)
    rgb, cov, pb, db = splat(P, C, part, dirs, c0 * CW, r0 * CH, (c1 - c0) * CW, (r1 - r0) * CH)
    ch, col, _ = cells(crisp(rgb, cov, size), cov, pb, db, dark=0.2)
    return c0, r0, ch, col


def merge(parts):
    """Toutes les étapes d'une fleur dans le même cadre."""
    c0 = min(p[0] for p in parts); r0 = min(p[1] for p in parts)
    c1 = max(p[0] + p[2].shape[1] for p in parts); r1 = max(p[1] + p[2].shape[0] for p in parts)
    stages = []
    for x, y, ch, col in parts:
        a = np.zeros((r1 - r0, c1 - c0), np.uint8); b = np.zeros((r1 - r0, c1 - c0, 3), np.uint8)
        a[y - r0:y - r0 + ch.shape[0], x - c0:x - c0 + ch.shape[1]] = ch; b[y - r0:y - r0 + ch.shape[0], x - c0:x - c0 + ch.shape[1]] = col
        stages.append((a, b))
    return dict(gx=c0, gy=r0, w=c1 - c0, h=r1 - r0, stages=stages)


def sprig(layer, base, top, sway, at, side, length, t0):
    """Feuille accrochée à la tige, à la fraction at de sa hauteur."""
    p = bez(base, ((base[0] + top[0]) / 2 + sway, (base[1] + top[1]) / 2), top, at)
    leaf(layer, p, -math.pi / 2 + side * rnd.uniform(0.7, 1.15), length, length * 0.34, side * rnd.uniform(0.05, 0.22), t0, 0.12)


def bush(layer, p, t0):
    """Tiges et feuillage d'une plante de jardin composé, sur son propre pied ; renvoie le point d'attache de chaque fleur."""
    fx, fy, style = p['foot'] * W, p['foot_y'] * H, p['leaf']
    tops = []
    for f in p['blooms']:
        spike = KINDS[f['kind']][4]
        tops.append((f['x'] * W, f['y'] * H + (0.5 if spike else 0.12) * f['L']))
    high = min(y for _, y in tops); tall = fy - high
    spread = p.get('foot_dx', 0.02) * W
    if 'pot' in p:
        spread = min(spread, p['pot'][3] * W * 0.35)
    if style in ('lames', 'herbe', 'fine', 'large'):
        n, reach, wide, lean = dict(lames=(8, 0.72, 30, 0.42), herbe=(16, 0.62, 9, 0.5), fine=(14, 0.42, 8, 0.8), large=(4, 0.3, 60, 0.9))[style]
        n = int(n * (1 + 1.6 * spread / (0.1 * W)) if style != 'lames' else n * (1 + 0.8 * spread / (0.1 * W)))
        for i in range(n):
            side = -1 if i % 2 else 1
            leaf(layer, (fx + rnd.uniform(-1, 1) * (spread + 14 * S), fy), -math.pi / 2 + side * rnd.uniform(0.04, lean), min(tall, 0.62 * H) * reach * rnd.uniform(0.6, 1.0),
                 wide * S * rnd.uniform(0.8, 1.15), side * rnd.uniform(0.04, 0.24), t0 + rnd.uniform(0, 0.1))
    n = len(tops)
    for i, top in enumerate(tops):
        base = (fx + (2 * spread * (i + 0.5) / n - spread if n > 1 else 0) * (1 if tops[0][0] <= tops[-1][0] else -1) + rnd.uniform(-6, 6) * S, fy)
        if spread and n > 1:  # chaque tige part du côté de sa fleur
            base = (fx + max(-spread, min(spread, (top[0] - fx) * 0.55)) + rnd.uniform(-5, 5) * S, fy)
        long = base[1] - top[1]
        sway = rnd.uniform(-0.09, 0.09) * long if style != 'liane' else (0.28 if fx < W / 2 else -0.28) * long * (0.4 + 0.3 * i)
        stem(layer, base, top, sway, t0, 0.32, p['thick'] * S)
        count, size, first = dict(rosier=(12, 112, 0.12), liane=(16, 92, 0.06), lance=(12, 95, 0.12), large=(4, 135, 0.25), fine=(3, 40, 0.3), tige=(3, 60, 0.3)).get(style, (0, 0, 0))
        for k in range(count):
            at = first + (0.9 - first) * (k + rnd.random() * 0.6) / count
            q = bez(base, ((base[0] + top[0]) / 2 + sway, (base[1] + top[1]) / 2), top, at)
            side = -1 if k % 2 else 1; ln = size * S * rnd.uniform(0.75, 1.15) * (1 - 0.35 * at)
            ratio = dict(rosier=0.52, liane=0.55, lance=0.16, large=0.7).get(style, 0.25)
            # Une feuille ne dépasse jamais la fleur : le haut de la tige sert de pivot quand elle fane.
            ln = min(ln, max(20.0, (q[1] - high) * 0.95))
            leaf(layer, q, -math.pi / 2 + side * rnd.uniform(0.75, 1.3), ln, ln * ratio, side * rnd.uniform(0.0, 0.25), t0 + 0.32 * at, 0.12)
    return tops


def paint(layer, mask, colour, t0, t1):
    """Pose une forme pleine sur le calque ; elle apparaît de bas en haut entre t0 et t1."""
    h = mask.shape[0]
    ys = np.nonzero(mask.max(1))[0]; low, high = ys.max(), ys.min()
    order = np.repeat((t0 + (t1 - t0) * (low - np.arange(h)) / max(1, low - high))[:, None], mask.shape[1], 1).astype(np.float32)
    layer.paste(colour.astype(np.float32), mask.astype(np.float32), order, 0, 0)


def draw_wall(layer, top, bottom):
    """Muret de pierres sèches : des rangées de pierres irrégulières, avec un joint d'un caractère."""
    r = random.Random(4); y = top * H; row = 0
    tones = [(0.74, 0.68, 0.58), (0.62, 0.60, 0.57), (0.80, 0.72, 0.58), (0.58, 0.55, 0.50), (0.70, 0.62, 0.54)]
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    mask = np.zeros((H, W), np.float32); col = np.zeros((H, W, 3), np.float32)
    while y < bottom * H:
        h = 46 if row == 0 else r.choice([50, 60, 70]); x = -r.uniform(0, 90)
        while x < W:
            w = r.uniform(120, 210) if row == 0 else r.uniform(66, 150)
            x0, x1, y0, y1 = x, x + w - 9, y + r.uniform(-3, 3), y + h - 10
            a = slice(max(0, int(y0)), min(H, int(y1) + 1)); b = slice(max(0, int(x0)), max(0, min(W, int(x1) + 1)))
            if b.stop > b.start and a.stop > a.start:
                u = (xx[a, b] - x0) / (x1 - x0) * 2 - 1; v = (yy[a, b] - y0) / (y1 - y0) * 2 - 1
                inside = np.abs(u) ** 5 + np.abs(v) ** 4 < 1
                tone = np.array(r.choice(tones)) * r.uniform(0.8, 1.05)
                light = 0.72 - 0.3 * v - 0.1 * u + 0.05 * np.sin(xx[a, b] * 0.11 + row) * np.sin(yy[a, b] * 0.17 + x)
                mask[a, b] = np.where(inside, 1, mask[a, b]); col[a, b] = np.where(inside[..., None], np.clip(tone * light[..., None], 0, 1), col[a, b])
            x += w
        y += h; row += 1
    paint(layer, mask, col, 0.0, 0.2)


def draw_pot(layer, cx, top, bottom, width):
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    y0, y1 = top * H, bottom * H; half = width * W; rim = 0.16 * (y1 - y0)
    t = np.clip((yy - y0) / (y1 - y0), 0, 1)
    wide = np.where(yy < y0 + rim, half, half * (0.88 - 0.26 * t))
    u = (xx - cx * W) / wide
    mask = ((np.abs(u) < 1) & (yy >= y0) & (yy <= y1)).astype(np.float32)
    light = 0.42 + 0.62 * np.clip(np.cos((u + 0.38) * 1.35), 0, 1)
    light = np.where((yy > y0 + rim) & (yy < y0 + rim * 1.55), light * 0.5, light)  # ombre sous le rebord
    paint(layer, mask, np.clip(np.array([0.86, 0.42, 0.24]) * light[..., None], 0, 1), 0.0, 0.1)


def draw_can(layer, cx, bottom, size):
    """Arrosoir en zinc."""
    zinc = np.array([0.62, 0.72, 0.78]); u0, y1 = cx * W, bottom * H; w, h = 88 * size, 150 * size
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)

    def line(points, wide, tone):
        n = len(points)
        layer.stroke(points, [wide] * n, [tuple(zinc * tone * (0.85 + 0.3 * i / n)) for i in range(n)], [0.04 + 0.1 * i / n for i in range(n)])
    arc = [(u0 + w * (0.55 + 0.95 * math.sin(a)), y1 - h * 0.62 - 0.62 * h * math.cos(a)) for a in np.linspace(-0.9, 2.5, 40)]
    line(arc, 11 * size, 0.8)
    spout = [(u0 - w * 0.8 - 118 * size * t, y1 - h * 0.28 - h * 0.86 * t) for t in np.linspace(0, 1, 30)]
    line(spout, 20 * size, 0.9)
    tip = spout[-1]
    line([(tip[0] - 24 * size + 30 * size * t, tip[1] + 14 * size - 40 * size * t) for t in np.linspace(0, 1, 12)], 18 * size, 1.05)
    u = (xx - u0) / w; mask = ((np.abs(u) < 1) & (yy > y1 - h) & (yy < y1)).astype(np.float32)
    light = 0.4 + 0.66 * np.clip(np.cos((u + 0.35) * 1.4), 0, 1)
    band = (np.abs(yy - (y1 - h * 0.8)) < 6) | (np.abs(yy - (y1 - h * 0.2)) < 6)
    paint(layer, mask, np.clip(zinc * (light * np.where(band, 0.6, 1))[..., None], 0, 1), 0.0, 0.1)


def clock(kind, i):
    """Heures d'ouverture et de fermeture de la plante i, un peu décalées d'un pied à l'autre."""
    _, opens, closes, shut, _ = KINDS[kind]
    if opens is None:
        return 0.0, 24.0, 1.0
    shift = ((i * 0.618) % 1 - 0.5) * 1.4
    return opens + shift, closes + shift, shut


EMPTY = dict(gx=0, gy=0, w=1, h=1, stages=[(np.zeros((1, 1), np.uint8), np.zeros((1, 1, 3), np.uint8))])


def plant_scene():
    """Jardin composé : le décor, puis les plantes du fond vers l'avant, puis une bordure basse."""
    flowers, jobs = [], []
    if 'wall' in SCENE:
        layer = Layer(); draw_wall(layer, *SCENE['wall'])
        flowers.append(dict(n=1, stem=crop(*cells(layer.rgb, layer.alpha, order=layer.order)), start=0.0, end=1.0, droop=0.0, clock=(0.0, 24.0, 1.0), head=EMPTY))
        jobs.append([])
    for i, p in enumerate(SCENE['plants']):
        layer = Layer(); t0 = rnd.uniform(0.02, 0.12)
        tops = bush(layer, p, t0)
        if 'pot' in p:
            draw_pot(layer, *p['pot'])
        start = t0 + 0.3; end = start + (1 - start) * rnd.uniform(0.86, 1.0)
        flowers.append(dict(n=1 if FINAL else STAGES, stem=crop(*cells(layer.rgb, layer.alpha, order=layer.order)), start=start, end=end,
                            droop=1.0 if len(tops) == 1 else 0.3, clock=clock(p['kind'], i)))
        blooms = [(f, x, y, KINDS[f['kind']][0]) for f, (x, y) in zip(p['blooms'], tops)]
        jobs.append([(blooms, s) for s in ([STAGES - 1] if FINAL else range(STAGES))])
    edge = Layer()
    for i in range(60):
        side = -1 if i % 2 else 1
        leaf(edge, (rnd.uniform(0, W), H * 0.93), -math.pi / 2 + side * rnd.uniform(0.1, 0.8), rnd.uniform(50, 130) * S, rnd.uniform(7, 13) * S, side * rnd.uniform(0.05, 0.25), rnd.uniform(0.02, 0.2))
    if 'can' in SCENE:
        draw_can(edge, *SCENE['can'])
    return crop(*cells(edge.rgb, edge.alpha, order=edge.order)), flowers, jobs


def bouquet():
    """Bouquet d'une seule espèce : toutes les tiges partent du même pied."""
    count, reach, broad = GARDEN['leaves'] if GARDEN else (22, 1.0, 1.0)
    thick = GARDEN['stem'] if GARDEN else 7
    leaves_layer = Layer()
    for i in range(count):
        side = -1 if i % 2 == 0 else 1
        leaf(leaves_layer, (BASE[0] + rnd.uniform(-90, 90) * S, H - rnd.uniform(10, 260) * S), -math.pi / 2 + side * rnd.uniform(0.15, 1.05),
             rnd.uniform(260, 620) * S * reach, rnd.uniform(26, 42) * S * broad, side * rnd.uniform(0.05, 0.2), rnd.uniform(0.08, 0.3))
    leaves = crop(*cells(leaves_layer.rgb, leaves_layer.alpha, order=leaves_layer.order))

    flowers, jobs = [], []
    for i, f in enumerate(FLOWERS):
        n = round(f.get('cap', KEYS - 1) * (STAGES - 1) / (KEYS - 1)) + 1
        ax, ay = f['x'] * W, f['y'] * H + 0.12 * f['L']
        d = rnd.uniform(0.0, 0.12)
        base = (BASE[0] + rnd.uniform(-50, 50) * S, BASE[1])
        layer = Layer()
        sway = rnd.uniform(-140, 140) * S
        stem(layer, base, (ax, ay), sway, d, 0.32, (thick if 'cap' not in f else 5) * S)
        if GARDEN and 'cap' not in f:
            for k in range(GARDEN['sprigs']):
                at = 0.3 + 0.52 * (k + rnd.random()) / GARDEN['sprigs']
                sprig(layer, base, (ax, ay), sway, at, -1 if k % 2 else 1, rnd.uniform(75, 125) * S, d + 0.32 * at)
        st = crop(*cells(layer.rgb, layer.alpha, order=layer.order))
        start = d + 0.3
        end = start + (1 - start) * rnd.uniform(0.86, 1.0)
        flowers.append(dict(spec=f, n=1 if FINAL else n, stem=st, start=start, end=end, droop=1.0, clock=clock(BOUQUETS[NAME], i)))
        rnd.uniform(0, 1); rnd.uniform(0, 1)
        jobs.append([([(f, ax, ay, MAKE)], s) for s in ([n - 1] if FINAL else range(n))])
    return leaves, flowers, jobs


def main():
    leaves, flowers, jobs = plant_scene() if SCENE else bouquet()
    with ProcessPoolExecutor(int(os.environ.get('JOBS', 3))) as pool:
        done = list(pool.map(head_stage, [j for js in jobs for j in js], chunksize=2))
    for fl, js in zip(flowers, jobs):
        if js:
            fl['head'] = merge(done[:len(js)]); done = done[len(js):]

    if not SCENE:
        flowers.sort(key=lambda fl: ('cap' not in fl['spec'], fl['spec']['y']))

    final = np.zeros((ROWS, COLS + 8), bool); heads_final = np.zeros((ROWS, COLS + 8), bool)
    for spr in [leaves] + [fl['stem'] for fl in flowers]:
        final[spr['gy']:spr['gy'] + spr['h'], spr['gx'] + 4:spr['gx'] + 4 + spr['w']] |= spr['ch'] > 0
    for fl in flowers:
        hd = fl['head']; m = hd['stages'][-1][0] > 0
        final[hd['gy']:hd['gy'] + hd['h'], hd['gx'] + 4:hd['gx'] + 4 + hd['w']] |= m
        heads_final[hd['gy']:hd['gy'] + hd['h'], hd['gx'] + 4:hd['gx'] + 4 + hd['w']] |= m
    final, heads_final = final[:, 4:4 + COLS], heads_final[:, 4:4 + COLS]
    near = ndi.binary_dilation(heads_final, np.ones((9, 13), bool))
    sparks = []
    tries = 0
    while len(sparks) < 70 and tries < 4000:
        tries += 1
        c = rnd.randrange(COLS); r = rnd.randrange(int(ROWS * 0.8))
        if not final[r, c] and near[r, c]:
            sparks.append((c, r))

    GR = 32
    grnd = random.Random(11)
    GW = (COLS + 6) * CW
    gh = GR * CH
    g_rgb = np.zeros((gh, GW, 3), np.float32); g_cov = np.zeros((gh, GW), np.float32)
    g_dir = np.zeros((gh, GW), np.float32); g_ord = np.full((gh, GW), 9.0, np.float32); g_z = np.full((gh, GW), -1.0, np.float32)
    GD, GL, GY, GK = np.array([0.10, 0.32, 0.10]), np.array([0.42, 0.70, 0.24]), np.array([0.62, 0.74, 0.26]), np.array([0.05, 0.22, 0.07])
    for b in range(620):
        bx = grnd.uniform(0, GW); height = gh * (0.3 + 0.7 * grnd.random() ** 0.8)
        lean = grnd.uniform(-0.35, 0.35); curl = grnd.uniform(-0.5, 0.5)
        r = grnd.random()
        tip = GY if r < 0.1 else GK if r < 0.25 else GL * grnd.uniform(0.8, 1.1)
        t0 = grnd.uniform(0.0, 0.08); dur = grnd.uniform(0.18, 0.26)
        n = int(height * 2.5)
        s = np.linspace(0, 1, n)
        ang = math.pi / 2 + lean + curl * s ** 2
        xs = bx + np.cumsum(np.cos(ang)) * height / n; ys = gh + 2 - np.cumsum(np.sin(ang)) * height / n
        width = grnd.uniform(2.3, 4.0) * (1 - 0.75 * s) + 0.6
        col = GD[None, :] * (1 - s[:, None] ** 0.7) + tip[None, :] * s[:, None] ** 0.7
        deg = np.degrees(ang) % 180
        for k in range(n):
            rr = width[k] / 2
            x0, x1 = int(math.floor(xs[k] - rr)), int(math.ceil(xs[k] + rr)); y0, y1 = int(math.floor(ys[k] - rr)), int(math.ceil(ys[k] + rr))
            for yy in range(max(0, y0), min(gh, y1 + 1)):
                for xx in range(max(0, x0), min(GW, x1 + 1)):
                    if (xx + 0.5 - xs[k]) ** 2 + (yy + 0.5 - ys[k]) ** 2 <= rr * rr + 0.25 and g_z[yy, xx] < b:
                        g_z[yy, xx] = b; g_rgb[yy, xx] = col[k]; g_cov[yy, xx] = 1; g_dir[yy, xx] = deg[k]; g_ord[yy, xx] = t0 + dur * s[k]
    grows, gcols = GR, COLS + 6
    gch = np.zeros((grows, gcols), np.uint8); gcl = np.zeros((grows, gcols, 3), np.uint8); god = np.zeros((grows, gcols), np.uint8)
    cv = g_cov.reshape(grows, CH, gcols, CW).mean((1, 3))
    for r in range(grows):
        for c in range(gcols):
            if cv[r, c] < 0.16:
                continue
            blk = (slice(r * CH, (r + 1) * CH), slice(c * CW, (c + 1) * CW))
            m = g_cov[blk] > 0
            colr = g_rgb[blk][m].mean(0)
            if cv[r, c] > 0.72:
                ch = RAMP[min(len(RAMP) - 1, int((max(colr) ** 0.85) * len(RAMP) * 1.05))]
            else:
                a = float(np.median(g_dir[blk][m]))
                ch = '|' if 75 <= a < 105 else '/' if a < 75 else '\\'
                if r < grows - 1 and cv[r - 1, c] < 0.16 and r > 0:
                    ch = "'" if cv[r, c] < 0.3 else ch
            gch[r, c] = GI[ch]; gcl[r, c] = (lift(np.clip(colr, 0, 1)) * 255).astype(np.uint8)
            o = g_ord[blk][m]
            god[r, c] = int(np.clip(float(np.median(o)), 0, 1) * 254) + 1
    grass = dict(gx=-3, gy=ROWS - GR, w=gcols, h=grows, ch=gch, rgb=gcl, od=god)
    print('grass cells', int((gch > 0).sum()), 'of', gch.size)

    out = os.path.join(HERE, '..', '..', 'app', 'src', 'main', 'res', 'raw', 'bouquet.bin' if NAME == 'lys' else f'bouquet_{NAME}.bin')
    pack(leaves, grass, flowers, sparks, COLS, ROWS, 1 if SCENE and 'wall' in SCENE else 0, os.environ.get('OUT', out))


if __name__ == '__main__':
    main()
