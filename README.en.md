<p align="center">
  <img src="src/main/resources/icon.png" height="112" alt="Powered Crucible">
</p>

<h1 align="center">Create: Powered Smelting</h1>

<p align="center">
  <a href="#installation"><img src="https://img.shields.io/badge/MC_1.21.1-NeoForge-a54e33" alt="Minecraft 1.21.1 · NeoForge"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-535e58" alt="MIT"></a>
</p>

Melt metal in a Powered Crucible, pump it through Create pipes, then use a Mechanical Press and Casting Table to cast ingots, nuggets, or plates.

<p align="center">
  <a href="https://github.com/xiaolinwqiang/PoweredSmelting/releases"><img src="docs/assets/download.en.svg" width="148" alt="Download"></a>
  <a href="#cast-an-iron-sheet-back-into-an-ingot"><img src="docs/assets/first-cast.en.svg" width="148" alt="First cast"></a>
</p>

<p align="center">
  <a href="README.md">简体中文</a> · <a href="#installation">Install</a> · <a href="#crafting">Crafting</a> · <a href="https://github.com/xiaolinwqiang/PoweredSmelting/issues">Issues</a>
</p>

## Installation

Use Minecraft 1.21.1, Java 21 and NeoForge. Download the mod JAR from [Releases](https://github.com/xiaolinwqiang/PoweredSmelting/releases) and put it in your instance’s `mods/` folder alongside Create.

| Component | Supported versions |
| --- | --- |
| NeoForge | 21.1.219 or later |
| Create | 6.0.10 through 6.0.x |

**For the example**, install this mod and Create. [JEI](#optional-integrations) is optional for recipe lookup. Back up your world before upgrading as recipes and values may change.

## Cast an iron sheet back into an ingot

With the default recipes, **1 iron sheet → 90 mB of molten iron → 1 iron ingot**. Try this in a creative world or start with the [crafting recipes](#crafting).

1. Place a Blaze Burner directly below the Powered Crucible and fuel it to the heated state. Supply rotational power to the rear shaft. The default minimum speed is **16 RPM**.
2. Right-click the crucible with one iron sheet. Once it melts, check the amount of molten iron with Engineer’s Goggles.
3. Place an **Ingot Mold** in the Casting Table. Connect Fluid Pipes to the side of the crucible and power a Mechanical Pump to send the metal to the table. A bucket needs 1000 mB, more than one sheet provides.
4. Sneak and right-click the top of the table with a Mechanical Press to place it **two blocks above the table**. Leave the intervening block free for the press head and power the press.
5. After the press completes a cycle, right-click the table with an empty hand to collect the ingot. The mold stays in place for the next cast.

> If the metal stays in the crucible, check the pipe connection, pump direction, power and mold. The shaft face cannot output fluid. If the table has 90 mB of molten iron but produces no ingot, check the press power and clearance.

[Powered Crucible](#powered-crucible) · [Casting Table](#casting-table) · [Molten metals](#molten-metals) · [Optional integrations](#optional-integrations)

## Crafting

**Powered Crucible**

| Left | Center | Right |
| --- | --- | --- |
| Brick | Basin | Brick |
| Fluid Pipe | Andesite Casing | Fluid Pipe |
| Block of Industrial Iron | Shaft | Block of Industrial Iron |

**Casting Table**

| Left | Center | Right |
| --- | --- | --- |
| Block of Industrial Iron | Andesite Alloy | Block of Industrial Iron |
| Metal Girder | Fluid Pipe | Metal Girder |
| Obsidian | Obsidian | Obsidian |

Cut two Iron Ingots in a stonecutter to get all four Blocks of Industrial Iron for both machines. Use individual bricks for the crucible lining.

**Shapeless recipes**

All three molds share a Polished Deepslate body and an Andesite Alloy frame. The iron part determines the shape and is consumed when crafting the reusable mold.

| Item | Ingredients |
| --- | --- |
| Ingot Mold | 2 Polished Deepslate, 1 Andesite Alloy, 1 Iron Ingot |
| Nugget Mold | 2 Polished Deepslate, 1 Andesite Alloy, 1 Iron Nugget |
| Plate Mold | 2 Polished Deepslate, 1 Andesite Alloy, 1 Iron Sheet |
| Molten Metal Filter | 1 List Filter, 1 Copper Sheet |

## Machines and Mechanics

### Powered Crucible

| Operation | Details |
| --- | --- |
| Power | Connect the rear shaft. At default settings, 16 RPM gives normal speed and 32 RPM doubles it. |
| Heat | Place a Blaze Burner below the crucible. Heat or superheat it as required by the recipe. |
| Input | Right-click to insert a stack or use an empty hand to retrieve it. Use an item with a melting recipe or remelt a Cooling Metal Lump. |
| Output | The tank holds 4000 mB across all metals by default. The shaft face has no fluid port. All other ports allow extraction only. An empty bucket takes 1000 mB. |
| Inspection | Engineer’s Goggles show the amount of each metal. |
| Filtering | Right-click with a Molten Metal Filter to take a sample for a Smart Fluid Pipe. |
| Removal | Sneak and right-click with a Create wrench. Stored metal drops as Cooling Metal Lumps. |

A melting recipe can yield up to four metals. Recovery from tools scales with remaining durability. Recipes define the outputs. For example, one Smart Fluid Pipe yields 85 mB of brass, 85 mB of iron and 63 mB of copper. A brass ingot melts into molten brass.

### Casting Table

| Operation | Details |
| --- | --- |
| Mold | Choose an Ingot, Nugget or Plate Mold. All three are reusable. |
| Fluid input | Use a Spout, a powered pump with pipes, or a bucket. The default tank holds 2000 mB and accepts only metals that match the current mold. |
| Casting | A Mechanical Press two blocks above the table must complete a press cycle. If the recipe requires heat, place a Blaze Burner below the table. |
| Collection | Right-click with an empty hand to take the output, then again to remove the mold. Finished items stack until the output slot is full. |
| Inspection | Engineer’s Goggles show the amount of fluid, mold and press status. |
| Removal | Sneak and right-click with a Create wrench to remove the table. |

One ingot or plate represents 90 mB, one nugget 10 mB, and a standard storage block 810 mB. The Nugget Mold consumes 40 mB per batch of four.

**Upgrading a world**　Existing molten metal keeps its volume in mB and yields more metal under the new recipes. Modpack authors should update [custom melting and casting amounts](docs/technical.en.md#recipes-and-datapacks) together.

### Molten Metals

Copper, iron, gold, zinc and brass can all be melted. Placed molten metal glows and flows slowly. It burns players on contact and can ignite nearby blocks.

- **Cooling in water** turns a source block into a Condensed Block of the same metal. Flowing metal disappears on contact with water.
- **Recovery** requires an iron pickaxe or better, or a Create wrench used while sneaking. Each block yields a Cooling Metal Lump containing 1000 mB of metal. Remelt it in a heated crucible to recover the full amount.

## Optional Integrations

| Mod | Use |
| --- | --- |
| JEI | The melting page shows inputs, yields and heat requirements. The casting page lists molds, molten metal and finished items. |
| Create: Fluid Logistics | Version 1.3.3 or later adds multi-fluid tanks and copper buckets. Fill an empty copper bucket from any face of the crucible except the shaft, then empty it into a Casting Table with a matching mold. |

**In-game tutorials** are part of Create. Hover over either machine in your inventory and hold the Ponder key (default `W`) to watch a demonstration. JEI is optional.

[Modpack and developer guide](docs/technical.en.md)

## License and Credits

This project is licensed under the [MIT License](LICENSE). See [NOTICE](NOTICE) for copyright and third-party credits.

- Author: xiaolinwqiang.
- AI-assisted development.
- Built on [NeoForge](https://neoforged.net/), [Create](https://github.com/Creators-of-Create/Create), [Ponder](https://github.com/Creators-of-Create/Ponder), [Registrate](https://github.com/tterrag1098/Registrate), and [Flywheel](https://github.com/Engine-Room/Flywheel).
- Thanks to the Create community and addon developers for their APIs, documentation, and reference implementations.
