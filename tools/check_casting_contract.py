"""Compare collision geometry with the shipped static block models and tag assets.

    python tools/check_casting_contract.py
    python tools/check_casting_contract.py --jar path/to/mod.jar

The crucible's renderer draws its half shaft separately, so its dynamic collision box is an
expected extra. The jar mode checks packaged tags, not Java shape behaviour.
"""
import argparse
import itertools
import json
from pathlib import Path
import re
import sys
import zipfile

MODID = 'createpoweredsmelting'
ROOT = Path(__file__).resolve().parents[1]
REQUIRED_TAGS = {
    f'data/{MODID}/tags/item/casting_molds.json': {
        f'{MODID}:ingot_mold', f'{MODID}:nugget_mold', f'{MODID}:plate_mold',
    },
    'data/minecraft/tags/block/mineable/pickaxe.json': {
        f'{MODID}:powered_crucible', f'{MODID}:casting_table',
    },
}


def missing_members(data, required):
    members = {v if isinstance(v, str) else v['id'] for v in data.get('values', [])}
    return required - members


def boxes_in(source):
    return [tuple(float(n.strip()) for n in values.split(','))
            for values in re.findall(r'Block\.box\(([^)]+)\)', source)]


def contains(boxes, point):
    return any(all(box[i] <= point[i] < box[i + 3] for i in range(3)) for box in boxes)


def equal_union(left, right):
    cuts = [sorted({box[i] for box in left + right} |
                   {box[i + 3] for box in left + right}) for i in range(3)]
    centers = [[(a + b) / 2 for a, b in zip(axis, axis[1:])] for axis in cuts]
    return all(contains(left, p) == contains(right, p) for p in itertools.product(*centers))


def self_check():
    assert missing_members({'values': []}, {'mod:mold'}) == {'mod:mold'}
    assert not missing_members({'values': ['mod:mold']}, {'mod:mold'})
    assert not missing_members({'values': [{'id': 'mod:mold'}]}, {'mod:mold'})
    full = [(0, 0, 0, 16, 16, 16)]
    split = [(0, 0, 0, 16, 8, 16), (0, 8, 0, 16, 16, 16)]
    tray = [(0, 0, 0, 16, 5, 16), (0, 5, 0, 16, 7, 2)]
    assert equal_union(full, split)
    assert not equal_union(full, tray)
    assert not equal_union(full, [(0, 0, 0, 16, 15.99, 16)])


def check_tag(container, path, required):
    try:
        raw = container.read(path) if isinstance(container, zipfile.ZipFile) else (container / 'src/main/resources' / path).read_bytes()
    except (KeyError, FileNotFoundError):
        return f'Missing shipped tag: {path}'
    missing = missing_members(json.loads(raw), required)
    return f'{path}: missing {sorted(missing)}' if missing else None


def main():
    sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--jar', type=Path, help='check packaged tags instead of source resources')
    parser.add_argument('--root', type=Path, default=ROOT, help='source project root, for isolated regression fixtures')
    args = parser.parse_args()
    self_check()
    errors = []
    jar = zipfile.ZipFile(args.jar) if args.jar else None
    try:
        container = jar if jar else args.root
        for path, required in REQUIRED_TAGS.items():
            error = check_tag(container, path, required)
            if error:
                errors.append(error)
        if not jar:
            casting_source = (args.root / 'src/main/java/io/github/xiaolinwqiang/createpoweredsmelting/content/casting/CastingTableBlock.java').read_text(encoding='utf-8')
            casting_shape = boxes_in(casting_source)
            casting_model = json.loads((args.root / f'src/main/resources/assets/{MODID}/models/block/casting_table.json').read_text(encoding='utf-8'))
            casting_boxes = [tuple(e['from'] + e['to']) for e in casting_model['elements']]
            if not casting_shape or not all(len(box) == 6 for box in casting_shape):
                errors.append('CastingTableBlock has no readable box shape')
            elif not equal_union(casting_shape, casting_boxes):
                errors.append('Casting table shape differs from shipped model')
            if not re.search(r'getShape\([^)]*\)\s*\{\s*return SHAPE;', casting_source, re.S):
                errors.append('CastingTableBlock does not use its shape')

            crucible_source = (args.root / 'src/main/java/io/github/xiaolinwqiang/createpoweredsmelting/content/crucible/PoweredCrucibleBlock.java').read_text(encoding='utf-8')
            crucible_shape = boxes_in(crucible_source)
            crucible_model = json.loads((args.root / f'src/main/resources/assets/{MODID}/models/block/powered_crucible.json').read_text(encoding='utf-8'))
            crucible_boxes = [tuple(e['from'] + e['to']) for e in crucible_model['elements']]
            shaft = (6, 6, 8, 10, 10, 16)
            static_shape = [box for box in crucible_shape if box != shaft]
            if not re.search(r'getShape\([^)]*\)\s*\{\s*return SHAPES\.get\(state\.getValue\(HORIZONTAL_FACING\)\);', crucible_source, re.S):
                errors.append('PoweredCrucibleBlock does not use its oriented shape')
            elif len(crucible_shape) != len(crucible_boxes) + 1 or not equal_union(static_shape, crucible_boxes):
                errors.append('Powered crucible static shape differs from model; expected one renderer shaft box')
    finally:
        if jar:
            jar.close()
    if errors:
        for error in errors:
            print('FAIL:', error)
        return 1
    print('PASS: packaged tags' if jar else 'PASS: tags and both block shape/model contracts')
    return 0


if __name__ == '__main__':
    sys.exit(main())
