import numpy as np, math

VIEW = np.array([0.0, 0.0, 1.0])
LIGHT = np.array([-0.35, -0.55, 0.75]); LIGHT /= np.linalg.norm(LIGHT)
from scipy.interpolate import PchipInterpolator
KEYS = 12
STAGES = 32
_x = np.linspace(0, KEYS - 1, STAGES)
SIZE = PchipInterpolator(np.arange(KEYS), [0.34, 0.46, 0.58, 0.7, 0.8, 0.88, 0.94, 0.98, 1.0, 1.0, 1.0, 1.0])(_x)
OPEN = np.clip(PchipInterpolator(np.arange(KEYS), [0, 0, 0, 0, 0.05, 0.13, 0.24, 0.37, 0.52, 0.68, 0.85, 1.0])(_x), 0, 1)
RIPE = np.clip(PchipInterpolator(np.arange(KEYS), [0, 0.08, 0.3, 0.62, 0.85, 1, 1, 1, 1, 1, 1, 1])(_x), 0, 1)
GREEN = np.array([0.36, 0.6, 0.2])

VARIETIES = {
    'red': dict(main=(0.86, 0.1, 0.08), throat=(0.98, 0.72, 0.12), back=(0.7, 0.08, 0.06), spots=False),
    'pink': dict(main=(0.93, 0.32, 0.55), throat=(0.98, 0.9, 0.75), back=(0.92, 0.62, 0.72), spots=True, edge=(0.99, 0.93, 0.95)),
    'white': dict(main=(0.97, 0.97, 0.94), throat=(0.85, 0.92, 0.45), back=(0.9, 0.93, 0.82), spots=False),
    'yellow': dict(main=(0.99, 0.82, 0.12), throat=(0.99, 0.6, 0.08), back=(0.92, 0.75, 0.2), spots=True),
    'orange': dict(main=(0.98, 0.46, 0.06), throat=(0.99, 0.7, 0.2), back=(0.9, 0.4, 0.1), spots=True),
    'cream': dict(main=(0.99, 0.92, 0.74), throat=(0.98, 0.78, 0.35), back=(0.93, 0.88, 0.7), spots=False),
    'magenta': dict(main=(0.82, 0.12, 0.52), throat=(0.99, 0.85, 0.9), back=(0.72, 0.2, 0.5), spots=True, edge=(0.95, 0.6, 0.8)),
}


def smooth(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


def basis(axis):
    a = axis / np.linalg.norm(axis)
    ref = np.array([0.0, -1.0, 0.0]) if abs(a[1]) < 0.9 else np.array([0.0, 0.0, 1.0])
    e1 = np.cross(a, ref); e1 /= np.linalg.norm(e1)
    e2 = np.cross(a, e1)
    return a, e1, e2


def direction(yaw, pitch):
    y, p = math.radians(yaw), math.radians(pitch)
    return np.array([math.sin(y) * math.cos(p), -math.sin(p), math.cos(y) * math.cos(p)])


def profile(L, th0, th1, p, n, r0):
    u = np.linspace(0, 1, n)
    th = th0 + (th1 - th0) * u ** p
    du = L / (n - 1)
    s, c = np.sin(th) * du, np.cos(th) * du
    R = r0 + np.concatenate([[0], np.cumsum((s[1:] + s[:-1]) / 2)])
    Z = np.concatenate([[0], np.cumsum((c[1:] + c[:-1]) / 2)])
    return u, th, R, Z


def bud_tip(th0, p):
    lo, hi = -2.5, th0
    for _ in range(50):
        mid = (lo + hi) / 2
        _, _, R, _ = profile(1.0, th0, mid, p, 200, 0.04)
        if R[-1] > 0.025:
            hi = mid
        else:
            lo = mid
    return (lo + hi) / 2


BUD_TH0, BUD_P = math.radians(9), 2.4
BUD_TH1 = bud_tip(BUD_TH0, BUD_P)


def hash2(a, b):
    return np.modf(np.abs(np.sin(a * 12.9898 + b * 78.233) * 43758.5453))[0]


def tepal_colour(var, u, v, inner, ripe, spot_seed):
    main = np.array(var['main']); throat = np.array(var['throat']); back = np.array(var['back'])
    U = u[:, None] * np.ones_like(v)[None, :]
    V = np.ones_like(u)[:, None] * v[None, :]
    if inner:
        c = main[None, None, :] * np.ones(U.shape + (1,))
        if 'edge' in var:
            e = smooth(0.45, 0.95, np.abs(V))[..., None]
            c = c * (1 - e) + np.array(var['edge']) * e
        t = (1 - smooth(0.08, 0.38, U))[..., None]
        c = c * (1 - t) + throat * t
        rib = (smooth(0.14, 0.0, np.abs(V)) * smooth(0.1, 0.3, U) * (1 - smooth(0.6, 0.9, U)))[..., None]
        c = c * (1 - 0.35 * rib) + np.array([1.0, 1.0, 0.95]) * 0.35 * rib
        if var['spots']:
            iu = np.floor(U / 0.04); iv = np.floor(V / 0.16)
            h = hash2(iu + spot_seed, iv)
            m = ((h > 0.82) & (U > 0.12) & (U < 0.55) & (np.abs(V) < 0.75))[..., None]
            c = np.where(m, np.array([0.32, 0.04, 0.1]), c)
    else:
        c = back[None, None, :] * np.ones(U.shape + (1,))
        g = (1 - smooth(0.05, 0.45, U) * (1 - 0.6 * smooth(0.2, 0.0, np.abs(V))))[..., None] * 0.7
        c = c * (1 - g) + GREEN * g
    r = ripe
    return c * r + GREEN * (1 - r) * (0.85 + 0.15 * U[..., None])


class Points:
    def __init__(self):
        self.p = []; self.c = []; self.part = []; self.dir = []

    def add(self, P, C, part, d=None):
        P = P.reshape(-1, 3); C = C.reshape(-1, 3)
        self.p.append(P); self.c.append(C)
        self.part.append(np.full(len(P), part, np.uint8))
        self.dir.append(np.zeros(len(P), np.float32) if d is None else np.broadcast_to(d, (len(P),)).astype(np.float32))

    def cat(self):
        return np.concatenate(self.p), np.concatenate(self.c), np.concatenate(self.part), np.concatenate(self.dir)


def shade(n, C, translucent=0.25):
    ndl = np.einsum('...k,k->...', n, LIGHT)
    lit = 0.4 + 0.6 * np.clip(ndl, 0, 1) + translucent * np.clip(-ndl, 0, 1)
    return C * lit[..., None]


def tube(pts, P, C, radius, part, z_bias=0.0):
    seg = np.diff(P, axis=0)
    length = np.linalg.norm(seg[:, :2], axis=1).sum()
    n = max(8, int(length * 2.5))
    t = np.linspace(0, 1, n)
    idx = t * (len(P) - 1)
    i0 = np.minimum(idx.astype(int), len(P) - 2); f = (idx - i0)[:, None]
    Q = P[i0] * (1 - f) + P[i0 + 1] * f
    Cq = C[i0] * (1 - f) + C[i0 + 1] * f if C.ndim == 2 else np.broadcast_to(C, Q.shape)
    d2 = (P[i0 + 1] - P[i0])[:, :2]
    ang = np.degrees(np.arctan2(-d2[:, 1], d2[:, 0])) % 180
    r = max(0.6, radius)
    g = np.arange(-r, r + 0.01, 0.6)
    ox, oy = np.meshgrid(g, g)
    keep = ox ** 2 + oy ** 2 <= r * r
    ox, oy = ox[keep], oy[keep]
    bulge = np.sqrt(np.clip(r * r - ox ** 2 - oy ** 2, 0, None))
    X = Q[:, None, :] + np.stack([ox, oy, bulge + z_bias], -1)[None]
    lit = (0.75 + 0.25 * (-ox - oy) / (2 * r))[None, :, None]
    pts.add(X, Cq[:, None, :] * lit, part, np.repeat(ang, len(ox)))


def ellipsoid(pts, centre, axes, radii, colour, part, n=900):
    rng = np.random.default_rng(int(abs(centre[0] * 7 + centre[1] * 13)) % 1000)
    m = max(n, int(4 * max(radii) ** 2 * 3))
    phi = rng.uniform(0, 2 * np.pi, m); ct = rng.uniform(-1, 1, m); st = np.sqrt(1 - ct * ct)
    unit = np.stack([st * np.cos(phi), st * np.sin(phi), ct], -1)
    local = unit * np.array(radii)
    P = centre + local @ np.array(axes)
    nrm = (unit / np.array(radii)) @ np.array(axes); nrm /= np.linalg.norm(nrm, axis=1, keepdims=True)
    vis = nrm[:, 2] > -0.05
    C = shade(nrm[vis], np.broadcast_to(np.array(colour), (vis.sum(), 3)), 0)
    pts.add(P[vis], C, part)


def head_points(spec, stage):
    var = VARIETIES[spec['mode']]
    o = OPEN[stage]; size = SIZE[stage]; ripe = RIPE[stage]
    L = spec['L'] * size
    turn = smooth(0.0, 0.6, o)
    ax_bud = direction(spec['yaw'] * 0.4, spec.get('bud_pitch', 62))
    ax_open = direction(spec['yaw'], spec['pitch'])
    axis = ax_bud * (1 - turn) + ax_open * turn
    a, e1, e2 = basis(axis)
    th0 = BUD_TH0 + (math.radians(spec.get('th0', 38)) - BUD_TH0) * o
    th1 = BUD_TH1 + (math.radians(spec.get('th1', 128)) - BUD_TH1) * o ** 0.85
    p = BUD_P + (1.7 - BUD_P) * o
    r0 = 0.04 * L
    nu = max(40, int(L * 2.2)); nv = max(16, int(L * 0.9))
    u, th, R, Z = profile(L, th0, th1, p, nu, r0)
    v = np.linspace(-1, 1, nv)
    pts = Points()
    base = np.zeros(3)
    for k in range(6):
        inner = k % 2 == 1
        phi = math.radians(spec.get('roll', 0) + 60 * k)
        hwr = 0.21 if inner else 0.16
        shape = (u ** 0.55 * (1 - u) ** 0.85); shape /= shape.max()
        hw = hwr * L * shape + 0.02 * L * (1 - u)
        Rk = R * (0.955 if inner else 1.0)
        Rk = np.maximum(Rk, 1e-3)
        psi = np.clip(v[None, :] * hw[:, None] / Rk[:, None], -math.pi / 6 * 1.18, math.pi / 6 * 1.18)
        ang = phi + psi
        rhat = np.cos(ang)[..., None] * e1 + np.sin(ang)[..., None] * e2
        n_in = -np.cos(th)[:, None, None] * rhat + np.sin(th)[:, None, None] * a
        cup = 0.05 * L * o * v[None, :] ** 2
        P = base + Z[:, None, None] * a + Rk[:, None, None] * rhat + n_in * cup[..., None]
        facing = np.einsum('...k,k->...', n_in, VIEW) > 0
        ci = tepal_colour(var, u, v, True, ripe, k * 3.1 + spec.get('seed', 0))
        co = tepal_colour(var, u, v, False, ripe, 0)
        C = np.where(facing[..., None], shade(n_in, ci), shade(-n_in, co, 0.35))
        if inner and o < 0.3:
            P = P - a * (0.0 * L)
        pts.add(P, C, 1)
    if o > 0.05:
        grow = smooth(0.05, 0.7, o)
        Ls = 0.72 * L * (0.55 + 0.45 * grow)
        up = np.array([0.0, -1.0, 0.0]) - a * a[1] * -1.0
        up = up - a * np.dot(up, a); nu_ = np.linalg.norm(up); up = up / nu_ if nu_ > 1e-3 else e1
        for k in range(6):
            phi = math.radians(spec.get('roll', 0) + 30 + 60 * k)
            out = math.cos(phi) * e1 + math.sin(phi) * e2
            beta = math.radians(5 + 20 * grow)
            t = np.linspace(0, 1, 20)[:, None]
            P = base + a * (0.04 * L) + Ls * t * (math.cos(beta) * a + math.sin(beta) * out) + up * (0.14 * Ls * grow) * t ** 2
            tube(pts, P, np.array([0.86, 0.88, 0.62]), max(0.6, 0.009 * L), 2)
            tip = P[-1]
            side = np.cross(a, out); side /= np.linalg.norm(side)
            ellipsoid(pts, tip, [side, out, a], [0.07 * L, 0.028 * L, 0.028 * L], (0.62, 0.28, 0.08) if spec['mode'] != 'white' else (0.85, 0.6, 0.15), 3)
        t = np.linspace(0, 1, 20)[:, None]
        P = base + a * (0.04 * L) + 0.86 * Ls * t * a + up * (0.1 * Ls * grow) * t ** 2
        tube(pts, P, np.array([0.7, 0.82, 0.5]), max(0.7, 0.012 * L), 2)
        ellipsoid(pts, P[-1], [e1, e2, a], [0.045 * L] * 3, (0.55, 0.62, 0.28), 4)
    ellipsoid(pts, base - a * 0.03 * L, [e1, e2, a], [0.07 * L, 0.07 * L, 0.09 * L], GREEN * 0.85, 5)
    return pts.cat()
