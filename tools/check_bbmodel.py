"""Check that an exported .bbmodel still mirrors the shipped block model.

    python tools/check_bbmodel.py powered_crucible
    python tools/check_bbmodel.py casting_table

The .bbmodel is the modelling source and the JSON under models/block is the shipped asset,
so the two are allowed to differ -- but only on purpose. Elements the renderer draws itself
(createpoweredsmelting:powered_crucible's shaft half) are expected extras and are reported,
not failed. Anything else is drift, and drift is how the block model and the model in
Blockbench quietly stop describing the same machine.
"""
import json
import os
import sys

PROJECT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BLOCK_MODELS = os.path.join(PROJECT, "src", "main", "resources", "assets",
                            "createpoweredsmelting", "models", "block")

# The shipped JSON names textures by key; the .bbmodel names the texture file.
# Old keyed models and the 0.1.1 copper-works candidates are both accepted so the checker
# keeps working across the runtime-asset sync.
TEXTURES = {
    "powered_crucible": {
        "casing": "casing_dark", "brass": "brass_trim",
        "2": "create_axis", "3": "create_axis_top",
        "7": "casting_iron_final", "8": "copper_edge_final", "9": "refractory_final",
    },
    "casting_table": {
        "casing": "casing_dark", "brass": "brass_trim",
        "0": "cast_iron", "1": "copper_band", "2": "refractory",
    },
}

# Drawn by a block entity renderer, so deliberately absent from the shipped block model.
RENDERER_DRAWN = {"powered_crucible": {"shaft_half"}}


def main():
    name = sys.argv[1] if len(sys.argv) > 1 else "casting_table"
    model_dir = (os.path.join(PROJECT, "local-only", "models")
                 if name == "powered_crucible" else os.path.join(PROJECT, "models"))
    with open(os.path.join(model_dir, name + ".bbmodel"), encoding="utf-8") as f:
        bb = json.load(f)
    with open(os.path.join(BLOCK_MODELS, name + ".json"), encoding="utf-8") as f:
        shipped = json.load(f)

    # In the file faces[face].texture is an integer index into textures[]; at runtime it is a UUID.
    bb_tex = {i: t["name"] for i, t in enumerate(bb["textures"])}
    bb_elems = {e["name"]: e for e in bb["elements"]}
    sh_elems = {e["name"]: e for e in shipped["elements"]}

    problems = []
    extra = sorted(set(bb_elems) - set(sh_elems))
    missing = sorted(set(sh_elems) - set(bb_elems))
    unexpected = [e for e in extra if e not in RENDERER_DRAWN.get(name, set())]
    if missing:
        problems.append(f".bbmodel 缺元件: {missing}")
    if unexpected:
        problems.append(f".bbmodel 多出非渲染器元件: {unexpected}")
    print(f"元件: 出货 {len(sh_elems)} / .bbmodel {len(bb_elems)}  多出 {extra}")

    for elem in sorted(set(sh_elems) & set(bb_elems)):
        a, b = sh_elems[elem], bb_elems[elem]
        if a["from"] != b["from"] or a["to"] != b["to"]:
            problems.append(f"{elem}: 尺寸不符 {a['from']}{a['to']} vs {b['from']}{b['to']}")
        for face, spec in a["faces"].items():
            got = b["faces"][face]
            if spec["uv"] != got["uv"]:
                problems.append(f"{elem}.{face}: UV {spec['uv']} vs {got['uv']}")
            want = TEXTURES.get(name, {}).get(spec["texture"].lstrip("#"), spec["texture"].lstrip("#"))
            if want != bb_tex.get(got.get("texture")):
                problems.append(f"{elem}.{face}: 贴图 {want} vs {bb_tex.get(got.get('texture'))}")

    print(f"父模型: {bb.get('parent')}")
    if bb.get("parent") != "minecraft:block/block":
        problems.append("父模型不是 minecraft:block/block，物品显示变换会缺")

    if problems:
        print(f"\n{len(problems)} 处不符:")
        for p in problems:
            print("  " + p)
        sys.exit(1)
    print(f"\n{name}: .bbmodel 与出货方块模型一致")


if __name__ == "__main__":
    main()
