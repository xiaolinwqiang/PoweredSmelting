# Create: Powered Smelting

[简体中文](README.md) | English

Melt metals with rotational power, move them as fluids, and cast them into ingots, nuggets, and plates with a Mechanical Press.

---

## Overview

**Create: Powered Smelting** is a Create addon for Minecraft 1.21.1 on NeoForge. It turns metal recycling into a complete Create production line:

1. The **Powered Crucible** uses rotational power and heat to melt items into molten metal.
2. Molten metals are standard NeoForge fluids. Move them with buckets, pipes, Mechanical Pumps, and Fluid Tanks.
3. The **Casting Table** receives molten metal and works with a Create Mechanical Press placed two blocks above it to cast ingots, nuggets, and plates.

The mod does not add a temperature system, multiblock furnace, or dedicated AE2 integration. Heat, power, and logistics use Create's existing systems.

## Features

- **Five metals:** copper, iron, gold, zinc, and brass, each with molten fluid, a standard 1000 mB bucket, and a condensed block.
- **Two machines:** the Powered Crucible melts metal; the Casting Table casts it. Both use Create's rotational power and Blaze Burner heat.
- **Real press cycles:** the Casting Table cannot produce items on its own. The Mechanical Press above it must complete an actual press cycle.
- **Reusable molds:** Ingot Molds, Nugget Molds, and Plate Molds are not consumed.
- **Continuous output:** cast items remain in the output slot. Keep pressing until that stack reaches its limit.
- **Multi-material recycling:** a melting recipe can return up to four molten metals. Recovery from damageable items scales with their remaining durability.
- **Physical molten fluids:** molten metals can be placed, flow, emit light, burn entities, and ignite nearby flammable blocks. Contact with water solidifies them into condensed metal blocks.
- **Recoverable condensed blocks:** mining one with an iron pickaxe or better yields a stable 1000 mB Cooling Metal Lump. Remelt it in a crucible to recover the full amount.
- **JEI support:** separate melting and casting categories; melting recipes display their required heat level.
- **Ponder tutorials:** both machines include Create Ponder scenes.
- **KubeJS support:** a typed `melting` recipe schema lets scripts add and remove melting recipes.
- **Data-driven recipes:** all melting and casting recipes are ordinary datapack JSON files and can be overridden or extended with datapacks.

## Requirements

| Component | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.219 or newer; development baseline: 21.1.248 |
| Create | 6.0.10 through 6.0.x (`[6.0.10, 6.1.0)`) |
| Java | 21 |

Optional integrations:

| Mod | Purpose |
|---|---|
| JEI | View melting and casting recipes |
| KubeJS | Add melting recipes with scripts |
| KubeJS Create | Use Create recipes in the same scripts; not required |

## Installation

1. Install Minecraft 1.21.1 and the corresponding NeoForge version.
2. Put Create and this mod's jar in `mods/`.
3. Add JEI and/or KubeJS if you want recipe browsing or scripting support.
4. Launch the game.

The only required dependencies are NeoForge, Minecraft, and Create. JEI and KubeJS are optional.

## Quick Start

### Crafting

**Powered Crucible**

```text
Copper Sheet     | Andesite Casing | Copper Sheet
Andesite Casing  | Basin           | Andesite Casing
Copper Sheet     | Andesite Casing | Copper Sheet
```

**Casting Table**

```text
Copper Sheet    | Andesite Alloy  | Copper Sheet
Andesite Alloy  | Andesite Casing | Andesite Alloy
Obsidian        | Obsidian        | Obsidian
```

**Molds** — shapeless recipes:

- Ingot Mold: Andesite Alloy + 3 Stone.
- Nugget Mold: Andesite Alloy + 2 Stone.
- Plate Mold: Andesite Alloy + Iron Sheet + 3 Stone.

**Molten Metal Filter:** Create Filter + Copper Sheet. Use it to sample molten metal for fluid filtering.

### A Minimal Production Line

1. Place a Blaze Burner directly below the Powered Crucible. Supply rotational power through its rear shaft.
2. Right-click to insert items. Right-click with an empty hand to take them back.
3. Use a powered Mechanical Pump to move molten metal into a Create Fluid Tank, or collect 1000 mB with a bucket.
4. Insert a mold into the Casting Table, then fill it with a Spout, Mechanical Pump and pipes, or a bucket.
5. Sneak-right-click the top of the Casting Table with a Create Mechanical Press to place it **two blocks above the table**. Leave the intervening block empty for the press head and supply rotational power.
6. After pressing, right-click with an empty hand to collect the output. Right-click again to remove the mold.

> A pipe alone does not provide pressure. Moving molten metal between containers requires a powered Mechanical Pump.

## Machines and Mechanics

### Powered Crucible

- **Power input:** rear shaft. The default minimum speed is **16 RPM**. Speed only affects melting time: 16 RPM is 1× speed, and higher speeds scale proportionally.
- **Heat input:** a Blaze Burner directly below the crucible. Any heat source with Create's `HEAT_LEVEL` property is supported, including compatible addon heat sources.
- **Item input:** right-click to insert the whole stack. The crucible only accepts items with a melting recipe, Cooling Metal Lumps, or items carrying molten-metal components. Use an empty hand to retrieve items.
- **Fluid output:** an internal multi-material buffer with a default total capacity of 4000 mB. An empty bucket extracts 1000 mB. A Molten Metal Filter samples the contents for configuring a Create Smart Fluid Pipe.
- **Breaking the machine:** stored metal drops as recoverable metal lumps instead of disappearing.
- **Goggles:** display each buffered molten metal and its amount.

Recipes determine the required heat (`none` / `heated` / `superheated`) and processing time. Alloys melt back into the same alloy. The mod does not infer material composition from item names or crafting trees.

### Casting Table

- **Mold slot:** accepts items in the `createpoweredsmelting:casting_molds` tag. The defaults are Ingot Molds, Nugget Molds, and Plate Molds. Molds are not consumed.
- **Fluid input:** accepts Create Spouts, powered pumps and pipes, or buckets. The default buffer is 2000 mB. It only accepts metals that the current mold can cast, avoiding unusable mixtures.
- **Pressing:** a Create Mechanical Press must be exactly two blocks above the table and complete a real press cycle. An unpowered, removed, or inactive press does not produce output.
- **Heat:** if a casting recipe requires heat, place a Blaze Burner directly below the table.
- **Output:** finished items enter the output slot. An empty-hand interaction collects the output first, then the mold. Casting stops when the output stack is full.
- **Amounts:** 64 mB produces 4 nuggets; 144 mB produces 1 ingot or 1 plate.
- **Goggles:** display the buffered amount, current mold, and press status.

### Molten Metals

All five molten metals are standard flowing fluids:

| Fluid ID | Name |
|---|---|
| `createpoweredsmelting:molten_copper` | Molten Copper |
| `createpoweredsmelting:molten_iron` | Molten Iron |
| `createpoweredsmelting:molten_gold` | Molten Gold |
| `createpoweredsmelting:molten_zinc` | Molten Zinc |
| `createpoweredsmelting:molten_brass` | Molten Brass |

- Standard bucket capacity: **1000 mB**.
- Placeable as fluid source blocks, with slow flow and light level 8.
- Contact burns entities and sets them on fire, like lava.
- Adjacent flammable blocks can catch fire. `/gamerule doFireTick false` disables this fire spread.
- Water touching a molten **source block** turns it into the corresponding condensed metal block. Flowing molten metal disappears on contact instead, preventing block farming from flowing fluid.

### Condensed Blocks and Cooling Metal Lumps

- Five condensed metal blocks: copper, iron, gold, zinc, and brass.
- Mining with an iron pickaxe or better drops a corresponding **1000 mB** Cooling Metal Lump.
- Return the lump to a Powered Crucible to recover its full fluid amount. Remelting requires `heated` heat but does not need a matching ordinary melting recipe.
- Cooling Metal Lumps are also available in the creative inventory, with a default amount of 1000 mB.

## Recipes and Datapacks

All built-in recipes are ordinary JSON files. Datapack paths use Minecraft 1.21.1's **singular** directory names:

```text
data/<namespace>/recipe/melting/
data/<namespace>/recipe/casting/
```

### Melting Recipe

```json
{
  "type": "createpoweredsmelting:melting",
  "heat_requirement": "heated",
  "ingredients": [
    {
      "item": "create:iron_sheet"
    }
  ],
  "processing_time": 80,
  "results": [
    {
      "id": "createpoweredsmelting:molten_iron",
      "amount": 144
    }
  ]
}
```

- `ingredients`: one item or item tag.
- `results`: one to four fluid outputs.
- `processing_time`: measured in ticks; 20 ticks = 1 second.
- `heat_requirement`: `none`, `heated`, or `superheated`.

### Casting Recipe

```json
{
  "type": "createpoweredsmelting:casting",
  "heat_requirement": "none",
  "ingredients": [
    {
      "item": "createpoweredsmelting:ingot_mold"
    },
    {
      "type": "neoforge:tag",
      "amount": 144,
      "tag": "createpoweredsmelting:molten_iron"
    }
  ],
  "processing_time": 100,
  "results": [
    {
      "id": "minecraft:iron_ingot"
    }
  ]
}
```

- The first ingredient is the mold; the second is a fluid tag with an amount.
- The mold is not consumed.
- `results` can include `count`, such as 4 nuggets per cast.

### Tags

- Casting molds: `createpoweredsmelting:casting_molds`.
- Molten metals: `createpoweredsmelting:molten_<metal>`.

Add a custom mold to `casting_molds` to let the Casting Table accept it.

## KubeJS Integration

The mod includes a KubeJS plugin that registers a typed `melting` recipe schema. No additional configuration is needed once KubeJS is installed. Put scripts in:

```text
kubejs/server_scripts/
```

### Method Signature

```js
event.recipes.createpoweredsmelting.melting(
  input,
  output,
  processing_time,   // Optional; default: 200 ticks
  heat_requirement   // Optional; default: 'heated'
)
```

| Parameter | Type | Description |
|---|---|---|
| `input` | Item ID, Ingredient, or tag | A single input item; prefix tags with `#namespace:tag` |
| `output` | Fluid or array of fluids | One to four `Fluid.of(...)` entries, measured in mB |
| `processing_time` | Integer | Ticks; defaults to 200 |
| `heat_requirement` | String | `'none'`, `'heated'`, or `'superheated'`; defaults to `'heated'` |

### Single Output

```js
ServerEvents.recipes(event => {
  event.recipes.createpoweredsmelting.melting(
    'minecraft:iron_pickaxe',
    Fluid.of('createpoweredsmelting:molten_iron', 410),
    240,
    'heated'
  )
})
```

### Multiple Outputs

```js
ServerEvents.recipes(event => {
  event.recipes.createpoweredsmelting.melting(
    'create:smart_fluid_pipe',
    [
      Fluid.of('createpoweredsmelting:molten_brass', 136),
      Fluid.of('createpoweredsmelting:molten_iron', 136),
      Fluid.of('createpoweredsmelting:molten_copper', 102)
    ],
    240,
    'heated'
  )
})
```

### Removing and Replacing Recipes

Use KubeJS's recipe events to remove built-in recipes by ID:

```js
ServerEvents.recipes(event => {
  event.remove({ id: 'createpoweredsmelting:melting/create/iron_sheet' })
})
```

Run `/reload` after editing scripts, or restart the game. The KubeJS schema currently covers melting recipes only; add casting recipes through datapack JSON.

## JEI and Ponder

- **JEI:** separate melting and casting recipe categories. Melting recipes show the input item, molten outputs, and required heat level: heated or superheated.
- **Ponder:** hold either machine and press Create's Ponder key, `W` by default. The scenes demonstrate item input, rear-shaft power, pumping molten metal, solidifying it with water, inserting a mold, real press cycles, and continuous output.

## Configuration

Configuration file:

```text
config/createpoweredsmelting-common.toml
```

Available settings:

| Setting | Default | Description |
|---|---|---|
| Crucible internal capacity | 4000 mB | Total capacity of the crucible's multi-material buffer |
| Crucible minimum speed | 16 RPM | No melting below this speed |
| Crucible stress impact | 16 SU | Can be overridden through `stressValues` |
| Casting Table internal capacity | 2000 mB | Capacity of the table's molten-metal buffer |

Save the configuration and reload or restart the game after making changes.

## Source and Local-Only Materials

The repository root is the single source project. There is no duplicate `opensource/` project. `src/`, build scripts, original models, and project tools are tracked. Third-party reference material, model projects with embedded third-party textures, internal review files, and backups belong in `local-only/` and are excluded from commits and release archives.

Gradle resolves dependencies through Maven. `.gradle/`, `build/`, `run/`, and IDE configuration are not tracked. See [SOURCE.md](SOURCE.md) for the publication boundary and pre-commit checks. Redistribution of third-party dependencies remains subject to their own licenses.

## Building from Source

Requires JDK 21. Run from the repository root:

```bash
# Linux / macOS
./gradlew build

# Windows
gradlew.bat build
```

Output:

```text
build/libs/createpoweredsmelting-1.21.1-<version>.jar
```

Launch a development client:

```bash
./gradlew runClient
```

## Compatibility and Scope

- Targets Minecraft 1.21.1, NeoForge, and Create 6.0.10.
- Uses Create's `HEAT_LEVEL` system; no separate temperature or fuel system.
- Exposes standard NeoForge fluid capabilities (`IFluidHandler`) and uses Create's logistics.
- No dedicated AE2 integration.
- Recipes and balance may change during the 0.x series. Back up worlds before upgrading.

## License and Credits

This project is licensed under **LGPL-3.0-or-later**, matching the declaration in `META-INF/neoforge.mods.toml`. See [LICENSE](LICENSE) for the full license and [NOTICE](NOTICE) for copyright and third-party dependency information.

- Author: xiaolinwqiang / AI.
- Built on [NeoForge](https://neoforged.net/), [Create](https://github.com/Creators-of-Create/Create), [Ponder](https://github.com/Creators-of-Create/Ponder), [Registrate](https://github.com/tterrag1098/Registrate), and [Flywheel](https://github.com/Engine-Room/Flywheel).
- Thanks to the Create community and addon developers for their APIs, documentation, and reference implementations.
