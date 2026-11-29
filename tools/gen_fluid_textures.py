"""
Regenerate the molten-metal fluid textures from blackbody radiation.

Writes previews only. It never overwrites the shipped textures: copy the previews over
textures/fluid by hand once you have looked at them.

Why this exists: the first pass drew each metal in its room-temperature colour (iron white,
zinc pale blue), which says nothing about how hot the melt is. Temperature alone decides the
emitted colour, so the palette is now computed from Planck's law at each metal's melting point.

  Hue       exact: a grey body's spectral *shape* is Planck x constant emissivity, so the
            emissivity cancels out of the chromaticity. Only the temperature sets the hue.
  Brightness  NOT physical, and deliberately so. A true blackbody at zinc's melting point
            emits essentially nothing in the visible band, so a strictly physical brightness
            would render zinc near-black and the player could not see their own metal.
            Brightness is log-compressed over visible-band radiance and floored at 0.42,
            with iron (1811 K) at 1.0. See FLOOR below.

CIE 1931 colour matching functions use the Wyman/Sloan/Shirley (2013) multi-lobe Gaussian
fits, the standard analytic approximation, so no lookup table is needed.

The existing pixel pattern is kept and only re-lit: each pixel's relative luminance in the
old texture becomes a factor on the new colour, normalised across the still/flow pair so the
flow texture stays brighter than the still. Contrast structure survives, hue does not.

  python tools/gen_fluid_textures.py
"""
import argparse
import math
import os
import struct
import zlib

H = 6.62607015e-34
C = 2.99792458e8
KB = 1.380649e-23

# Melting points in kelvin. Brass is an alloy with no single melting point; 900..940 C is the
# usual working range, so 910 C stands in for it and is a representative value, not a fact
# about "brass" in general.
METALS = {
    "copper": 1357.77,   # 1084.62 C
    "iron": 1811.00,     # 1538 C
    "gold": 1337.33,     # 1064.18 C
    "zinc": 692.677,     # 419.527 C
    "brass": 1183.15,    # 910 C, representative
}

# Legibility floor, in the same units as the brightness scale. Lower it to be more physical
# and less readable; raise it if a cold melt turns out too dark to see in game.
FLOOR = 0.42

PROJECT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEXTURES = os.path.join(PROJECT, "src", "main", "resources", "assets",
                        "createpoweredsmelting", "textures", "fluid")


# ---------------------------------------------------------------------------- colour

def planck(lam_nm, t_kelvin):
    """Spectral radiance shape, up to a constant."""
    lam = lam_nm * 1e-9
    x = H * C / (lam * KB * t_kelvin)
    if x > 700:          # exp overflows long before the result matters
        return 0.0
    return 1.0 / (lam ** 5) / (math.exp(x) - 1.0)


def _g(x, mu, s1, s2):
    s = s1 if x < mu else s2
    t = (x - mu) / s
    return math.exp(-0.5 * t * t)


def cie_xyz(lam_nm):
    x = 1.056 * _g(lam_nm, 599.8, 37.9, 31.0) \
        + 0.362 * _g(lam_nm, 442.0, 16.0, 26.7) \
        - 0.065 * _g(lam_nm, 501.1, 20.4, 26.2)
    y = 0.821 * _g(lam_nm, 568.8, 46.9, 40.5) \
        + 0.286 * _g(lam_nm, 530.9, 16.3, 31.1)
    z = 1.217 * _g(lam_nm, 437.0, 11.8, 36.0) \
        + 0.681 * _g(lam_nm, 459.0, 26.0, 13.8)
    return x, y, z


def blackbody_xyz(t_kelvin):
    """Radiant power in each CIE channel, integrated over the visible band."""
    xs = ys = zs = 0.0
    for lam in range(380, 781, 2):
        b = planck(lam, t_kelvin)
        cx, cy, cz = cie_xyz(lam)
        xs += b * cx
        ys += b * cy
        zs += b * cz
    return xs, ys, zs


def xyz_to_linear_srgb(x, y, z):
    r = 3.2406 * x - 1.5372 * y - 0.4986 * z
    g = -0.9689 * x + 1.8758 * y + 0.0415 * z
    b = 0.0557 * x - 0.2040 * y + 1.0570 * z
    return max(r, 0.0), max(g, 0.0), max(b, 0.0)


def encode_srgb(linear):
    if linear <= 0.0031308:
        return 12.92 * linear
    return 1.055 * linear ** (1 / 2.4) - 0.055


def palette(t_kelvin):
    x, y, z = blackbody_xyz(t_kelvin)
    r, g, b = xyz_to_linear_srgb(x, y, z)
    peak = max(r, g, b, 1e-12)
    r, g, b = r / peak, g / peak, b / peak     # chromaticity only: this is the hue

    lo = math.log10(blackbody_xyz(METALS["zinc"])[1])
    hi = math.log10(blackbody_xyz(METALS["iron"])[1])
    k = (math.log10(blackbody_xyz(t_kelvin)[1]) - lo) / (hi - lo)
    scale = FLOOR + (1.0 - FLOOR) * k

    rgb = tuple(max(0, min(255, round(255 * encode_srgb(c * scale)))) for c in (r, g, b))
    return rgb, scale


# ---------------------------------------------------------------------------- png

def read_png(path):
    d = open(path, 'rb').read()
    assert d[:8] == b'\x89PNG\r\n\x1a\n', f"{path}: not a PNG"
    pos, w, h, bd, ct, idat = 8, 0, 0, 0, 0, b''
    while pos < len(d):
        ln = struct.unpack('>I', d[pos:pos + 4])[0]
        typ = d[pos + 4:pos + 8]
        body = d[pos + 8:pos + 8 + ln]
        if typ == b'IHDR':
            w, h, bd, ct = struct.unpack('>IIBB', body[:10])
        elif typ == b'IDAT':
            idat += body
        pos += 12 + ln
    assert bd == 8, f"{path}: only 8-bit PNGs supported"
    assert ct in (2, 6), f"{path}: only RGB/RGBA supported"
    ch = 3 if ct == 2 else 4
    raw = zlib.decompress(idat)
    stride = w * ch
    out = bytearray()
    prev = bytearray(stride)
    p = 0
    for _ in range(h):
        f = raw[p]; p += 1
        line = bytearray(raw[p:p + stride]); p += stride
        for i in range(stride):
            a = line[i - ch] if i >= ch else 0
            b = prev[i]
            c = prev[i - ch] if i >= ch else 0
            if f == 1:
                line[i] = (line[i] + a) & 255
            elif f == 2:
                line[i] = (line[i] + b) & 255
            elif f == 3:
                line[i] = (line[i] + ((a + b) >> 1)) & 255
            elif f == 4:
                pp = a + b - c
                pa, pb, pc = abs(pp - a), abs(pp - b), abs(pp - c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[i] = (line[i] + pr) & 255
        out += line
        prev = line
    return w, h, ch, bytes(out)


def write_png(path, w, h, ch, px):
    ct = 2 if ch == 3 else 6
    raw = bytearray()
    stride = w * ch
    for y in range(h):
        raw.append(0)
        raw += px[y * stride:(y + 1) * stride]

    def chunk(typ, data):
        return struct.pack('>I', len(data)) + typ + data + struct.pack('>I', zlib.crc32(typ + data))

    open(path, 'wb').write(
        b'\x89PNG\r\n\x1a\n'
        + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, ct, 0, 0, 0))
        + chunk(b'IDAT', zlib.compress(bytes(raw), 9))
        + chunk(b'IEND', b''))


def luma(px, i):
    return 0.2126 * px[i] + 0.7152 * px[i + 1] + 0.0722 * px[i + 2]


# ---------------------------------------------------------------------------- remap

def remap(src_still, src_flow, dst_still, dst_flow, base):
    sw, sh, sch, spx = read_png(src_still)
    fw, fh, fch, fpx = read_png(src_flow)

    lums = [luma(spx, i) for i in range(0, len(spx), sch)] \
         + [luma(fpx, i) for i in range(0, len(fpx), fch)]
    lo, hi = min(lums), max(lums)
    span = hi - lo if hi > lo else 1.0

    def emit(path, w, h, ch, px):
        buf = bytearray(len(px))
        for i in range(0, len(px), ch):
            k = 0.55 + 0.75 * ((luma(px, i) - lo) / span)   # 0.55 dark .. 1.30 highlight
            for c in range(3):
                buf[i + c] = max(0, min(255, round(base[c] * k)))
            if ch == 4:
                buf[i + 3] = px[i + 3]
        write_png(path, w, h, ch, bytes(buf))

    emit(dst_still, sw, sh, sch, spx)
    emit(dst_flow, fw, fh, fch, fpx)


def main():
    ap = argparse.ArgumentParser(description="Preview blackbody molten-metal textures.")
    ap.add_argument("--out", default=os.path.join(PROJECT, "build", "fluid-preview"),
                    help="where to write the previews")
    args = ap.parse_args()
    os.makedirs(args.out, exist_ok=True)

    for name, t in sorted(METALS.items(), key=lambda kv: kv[1]):
        rgb, scale = palette(t)
        remap(os.path.join(TEXTURES, f"molten_{name}_still.png"),
              os.path.join(TEXTURES, f"molten_{name}_flow.png"),
              os.path.join(args.out, f"molten_{name}_still.png"),
              os.path.join(args.out, f"molten_{name}_flow.png"),
              rgb)
        print(f"{name:7s} {t:8.2f} K  #{rgb[0]:02x}{rgb[1]:02x}{rgb[2]:02x}  brightness {scale:.3f}")

    print(f"\npreviews -> {args.out}\ncopy them over textures/fluid/ by hand to install")


if __name__ == "__main__":
    main()
