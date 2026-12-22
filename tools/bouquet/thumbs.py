"""Vignettes des bouquets pour les réglages : la grande fleur de chaque bouquet, ou le jardin composé en entier, en version nuit et jour, sur fond transparent."""
import colorsys, os, struct, sys, zlib
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', '..', 'app', 'src', 'main', 'res')
NAMES = ['lys', 'roses', 'tournesols', 'coquelicots', 'tulipes', 'marguerites', 'dahlias']
SCENES = ['cure', 'avril', 'ete', 'blanc', 'champ', 'pastel', 'muret', 'terrasse']


def big_head(path):
    d = zlib.decompress(open(path, 'rb').read()); p = 4
    cols, rows, aw, ah, n = struct.unpack_from('>4HB', d, p); p += 9 + n + 2 * 12 + 4
    count = d[p]; p += 1; heads = []
    for _ in range(count):
        head = struct.unpack_from('>2h4H', d, p); stages, per = struct.unpack_from('>2B', d, p + 12); p += 14 + 12 + 32
        heads.append((head, stages, per))
    p += 2 + 4 * struct.unpack_from('>H', d, p)[0]
    k = aw * ah; cells = np.frombuffer(d, np.uint8, k, p).reshape(ah, aw); rgb = np.frombuffer(d, np.uint8, 3 * k, p + k).reshape(ah, aw, 3)
    (gx, gy, w, h, ax, ay), stages, per = max(heads, key=lambda x: x[0][2] * x[0][3])
    s = stages - 1; at = (slice(ay + s // per * h, ay + s // per * h + h), slice(ax + s % per * w, ax + s % per * w + w))
    m = cells[at] > 0; ys, xs = np.nonzero(m); box = (slice(ys.min(), ys.max() + 1), slice(xs.min(), xs.max() + 1))
    return rgb[at][box], m[box]


def scene(path):
    """Tout le jardin ouvert, une case par pixel, superposé comme dans l'appli."""
    d = zlib.decompress(open(path, 'rb').read())
    cols, rows, aw, ah, n = struct.unpack_from('>4HB', d, 4); p = 13 + n
    leaves, grass = struct.unpack_from('>2h4H', d, p), struct.unpack_from('>2h4H', d, p + 12); p += 28
    count = d[p]; p += 1; heads, stems = [], []
    for _ in range(count):
        gx, gy, w, h, ax, ay, stages, per = struct.unpack_from('>2h4H2B', d, p); s = stages - 1
        heads.append((gx, gy, w, h, ax + s % per * w, ay + s // per * h)); stems.append(struct.unpack_from('>2h4H', d, p + 14)); p += 58
    p += 2 + 4 * struct.unpack_from('>H', d, p)[0]
    k = aw * ah; cells = np.frombuffer(d, np.uint8, k, p).reshape(ah, aw); rgb = np.frombuffer(d, np.uint8, 3 * k, p + k).reshape(ah, aw, 3)
    out = np.zeros((rows, cols, 3), np.uint8); mask = np.zeros((rows, cols), bool)
    for gx, gy, w, h, ax, ay in stems + [leaves] + heads + [grass]:
        x0, y0, x1, y1 = max(0, gx), max(0, gy), min(cols, gx + w), min(rows, gy + h)
        if x1 > x0 and y1 > y0:
            at = (slice(ay + y0 - gy, ay + y1 - gy), slice(ax + x0 - gx, ax + x1 - gx)); m = cells[at] > 0
            out[y0:y1, x0:x1][m] = rgb[at][m]; mask[y0:y1, x0:x1] |= m
    return out, mask


def day(c):
    h, l, s = colorsys.rgb_to_hls(*(c / 255)); t = min(1, max(0, (l - 0.6) / 0.32)); white = t * t * (3 - 2 * t) * max(0, 1 - (int(max(c)) - int(min(c))) / 70)
    return [int(255 * v) for v in colorsys.hls_to_rgb(h, 0.12 + 0.4 * l + 0.24 * white, min(1, s * 1.5) * (1 - 0.65 * (lambda t: t * t * (3 - 2 * t))(min(1, max(0, (l - 0.72) / 0.23)))))]


def main():
    out = os.path.join(RES, 'drawable-nodpi')
    for name in NAMES + SCENES:
        path = os.path.join(sys.argv[1] if len(sys.argv) > 1 else os.path.join(RES, 'raw'), 'bouquet.bin' if name == 'lys' else f'bouquet_{name}.bin')
        rgb, m = (scene if name in SCENES else big_head)(path)
        for mode in ('night', 'day'):
            c = rgb if mode == 'night' else np.array([[day(x) for x in row] for row in rgb], np.uint8)
            img = Image.fromarray(np.dstack([c, m * 255]).astype(np.uint8), 'RGBA')
            if name in SCENES:
                img.resize((312, round(312 * img.height * 1.25 / img.width)), Image.BICUBIC).save(os.path.join(out, f'flower_{name}_{mode}.webp'), quality=84)
                continue
            w, h = img.size; f = 232 / max(w, h * 1.25)
            img = img.resize((round(w * f), round(h * 1.25 * f)), Image.BICUBIC)
            tile = Image.new('RGBA', (240, 240)); tile.paste(img, ((240 - img.width) // 2, (240 - img.height) // 2)); tile.save(os.path.join(out, f'flower_{name}_{mode}.webp'), quality=88)


main()
