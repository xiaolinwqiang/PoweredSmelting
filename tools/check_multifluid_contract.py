"""Static contract for the 0.2.0 multi-material crucible.

    python tools/check_multifluid_contract.py

Checks the recipe cap, the four-slot shared tank markers, the absence of the old single-tank
handler in the crucible, the JEI output loop, and the demo composite recipe. It cannot prove
in-game fluid behaviour; the tank harness needs a bootstrapped Minecraft runtime.
"""
import json
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/io/github/xiaolinwqiang/createpoweredsmelting'
RES = ROOT / 'src/main/resources'


def main():
    sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    errors = []
    recipe_source = (JAVA / 'content/melting/MeltingRecipe.java').read_text(encoding='utf-8')
    if not re.search(r'getMaxFluidOutputCount\(\)\s*\{\s*return 4;', recipe_source):
        errors.append('MeltingRecipe max fluid output is not 4')
    tank_source = (JAVA / 'content/crucible/MoltenMetalTank.java').read_text(encoding='utf-8')
    for marker in ('SLOT_COUNT = 4', 'canAcceptAll', 'insertAll', 'return 0;'):
        if marker not in tank_source:
            errors.append(f'MoltenMetalTank missing marker: {marker}')
    crucible = (JAVA / 'content/crucible/PoweredCrucibleBlockEntity.java').read_text(encoding='utf-8')
    for marker in ('MoltenMetalTank tank', 'tank.canAcceptAll', 'tank.insertAll', 'getStoredFluids'):
        if marker not in crucible:
            errors.append(f'PoweredCrucibleBlockEntity missing marker: {marker}')
    if 'getPrimaryHandler' in crucible:
        errors.append('PoweredCrucibleBlockEntity still uses the old single tank')
    jei = (JAVA / 'compat/jei/MeltingCategory.java').read_text(encoding='utf-8')
    if 'Math.min(4, recipe.getFluidResults().size())' not in jei:
        errors.append('MeltingCategory does not render up to four fluid results')

    recipes = sorted((RES / 'data/createpoweredsmelting/recipe/melting').rglob('*.json'))
    for path in recipes:
        data = json.loads(path.read_text(encoding='utf-8'))
        results = data.get('results', [])
        fluids = [r for r in results if 'amount' in r]
        if len(fluids) > 4:
            errors.append(f'{path.name}: more than four fluid results')
        if not fluids:
            errors.append(f'{path.name}: no fluid results')

    demo = RES / 'data/createpoweredsmelting/recipe/melting/create/smart_fluid_pipe.json'
    data = json.loads(demo.read_text(encoding='utf-8'))
    expected = {'molten_brass': 136, 'molten_iron': 136, 'molten_copper': 102}
    actual = {r['id'].split(':', 1)[1]: r['amount'] for r in data['results']}
    if actual != expected:
        errors.append(f'smart_fluid_pipe demo results drifted: {actual}')
    if sum(actual.values()) > 4000:
        errors.append('smart_fluid_pipe demo exceeds the shared 4000 mB capacity')

    for lang in ('zh_cn', 'en_us'):
        text = (RES / f'assets/createpoweredsmelting/lang/{lang}.json').read_text(encoding='utf-8')
        for key in ('goggles.molten_tank', 'goggles.molten_tank.empty', 'goggles.molten_tank.entry'):
            if key not in text:
                errors.append(f'{lang}.json missing {key}')

    if errors:
        for error in errors:
            print('FAIL:', error)
        return 1
    print('PASS: multi-fluid recipe cap, tank markers, JEI loop, demo recipe and lang keys')
    return 0


if __name__ == '__main__':
    sys.exit(main())
