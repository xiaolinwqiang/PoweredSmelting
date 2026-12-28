# -*- coding: utf-8 -*-
"""交付前静态自检，覆盖资源和 Ponder 结构中容易静默出错的几类问题。

1. resources 下所有 JSON 能否解析
2. 模型 / 方块状态里引用的贴图是否真的存在
3. 配方里引用的本模组物品 / 方块 id 是否真的注册了
4. Ponder 结构文件（.nbt）里每个调色板条目的方块状态是否真的合法
5. Ponder 结构的 NBT **标签类型**是否和原版读取器要求的一致
6. Ponder 结构里方块实体 id 是否真的在目标版本注册过

Ponder 结构里写错一个属性，客户端可能在资源重载时报错或渲染成空气。
第 4 条通过比对真实的方块状态 JSON 检查这些属性。

第 5、6 条是补上的一次事故教训。原先第 6 条写的是「方块实体 id 必须和方块名一致」，
这条**假设本身就是错的**（`create:creative_motor` 的方块实体叫 `create:motor`，
`create:blaze_burner` 叫 `create:blaze_heater`），结果它把一个真 bug 判成通过。
现在改成拿 Create 自己导出的结构当正本：出现在正本里的 id 一定是注册过的。
第 5 条则直接检查 `size` / `pos` 是 `TAG_LIST<int>`——写成 `TAG_INT_ARRAY` 时
原版 `StructureTemplate.load` 会把尺寸和坐标全读成 0，场景整个不可见且不报错。

任一项失败就非零退出，便于当作门禁用。
"""
import glob
import json
import os
import pathlib
import re
import sys
import zipfile

sys.stdout.reconfigure(encoding="utf-8", errors="replace")

MODID = "createpoweredsmelting"
ROOT = pathlib.Path(__file__).resolve().parents[1]
RES = ROOT / "src" / "main" / "resources"
JAVA = ROOT / "src" / "main" / "java"

problems = []

# ---------------------------------------------------------------- 1. JSON 解析
json_files = sorted(list(RES.rglob("*.json")) + list(RES.rglob("*.mcmeta")))
for path in json_files:
    try:
        json.loads(path.read_text(encoding="utf-8"))
    except Exception as exc:  # noqa: BLE001
        problems.append(f"JSON 解析失败 {path.relative_to(ROOT)}: {exc}")

# ---------------------------------------------------------------- 2. 贴图引用
TEXTURE_KEY = re.compile(r'"(?:layer0|layer1|all|side|top|bottom|particle|front|back|north|south|east|west|up|down|texture)"\s*:\s*"([^"#]+)"')

def texture_exists(ref: str) -> bool:
    if ":" not in ref:
        return True
    ns, _, path = ref.partition(":")
    if ns != MODID:
        return True  # 别的模组的贴图不归我们管
    return (RES / "assets" / MODID / "textures" / f"{path}.png").exists()

for path in sorted(list(RES.rglob("models/**/*.json")) + list(RES.rglob("blockstates/**/*.json"))):
    data = json.loads(path.read_text(encoding="utf-8"))
    # 模型里的贴图引用都在 texture(s) 对象的值上；键名随模型自定，不能靠固定键名匹配
    for value in list(data.get("textures", {}).values()) + list(data.get("texture", {}).values() if isinstance(data.get("texture"), dict) else []):
        if isinstance(value, str) and value.startswith(MODID + ":"):
            path_name = value.split(":", 1)[1]
            if not (RES / "assets" / MODID / "textures" / f"{path_name}.png").exists():
                problems.append(f"贴图缺失 {path.relative_to(ROOT)} -> {value}")
    for ref in TEXTURE_KEY.findall(path.read_text(encoding="utf-8")):
        if not texture_exists(ref):
            problems.append(f"贴图缺失 {path.relative_to(ROOT)} -> {ref}")

# 反过来：生成了却没人引用的贴图
referenced = set()
for path in RES.rglob("models/**/*.json"):
    data = json.loads(path.read_text(encoding="utf-8"))
    for value in data.get("textures", {}).values():
        if isinstance(value, str) and value.startswith(MODID + ":"):
            referenced.add(value.split(":", 1)[1])
    for ref in TEXTURE_KEY.findall(path.read_text(encoding="utf-8")):
        if ref.startswith(MODID + ":"):
            referenced.add(ref.split(":", 1)[1])
for png in sorted((RES / "assets" / MODID / "textures").rglob("*.png")):
    rel = png.relative_to(RES / "assets" / MODID / "textures").with_suffix("").as_posix()
    if rel not in referenced and not rel.startswith("fluid/"):
        problems.append(f"贴图未被引用 assets/{MODID}/textures/{rel}.png")

# ---------------------------------------------------------------- 3. 配方 id
registered = set()
be_names = set()
block_names = set()
block_prefixes = set()
fluid_prefixes = set()
for java in JAVA.rglob("*.java"):
    text = java.read_text(encoding="utf-8")
    for pattern in (r'\.item\("([a-z0-9_]+)"', r'\.block\("([a-z0-9_]+)"',
                    r'\bmold\("([a-z0-9_]+)"', r'\.blockEntity\("([a-z0-9_]+)"'):
        registered.update(re.findall(pattern, text))
    be_names.update(re.findall(r'\.blockEntity\("([a-z0-9_]+)"', text))
    block_names.update(re.findall(r'\.block\("([a-z0-9_]+)"', text))
    block_prefixes.update(re.findall(r'\.block\("([a-z0-9_]+)"\s*\+', text))
    # Fluid names may be built from a prefix: fluid("molten_" + metal) or virtualFluid(...).
    fluid_prefixes.update(re.findall(r'(?:virtual)?[Ff]luid\("([a-z0-9_]+)"\s*\+', text))

for path in sorted((RES / "data" / MODID / "recipe").rglob("*.json")):
    data = json.loads(path.read_text(encoding="utf-8"))
    # "type" 是配方类型 id，不是物品，跳过
    refs = [r for r in re.findall(r'"(' + MODID + r':[a-z0-9_/]+)"',
                                  path.read_text(encoding="utf-8"))
            if r != data.get("type")]
    for ref in refs:
        name = ref.split(":", 1)[1]
        if name in registered:
            continue
        if any(name.startswith(p) for p in fluid_prefixes):
            continue
        problems.append(f"配方引用了未注册的 id {path.relative_to(ROOT)} -> {ref}")

# 浇注配方必须有流体输入、必须有铸型物品输入
for path in sorted((RES / "data" / MODID / "recipe" / "casting").rglob("*.json")):
    data = json.loads(path.read_text(encoding="utf-8"))
    kinds = [("neoforge:tag" in json.dumps(i) or "fluid" in i) for i in data.get("ingredients", [])]
    if not any(kinds):
        problems.append(f"浇注配方缺流体输入 {path.name}")
    if not any(not k for k in kinds):
        problems.append(f"浇注配方缺铸型输入 {path.name}")

# ---------------------------------------------------------------- 3b. 方块掉落表
# SharedProperties::stone 隐含 requiresCorrectToolForDrops，没有掉落表就挖不出东西，
# 而且不报错。1.21 起路径是单数 loot_table/。
for name in sorted(block_names):
    if any(name.startswith(prefix) for prefix in block_prefixes):
        continue
    if not (RES / "data" / MODID / "loot_table" / "blocks" / f"{name}.json").exists():
        problems.append(f"方块缺掉落表 data/{MODID}/loot_table/blocks/{name}.json")

# ---------------------------------------------------------------- 4. Ponder 结构文件
sys.path.insert(0, str(pathlib.Path(__file__).parent))
from nbt import (read_file as read_nbt, read_bytes as read_nbt_bytes, Tag, ListTag,  # noqa: E402
                 TAG_INT, TAG_LIST, TAG_STRING, TAG_COMPOUND, TAG_BYTE)

OUR_BE_IDS = {MODID + ":" + name for name in be_names}

VANILLA_OK = {"minecraft:white_concrete", "minecraft:snow_block", "minecraft:barrier",
              "minecraft:chest", "minecraft:air"}


def plain(value):
    if isinstance(value, Tag):
        return plain(value.value)
    if isinstance(value, ListTag):
        return [plain(v) for v in value.items]
    if isinstance(value, dict):
        return {k: plain(v) for k, v in value.items()}
    return value


def find_create_jar():
    pattern = os.path.expanduser(
        "~/.gradle/caches/modules-2/files-2.1/com.simibubi.create/*/*/*/create-1.21.1-*.jar")
    jars = sorted(glob.glob(pattern))
    return jars[0] if jars else None


def create_oracle():
    """Create 自带的 Ponder 结构 -> (方块状态 oracle, 方块实体 id 正本)。

    方块状态 JSON 只列影响渲染的属性（shaft 不写 waterlogged、烈焰燃烧室不写 blaze），
    拿它当校验依据会误报。Create 自己的导出结构是「一定合法」的样本，拿它当依据最稳。
    同一批样本里的方块实体 id 同样是「一定注册过」的，所以用它当 id 正本，
    而不是假设 id 等于方块名。
    """
    jar = find_create_jar()
    if not jar:
        return None, None
    oracle = {}
    be_ids = set()
    with zipfile.ZipFile(jar) as zf:
        for member in zf.namelist():
            if not member.startswith("assets/create/ponder/") or not member.endswith(".nbt"):
                continue
            try:
                _, root = read_nbt_bytes(zf.read(member))
            except Exception:  # noqa: BLE001
                continue
            compound = plain(root)
            for entry in compound.get("palette", []):
                allowed = oracle.setdefault(entry["Name"], {})
                for prop, value in entry.get("Properties", {}).items():
                    allowed.setdefault(prop, set()).add(value)
            for block in compound.get("blocks", []):
                be = block.get("nbt")
                if be and "id" in be:
                    be_ids.add(be["id"])
    return oracle, be_ids


CREATE_JAR = find_create_jar()
ORACLE, CREATE_BE_IDS = create_oracle()

# 可覆盖，用于负例测试：指向旧的、已知有问题的结构目录，检查应当报错。
PONDER_DIR = pathlib.Path(os.environ.get("PSMELT_PONDER_DIR",
                                         RES / "assets" / MODID / "ponder"))
ponder_files = sorted(PONDER_DIR.glob("*.nbt"))
unverified = set()
for path in ponder_files:
    _, root = read_nbt(str(path))
    compound = plain(root)
    palette = compound["palette"]
    for entry in palette:
        name = entry["Name"]
        props = entry.get("Properties", {})
        if name in VANILLA_OK:
            continue
        if name.startswith("create:"):
            if ORACLE is None:
                continue
            if name not in ORACLE:
                unverified.add(name)
                continue
            for prop, value in props.items():
                if prop not in ORACLE[name]:
                    problems.append(f"Ponder 属性名非法 {path.name} -> {name} 属性 {prop}")
                elif value not in ORACLE[name][prop]:
                    problems.append(f"Ponder 属性值非法 {path.name} -> {name} "
                                    f"{prop}={value}（Create 样本里只有 {sorted(ORACLE[name][prop])}）")
        elif name.startswith(MODID + ":"):
            local = RES / "assets" / MODID / "blockstates" / (name.split(":", 1)[1] + ".json")
            if not local.exists():
                problems.append(f"Ponder 调色板引用了没有方块状态的方块 {path.name} -> {name}")
                continue
            variants = json.loads(local.read_text(encoding="utf-8")).get("variants", {})
            allowed = {}
            for key in variants:
                for part in key.split(","):
                    if "=" in part:
                        prop, _, value = part.partition("=")
                        allowed.setdefault(prop.strip(), set()).add(value.strip())
            for prop, value in props.items():
                if prop not in allowed or value not in allowed[prop]:
                    problems.append(f"Ponder 方块状态非法 {path.name} -> {name} {prop}={value}")
    # 方块实体 id 必须真的注册过。判据是「Create 正本里出现过，或本模组自己注册过」，
    # 不是「等于方块名」——后者是错的，create:creative_motor 的方块实体叫 create:motor。
    for block in compound["blocks"]:
        nbt = block.get("nbt")
        if not nbt:
            continue
        declared = nbt.get("id")
        if declared in CREATE_BE_IDS or declared in OUR_BE_IDS:
            continue
        if ORACLE is None:
            continue
        problems.append(f"Ponder 方块实体 id 未在正本出现 {path.name} -> {declared}")

    # 标签类型：写错类型不会报错，只会静默读成 0 / 空，必须逐条查。
    raw = root.value if isinstance(root, Tag) else root
    size_tag = raw.get("size")
    if size_tag is None or size_tag.type != TAG_LIST or size_tag.value.type != TAG_INT:
        problems.append(f"Ponder size 不是 TAG_LIST<int> {path.name}")
    else:
        size = list(size_tag.value.items)
        if len(size) != 3 or any(v <= 0 for v in size):
            problems.append(f"Ponder size 非法 {path.name} -> {size}")
        for block in raw["blocks"].value.items:
            block = block.value if isinstance(block, Tag) else block
            pos_tag = block.get("pos")
            if pos_tag is None or pos_tag.type != TAG_LIST or pos_tag.value.type != TAG_INT:
                problems.append(f"Ponder 方块 pos 不是 TAG_LIST<int> {path.name}")
                continue
            pos = list(pos_tag.value.items)
            if len(pos) != 3 or any(not 0 <= v < size[i] for i, v in enumerate(pos)):
                problems.append(f"Ponder 方块坐标越界 {path.name} -> {pos}（size={size}）")
            state_tag = block.get("state")
            if state_tag is None or not 0 <= state_tag.value < len(palette):
                problems.append(f"Ponder 方块 state 越界 {path.name} -> {state_tag}")

    # 流体罐：Window 是布尔（TAG_BYTE），TankContent 必须是 {Fluid: {amount, id}}。
    # 写成老的 {FluidName, Amount} 会被原版 FluidTank.readFromNBT 读成空罐，不报错。
    for block in raw["blocks"].value.items:
        block = block.value if isinstance(block, Tag) else block
        nbt_tag = block.get("nbt")
        if nbt_tag is None:
            continue
        nbt_raw = nbt_tag.value
        be_id = nbt_raw.get("id", Tag(0, None)).value
        table = be_id == "createpoweredsmelting:casting_table"
        if not table and be_id not in ("create:fluid_tank", "create:spout"):
            continue
        window = nbt_raw.get("Window")
        if window is not None and window.type != TAG_BYTE:
            problems.append(f"Ponder 流体罐 Window 不是 TAG_BYTE {path.name}")
        contents = [nbt_raw.get("TankContent")]
        tanks_tag = nbt_raw.get("Tanks")
        if table:
            try:
                mold, = nbt_raw["Inventory"].value["Items"].value.items
                tank, = tanks_tag.value.items
                metal = tank["TankContent"].value["Fluid"].value
                if (mold["Slot"].value != 0 or mold["id"].value != "createpoweredsmelting:ingot_mold"
                        or metal["id"].value != "createpoweredsmelting:molten_iron"
                        or metal["amount"].value != 90):
                    problems.append(f"Ponder 铸型台应预装锭铸型和 90 mB 熔融铁 {path.name}")
            except (AttributeError, KeyError, TypeError, ValueError):
                problems.append(f"Ponder 铸型台 Inventory 或 Tanks 数据不完整 {path.name}")
        for seg in tanks_tag.value.items if tanks_tag else []:
            seg = seg.value if isinstance(seg, Tag) else seg
            contents.append(seg.get("TankContent"))
        for content in contents:
            if content is None or content.type != TAG_COMPOUND:
                continue
            fluid = content.value.get("Fluid")
            if fluid is None:
                problems.append(f"Ponder TankContent 缺 Fluid 子标签 {path.name}")
                continue
            amount = fluid.value.get("amount")
            ident = fluid.value.get("id")
            if amount is None or amount.type != TAG_INT:
                problems.append(f"Ponder TankContent.Fluid.amount 不是 TAG_INT {path.name}")
            if ident is None or ident.type != TAG_STRING:
                problems.append(f"Ponder TankContent.Fluid.id 不是 TAG_STRING {path.name}")

print(f"检查 {len(json_files)} 个 JSON、{len(registered)} 个已注册 id、{len(ponder_files)} 个 Ponder 结构")
if ORACLE is None:
    print("提示：没找到 Create 的 jar，Ponder 里 Create 方块未校验")
elif unverified:
    print(f"提示：这些方块在 Create 样本里没出现，属性未校验 {sorted(unverified)}")
if problems:
    print(f"\n发现 {len(problems)} 个问题：")
    for p in problems:
        print("  -", p)
    sys.exit(1)
print("自检通过")
