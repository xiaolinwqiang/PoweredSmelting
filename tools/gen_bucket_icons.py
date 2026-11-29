"""Recolor the vanilla lava-bucket icon with the mod's actual molten-fluid still textures.

    python tools/gen_bucket_icons.py --lava <lava_bucket.png> --still-dir <textures/fluid>
                                     --out-dir <textures/item>

The bucket silhouette and iron body are kept; every non-grey lava pixel is replaced by the
matching pixel of the metal's still texture, so the bucket reads as the same black-body fluid
that is in the world rather than as the room-temperature ingot colour.
"""
import argparse
from pathlib import Path

from PIL import Image

METALS = ('copper', 'iron', 'gold', 'zinc', 'brass')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--lava', type=Path, required=True)
    parser.add_argument('--still-dir', type=Path, required=True)
    parser.add_argument('--out-dir', type=Path, required=True)
    args = parser.parse_args()

    lava = Image.open(args.lava).convert('RGBA')
    args.out_dir.mkdir(parents=True, exist_ok=True)
    for metal in METALS:
        still_path = args.still_dir / f'molten_{metal}_still.png'
        still = Image.open(still_path).convert('RGBA')
        out = Image.new('RGBA', lava.size)
        pixels = []
        for y in range(lava.height):
            for x in range(lava.width):
                r, g, b, a = lava.getpixel((x, y))
                if a == 0:
                    pixels.append((r, g, b, 0))
                elif max(r, g, b) - min(r, g, b) <= 10:
                    pixels.append((r, g, b, a))  # iron bucket body
                else:
                    fr, fg, fb, _ = still.getpixel((x % still.width, y % still.height))
                    pixels.append((fr, fg, fb, a))
        out.putdata(pixels)
        out.save(args.out_dir / f'molten_{metal}_bucket.png')
        print(metal, 'done')


if __name__ == '__main__':
    main()
