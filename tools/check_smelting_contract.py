"""Static contract for the 0.3.x flow: flowing fluid, buckets, condensation, press cycle.

    python tools/check_smelting_contract.py [--jar path/to/mod.jar]

This is a source/jar gate, not a runtime proof. It catches the silent mistakes that compilation
alone cannot: virtual fluids left behind, an autonomous table cast path, a missing mixin config,
nugget recipes not consuming 40 mB per batch, and assets that the new ids do not actually ship.
"""
import argparse
import json
from pathlib import Path
import re
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/io/github/xiaolinwqiang/createpoweredsmelting'
RES = ROOT / 'src/main/resources'
MODID = 'createpoweredsmelting'


def text(container, path):
    if isinstance(container, zipfile.ZipFile):
        return container.read(path).decode('utf-8')
    return (ROOT / path).read_text(encoding='utf-8')


def resource_text(container, rel):
    return text(container, rel if isinstance(container, zipfile.ZipFile)
                else 'src/main/resources/' + rel)


def jar_has(container, path):
    return isinstance(container, zipfile.ZipFile) and path in container.namelist()


def main():
    sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--jar', type=Path)
    args = parser.parse_args()
    jar = zipfile.ZipFile(args.jar) if args.jar else None
    container = jar if jar else ROOT
    errors = []

    fluids = text(ROOT, 'src/main/java/io/github/xiaolinwqiang/createpoweredsmelting/register/ModFluids.java')
    if 'virtualFluid' in fluids:
        errors.append('ModFluids still registers a VirtualFluid')
    for marker in ('.fluid(', '.source(BaseFlowingFluid.Source::new)', '.bucket()',
                   'MoltenLiquidBlock', 'filledBucket', '.tickRate(30)',
                   '.levelDecreasePerBlock(2)'):
        if marker not in fluids:
            errors.append(f'ModFluids missing {marker}')

    liquid = text(ROOT, 'src/main/java/io/github/xiaolinwqiang/createpoweredsmelting/content/molten/MoltenLiquidBlock.java')
    for marker in ('RULE_DOFIRETICK', 'lavaHurt', 'isRandomlyTicking'):
        if marker not in liquid:
            errors.append(f'MoltenLiquidBlock missing {marker}')

    jei = text(ROOT, 'src/main/java/io/github/xiaolinwqiang/createpoweredsmelting/compat/jei/MeltingCategory.java')
    animation = text(ROOT, 'src/main/java/io/github/xiaolinwqiang/createpoweredsmelting/compat/jei/FoundryAnimation.java')
    if ('animation.drawRecipe(graphics, recipe.getRequiredHeat())' not in jei
            or 'AnimatedBlazeBurner' not in animation or 'visualizeAsBlazeBurner' not in animation):
        errors.append('melting JEI category does not render the heat condition')

    kubejs = text(ROOT, 'src/main/java/io/github/xiaolinwqiang/createpoweredsmelting/compat/kubejs/PoweredSmeltingKubeJSPlugin.java')
    for marker in ('registerRecipeSchemas', 'heat_requirement', 'processing_time', 'results'):
        if marker not in kubejs:
            errors.append(f'KubeJS schema missing {marker}')
    if not (RES / 'kubejs.plugins.txt').exists() and not jar_has(container, 'kubejs.plugins.txt'):
        errors.append('missing kubejs.plugins.txt')
    if not (ROOT / 'examples/kubejs/melting.js').exists():
        errors.append('missing KubeJS example script')

    table = text(ROOT, 'src/main/java/io/github/xiaolinwqiang/createpoweredsmelting/content/casting/CastingTableBlockEntity.java')
    for marker in ('requestPressCycle', 'commitPress', 'finishPressCycle'):
        if marker not in table:
            errors.append(f'casting table missing {marker}')
    if re.search(r'progress\+\+', table) or 'private void cast()' in table:
        errors.append('casting table still has the autonomous cast timer')

    mixin = resource_text(container, 'createpoweredsmelting.mixins.json')
    if 'PressingBehaviourMixin' not in mixin:
        errors.append('mixin config does not list PressingBehaviourMixin')
    if 'AssemblyOperatorBlockItemMixin' not in json.loads(mixin)['mixins']:
        errors.append('missing casting table press placement hook')
    placement = text(ROOT, 'src/main/java/io/github/xiaolinwqiang/createpoweredsmelting/mixin/AssemblyOperatorBlockItemMixin.java')
    for marker in ('MechanicalPressBlock', 'CastingTableBlock', 'isSecondaryUseActive()', 'Direction.UP',
                   'isEmptyBlock(gap)', 'table.above(2)', 'canBeReplaced()', 'InteractionResult.FAIL',
                   'adjustContext(context, table)', 'target.equals(adjusted.getClickedPos())'):
        if marker not in placement:
            errors.append(f'press placement missing {marker}')
    goggles = table.split('boolean addToGoggleTooltip(', 1)[-1].split('protected void write(', 1)[0]
    if 'canCastNow()' in goggles or 'getBlockState(worldPosition.above(2))' not in goggles:
        errors.append('press presence must be checked independently of casting readiness')
    if 'clientPacket && tag.getBoolean("PressCycleActive")' not in table:
        errors.append('press cycle state must reach goggles without resuming on disk load')
    for lang in ('en_us', 'zh_cn'):
        messages = json.loads(resource_text(container, f'assets/{MODID}/lang/{lang}.json'))
        for status in ('no_press', 'no_fluid', 'pressing'):
            key = f'{MODID}.goggles.casting_table.{status}'
            if not messages.get(key) or key not in goggles:
                errors.append(f'missing casting status {key} ({lang})')
    mods = resource_text(container, 'META-INF/neoforge.mods.toml')
    if 'createpoweredsmelting.mixins.json' not in mods:
        errors.append('mods.toml does not load the mixin config')
    press_mixin = text(ROOT, 'src/main/java/io/github/xiaolinwqiang/createpoweredsmelting/mixin/PressingBehaviourMixin.java')
    for marker in ('runningTicks', 'prevRunningTicks', 'requestPressCycle', 'commitPress',
                   '@At("RETURN")', 'getRenderedHeadOffset', 'CastingTableBlockEntity.PRESS_TRAVEL'):
        if marker not in press_mixin:
            errors.append(f'press mixin missing {marker}')
    if '@At("TAIL")' in press_mixin:
        errors.append('press mixin uses TAIL; tick() returns early at the cycle end')

    if 'logoFile = "icon.png"' not in mods:
        errors.append('mods.toml does not declare icon.png')
    if not (RES / 'icon.png').exists() and not jar_has(container, 'icon.png'):
        errors.append('missing icon.png')
    props = (ROOT / 'gradle.properties').read_text(encoding='utf-8')
    if 'mod_author=xiaolinwqiang' not in props.splitlines():
        errors.append('mod_author is not xiaolinwqiang')
    if 'mod_group_id=io.github.xiaolinwqiang' not in props.splitlines():
        errors.append('mod_group_id is not io.github.xiaolinwqiang')

    if isinstance(container, zipfile.ZipFile):
        casting = sorted(n for n in container.namelist()
                         if n.startswith('data/createpoweredsmelting/recipe/casting/')
                         and n.endswith('.json'))
    else:
        casting = sorted(str(p.relative_to(RES)).replace('\\', '/') for p in
                         (RES / 'data/createpoweredsmelting/recipe/casting').glob('*.json'))
    for name in casting:
        recipe = json.loads(resource_text(container, name))
        if recipe.get('heat_requirement') != 'none':
            errors.append(f'{name}: casting heat is not none')
        if name.endswith('_nugget.json'):
            amounts = [i.get('amount') for i in recipe.get('ingredients', []) if 'tag' in i]
            if amounts != [40]:
                errors.append(f'{name}: nugget fluid amount is {amounts}, not [40]')
            if recipe['results'][0].get('count') != 4:
                errors.append(f'{name}: nugget output count is not 4')

    iron = json.loads(resource_text(container,
                                    'data/createpoweredsmelting/recipe/melting/minecraft/iron_pickaxe.json'))
    if iron['results'][0]['amount'] != 256:
        errors.append('iron pickaxe full-durability budget is not 256')
    smart = json.loads(resource_text(container,
                                     'data/createpoweredsmelting/recipe/melting/create/smart_fluid_pipe.json'))
    if {r['id'].split(':', 1)[1]: r['amount'] for r in smart['results']} != {
            'molten_brass': 85, 'molten_iron': 85, 'molten_copper': 63}:
        errors.append('smart fluid pipe multi-material budget is wrong')

    for metal in ('copper', 'iron', 'gold', 'zinc', 'brass'):
        for asset in (f'assets/{MODID}/models/item/molten_{metal}_bucket.json',
                      f'assets/{MODID}/textures/item/molten_{metal}_bucket.png',
                      f'assets/{MODID}/models/item/cooling_{metal}_lump.json',
                      f'assets/{MODID}/textures/item/cooling_{metal}_lump.png',
                      f'assets/{MODID}/blockstates/molten_{metal}.json',
                      f'assets/{MODID}/blockstates/condensed_{metal}.json',
                      f'assets/{MODID}/models/item/condensed_{metal}.json',
                      f'assets/{MODID}/textures/block/condensed_{metal}_top.png',
                      f'assets/{MODID}/textures/block/condensed_{metal}_side.png',
                      f'assets/{MODID}/textures/block/condensed_{metal}_bottom.png'):
            if not (RES / asset).exists() and not jar_has(container, asset):
                errors.append(f'missing asset {asset}')
        model = json.loads(resource_text(container, f'assets/{MODID}/models/block/condensed_{metal}.json'))
        if model.get('parent') != 'minecraft:block/cube_bottom_top':
            errors.append(f'condensed {metal} model is not cube_bottom_top')

    zh = json.loads(resource_text(container, f'assets/{MODID}/lang/zh_cn.json'))
    for metal, metal_name in (('copper', '铜'), ('iron', '铁'), ('gold', '金'),
                              ('zinc', '锌'), ('brass', '黄铜')):
        if zh.get(f'block.createpoweredsmelting.molten_{metal}') != f'熔融{metal_name}':
            errors.append(f'missing block fluid name for {metal}')
        if zh.get(f'item.createpoweredsmelting.molten_{metal}_bucket') != f'熔融{metal_name}桶':
            errors.append(f'wrong bucket name for {metal}')
    if 'molten_' not in resource_text(container, 'data/minecraft/tags/fluid/lava.json'):
        errors.append('molten fluids are not in minecraft:lava')

    for scene, obsolete in (('powered_crucible', 'text_9'), ('casting_table', 'text_7')):
        if f'createpoweredsmelting.ponder.{scene}.{obsolete}' in zh:
            errors.append(f'stale Ponder key {scene}.{obsolete}')
    for phrase in ('每只标准桶', '缓冲', '接回 Create'):
        if any(phrase in str(v) for k, v in zh.items() if '.ponder.' in k):
            errors.append(f'stale Ponder phrase: {phrase}')

    import gzip
    ponder = (RES / 'assets/createpoweredsmelting/ponder/casting_table.nbt').read_bytes()
    if isinstance(container, zipfile.ZipFile):
        ponder = container.read('assets/createpoweredsmelting/ponder/casting_table.nbt')
    decoded = gzip.decompress(ponder)
    for marker in (b'create:mechanical_pump', b'create:cogwheel', b'create:mechanical_press',
                   b'createpoweredsmelting:ingot_mold', b'createpoweredsmelting:molten_iron'):
        if marker not in decoded:
            errors.append(f'casting Ponder missing {marker.decode()}')

    model = json.loads(resource_text(
        container, 'assets/createpoweredsmelting/models/block/casting_table.json'))
    top = max(e['to'][1] for e in model['elements'])
    if top != 12 or 'CONTACT_HEIGHT = 12 / 16f' not in table or 'PRESS_TRAVEL = 2 - CONTACT_HEIGHT' not in table:
        errors.append(f'casting table and press must meet at 12/16 (model top {top})')

    if jar:
        jar.close()
    if errors:
        for error in errors:
            print('FAIL:', error)
        return 1
    print('PASS: standard fluids, bucket/condensation assets, press adapter, casting and recovery data')
    return 0


if __name__ == '__main__':
    sys.exit(main())
