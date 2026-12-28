"""Generate the two Ponder schematics as vanilla structure NBT (the format Ponder loads).

Palette entries are taken verbatim from Create's own shipped ponder schematics wherever a
Create block is reused, so no blockstate is ever invented here.
"""
import os
from nbt import (Tag, ListTag, C, S, I, B, IA, L, write_file,
                 TAG_COMPOUND, TAG_FLOAT, TAG_INT, TAG_BYTE)

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                   "src", "main", "resources", "assets", "createpoweredsmelting", "ponder")
DATA_VERSION = 3955  # 1.21.1; StructureTemplate.load never reads it, kept for tooling

AIR = "minecraft:air"
PLATE_A = "minecraft:white_concrete"
PLATE_B = "minecraft:snow_block"


class Schem:
    def __init__(self, size):
        self.size = size
        self.blocks = []
        self.palette = []
        self._index = {}

    def _idx(self, name, props):
        key = (name, tuple(sorted((props or {}).items())))
        if key not in self._index:
            self._index[key] = len(self.palette)
            entry = {"Name": name}
            if props:
                entry["Properties"] = props
            self.palette.append(entry)
        return self._index[key]

    def block(self, pos, name, props=None, nbt=None):
        self.blocks.append((list(pos), self._idx(name, props), nbt))

    def base_plate(self, w, d, y=0):
        for x in range(w):
            for z in range(d):
                self.block((x, y, z), PLATE_A if (x + z) % 2 == 0 else PLATE_B)

    def write(self, path):
        palette = L(TAG_COMPOUND, [
            C({"Name": S(e["Name"]),
               **({"Properties": C({k: S(v) for k, v in e["Properties"].items()})}
                  if "Properties" in e else {})})
            for e in self.palette])
        blocks = L(TAG_COMPOUND, [
            C({"pos": L(TAG_INT, p), "state": I(i),
               **({"nbt": C(n)} if n else {})})
            for p, i, n in self.blocks])
        root = C({
            # size and pos are TAG_LIST<int>. Writing them as TAG_INT_ARRAY makes
            # StructureTemplate.load read [0,0,0] for both, i.e. an invisible scene.
            "size": L(TAG_INT, self.size),
            "entities": L(0, []),
            "blocks": blocks,
            "palette": palette,
            "DataVersion": I(DATA_VERSION),
        })
        write_file(path, root)
        print(f"wrote {os.path.basename(path)}  size={self.size}  palette={len(self.palette)}  blocks={len(self.blocks)}")


def kinetic(be_id, speed=32.0):
    """A spinning kinetic block entity.

    The block id and the block-entity id differ: Create registers the creative motor as
    ``create:motor`` and every plain shaft / cogwheel as ``create:simple_kinetic``. Both
    names were read off Create's own shipped schematics and its AllBlockEntityTypes
    registration strings.
    """
    return {"id": S(be_id), "Speed": Tag(TAG_FLOAT, speed), "NeedsSpeedUpdate": B(1)}


def pipe(**sides):
    """create:fluid_pipe has one boolean per face; unlisted faces stay closed."""
    props = {name: "false" for name in ("north", "east", "south", "west", "up", "down")}
    props["waterlogged"] = "false"
    for name, connected in sides.items():
        props[name] = "true" if connected else "false"
    return props


def fluid_content(fluid, amount):
    """NeoForge FluidTank writes ``{Fluid: {amount, id}}``; readFromNBT expects exactly that.

    The legacy ``{FluidName, Amount}`` spelling still appears in some older Create
    schematics and is silently read as an empty tank, so it must not be used here.
    """
    return C({"Fluid": C({"amount": I(amount), "id": S(fluid)})})


def tank_controller(be_id, amount, fluid, height, pos):
    return {"id": S(be_id), "Window": B(1), "Size": I(1), "Luminosity": I(0),
            "Height": I(height), "LastKnownPos": IA(list(pos)),
            "TankContent": fluid_content(fluid, amount)}


def tank_top(be_id, pos, controller):
    return {"id": S(be_id), "Luminosity": I(0), "LastKnownPos": IA(list(pos)),
            "Controller": IA(list(controller))}


def spout(be_id, fluid, amount):
    return {"id": S(be_id), "ProcessingTicks": I(-1),
            "Tanks": L(TAG_COMPOUND, [C({
                "TankContent": fluid_content(fluid, amount),
                "Level": C({"Value": Tag(TAG_FLOAT, 1.0), "Speed": Tag(TAG_FLOAT, 0.25),
                            "Target": Tag(TAG_FLOAT, 1.0), "Force": B(1)}),
            })])}


def blaze_burner(be_id, fuel_level=0, burn_time=0):
    return {"id": S(be_id), "fuelLevel": I(fuel_level), "burnTimeRemaining": I(burn_time)}


def press(be_id, speed=32.0):
    return {"id": S(be_id), "Speed": Tag(TAG_FLOAT, speed),
            "NeedsSpeedUpdate": B(1), "Running": B(0), "Mode": I(0), "Finished": B(0),
            "RunningTicks": I(0)}


def casting_table(be_id):
    """A ready-to-press table: reusable ingot mold and exactly one ingot's fluid share."""
    return {
        "id": S(be_id),
        "Inventory": C({"Size": I(2), "Items": L(TAG_COMPOUND, [C({
            "Slot": B(0), "id": S("createpoweredsmelting:ingot_mold"), "count": I(1),
        })])}),
        "Tanks": L(TAG_COMPOUND, [C({
            "TankContent": fluid_content("createpoweredsmelting:molten_iron", 90),
            "Level": C({"Value": Tag(TAG_FLOAT, 1.0), "Speed": Tag(TAG_FLOAT, 0.25),
                        "Target": Tag(TAG_FLOAT, 1.0), "Force": B(1)}),
        })]),
    }


# ---------------------------------------------------------------- scene: powered_crucible
def build_crucible(path):
    s = Schem([6, 4, 6])
    s.base_plate(5, 5)
    s.block((0, 1, 2), "create:andesite_casing")
    s.block((0, 2, 2), "create:creative_motor", {"facing": "east"},
            kinetic("create:motor"))
    s.block((1, 2, 2), "create:shaft", {"axis": "x", "waterlogged": "false"},
            kinetic("create:simple_kinetic"))
    s.block((2, 2, 2), "createpoweredsmelting:powered_crucible", {"facing": "east"},
            kinetic("createpoweredsmelting:powered_crucible"))
    s.block((2, 1, 2), "create:blaze_burner", {"blaze": "smouldering"},
            blaze_burner("create:blaze_heater"))
    s.block((3, 2, 2), "create:mechanical_pump", {"facing": "east", "waterlogged": "false"},
            kinetic("create:mechanical_pump"))
    s.block((3, 2, 1), "create:cogwheel", {"axis": "x", "waterlogged": "false"},
            kinetic("create:simple_kinetic"))
    s.block((4, 2, 1), "create:shaft", {"axis": "x", "waterlogged": "false"},
            kinetic("create:simple_kinetic"))
    s.block((5, 2, 1), "create:creative_motor", {"facing": "west"},
            kinetic("create:motor"))
    s.block((4, 2, 2), "create:fluid_tank", {"shape": "window", "top": "true", "bottom": "true"},
            tank_controller("create:fluid_tank", 4000, "createpoweredsmelting:molten_copper", 1, (4, 2, 2)))
    s.write(path)


# ---------------------------------------------------------------- scene: casting_table
def build_casting(path):
    s = Schem([6, 4, 6])
    s.base_plate(5, 5)
    s.block((0, 1, 2), "create:fluid_tank", {"shape": "window", "top": "false", "bottom": "true"},
            tank_controller("create:fluid_tank", 8000, "createpoweredsmelting:molten_iron", 2, (0, 1, 2)))
    s.block((0, 2, 2), "create:fluid_tank", {"shape": "window", "top": "true", "bottom": "false"},
            tank_top("create:fluid_tank", (0, 2, 2), (0, 1, 2)))
    s.block((1, 1, 2), "create:mechanical_pump", {"facing": "east", "waterlogged": "false"},
            kinetic("create:mechanical_pump"))
    s.block((1, 1, 1), "create:cogwheel", {"axis": "x", "waterlogged": "false"},
            kinetic("create:simple_kinetic"))
    s.block((2, 1, 1), "create:shaft", {"axis": "x", "waterlogged": "false"},
            kinetic("create:simple_kinetic"))
    s.block((3, 1, 1), "create:creative_motor", {"facing": "west"},
            kinetic("create:motor"))
    s.block((2, 1, 2), "createpoweredsmelting:casting_table", None,
            casting_table("createpoweredsmelting:casting_table"))
    # The press sits in the same two-blocks-above position the spout would use. The pipe feeds
    # the table from the side, so the press position stays free.
    s.block((2, 3, 2), "create:mechanical_press", {"facing": "north"},
            press("create:mechanical_press", 0))
    s.block((2, 3, 3), "create:shaft", {"axis": "z", "waterlogged": "false"},
            kinetic("create:simple_kinetic"))
    s.block((2, 3, 4), "create:creative_motor", {"facing": "north"},
            kinetic("create:motor"))
    s.write(path)


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    build_crucible(os.path.join(OUT, "powered_crucible.nbt"))
    build_casting(os.path.join(OUT, "casting_table.nbt"))
