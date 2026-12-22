"""Fleurs en nuage de points 3D : roses, tournesols, coquelicots, tulipes, marguerites, dahlias (les lys sont dans lily.py)."""
import math
import numpy as np
from lily import (LIGHT, VIEW, OPEN, RIPE, SIZE, GREEN, Points, basis, direction, ellipsoid, profile, smooth, tube)
import lily

GOLDEN = math.radians(137.508)
HALF = (LIGHT + VIEW) / np.linalg.norm(LIGHT + VIEW)
STEP = 0.72


def lerp(a, b, t):
    return a + (b - a) * t


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)]) / 255


def petal(pts, frame, base, L, th0, th1, p, r0, phi, hw, inside, outside, cup=0.0, wave=None, wrap=math.pi, ao=0.0, gloss=0.12, tip=None):
    """Un pétale : une bande courbée de th0 à th1 (angle avec l'axe), large de 2*hw(u), creusée de cup et ondulée par wave(u, v)."""
    a, e1, e2 = frame
    nu = max(14, int(L / STEP))
    u, th, R, Z = profile(L, th0, th1, p, nu, r0)
    half = np.maximum(hw(u), 0) * L
    nv = max(7, int(2 * half.max() / STEP) | 1)
    v = np.linspace(-1, 1, nv)
    Rk = np.maximum(R, 1e-3)
    # L'écart angulaire tourne autour de l'axe tant que le rayon le permet ; le reste s'étale à plat le long de la tangente.
    psi = np.clip(v[None] * half[:, None] / np.maximum(Rk, 0.35 * half + 1e-3)[:, None], -wrap, wrap)
    ang = phi + psi
    rhat = np.cos(ang)[..., None] * e1 + np.sin(ang)[..., None] * e2
    tang = -math.sin(phi) * e1 + math.cos(phi) * e2
    flat = v[None] * half[:, None] - psi * Rk[:, None]
    n_in = -np.cos(th)[:, None, None] * rhat + np.sin(th)[:, None, None] * a
    lift = cup * L * v[None] ** 2 * np.sin(np.pi * np.clip(u, 0, 1))[:, None] ** 0.6
    if wave is not None:
        lift = lift + wave(u[:, None], v[None]) * L
    along = np.zeros_like(lift) if tip is None else tip(u[:, None], v[None]) * L
    d = np.sin(th)[:, None, None] * rhat + np.cos(th)[:, None, None] * a
    P = base + Z[:, None, None] * a + Rk[:, None, None] * rhat + flat[..., None] * tang + n_in * lift[..., None] + d * along[..., None]
    n = np.cross(np.gradient(P, axis=0), np.gradient(P, axis=1))
    n /= np.maximum(np.linalg.norm(n, axis=-1, keepdims=True), 1e-9)
    n *= np.where(np.einsum('...k,...k->...', n, n_in) < 0, -1.0, 1.0)[..., None]
    facing = n[..., 2] > 0
    U = np.broadcast_to(u[:, None], facing.shape); V = np.broadcast_to(v[None], facing.shape)
    C = np.where(facing[..., None], inside(U, V), outside(U, V))
    m = np.where(facing[..., None], n, -n)
    ndl = np.einsum('...k,k->...', m, LIGHT)
    light = 0.47 + 0.6 * np.clip(ndl, 0, 1) + 0.2 * np.clip(-ndl, 0, 1)
    light = light * (1 - ao * (1 - smooth(0.0, 0.6, U)))
    spec = gloss * np.clip(np.einsum('...k,k->...', m, HALF), 0, 1) ** 18
    pts.add(P, np.clip(C * light[..., None] + spec[..., None], 0, 1), 1)


def tint(main, base=None, edge=None, reach=0.35, rim=0.8, vein=0.0, veins=5):
    main = np.asarray(main); base = main if base is None else np.asarray(base); edge = main if edge is None else np.asarray(edge)

    def colour(U, V):
        c = np.broadcast_to(main, U.shape + (3,)).copy()
        e = np.maximum(smooth(rim, 1.0, U), smooth(rim, 1.0, np.abs(V)))[..., None]
        c = c * (1 - e) + edge * e
        t = (1 - smooth(0.05, reach, U))[..., None]
        c = c * (1 - t) + base * t
        if vein:
            c *= (1 - vein * (0.5 + 0.5 * np.cos(V * math.pi * veins)) ** 4 * smooth(0.05, 0.3, U))[..., None]
        return c
    return colour


def greened(f, ripe):
    return (lambda U, V: f(U, V) * ripe + GREEN * (1 - ripe) * (0.8 + 0.2 * U)[..., None]) if ripe < 1 else f


def oval(width, a=0.6, b=0.5, foot=0.02):
    x = np.linspace(0, 1, 200); top = (x ** a * (1 - x) ** b).max()
    return lambda u: width * u ** a * (1 - u) ** b / top + foot * (1 - u)


def frame_of(spec, o, bud_pitch=62, until=0.6):
    turn = smooth(0.0, until, o)
    axis = direction(spec['yaw'] * 0.4, spec.get('bud_pitch', bud_pitch)) * (1 - turn) + direction(spec['yaw'], spec['pitch']) * turn
    return basis(axis)


def disc(pts, frame, centre, radius, dome, n, colour, part):
    """Coeur en spirale de Fibonacci ; colour(f, k) et part(f) dépendent de la distance au centre."""
    a, e1, e2 = frame
    g = np.arange(-1, 1.01, 0.34); ox, oy = np.meshgrid(g, g); keep = ox ** 2 + oy ** 2 <= 1; ox, oy = ox[keep], oy[keep]
    k = np.arange(n) + 0.5; f = np.sqrt(k / n); ang = k * GOLDEN
    size = 0.95 * radius / math.sqrt(n)
    for part_id in (1, 3, 4):
        sel = np.array([part(x) == part_id for x in f])
        if not sel.any():
            continue
        c = centre + (np.cos(ang) * f * radius)[:, None] * e1 + (np.sin(ang) * f * radius)[:, None] * e2 + (dome * (1 - f ** 2))[:, None] * a
        nrm = a + (2 * dome / radius * f)[:, None] * (np.cos(ang)[:, None] * e1 + np.sin(ang)[:, None] * e2)
        nrm /= np.linalg.norm(nrm, axis=1, keepdims=True)
        lit = 0.45 + 0.6 * np.clip(nrm @ LIGHT, 0, 1)
        col = np.array([colour(x, i) for i, x in enumerate(f)]) * lit[:, None]
        scale = size
        P = c[sel][:, None] + ox[None, :, None] * scale * e1 + oy[None, :, None] * scale * e2 + (np.sqrt(1 - ox ** 2 - oy ** 2 + 1e-6) * scale)[None, :, None] * a
        shade = (0.78 + 0.22 * np.sqrt(1 - ox ** 2 - oy ** 2 + 1e-6))[None, :, None]
        # Chaque graine est assez petite pour quelques points ; on la densifie quand la fleur est grande.
        if scale > 3:
            jit = np.random.default_rng(3).uniform(-0.2, 0.2, (6, 2)) * scale
            P = np.concatenate([P + j[0] * e1 + j[1] * e2 for j in jit], 1); shade = np.tile(shade, (1, 6, 1))
        pts.add(P, np.clip(col[sel][:, None] * shade, 0, 1), part_id)


def calyx(pts, frame, base, L, r, colour=GREEN * 0.85):
    a, e1, e2 = frame
    ellipsoid(pts, base - a * 0.02 * L, [e1, e2, a], [r * L, r * L, r * 1.1 * L], colour, 5)


def sepals(pts, frame, base, L, count, th0, th1, width, length, phase=0.3, r0=0.05):
    for k in range(count):
        petal(pts, frame, base, L * length, th0, th1, 1.3, r0 * L, phase + 2 * math.pi * k / count, oval(width, 0.35, 0.8, 0.04),
              tint(GREEN * 0.95, edge=GREEN * 1.25), tint(GREEN * 0.75, edge=GREEN * 1.1), cup=0.05)


def rose(spec, stage):
    var = ROSES[spec['mode']]; o, ripe = OPEN[stage], RIPE[stage]
    L = spec['L'] * SIZE[stage] * 0.78
    fr = frame_of(spec, o); pts = Points(); base = np.zeros(3); n = 30; seed = spec['seed']
    for j in range(n):
        f = j / (n - 1)
        own = smooth(0.42 * (1 - f), 0.42 * (1 - f) + 0.58, o)
        ln = L * lerp(0.62, 1.0, f ** 0.8)
        th0 = math.radians(lerp(7 + 7 * f, 3 + 62 * f, own))
        th1 = math.radians(lerp(-26 + 10 * f, -30 + 148 * f ** 1.15, own))
        jit = math.sin(j * 7.3 + seed)
        dark = lerp(0.66, 1.0, f ** 0.6)
        inside = tint(var['main'] * dark, var['deep'] * dark, var['edge'], reach=0.55, rim=0.86)
        outside = tint(var['main'] * dark * 0.94, var['deep'] * dark, var['edge'], reach=0.3, rim=0.88)
        ph = j * 1.9 + seed
        petal(pts, fr, base + fr[0] * L * 0.05 * (1 - f), ln, th0, th1, lerp(1.6, 2.6, f), L * lerp(0.03, 0.12, f), j * GOLDEN + 0.12 * jit,
              oval(lerp(0.34, 0.5, f), 0.55, 0.3), greened(inside, ripe), greened(outside, ripe), cup=lerp(0.05, 0.1, f) * own,
              wave=lambda u, v, ph=ph, own=own: 0.022 * own * u ** 3 * np.sin(v * 5 + ph), ao=0.5, gloss=0.1,
              tip=lambda u, v: 0.05 * u ** 6 * (1 - np.abs(v)) ** 2)
    sepals(pts, fr, base - fr[0] * L * lerp(0.01, 0.16, smooth(0.1, 0.6, o)), L, 5, math.radians(20), math.radians(lerp(8, 120, smooth(0.1, 0.7, o))), 0.11, 0.6)
    calyx(pts, fr, base, L, 0.09)
    return pts.cat()


def sunflower(spec, stage):
    var = SUNFLOWERS[spec['mode']]; o, ripe = OPEN[stage], RIPE[stage]
    L = spec['L'] * SIZE[stage] * 0.6; r = 0.62 * L * lerp(0.62, 1, smooth(0, 0.7, o))
    fr = frame_of(spec, o); pts = Points(); base = np.zeros(3); seed = spec['seed']
    for row, count in ((1, 19), (0, 19)):
        for k in range(count):
            h = lily.hash2(np.array(k + 31 * row + seed), np.array(2.0))
            own = smooth(0.06 + 0.12 * h, 0.8 + 0.2 * h, o)
            phi = 2 * math.pi * (k + 0.5 * row + 0.25 * (h - 0.5)) / count
            petal(pts, fr, base - fr[0] * L * 0.05 * row, L * (0.98 + 0.16 * h - 0.06 * row), math.radians(lerp(24, 74 + 10 * row, own)), math.radians(lerp(-62, 92 + 26 * h, own)),
                  1.3, r * 0.92, phi, oval(0.155, 0.5, 0.62, 0.05), greened(tint(var['main'], var['base'], var['tip'], 0.5, 0.75, 0.2, 3), ripe),
                  greened(tint(var['main'] * 0.8, GREEN * 0.8), ripe), cup=0.05, wave=lambda u, v, h=h: 0.03 * np.sin(u * 5 + h * 6) * u, ao=0.45)
    for k in range(17):
        petal(pts, fr, base - fr[0] * L * lerp(0.1, 0.34, smooth(0.1, 0.7, o)), L * 0.66, math.radians(55), math.radians(lerp(-20, 100, smooth(0.05, 0.6, o))), 1.2, r * 0.75, 0.2 + 2 * math.pi * k / 17,
              oval(0.17, 0.35, 0.8, 0.05), tint(GREEN * 0.8), tint(GREEN * 0.8, edge=GREEN * 1.2))
    c0, c1, c2 = var['disc']

    def colour(f, i):
        c = lerp(c0, c1, smooth(0.25, 0.6, f)) if f < 0.62 else lerp(c1, c2, smooth(0.62, 0.8, f))
        return c * (0.82 + 0.3 * ((i * 0.618) % 1))
    disc(pts, fr, base + fr[0] * L * 0.02, r, 0.2 * L, 420, colour, lambda f: 4 if 0.3 < f < 0.5 else 3 if f > 0.72 else 1)
    return pts.cat()


def poppy(spec, stage):
    var = POPPIES[spec['mode']]; o, ripe = OPEN[stage], RIPE[stage]
    L = spec['L'] * SIZE[stage] * 0.8
    fr = frame_of(spec, o, 40); pts = Points(); base = np.zeros(3); seed = spec['seed']
    ink = var['blotch']
    for j in range(6):
        outer = j < 3; f = 1.0 if outer else 0.9
        phi = spec.get('roll', 0) * math.pi / 180 + 2 * math.pi * (j % 3) / 3 + (0 if outer else math.pi / 3)
        own = smooth(0.0, 0.92 if outer else 1.0, o); ph = seed * 3 + j * 2.1

        def ruffle(u, v, ph=ph, own=own):
            return own * (0.035 * u ** 2 * np.sin(v * 6.5 + ph) + 0.008 * u ** 3 * np.sin(v * 13 + 2 * ph))
        petal(pts, fr, base + fr[0] * (0 if outer else 0.025 * L), L * f, math.radians(lerp(38, 58, own)), math.radians(lerp(-62, 88 if outer else 66, own)), lerp(1.5, 1.1, own),
              0.05 * L, phi, oval(0.66, 0.62, 0.28), greened(tint(var['main'], ink, var['edge'], 0.34, 0.86, 0.14, 9), ripe),
              greened(tint(var['main'] * 0.86, var['main'] * 0.6, var['edge'], 0.3, 0.9, 0.12, 9), ripe), cup=0.1 * own, wave=ruffle, ao=0.25, gloss=0.16,
              tip=lambda u, v, ph=ph: 0.02 * u ** 5 * np.sin(v * 4 + ph))
    if o > 0.12:
        g = smooth(0.12, 0.6, o); a, e1, e2 = fr
        for k in range(46):
            q = lily.hash2(np.array(k + 1.0), np.array(seed)); phi = k * GOLDEN; out = math.cos(phi) * e1 + math.sin(phi) * e2
            b = math.radians((18 + 44 * q) * lerp(0.25, 1, smooth(0.3, 0.9, o))); t = np.linspace(0, 1, 8)[:, None]; ln = L * (0.2 + 0.11 * q) * g
            P = a * 0.03 * L + out * lerp(0.015, 0.05, g) * L + ln * t * (math.cos(b) * a + math.sin(b) * out)
            tube(pts, P, var['stamen'] * 0.8, max(0.6, 0.006 * L), 2)
            ellipsoid(pts, P[-1], [e1, e2, a], [0.02 * L] * 3, var['stamen'] * (0.8 + 0.5 * q), 3, 60)
        ellipsoid(pts, a * 0.13 * L * g, [e1, e2, a], [0.085 * L * g, 0.085 * L * g, 0.1 * L * g], (0.56, 0.68, 0.32), 4)
    calyx(pts, fr, base, L, 0.07)
    return pts.cat()


def tulip(spec, stage):
    var = TULIPS[spec['mode']]; o, ripe = OPEN[stage], RIPE[stage]
    L = spec['L'] * SIZE[stage] * 1.02
    fr = frame_of(spec, o, 78); pts = Points(); base = np.zeros(3); seed = spec['seed']; wide = spec.get('open', 1.0)
    for j in range(6):
        outer = j % 2 == 0
        phi = math.radians(spec.get('roll', 0)) + math.pi * j / 3
        th0 = math.radians(lerp(34, 56 if outer else 50, o)); th1 = math.radians(lerp(-26, (4 if outer else -9) * wide, o))
        flame = var.get('flame')

        def colour(k, f=flame, s=seed + j):
            plain = tint(var['main'] * k, var['base'], var['edge'], 0.26, 0.72, 0.13, 7)
            if f is None:
                return plain

            def painted(U, V):
                m = (np.abs(V) + 0.16 * np.sin(U * 26 + s) * U < 0.5 * (1 - U) + 0.1)[..., None]
                return np.where(m, f * k, plain(U, V))
            return painted
        petal(pts, fr, base + fr[0] * (0 if outer else 0.02 * L), L * (1.0 if outer else 0.97), th0, th1, 0.62, 0.03 * L * (1.1 if outer else 0.9), phi,
              oval(0.37 if outer else 0.35, 0.5, 0.46), greened(colour(0.72), ripe), greened(colour(1.0), ripe), cup=-0.02, ao=0.22, gloss=0.2,
              wave=lambda u, v, s=seed + j: 0.012 * u * np.sin(v * 4 + s), tip=lambda u, v: 0.06 * u ** 8 * (1 - np.abs(v)))
    if o > 0.45:
        a, e1, e2 = fr
        for k in range(6):
            out = math.cos(k * math.pi / 3 + 0.5) * e1 + math.sin(k * math.pi / 3 + 0.5) * e2
            t = np.linspace(0, 1, 8)[:, None]; P = 0.05 * L * out + a * (0.12 * L) + t * L * 0.36 * a
            tube(pts, P, np.array([0.3, 0.2, 0.3]), 0.02 * L, 2)
    calyx(pts, fr, base, L, 0.05)
    return pts.cat()


def daisy(spec, stage):
    var = DAISIES[spec['mode']]; o, ripe = OPEN[stage], RIPE[stage]
    L = spec['L'] * SIZE[stage] * 0.74; r = 0.27 * L * lerp(0.75, 1, o)
    fr = frame_of(spec, o); pts = Points(); base = np.zeros(3); seed = spec['seed']
    for row, count in ((1, 14), (0, 14)):
        for k in range(count):
            h = lily.hash2(np.array(k + 17 * row + seed), np.array(5.0))
            own = smooth(0.05 * h, 0.85 + 0.15 * h, o)
            phi = 2 * math.pi * (k + 0.5 * row + 0.2 * (h - 0.5)) / count
            petal(pts, fr, base - fr[0] * L * 0.03 * row, L * (0.98 + 0.1 * h), math.radians(lerp(12, 66, own)), math.radians(lerp(-14, 94 + 14 * h + 6 * row, own)), 1.1,
                  r * 0.85, phi, oval(0.125, 0.42, 0.24, 0.05), greened(tint(var['main'], var['base'], var['edge'], 0.34, 0.8, 0.22, 3), ripe),
                  greened(tint(var['main'] * 0.86, GREEN), ripe), cup=0.035, ao=0.5, gloss=0.08,
                  tip=lambda u, v: -0.035 * u ** 8 * np.cos(v * math.pi * 1.5) ** 2)
    calyx(pts, fr, base - fr[0] * 0.03 * L, L, lerp(0.13, 0.2, smooth(0.2, 0.8, o)))
    gold, amber = rgb('ffd23a'), rgb('d9780f')
    # Tant que la fleur est fermée, le coeur reste caché dans le bouton.
    if o > 0.12:
        disc(pts, fr, base + fr[0] * L * 0.03, r * lerp(0.5, 1, smooth(0.12, 0.75, o)), 0.16 * L, 150, lambda f, i: lerp(gold, amber, smooth(0.35, 1, f)) * (0.86 + 0.22 * ((i * 0.618) % 1)), lambda f: 3 if f > 0.8 else 1)
    return pts.cat()


def dahlia(spec, stage):
    var = DAHLIAS[spec['mode']]; o, ripe = OPEN[stage], RIPE[stage]
    L = spec['L'] * SIZE[stage] * 0.7
    fr = frame_of(spec, o); pts = Points(); base = np.zeros(3); n = 96
    for j in range(n):
        f = ((j + 0.5) / n) ** 0.62
        own = smooth(0.5 * (1 - f), 0.5 * (1 - f) + 0.5, o)
        ln = L * lerp(0.3, 1.0, f ** 0.9) * lerp(0.8, 1, own)
        main = lerp(var['heart'], var['main'], smooth(0.1, 0.55, f))
        petal(pts, fr, base + fr[0] * L * 0.2 * (1 - f) * own, ln, math.radians(lerp(6, 2 + 74 * f, own)), math.radians(lerp(-24, -22 + 128 * f, own)), 1.25, L * 0.02 + 0.1 * L * f, j * GOLDEN,
              oval(lerp(0.2, 0.17, f), 0.5, 0.52, 0.04), greened(tint(main, main * 0.55, var['tip'], 0.5, 0.74), ripe), greened(tint(main * 0.85, main * 0.6, var['tip'], 0.4, 0.8), ripe),
              cup=0.13, ao=0.55, gloss=0.1)
    calyx(pts, fr, base, L, 0.1)
    return pts.cat()


def _v(**k):
    return {a: tuple(rgb(x) for x in b) if isinstance(b, tuple) else rgb(b) for a, b in k.items()}


ROSES = dict(red=_v(main='e01828', deep='7a0614', edge='ff5a55'), pink=_v(main='f887b0', deep='c43a74', edge='ffd3e2'), cream=_v(main='fff0d0', deep='eeb46a', edge='fffaf0'),
             peach=_v(main='ffab72', deep='e8602c', edge='ffdcbc'), magenta=_v(main='cc1f7c', deep='6c0a48', edge='ff7fbe'), yellow=_v(main='ffd640', deep='e88f12', edge='fff0a4'))
SUNFLOWERS = dict(gold=_v(main='ffc414', base='f07c08', tip='ffe25a', disc=('8a9a2e', '5a2c10', 'b8641a')), lemon=_v(main='ffe04c', base='ffb41e', tip='fff29a', disc=('a8b040', '7a4414', 'd08a24')),
                  rust=_v(main='d8480f', base='7c1408', tip='ff9a2c', disc=('6a5a20', '441a0c', '8a3c10')), amber=_v(main='ff9c12', base='c43c06', tip='ffcc4a', disc=('8a8a2e', '56260e', 'a85418')))
POPPIES = dict(red=_v(main='f02414', edge='ff6a48', blotch='2c0610', stamen='54304e'), orange=_v(main='ff7a18', edge='ffb458', blotch='b03404', stamen='e0b030'), pink=_v(main='ff86a0', edge='ffd0d8', blotch='8c1c44', stamen='6a3a5c'),
               white=_v(main='faf4ec', edge='ffffff', blotch='70204c', stamen='6a3a5c'), coral=_v(main='ff5648', edge='ffa492', blotch='4a0a18', stamen='54304e'))
TULIPS = dict(red=_v(main='e2182a', base='f0c03a', edge='ff6450'), yellow=_v(main='ffd21e', base='cfd04a', edge='fff08a'), pink=_v(main='f973aa', base='fbeecb', edge='ffc8de'), purple=_v(main='8a3ac4', base='dcd0f0', edge='c48af0'),
              white=_v(main='f8f6ee', base='d4e29a', edge='ffffff'), flame=_v(main='ffdc50', base='e0d060', edge='fff0a0', flame='e6301c'), orange=_v(main='ff8420', base='ffd050', edge='ffb868'))
DAISIES = dict(white=_v(main='fbfaf4', base='dfe6b4', edge='ffffff'), pink=_v(main='f97cb4', base='b8246c', edge='ffc4de'), lilac=_v(main='b890f4', base='7040c0', edge='dcc8ff'), magenta=_v(main='d42a86', base='701050', edge='fa78bc'),
               blue=_v(main='78a4fa', base='3850c4', edge='bcd4ff'))
DAHLIAS = dict(red=_v(main='d81a30', heart='8c0a20', tip='ff6a5c'), coral=_v(main='ff7852', heart='e03c2c', tip='ffc49a'), purple=_v(main='9a34b8', heart='5c1280', tip='dc92f4'), pink=_v(main='f878b0', heart='d03880', tip='ffd4e6'),
               yellow=_v(main='ffc832', heart='f08a14', tip='fff0a0'), white=_v(main='faf2e4', heart='f0d080', tip='ffffff'), magenta=_v(main='d0207c', heart='7c0c50', tip='ffa0d0'))


def lay(modes, scale, mirror=False, **k):
    """Même équilibre que les lys : une grande fleur en haut, les autres autour, des boutons entre elles."""
    slots = [(0.50, 0.21, 560, 10, 34, None), (0.85, 0.34, 430, -40, 28, None), (0.19, 0.37, 400, 42, 30, None), (0.71, 0.55, 500, -20, 30, None), (0.32, 0.60, 470, 24, 36, None),
             (0.89, 0.11, 300, -46, 40, None), (0.14, 0.13, 400, 32, 32, None), (0.58, 0.78, 440, -10, 26, None), (0.13, 0.81, 350, 36, 28, None), (0.53, 0.415, 270, -24, 44, None),
             (0.33, 0.045, 220, 10, 40, 3), (0.97, 0.49, 210, -20, 30, 4), (0.035, 0.49, 210, 30, 30, 3), (0.70, 0.035, 210, -10, 40, 4), (0.90, 0.73, 200, -25, 30, 4)]
    out = []
    for i, (x, y, w, yaw, pitch, cap) in enumerate(slots):
        f = dict(mode=modes[i % len(modes)], x=1 - x if mirror else x, y=y, w=w * scale, yaw=-yaw if mirror else yaw, pitch=pitch, roll=(i * 37) % 60 - 30, **k)
        if cap is not None:
            f['cap'] = cap
        out.append(f)
    return out


GARDENS = {
    'roses': dict(make=rose, flowers=lay(['red', 'pink', 'cream', 'yellow', 'peach', 'pink', 'peach', 'magenta', 'red', 'cream'], 0.86, True), leaves=(26, 0.75, 1.25), stem=8, sprigs=4),
    'tournesols': dict(make=sunflower, flowers=lay(['gold', 'lemon', 'amber', 'gold', 'rust', 'amber', 'lemon', 'gold', 'amber', 'lemon'], 0.92), leaves=(20, 0.8, 1.9), stem=11, sprigs=3),
    'coquelicots': dict(make=poppy, flowers=lay(['red', 'coral', 'red', 'orange', 'red', 'pink', 'orange', 'red', 'coral', 'white'], 0.9, True), leaves=(26, 0.8, 0.6), stem=5, sprigs=0),
    'tulipes': dict(make=tulip, flowers=lay(['red', 'purple', 'yellow', 'pink', 'flame', 'white', 'pink', 'orange', 'purple', 'white'], 1.08), leaves=(20, 1.15, 1.7), stem=9, sprigs=0),
    'marguerites': dict(make=daisy, flowers=lay(['white', 'pink', 'lilac', 'white', 'magenta', 'white', 'pink', 'white', 'blue', 'lilac'], 0.88, True), leaves=(26, 0.8, 0.6), stem=6, sprigs=2),
    'dahlias': dict(make=dahlia, flowers=lay(['coral', 'purple', 'white', 'red', 'yellow', 'pink', 'magenta', 'pink', 'purple', 'yellow'], 0.9), leaves=(24, 0.8, 1.3), stem=8, sprigs=3),
}
for g in GARDENS['tulipes']['flowers']:
    g['pitch'] = 58 + g['pitch'] % 12; g['yaw'] *= 0.7
