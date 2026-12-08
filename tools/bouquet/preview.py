import sys, math, struct, zlib, colorsys
import numpy as np
from PIL import Image, ImageDraw, ImageFont

import os
BIN = next((a for a in sys.argv[1:] if a.endswith('.bin')), os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'app', 'src', 'main', 'res', 'raw', 'bouquet.bin'))
raw = zlib.decompress(open(BIN, 'rb').read())
off = 0


def rd(fmt):
    global off
    v = struct.unpack_from(fmt, raw, off); off += struct.calcsize(fmt)
    return v


magic, COLS, ROWS, AW, AH, NG = rd('>4sHHHHB')
assert magic == b'BQT3'
GLYPHS = raw[off:off + NG].decode(); off += NG
RAMPN = 14


def spr():
    gx, gy, w, h, ax, ay = rd('>hhHHHH')
    return dict(gx=gx, gy=gy, w=w, h=h, ax=ax, ay=ay)


leaves = spr()
grass = spr(); GRASS_AMP, = rd('>f')
nf, = rd('>B')
flowers = []
for _ in range(nf):
    head = spr(); n, per = rd('>BB'); stem = spr()
    start, end, baseRow, attachRow, amp, delay, phase, period = rd('>8f')
    flowers.append(dict(head=head, n=n, per=per, stem=stem, start=start, end=end, baseRow=baseRow, attachRow=attachRow, amp=amp, delay=delay, phase=phase, period=period))
ns, = rd('>H')
sparks = [rd('>HH') for _ in range(ns)]
IDX = np.frombuffer(raw, np.uint8, AW * AH, off).reshape(AH, AW); off += AW * AH
RGB = np.frombuffer(raw, np.uint8, AW * AH * 3, off).reshape(AH, AW, 3).astype(np.float32) / 255; off += AW * AH * 3
ORD = np.frombuffer(raw, np.uint8, AW * AH, off).reshape(AH, AW).astype(np.float32) / 255

DW, SH = 1080, 2400
LIFT = 0
cw = DW / COLS; chh = cw * 1.25
BH = int(ROWS * chh)
font_path = '/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf'
size = 100 * cw / ImageFont.truetype(font_path, 100).getlength('M')
font = ImageFont.truetype(font_path, size)
asc, desc = font.getmetrics()
baseline = chh / 2 - (-asc + desc) / 2
SW, SHt = math.ceil(cw) + 2, math.ceil(chh) + 2
gl = Image.new('L', (SW * NG, SHt))
gd = ImageDraw.Draw(gl)
for i, c in enumerate(GLYPHS):
    gd.text((i * SW + 1, 1 + baseline), c, fill=255, font=font, anchor='ls')
GATL = np.asarray(gl).astype(np.float32) / 255
STYLES = {'nuit': ((0, 0, 0), 0.8), 'jour': ((255, 255, 255), 0.85)}
FETCH = {'n': 0, 'px': 0}


def day_rgb(arr):
    flat = arr.reshape(-1, 3); out = np.zeros_like(flat)
    for i in np.nonzero(flat.any(1))[0]:
        h, l, s = colorsys.rgb_to_hls(*flat[i])
        out[i] = colorsys.hls_to_rgb(h, 0.12 + 0.4 * l, min(1, s * 1.5))
    return out.reshape(arr.shape)


RGB_DAY = None


def smooth(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


GUST = 9.0


def gust(t):
    k = np.floor(t / GUST); tau = t - k * GUST
    strength = 0.65 + 0.35 * np.modf(np.abs(np.sin(k * 12.9898) * 43758.5453))[0]
    g = np.where(tau < 1.4, (1 - np.cos(np.pi * tau / 1.4)) / 2, np.exp(-(tau - 1.4) / 1.6) * np.cos(2 * np.pi * (tau - 1.4) / 2.6))
    return 0.9 * strength * g


def wind(fl, t):
    if t <= 0 or True:
        return 0.0
    sway = 0.3 * math.sin(2 * math.pi * t / fl['period'] + fl['phase'])
    return float((sway + gust(t - 1.5 - fl['delay'])) * fl['amp'] * cw * smooth(0, 3, t))


def glyph_alpha(gi, c, f, tick):
    period = 4.0 + np.mod(c[0] * 7.0 + c[1] * 3.0, 9.0)
    h = np.modf(np.abs(np.sin(c[0] * 12.9898 + c[1] * 78.233 + np.floor(tick / period) * 0.618) * 43758.5453))[0]
    k = gi - 1
    alt = np.where(np.mod(c[0] + c[1], 2) == 0, np.mod(k + 1, RAMPN), np.mod(k + RAMPN - 1, RAMPN))
    k = np.where((h < 0.08) & (k < RAMPN) & (k >= 0), alt, k)
    tx = (np.maximum(k, 0) * SW + np.floor(1 + f[0])).astype(np.int32); ty = np.floor(1 + f[1]).astype(np.int32)
    return GATL[np.clip(ty, 0, SHt - 1), np.clip(tx, 0, GATL.shape[1] - 1)]


def sample(sp, qx, qy, colors, tick, reveal=None, stage=None, per=1, k=0.0, bg=(0, 0, 0), strength=1.0):
    cx = np.floor(qx / cw); cy = np.floor(qy / chh)
    lx = (cx - sp['gx']).astype(np.int32); ly = (cy - sp['gy']).astype(np.int32)
    ok = (lx >= 0) & (ly >= 0) & (lx < sp['w']) & (ly < sp['h'])
    lx, ly = np.where(ok, lx, 0), np.where(ok, ly, 0)
    ax, ay = sp['ax'] + lx, sp['ay'] + ly
    if stage is not None:
        row = stage // per
        ax = ax + (stage - row * per) * sp['w']; ay = ay + row * sp['h']
    gi = IDX[ay, ax].astype(np.int32) * ok
    hit = int((gi > 0).sum())
    FETCH['n'] += int(ok.sum()) + 2 * hit + (hit if reveal is not None else 0)
    ga = glyph_alpha(gi, (cx, cy), (qx - cx * cw, qy - cy * chh), tick) * (gi > 0) * strength
    alpha = np.where(gi > 0, np.maximum(k, ga), 0.0)
    out = np.dstack([colors[ay, ax] * ga[..., None] + np.array(bg, np.float32) / 255 * (alpha - ga)[..., None], alpha])
    if reveal is not None:
        out = out * np.clip((reveal - ORD[ay, ax]) * 30, 0, 1)[..., None]
    return out


def taps(fn, px, py, o, old):
    if old:
        return fn(px - o, py)
    oi = np.floor(o); of = (o - oi)[..., None]
    a = fn(px - oi, py)
    if np.any(of > 0):
        a = a * (1 - of) + fn(px - oi - 1, py) * of
    return a


def rect_px(sp, margin):
    x0 = max(0, int((sp['gx'] - margin) * cw)); x1 = min(DW, int(math.ceil((sp['gx'] + sp['w'] + margin) * cw)))
    y0 = max(0, int(sp['gy'] * chh)); y1 = min(BH, int(math.ceil((sp['gy'] + sp['h']) * chh)))
    py, px = np.mgrid[y0:y1, x0:x1].astype(np.float32) + 0.5
    FETCH['px'] += px.size
    return x0, x1, y0, y1, px, py


def blend(canvas, x0, x1, y0, y1, out, dy=0):
    dst = canvas[y0 - dy:y1 - dy, x0:x1]
    dst[:] = dst * (1 - out[..., 3:4]) + out[..., :3]


def render(style, progress=1.0, wind_t=0.0, tick=0, force_stage=None, ui=True, veil=True, old=False, lift=LIFT):
    global RGB_DAY
    bg, strength = STYLES[style]
    if style == 'jour' and RGB_DAY is None:
        RGB_DAY = day_rgb(RGB)
    colors = RGB if style == 'nuit' else RGB_DAY
    canvas = np.zeros((BH, DW, 3), np.float32) + np.array(bg, np.float32) / 255
    winds = [wind(fl, wind_t) for fl in flowers]
    for fl, A in zip(flowers, winds):
        L = fl['baseRow'] - fl['attachRow']
        x0, x1, y0, y1, px, py = rect_px(fl['stem'], 4)
        yy = (np.floor(py / chh) + 0.5) if old else py / chh
        o = A * np.clip((fl['baseRow'] - yy) / L, 0, 1) ** 2
        out = taps(lambda qx, qy: sample(fl['stem'], qx, qy, colors, tick, reveal=progress, strength=strength), px, py, o, old)
        blend(canvas, x0, x1, y0, y1, out)
    x0, x1, y0, y1, px, py = rect_px(leaves, 0)
    blend(canvas, x0, x1, y0, y1, sample(leaves, px, py, colors, tick, reveal=progress, strength=strength))
    x0, x1, y0, y1, px, py = rect_px(grass, 0)
    ramp = float(smooth(0, 3, wind_t)); ground = grass['gy'] + grass['h']
    o = GRASS_AMP * cw * ramp * (0.25 * np.sin(2 * np.pi * wind_t / 3.3 + px * 0.011) + 0.12 * np.sin(wind_t * 1.7 + px * 0.045) + gust(wind_t - 1.5 - 1.4 * px / DW))
    yy = (np.floor(py / chh) + 0.5) if old else py / chh
    o = o * np.clip((ground - yy) / grass['h'], 0, 1) ** 2
    k = 0.0 if old else 1.0
    out = taps(lambda qx, qy: sample(grass, qx, qy, colors, tick, reveal=progress, k=k, bg=bg, strength=strength), px, py, o, old)
    blend(canvas, x0, x1, y0, y1, out, dy=lift)
    for fl, A in zip(flowers, winds):
        L = fl['baseRow'] - fl['attachRow']
        s = min(force_stage, fl['n'] - 1) if force_stage is not None else min(-1 + fl['n'] * (progress - fl['start']) / (fl['end'] - fl['start']), fl['n'] - 1)
        if s <= -1:
            continue
        fade = min(1.0, s + 1); s = max(s, 0.0); s0 = math.floor(s); t = s - s0; s1 = min(s0 + 1, fl['n'] - 1)
        x0, x1, y0, y1, px, py = rect_px(fl['head'], 5)
        yy = (np.floor(py / chh) + 0.5) if old else py / chh
        o = A * (1 + 1.2 * (fl['attachRow'] - yy) / L)

        def st(qx, qy, fl=fl, s0=s0, s1=s1, t=t):
            a = sample(fl['head'], qx, qy, colors, tick, stage=s0, per=fl['per'], k=k, bg=bg, strength=strength)
            if t > 0:
                a = a * (1 - t) + sample(fl['head'], qx, qy, colors, tick, stage=s1, per=fl['per'], k=k, bg=bg, strength=strength) * t
            return a
        blend(canvas, x0, x1, y0, y1, taps(st, px, py, o, old) * fade)
    im = Image.fromarray((canvas * 255).clip(0, 255).astype(np.uint8))
    full = Image.new('RGB', (DW, SH), bg)
    full.paste(im, (0, SH - BH))
    if veil:
        v = np.zeros((SH, DW, 4), np.uint8); v[..., :3] = bg
        a = np.interp(np.arange(DW) / DW, [0, 0.2, 0.4, 0.62, 1], [0.55, 0.32, 0.12, 0, 0])
        v[SH - BH:, :, 3] = (a[None, :] * 255).astype(np.uint8)
        vi = Image.fromarray(v, 'RGBA'); full.paste(vi, (0, 0), vi)
    if ui:
        ink = (255, 255, 255) if style == 'nuit' else (26, 26, 26)
        dr = ImageDraw.Draw(full); sc = 2.625
        cf = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-ExtraLight.ttf', int(64 * sc))
        sf = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', int(21 * sc))
        dr.text((28 * sc, 70 * sc), '15:44', font=cf, fill=ink)
        dr.text((30 * sc, 150 * sc), 'Dimanche 7 décembre', font=sf, fill=ink)
        for i, nm in enumerate(['Téléphone', 'Messages', 'Chrome', 'Spotify', 'Photos', 'WhatsApp', 'Appareil photo']):
            dr.text((28 * sc, (250 + i * 52) * sc), nm, font=sf, fill=ink)
        dr.rounded_rectangle((DW / 2 - 140, SH - 30, DW / 2 + 140, SH - 18), 6, fill=ink)
    return full


def sheet(frames, cols, scale, labels=None, gap=10, lab=40):
    w, h = int(frames[0].width * scale), int(frames[0].height * scale)
    rows = math.ceil(len(frames) / cols)
    lab = lab if labels else 0
    out = Image.new('RGB', (cols * (w + gap), rows * (h + gap + lab)), (128, 128, 128))
    dr = ImageDraw.Draw(out)
    lf = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 26)
    for i, f in enumerate(frames):
        x, y = (i % cols) * (w + gap), (i // cols) * (h + gap + lab)
        out.paste(f.resize((w, h), Image.LANCZOS), (x, y + lab))
        if labels:
            dr.text((x + 6, y + 6), labels[i], fill=(0, 0, 0), font=lf)
    return out
