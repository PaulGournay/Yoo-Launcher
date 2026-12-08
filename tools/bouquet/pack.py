import math, struct, zlib, pickle
import numpy as np
import sys
import os, tempfile
HERE = os.path.dirname(os.path.abspath(__file__))
WORK = os.path.join(tempfile.gettempdir(), 'yoo-bouquet') + os.sep
os.makedirs(WORK, exist_ok=True)
BIN = os.path.join(HERE, '..', '..', 'app', 'src', 'main', 'res', 'raw', 'bouquet.bin')
sys.path.insert(0, HERE)
from raster import GLYPHS
parts = pickle.load(open(WORK + 'parts.pkl', 'rb'))
leaves, grass, flowers, sparks, COLS, ROWS = parts['leaves'], parts['grass'], parts['flowers'], parts['sparks'], parts['COLS'], parts['ROWS']
AW = 2048


def skyline(items):
    sky = np.zeros(AW, np.int64)
    pos = {}
    for key, w, h in sorted(items, key=lambda it: (-it[2], -it[1])):
        best = None
        for x in range(0, AW - w + 1):
            y = sky[x:x + w].max()
            if best is None or y < best[0]:
                best = (y, x)
        y, x = best
        pos[key] = (x, int(y)); sky[x:x + w] = y + h
    return pos, int(sky.max())


best = None
for cap in (8, 11, 16, 32):
    for fl in flowers:
        fl['perRow'] = max(1, min(fl['n'], cap, AW // fl['head']['w']))
    items = [('leaves', leaves['w'], leaves['h']), ('grass', grass['w'], grass['h'])]
    for i, fl in enumerate(flowers):
        items.append((('stem', i), fl['stem']['w'], fl['stem']['h']))
        items.append((('head', i), fl['head']['w'] * fl['perRow'], fl['head']['h'] * math.ceil(fl['n'] / fl['perRow'])))
    pos, AH = skyline(items)
    print('perRow cap', cap, 'atlas height', AH)
    if best is None or AH < best[1]:
        best = (cap, AH, pos)
cap, AH, pos = best
for fl in flowers:
    fl['perRow'] = max(1, min(fl['n'], cap, AW // fl['head']['w']))
idx = np.zeros((AH, AW), np.uint8); rgb = np.zeros((AH, AW, 3), np.uint8); od = np.zeros((AH, AW), np.uint8)


def put(key, ch, col, o=None):
    x0, y0 = pos[key]; h, w = ch.shape
    idx[y0:y0 + h, x0:x0 + w] = ch; rgb[y0:y0 + h, x0:x0 + w] = col
    if o is not None:
        od[y0:y0 + h, x0:x0 + w] = o


put('leaves', leaves['ch'], leaves['rgb'], leaves['od'])
put('grass', grass['ch'], grass['rgb'], grass['od'])
for i, fl in enumerate(flowers):
    put(('stem', i), fl['stem']['ch'], fl['stem']['rgb'], fl['stem']['od'])
    hd = fl['head']
    for s, (ch, col) in enumerate(hd['stages']):
        x0, y0 = pos[('head', i)]
        x0 += (s % fl['perRow']) * hd['w']; y0 += (s // fl['perRow']) * hd['h']
        idx[y0:y0 + hd['h'], x0:x0 + hd['w']] = ch
        rgb[y0:y0 + hd['h'], x0:x0 + hd['w']] = col


def sprite(s, key):
    return struct.pack('>hhHHHH', s['gx'], s['gy'], s['w'], s['h'], *pos[key])


blob = struct.pack('>4sHHHHB', b'BQT3', COLS, ROWS, AW, AH, len(GLYPHS)) + GLYPHS.encode('ascii')
blob += sprite(leaves, 'leaves') + sprite(grass, 'grass') + struct.pack('>f', 1.4) + struct.pack('>B', len(flowers))
for i, fl in enumerate(flowers):
    blob += sprite(fl['head'], ('head', i)) + struct.pack('>BB', fl['n'], fl['perRow']) + sprite(fl['stem'], ('stem', i))
    blob += struct.pack('>8f', fl['start'], fl['end'], fl['baseRow'], fl['attachRow'], fl['amp'], fl['delay'], fl['phase'], fl['period'])
blob += struct.pack('>H', len(sparks)) + b''.join(struct.pack('>HH', c, r) for c, r in sparks)
blob += idx.tobytes() + rgb.tobytes() + od.tobytes()
z = zlib.compress(blob, 9)
open(BIN, 'wb').write(z)
area = sum(fl['head']['w'] * fl['head']['h'] for fl in flowers)
print('atlas', AW, AH, 'raw', len(blob), 'zlib', len(z), 'head cells area', area, 'sparks', len(sparks))
