"""Check the 90 mB metal units and the built-in casting/remelting loops.

Run with ``python -I tools/audit_metal_units.py``.
"""

import argparse
import json
from collections import defaultdict
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
RECIPE_ROOT = Path('src/main/resources/data/createpoweredsmelting/recipe')
METALS = ('copper', 'iron', 'gold', 'zinc', 'brass')
INGOT = 90
NUGGET = INGOT // 9
BLOCK = INGOT * 9
FORMS = ('ingot', 'plate', 'nugget')
FORMS_BY_METAL = {
    'copper': FORMS,
    'iron': FORMS,
    'gold': FORMS,
    'zinc': ('ingot', 'nugget'),
    'brass': FORMS,
}


def read_json(path):
    with path.open(encoding='utf-8') as stream:
        return json.load(stream)


def fluid_outputs(recipe):
    return [result for result in recipe.get('results', []) if 'amount' in result]


def fluid_ingredients(recipe):
    return [ingredient for ingredient in recipe.get('ingredients', [])
            if 'amount' in ingredient and ('tag' in ingredient or 'fluid' in ingredient)]


def amount_for_metal(entries, metal):
    matches = []
    for entry in entries:
        identity = entry.get('tag', entry.get('fluid', entry.get('id', '')))
        if identity.endswith('molten_' + metal):
            matches.append(entry.get('amount'))
    return matches


def item_id(entry):
    return entry.get('item', entry.get('id', ''))


def audit(root=ROOT):
    recipe_root = root / RECIPE_ROOT
    casting_root = recipe_root / 'casting'
    melting_root = recipe_root / 'melting'
    errors = []
    casting = {}
    for metal in METALS:
        casting[metal] = {}
        for form in FORMS_BY_METAL[metal]:
            path = casting_root / f'{metal}_{form}.json'
            if not path.is_file():
                errors.append(f'missing casting recipe: {path.relative_to(root)}')
                continue
            recipe = read_json(path)
            ingredients = amount_for_metal(fluid_ingredients(recipe), metal)
            results = recipe.get('results', [])
            output_count = results[0].get('count', 1) if results else 0
            output_item = item_id(results[0]) if results else ''
            expected_amount, expected_count = (4 * NUGGET, 4) if form == 'nugget' else (INGOT, 1)
            if ingredients != [expected_amount]:
                errors.append(f'{path.name}: expected {expected_amount} mB input, found {ingredients}')
            if output_count != expected_count or not output_item:
                errors.append(f'{path.name}: expected {expected_count} output item(s), found {output_count}')
            casting[metal][form] = {
                'amount': ingredients[0] if len(ingredients) == 1 else None,
                'output_item': output_item,
                'output_count': output_count,
            }

    melting = defaultdict(list)
    paths = sorted(melting_root.rglob('*.json'))
    for path in paths:
        recipe = read_json(path)
        results = fluid_outputs(recipe)
        if not results:
            errors.append(f'{path.name}: no fluid outputs')
        for result in results:
            amount = result['amount']
            if type(amount) is not int or amount <= 0:
                errors.append(f'{path.name}: invalid fluid amount {amount}')
                continue
            for ingredient in recipe.get('ingredients', []):
                melting[item_id(ingredient)].append((result.get('id'), amount))

    for metal in METALS:
        fluid = f'createpoweredsmelting:molten_{metal}'
        namespace = 'create' if metal in ('brass', 'zinc') else 'minecraft'
        if melting.get(f'{namespace}:{metal}_block') != [(fluid, BLOCK)]:
            errors.append(f'{metal} block: expected {BLOCK} mB')
        for form, details in casting[metal].items():
            candidates = melting.get(details['output_item'], [])
            if len(candidates) != 1:
                errors.append(f'{metal} {form}: expected one matching remelting result, found {len(candidates)}')
                continue
            returned, amount = candidates[0]
            if returned != fluid:
                errors.append(f'{metal} {form}: remelting recipe returns wrong metal ({returned})')
            restored = amount * details['output_count']
            if restored != details['amount']:
                errors.append(f"{metal} {form}: casts with {details['amount']} mB but remelts to {restored} mB")

    return {'errors': errors, 'recipe_count': len(paths),
            'fluid_output_count': sum(map(len, melting.values()))}


def print_report(report):
    print(f"Melting recipes: {report['recipe_count']}, fluid outputs: {report['fluid_output_count']}")
    if report['errors']:
        print('Conservation errors:')
        for error in report['errors']:
            print(f'  FAIL: {error}')
    else:
        print('PASS: 90 mB ingots and plates, 10 mB nuggets, 810 mB blocks and remelting loops')


def main(argv=None):
    sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--root', type=Path, default=ROOT, help=argparse.SUPPRESS)
    args = parser.parse_args(argv)
    report = audit(args.root.resolve())
    print_report(report)
    return 1 if report['errors'] else 0


if __name__ == '__main__':
    sys.exit(main())
