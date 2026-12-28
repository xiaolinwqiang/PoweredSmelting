"""Render cooled metal blocks and their matching remeltable lumps.

Run python -I tools/gen_condensed_textures.py with Pillow installed. Each cell is
one texel. The upper crust breaks into plates, the sides show flow lines and
the bottom is smoother. Only the exposed faces and lump have oxidation marks.
"""
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/createpoweredsmelting/textures'

# 0 to 8 run from the item outline through the midtones to the specular highlight.
# a/b are the two local patina shades. The gold palette keeps these metallic.
PALETTES = {
    'copper': '48212b 682c2d 8c3931 a54934 bf583c d9714b ef9160 f5ae79 ffd59b 39625b 598b78',
    'iron':   '23212c 39343c 51494c 686566 868384 9f9c9a c1bdba dbd7d2 fff8ee 7d4839 9a6043',
    'gold':   '733615 944413 b25d11 d17c0d e9a315 f8bf20 ffdb50 ffee83 fff9c2 b25d11 d17c0d',
    'zinc':   '203538 2a484d 3b6368 55797c 729595 8daead acc9c4 cde2da ebfbf3 476c73 598085',
    'brass':  '45261d 623824 80502b a36d33 be8942 d7a74b e9c16a f7d88e fff1b8 6f5941 937c4b',
}

PATTERNS = {
    'top': """
        4555443323444564
        5666544225566765
        5644331266544455
        543232266543ab34
        432245514443ba23
        3225642122333213
        2356532156543122
        3465423124654223
        4454324321544454
        4533333454133455
        532ab22334125544
        42aba12776666534
        4322136554455433
        3443566543332234
        4555654332223454
        4445433223444553
    """,
    'side': """
        3444443234455543
        5776654246655545
        6555542355443455
        5444322544321344
        43332ab332215543
        2234ba2235516652
        4565433466514443
        5554325554421455
        4433234433332554
        3322333223555443
        2345554455443ab2
        4556544334432ba3
        5445433223322224
        4333223443455544
        3334434444433333
        2233323222333322
    """,
    'bottom': """
        2333332233443322
        3455553344554433
        4555444444455443
        4544444555554443
        4444555444443334
        3345544443334443
        3455444333455543
        4554443334555444
        4444333345554444
        3333333455544433
        3444444554443333
        4555444544433444
        4544444444334443
        3444333344444433
        3344444455444333
        2233333333333222
    """,
    'lump': """
        ................
        ................
        .......0000.....
        .....0067760....
        ....075554430...
        ...07654235560..
        ..0754325765420.
        ..0644215544320.
        .0543351433ab20.
        .0432453233ba10.
        .0321233344210..
        ..01123332110...
        ....00111000....
        ......000.......
        ................
        ................
    """,
}


# Exposed lips catch light. Keep highlights in short clusters on one side
# of the shrinkage seam. Gold has a broader glint than oxidised iron.
GLINTS = {
    'copper': {'top': [(3, 1), (4, 1)], 'side': [(2, 1)], 'lump': [(4, 5)]},
    'iron':   {'top': [(7, 11)], 'side': [(8, 1)], 'lump': [(8, 3)]},
    'gold':   {'top': [(7, 11), (8, 11), (12, 1)], 'side': [(1, 1), (2, 1)], 'lump': [(4, 5), (5, 5), (9, 6)]},
    'zinc':   {'top': [(5, 6), (12, 1)], 'side': [(2, 1), (8, 1)], 'lump': [(3, 6), (9, 6)]},
    'brass':  {'top': [(11, 2), (12, 1)], 'side': [(1, 1)], 'lump': [(5, 4), (9, 6)]},
}


def sprite(metal, pattern):
    palette = dict(zip('012345678ab', PALETTES[metal].split(), strict=True))
    colors = {key: bytes.fromhex(value) + b'\xff' for key, value in palette.items()}
    colors['.'] = bytes(4)
    rows = PATTERNS[pattern].split()
    if len(rows) != 16 or any(len(row) != 16 for row in rows):
        raise ValueError(f'{pattern} must have exactly 16 rows of 16 pixels')
    glints = GLINTS[metal].get(pattern, ())
    pixels = b''.join(colors['8' if (x, y) in glints else key]
                      for y, row in enumerate(rows) for x, key in enumerate(row))
    return Image.frombytes('RGBA', (16, 16), pixels)


def main():
    for metal in PALETTES:
        for face in ('top', 'side', 'bottom'):
            sprite(metal, face).save(OUT / 'block' / f'condensed_{metal}_{face}.png')
        sprite(metal, 'lump').save(OUT / 'item' / f'cooling_{metal}_lump.png')


if __name__ == '__main__':
    main()
