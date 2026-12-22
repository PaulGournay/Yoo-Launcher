import numpy as np, math, colorsys
from scipy import ndimage as ndi

CW, CH = 8, 10
RAMP = ":=+*oxae%#&$8@"
GLYPHS = RAMP + "-_/\\()|'"
GI = {c: i + 1 for i, c in enumerate(GLYPHS)}


def splat(P, C, part, d, x0, y0, w, h):
    ix = np.floor(P[:, 0] - x0).astype(np.int64); iy = np.floor(P[:, 1] - y0).astype(np.int64)
    ok = (ix >= 0) & (iy >= 0) & (ix < w) & (iy < h)
    ix, iy, z = ix[ok], iy[ok], P[ok, 2]
    C, part, d = C[ok], part[ok], d[ok]
    lin = iy * w + ix
    # Le dernier écrit gagne : trié du plus loin au plus proche, chaque pixel garde le point de devant.
    sel = np.argsort(z, kind='stable')
    rgb = np.zeros((h * w, 3), np.float32); cov = np.zeros(h * w, np.float32)
    pb = np.zeros(h * w, np.uint8); db = np.zeros(h * w, np.float32)
    rgb[lin[sel]] = C[sel]; cov[lin[sel]] = 1; pb[lin[sel]] = part[sel]; db[lin[sel]] = d[sel]
    rgb = rgb.reshape(h, w, 3); cov = cov.reshape(h, w); pb = pb.reshape(h, w); db = db.reshape(h, w)
    holes = (cov == 0) & (ndi.uniform_filter(cov, 3) >= 5 / 9)
    if holes.any():
        k = np.ones((3, 3))
        s = np.stack([ndi.convolve(rgb[..., i] * cov, k, mode='constant') for i in range(3)], -1)
        n = ndi.convolve(cov, k, mode='constant')[..., None]
        rgb[holes] = (s / np.maximum(n, 1))[holes]
        pb[holes] = ndi.maximum_filter(pb, 3)[holes]
        cov[holes] = 1
    return rgb, cov, pb, db


def lift(col, dark=0.38):
    h, s, v = colorsys.rgb_to_hsv(*col)
    return np.array(colorsys.hsv_to_rgb(h, min(1, s * 1.1), dark + (1 - dark) * v))


def dir_char(ang):
    if ang < 22 or ang >= 158:
        return '-'
    if ang < 67:
        return '/'
    if ang < 113:
        return '|'
    return '\\'


def cells(rgb, cov, part=None, dirs=None, order=None, thresh=0.3, dark=0.38):
    h, w = cov.shape
    rows, cols = h // CH, w // CW
    cv = cov.reshape(rows, CH, cols, CW).mean((1, 3))
    prem = (rgb * cov[..., None]).reshape(rows, CH, cols, CW, 3).sum((1, 3))
    asum = cov.reshape(rows, CH, cols, CW).sum((1, 3))
    gy, gx = np.gradient(ndi.gaussian_filter(cv, 0.7))
    ch = np.zeros((rows, cols), np.uint8); out = np.zeros((rows, cols, 3), np.uint8); od = np.zeros((rows, cols), np.uint8)
    pc = None
    if part is not None:
        pc = [(part == k).reshape(rows, CH, cols, CW).sum((1, 3)) for k in range(6)]
    for r in range(rows):
        for c in range(cols):
            if cv[r, c] == 0:
                continue
            special = None
            if pc is not None:
                blk = (slice(r * CH, (r + 1) * CH), slice(c * CW, (c + 1) * CW))
                if pc[3][r, c] >= 6:
                    special = ('@', 3)
                elif pc[4][r, c] >= 6:
                    special = ('*', 4)
                elif pc[2][r, c] >= 5:
                    dd = dirs[blk][part[blk] == 2]
                    special = (dir_char(float(np.median(dd))), 2)
            if special is None and cv[r, c] < thresh:
                continue
            if special is not None:
                m = part[blk] == special[1]
                col = rgb[blk][m].mean(0)
                char = special[0]
            else:
                col = np.clip(prem[r, c] / max(asum[r, c], 1e-6), 0, 1)
                lum = 0.2126 * col[0] + 0.7152 * col[1] + 0.0722 * col[2]
                if cv[r, c] < 0.7:
                    tx, ty = -gy[r, c], gx[r, c]
                    ang = math.degrees(math.atan2(-ty, tx)) % 180
                    if ang < 22 or ang >= 158:
                        char = '_' if gy[r, c] > 0 else '-'
                    elif ang < 67:
                        char = '/'
                    elif ang < 113:
                        char = '(' if gx[r, c] > 0 else ')'
                    else:
                        char = '\\'
                else:
                    char = RAMP[min(len(RAMP) - 1, int((max(col) ** 0.85) * len(RAMP) * 1.05))]
            ch[r, c] = GI[char]
            out[r, c] = (lift(np.clip(col, 0, 1), dark) * 255).astype(np.uint8)
            if order is not None:
                o = order[r * CH:(r + 1) * CH, c * CW:(c + 1) * CW]
                o = o[o < 8]
                od[r, c] = int(np.clip(float(np.median(o)) if o.size else 0.5, 0, 1) * 254) + 1
    return ch, out, od
