"""Focused tests for audit_metal_units.py."""

import importlib.util
import json
from pathlib import Path
import tempfile
import unittest

SCRIPT = Path(__file__).with_name('audit_metal_units.py')
SPEC = importlib.util.spec_from_file_location('audit_metal_units', SCRIPT)
audit_module = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(audit_module)


class MetalUnitAuditTest(unittest.TestCase):
    def test_builtin_recipes(self):
        self.assertEqual(audit_module.audit()['errors'], [])

    def test_block_must_be_nine_ingots(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            folder = root / audit_module.RECIPE_ROOT / 'melting' / 'minecraft'
            folder.mkdir(parents=True)
            recipe = {'ingredients': [{'item': 'minecraft:iron_block'}],
                      'results': [{'id': 'createpoweredsmelting:molten_iron', 'amount': 1296}]}
            (folder / 'iron_block.json').write_text(json.dumps(recipe), encoding='utf-8')
            self.assertIn('iron block: expected 810 mB', audit_module.audit(root)['errors'])

    def test_nugget_loop_multiplies_per_item_remelt_by_output_count(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            recipes = root / audit_module.RECIPE_ROOT
            casting = recipes / 'casting'
            melting = recipes / 'melting' / 'minecraft'
            casting.mkdir(parents=True)
            melting.mkdir(parents=True)
            for metal in audit_module.METALS:
                namespace = 'create' if metal in ('brass', 'zinc') else 'minecraft'
                block = {'ingredients': [{'item': f'{namespace}:{metal}_block'}],
                         'results': [{'id': f'createpoweredsmelting:molten_{metal}', 'amount': 810}]}
                (melting / f'{metal}_block.json').write_text(json.dumps(block), encoding='utf-8')
                for form in audit_module.FORMS_BY_METAL[metal]:
                    input_amount, count = (40, 4) if form == 'nugget' else (90, 1)
                    item = f'minecraft:{metal}_' + ('nugget' if form == 'nugget' else 'ingot')
                    if form == 'plate':
                        item = f'create:{metal}_sheet'
                    obj = {'ingredients': [{'tag': f'createpoweredsmelting:molten_{metal}', 'amount': input_amount}],
                           'results': [{'id': item, **({'count': count} if count != 1 else {})}]}
                    (casting / f'{metal}_{form}.json').write_text(json.dumps(obj), encoding='utf-8')
                    remelt_amount = 10 if form == 'nugget' else 90
                    remelt = {'ingredients': [{'item': item}],
                              'results': [{'id': f'createpoweredsmelting:molten_{metal}', 'amount': remelt_amount}]}
                    (melting / f'{metal}_{form}.json').write_text(json.dumps(remelt), encoding='utf-8')
            report = audit_module.audit(root)
        self.assertEqual(report['errors'], [])

    def test_same_amount_from_wrong_metal_is_not_accepted_as_conservation(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            recipes = root / audit_module.RECIPE_ROOT
            casting = recipes / 'casting'
            melting = recipes / 'melting' / 'minecraft'
            casting.mkdir(parents=True)
            melting.mkdir(parents=True)
            item = 'minecraft:copper_ingot'
            cast = {'ingredients': [{'tag': 'createpoweredsmelting:molten_copper', 'amount': 90}],
                    'results': [{'id': item}]}
            remelt = {'ingredients': [{'item': item}],
                      'results': [{'id': 'createpoweredsmelting:molten_iron', 'amount': 90}]}
            (casting / 'copper_ingot.json').write_text(json.dumps(cast), encoding='utf-8')
            (melting / 'copper_ingot.json').write_text(json.dumps(remelt), encoding='utf-8')
            report = audit_module.audit(root)
        self.assertTrue(any('copper ingot: remelting recipe returns wrong metal (createpoweredsmelting:molten_iron)' in error
                            for error in report['errors']))

    def test_missing_remelting_recipe_fails_the_loop_check(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            casting = root / audit_module.RECIPE_ROOT / 'casting'
            casting.mkdir(parents=True)
            cast = {'ingredients': [{'tag': 'createpoweredsmelting:molten_copper', 'amount': 90}],
                    'results': [{'id': 'minecraft:copper_ingot'}]}
            (casting / 'copper_ingot.json').write_text(json.dumps(cast), encoding='utf-8')
            report = audit_module.audit(root)
        self.assertTrue(any('copper ingot: expected one matching remelting result, found 0' in error
                            for error in report['errors']))


if __name__ == '__main__':
    unittest.main()
