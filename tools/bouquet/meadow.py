"""Petites fleurs et herbes des jardins composés : bleuet, narcisse, muscari, lavande, blé, plumeau, gypsophile."""
import math
import numpy as np
from lily import OPEN, RIPE, SIZE, GREEN, STAGES, Points, basis, ellipsoid, hash2, smooth, tube
from species import GOLDEN, calyx, disc, frame_of, greened, lerp, oval, petal, rgb, tint


def upright(spec):
    """Axe d'un épi : dressé, à peine penché dans le plan de l'écran."""
    t = math.radians(spec.get('roll', 0))
    return basis(np.array([math.sin(t), -math.cos(t), 0.22]))


def rand(k, seed):
    return float(hash2(np.array(k + 1.0), np.array(seed + 3.0)))


def cornflower(spec, stage):
    var = CORNFLOWERS[spec['mode']]; o, ripe = OPEN[stage], RIPE[stage]
    L = spec['L'] * SIZE[stage] * 0.8
    fr = frame_of(spec, o); pts = Points(); base = np.zeros(3); seed = spec['seed']
    for k in range(11):
        h = rand(k, seed)
        petal(pts, fr, base, L * (0.95 + 0.12 * h), math.radians(lerp(16, 30, o)), math.radians(lerp(-10, 88 + 16 * h, o)), 1.0, 0.07 * L, 2 * math.pi * (k + 0.3 * h) / 11,
              oval(0.21, 1.7, 0.2, 0.03), greened(tint(var['main'], var['deep'], var['edge'], 0.4, 0.85, 0.2, 5), ripe), greened(tint(var['main'] * 0.8, var['deep']), ripe), cup=0.1, ao=0.4,
              tip=lambda u, v: -0.16 * u ** 6 * np.abs(np.sin(v * math.pi * 1.5)))
    for k in range(14):
        petal(pts, fr, base + fr[0] * 0.05 * L, L * 0.42, math.radians(4), math.radians(lerp(-12, 34, o)), 1.0, 0.04 * L, k * GOLDEN, oval(0.05, 0.6, 0.3), greened(tint(var['heart'], edge=var['edge']), ripe),
              greened(tint(var['heart']), ripe), ao=0.3)
    a, e1, e2 = fr
    ellipsoid(pts, base - a * 0.14 * L, [e1, e2, a], [0.15 * L, 0.15 * L, 0.24 * L], GREEN * 0.8, 5)
    return pts.cat()


def narcissus(spec, stage):
    var = NARCISSI[spec['mode']]; o, ripe = OPEN[stage], RIPE[stage]
    L = spec['L'] * SIZE[stage] * 0.8
    fr = frame_of(spec, o); pts = Points(); base = np.zeros(3)
    for k in range(6):
        petal(pts, fr, base - fr[0] * 0.02 * L * (k % 2), L, math.radians(lerp(18, 60, o)), math.radians(lerp(-18, 98, o)), 1.0, 0.05 * L, math.radians(spec.get('roll', 0)) + k * math.pi / 3,
              oval(0.3, 0.6, 0.42), greened(tint(var['main'], var['deep'], var['edge'], 0.4, 0.8, 0.14, 5), ripe), greened(tint(var['main'] * 0.85, GREEN), ripe), cup=0.07, ao=0.35)
    if o > 0.12:
        g = smooth(0.12, 0.8, o)
        for k in range(8):
            petal(pts, fr, base + fr[0] * 0.02 * L, 0.5 * L * g, math.radians(4), math.radians(26), 2.2, 0.15 * L * g, k * math.pi / 4, lambda u: 0.085 * g + 0.03 * u, tint(var['cup'] * 0.92, var['cup'] * 0.7, var['rim']),
                  tint(var['cup'], edge=var['rim'], rim=0.85), wave=lambda u, v, k=k: 0.02 * u ** 3 * np.sin(v * 5 + k), ao=0.5)
    calyx(pts, fr, base, L, 0.07)
    return pts.cat()


def spike(spec, stage, rows, height, width, grain, per, colours, taper=0.8, gap=None):
    """Épi : des grains en étages autour d'un axe ; ceux du bas mûrissent les premiers."""
    q = stage / (STAGES - 1); L = spec['L'] * SIZE[stage]; seed = spec['seed']
    a, e1, e2 = upright(spec); pts = Points(); H = height * L * lerp(0.55, 1, smooth(0, 0.8, q))
    tube(pts, np.linspace(0, 1, 8)[:, None] * H * a, GREEN * 0.8, max(1.2, 0.012 * L), 5)
    for i in range(rows):
        f = i / (rows - 1); up = gap(f) if gap else f
        ripe = smooth(0.2 + 0.4 * f, 0.5 + 0.45 * f, q); wide = width * L * (1 - taper * f ** 1.6) * lerp(0.55, 1, ripe)
        for k in range(per):
            h = rand(i * 17 + k, seed); phi = 2 * math.pi * (k + 0.5 * (i % 2)) / per + 0.3 * h
            c = a * H * up + wide * (math.cos(phi) * e1 + math.sin(phi) * e2)
            r = grain * L * lerp(0.75, 1.1, h) * lerp(0.6, 1, ripe) * (1 - 0.35 * f)
            col = lerp(GREEN * 0.9, lerp(colours['main'], colours['edge'], 0.8 * h ** 2), ripe)
            ellipsoid(pts, c, [e1, e2, a], [r, r, r * 1.35], col, 1, 70)
    return pts.cat()


def muscari(spec, stage):
    return spike(spec, stage, 10, 1.15, 0.2, 0.1, 7, MUSCARIS[spec['mode']], 0.82)


def lavender(spec, stage):
    return spike(spec, stage, 11, 1.5, 0.1, 0.075, 5, LAVENDERS[spec['mode']], 0.6, lambda f: 0.0 if f == 0 else 0.16 + 0.84 * f)


def wheat(spec, stage):
    q = stage / (STAGES - 1); L = spec['L'] * SIZE[stage]; a, e1, e2 = upright(spec); pts = Points(); ripe = smooth(0.35, 0.95, q)
    gold, pale = rgb('e8b04a'), rgb('ffe09a'); H = 1.1 * L
    for i in range(9):
        for side in (-1, 1):
            f = (i + 0.5 * (side > 0)) / 9; h = rand(i * 2 + side, spec['seed']); wide = 0.1 * L * (1 - 0.55 * f ** 2)
            d = a * math.cos(0.45) + side * e1 * math.sin(0.45); axes = basis(d)
            c = a * H * f + side * e1 * wide
            ellipsoid(pts, c, [axes[1], axes[2], axes[0]], [0.065 * L, 0.065 * L, 0.12 * L], lerp(GREEN * 1.05, lerp(gold, pale, h), ripe), 1, 120)
            spread = 0.16 + 0.22 * h; tipward = a * math.cos(spread) + side * e1 * math.sin(spread)
            tube(pts, np.stack([c, c + tipward * L * 0.6 * smooth(0.1, 0.7, q)]), lerp(GREEN, pale * 0.9, ripe), 0.8, 2)
    return pts.cat()


def plume(spec, stage):
    var = PLUMES[spec['mode']]; q = stage / (STAGES - 1); L = spec['L'] * SIZE[stage]; seed = spec['seed']; pts = Points(); a, e1, e2 = upright(spec)
    lean = 1 if spec.get('roll', 0) >= 0 else -1; ripe = smooth(0.25, 0.85, q); grow = lerp(0.5, 1, ripe)
    for k in range(46):
        h, g = rand(k, seed), rand(k + 90, seed); f = k / 45
        root = a * L * 1.5 * f * grow + e1 * lean * 0.28 * L * f ** 2 * ripe
        spread = math.radians(lerp(10, 34, h)) * (1 if k % 2 else -1) * ripe + lean * 0.35 * f * ripe
        d = a * math.cos(spread) + e1 * math.sin(spread); ln = L * lerp(0.42, 0.2, f) * lerp(0.7, 1.1, g)
        col = lerp(GREEN, lerp(var['main'], var['edge'], g), ripe)
        t = np.linspace(0, 1, 5)[:, None]
        P = root + d * ln * t + e2 * 0.06 * L * (h - 0.5)
        tube(pts, P, col, max(1.0, 0.014 * L), 1)
        ellipsoid(pts, P[-1], basis(d)[::-1], [0.04 * L, 0.04 * L, 0.09 * L], np.minimum(col * 1.25, 1), 1, 50)
    return pts.cat()


def gypsophila(spec, stage):
    q = stage / (STAGES - 1); L = spec['L'] * SIZE[stage]; seed = spec['seed']; pts = Points(); a, e1, e2 = upright(spec); var = CLOUDS[spec['mode']]
    for k in range(64):
        h, g = rand(k, seed), rand(k + 70, seed); ang = lerp(-1.25, 1.25, (k * 0.618) % 1); r = L * lerp(0.45, 1.0, h ** 0.6)
        c = a * r * math.cos(ang) + e1 * r * math.sin(ang) * 1.05 + e2 * L * 0.3 * (g - 0.5)
        if k % 5 == 0:
            tube(pts, np.stack([np.zeros(3), a * r * 0.45, c]), GREEN, 0.8, 2)
        ripe = smooth(0.25 + 0.35 * g, 0.6 + 0.4 * g, q)
        size = L * 0.085 * lerp(0.45, 1, ripe) * lerp(0.8, 1.25, g)
        ellipsoid(pts, c + np.array([0, 0, 4.0]), [e1, e2, a], [size] * 3, lerp(GREEN, lerp(var['main'], var['edge'], h), ripe), 1, 90)
    return pts.cat()


def _v(**k):
    return {a: rgb(b) for a, b in k.items()}


CORNFLOWERS = dict(blue=_v(main='4a6cf4', deep='2a2ec0', edge='9cb8ff', heart='7a34c8'), sky=_v(main='7aa4ff', deep='4058d8', edge='c8dcff', heart='8a50d8'), pink=_v(main='f48ac4', deep='c03c8c', edge='ffd0e8', heart='a8307c'))
NARCISSI = dict(yellow=_v(main='ffe04a', deep='f0c420', edge='fff4a8', cup='ff9a1c', rim='ffc850'), white=_v(main='fbf8ee', deep='f0ecc0', edge='ffffff', cup='ffb42a', rim='ff7a1c'))
MUSCARIS = dict(blue=_v(main='4a48d8', edge='a8b0ff'), violet=_v(main='7a3cd0', edge='c8a4ff'))
LAVENDERS = dict(purple=_v(main='8450dc', edge='cba8ff'), blue=_v(main='6a5ce8', edge='b8b4ff'))
PLUMES = dict(gold=_v(main='eeb860', edge='fbe4b4'), rose=_v(main='f09aa8', edge='f8d0cc'), silver=_v(main='c8ccb8', edge='fafaf0'))
CLOUDS = dict(white=_v(main='f4f4ec', edge='ffffff'), pink=_v(main='f8a8c8', edge='ffe0ec'))
