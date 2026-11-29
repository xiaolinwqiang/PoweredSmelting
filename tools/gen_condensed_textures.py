"""Generate the condensed-metal block textures with the algorithm specified in the vault note
``00-收件箱/金属冷凝材质制作.md``.

    python tools/gen_condensed_textures.py

The port keeps the note's five stages: tileable value noise + Voronoi grain/cracks, luminance
composition, metal ramp, thin-film interference, and specular highlights.  It writes top, side and
bottom faces separately because the note's oxidation film is face-dependent.
"""
import math
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'src/main/resources/assets/createpoweredsmelting/textures/block'
SIZE = 16
COOLING = 1.0
OXIDATION = 0.7
# Oxide crust builds on exposed faces; the mould face stays mostly metallic.
OXIDE_FACE = {'top': 1.0, 'side': 0.85, 'bottom': 0.30}


def clamp(v, a=0.0, b=1.0):
    return a if v < a else b if v > b else v


def lerp(a, b, t):
    return a + (b - a) * t


def smoothstep(e0, e1, x):
    t = clamp((x - e0) / (e1 - e0))
    return t * t * (3 - 2 * t)


def mulberry32(a):
    state = a & 0xFFFFFFFF

    def rng():
        nonlocal state
        state = (state + 0x6D2B79F5) & 0xFFFFFFFF
        t = (state ^ (state >> 15)) & 0xFFFFFFFF
        t = (t * (1 | t)) & 0xFFFFFFFF
        original = t
        t = ((t + (((t ^ (t >> 7)) * (61 | t)) & 0xFFFFFFFF)) & 0xFFFFFFFF) ^ original
        return ((t ^ (t >> 14)) & 0xFFFFFFFF) / 4294967296.0

    return rng


def value_noise(size, grid, rng):
    g = [rng() for _ in range(grid * grid)]
    out = [0.0] * (size * size)
    scale = grid / size
    for y in range(size):
        for x in range(size):
            fx, fy = x * scale, y * scale
            x0, y0 = math.floor(fx), math.floor(fy)
            tx, ty = fx - x0, fy - y0
            sx = tx * tx * (3 - 2 * tx)
            sy = ty * ty * (3 - 2 * ty)
            x1, y1 = (x0 + 1) % grid, (y0 + 1) % grid
            xa, ya = x0 % grid, y0 % grid
            a = lerp(g[ya * grid + xa], g[ya * grid + x1], sx)
            b = lerp(g[y1 * grid + xa], g[y1 * grid + x1], sx)
            out[y * size + x] = lerp(a, b, sy)
    return out


def voronoi(size, count, rng):
    pts = [(rng() * size, rng() * size) for _ in range(count)]
    d1 = [0.0] * (size * size)
    d2 = [0.0] * (size * size)
    half = size / 2
    for y in range(size):
        for x in range(size):
            px, py = x + 0.5, y + 0.5
            b1 = b2 = 1e9
            for sx, sy in pts:
                dx = abs(px - sx)
                dy = abs(py - sy)
                if dx > half:
                    dx = size - dx
                if dy > half:
                    dy = size - dy
                d = math.hypot(dx, dy)
                if d < b1:
                    b2, b1 = b1, d
                elif d < b2:
                    b2 = d
            d1[y * size + x] = b1
            d2[y * size + x] = b2
    return d1, d2


def hsl2rgb(h, s, l):
    h = (((h % 360) + 360) % 360) / 360

    def f(t):
        t = (t + 1) % 1
        if t < 1 / 6:
            return p + (q - p) * 6 * t
        if t < 1 / 2:
            return q
        if t < 2 / 3:
            return p + (q - p) * (2 / 3 - t) * 6
        return p

    q = l * (1 + s) if l < 0.5 else l + s - l * s
    p = 2 * l - q
    return [f(h + 1 / 3) * 255, f(h) * 255, f(h - 1 / 3) * 255]


def ramp_lookup(ramp, lum):
    dark, mid, light = ramp['dark'], ramp['mid'], ramp['light']
    if lum < 0.5:
        k = lum / 0.5
        return [lerp(dark[i], mid[i], k) for i in range(3)]
    k = (lum - 0.5) / 0.5
    return [lerp(mid[i], light[i], k) for i in range(3)]


def film(**overrides):
    out = {
        'enabled': True,
        'faceBase': {'top': 0.40, 'bottom': 0.06, 'side': 0.22},
        'faceVar': {'top': 0.38, 'bottom': 0.14, 'side': 0.30},
        'hueStart': 38, 'hueCycles': 1.0,
        'saturation': 0.62, 'lightness': 0.52,
        'strength': 0.55, 'desat': 0.38,
    }
    out.update(overrides)
    return out


METALS = {
    'copper': {
        'seed': 1337,
        'ramp': {'dark': [54, 20, 26], 'mid': [186, 82, 74], 'light': [242, 146, 128]},
        'specular': [255, 224, 210], 'specStrength': 0.55,
        'edgeDarken': 0.45, 'dentDarken': 0.13, 'crackDarken': 0.80,
        'film': film(hueStart=305, hueCycles=0.45, saturation=0.50, lightness=0.48,
                     strength=0.28, desat=0.35),
        'oxides': [
            {'color': [26, 22, 20], 'threshold': 0.66, 'strength': 0.55, 'noise': 'n2'},
            {'color': [84, 126, 94], 'threshold': 0.71, 'strength': 0.62, 'noise': 'n3'},
        ],
    },
    'gold': {
        'seed': 1338,
        'ramp': {'dark': [72, 52, 10], 'mid': [200, 158, 48], 'light': [255, 222, 120]},
        'specular': [255, 250, 210], 'specStrength': 0.62,
        'edgeDarken': 0.38, 'dentDarken': 0.10, 'crackDarken': 0.72,
        'film': film(enabled=False),
    },
    'iron': {
        'seed': 20240521,
        'ramp': {'dark': [22, 22, 24], 'mid': [104, 106, 110], 'light': [204, 206, 210]},
        'specular': [238, 240, 244], 'specStrength': 0.50,
        'edgeDarken': 0.50, 'dentDarken': 0.15, 'crackDarken': 0.85,
        'film': film(enabled=False),
        'oxides': [
            {'color': [22, 23, 26], 'threshold': 0.60, 'strength': 0.55, 'noise': 'n2'},
            {'color': [126, 48, 30], 'threshold': 0.69, 'strength': 0.50, 'noise': 'n3'},
        ],
    },
    'zinc': {
        'seed': 1339,
        'ramp': {'dark': [50, 56, 60], 'mid': [150, 158, 164], 'light': [232, 238, 240]},
        'specular': [250, 254, 255], 'specStrength': 0.55,
        'edgeDarken': 0.44, 'dentDarken': 0.11, 'crackDarken': 0.74,
        'film': film(faceBase={'top': 0.44, 'bottom': 0.06, 'side': 0.23},
                     faceVar={'top': 0.34, 'bottom': 0.12, 'side': 0.28},
                     hueStart=200, hueCycles=0.8, saturation=0.16, lightness=0.60,
                     strength=0.24, desat=0.22),
    },
    'brass': {
        'seed': 1340,
        'ramp': {'dark': [70, 52, 12], 'mid': [186, 150, 52], 'light': [248, 220, 132]},
        'specular': [255, 246, 190], 'specStrength': 0.58,
        'edgeDarken': 0.44, 'dentDarken': 0.13, 'crackDarken': 0.78,
        'film': film(faceBase={'top': 0.38, 'bottom': 0.05, 'side': 0.21},
                     faceVar={'top': 0.36, 'bottom': 0.12, 'side': 0.29},
                     hueStart=36, hueCycles=1.0, saturation=0.50, lightness=0.50,
                     strength=0.45, desat=0.40),
    },
}


def generate_face(metal, face):
    m = METALS[metal]
    rng = mulberry32(m['seed'])
    n1 = value_noise(SIZE, 3, rng)
    n2 = value_noise(SIZE, 5, rng)
    n3 = value_noise(SIZE, 8, rng)

    grain_count = max(3, round(lerp(3, 8, COOLING)))
    grain = voronoi(SIZE, grain_count, rng)
    crack_count = max(4, round(lerp(4, 13, COOLING)))
    crack_width = lerp(1.50, 0.85, COOLING)
    crack = voronoi(SIZE, crack_count, rng)

    f = m['film']
    film_on = f.get('enabled', True) and f.get('strength', 0) > 0
    film_scale = lerp(0.45, 1.20, OXIDATION)
    face_base = f['faceBase'].get(face, 0.20)
    face_var = f['faceVar'].get(face, 0.30)

    data = []
    for y in range(SIZE):
        for x in range(SIZE):
            i = y * SIZE + x
            nz = 0.50 * n1[i] + 0.32 * n2[i] + 0.18 * n3[i]
            lum = 0.30 + 0.58 * nz
            ge = clamp((grain[1][i] - grain[0][i]) / 2.2)
            dent = 1 - clamp(grain[0][i] / 2.8)
            cr = clamp(1 - (crack[1][i] - crack[0][i]) / crack_width)
            lum *= 1 - m['edgeDarken'] * (1 - ge)
            lum *= 1 - m['dentDarken'] * dent
            lum *= 1 - m['crackDarken'] * cr
            lum = clamp(lum)

            rgb = ramp_lookup(m['ramp'], lum)
            spec = smoothstep(0.87, 1, n3[i]) * (1 - cr)
            if spec > 0:
                k = spec * m['specStrength']
                rgb = [lerp(rgb[j], m['specular'][j], k) for j in range(3)]

            if film_on:
                ft = (face_base + face_var * (0.65 * n2[i] + 0.35 * n3[i])) * film_scale
                ft -= 0.25 * cr
                ft = clamp(ft)
                fa = f['strength'] * smoothstep(0.05, 0.42, ft) * (1 - 0.7 * cr)
                if fa > 0.005:
                    fc = hsl2rgb((f.get('hueStart', 0) + ft * f.get('hueCycles', 1) * 360),
                                 f.get('saturation', 0.6), f.get('lightness', 0.52))
                    gy = fc[0] * 0.299 + fc[1] * 0.587 + fc[2] * 0.114
                    ds = f.get('desat', 0.4)
                    fc = [lerp(fc[j], gy, ds) for j in range(3)]
                    rgb = [lerp(rgb[j], fc[j], fa) for j in range(3)]

            # Oxide crusts: black Fe3O4/CuO patches and red Fe2O3/green carbonate patches.
            for ox in m.get('oxides', ()):
                if ox.get('noise') == 'n2':
                    raw = n2[i]
                elif ox.get('noise') == 'n3':
                    raw = n3[i]
                else:
                    raw = 0.65 * n2[i] + 0.35 * n3[i]
                mask = smoothstep(ox['threshold'], ox['threshold'] + 0.08, raw)
                mask *= ox['strength'] * OXIDE_FACE[face]
                if mask > 0.005:
                    shade = 0.72 + 0.45 * lum
                    rgb = [lerp(rgb[j], ox['color'][j] * shade, mask) for j in range(3)]

            data.append((int(clamp(rgb[0], 0, 255)), int(clamp(rgb[1], 0, 255)),
                         int(clamp(rgb[2], 0, 255)), 255))
    return data


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for metal in METALS:
        for face in ('top', 'side', 'bottom'):
            im = Image.new('RGBA', (SIZE, SIZE))
            im.putdata(generate_face(metal, face))
            im.save(OUT / f'condensed_{metal}_{face}.png')
        print(metal, 'done')


if __name__ == '__main__':
    main()
