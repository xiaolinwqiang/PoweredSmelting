# Create: Powered Smelting · Modpack and Developer Guide

[Project home](../README.en.md) · [简体中文](technical.zh-CN.md)

[Recipes and datapacks](#recipes-and-datapacks) · [KubeJS](#kubejs-integration) · [Configuration](#configuration) · [Compatibility and scope](#compatibility-and-scope) · [Building from source](#building-from-source)

## Recipes and Datapacks

**Migrating from 144 to 90 mB per ingot**　The built-in recipes multiply the previous metal amounts by 5/8 and round each metal down to whole mB. Update both melting yields and casting costs in datapacks and KubeJS scripts to prevent duplication. Buckets still hold 1000 mB. Tank capacities, stored volumes and recorded lump amounts stay unchanged. Filters now hold 90 mB, and any excess in an older sample can still be drained.

Use a datapack to add or override the built-in JSON recipes. Minecraft 1.21.1 uses the singular directory name `recipe`.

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
      "amount": 90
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
      "amount": 90,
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

Add custom molds to `casting_molds` and define matching casting recipes.

### Fluid IDs

| Fluid ID | Name |
| --- | --- |
| `createpoweredsmelting:molten_copper` | Molten Copper |
| `createpoweredsmelting:molten_iron` | Molten Iron |
| `createpoweredsmelting:molten_gold` | Molten Gold |
| `createpoweredsmelting:molten_zinc` | Molten Zinc |
| `createpoweredsmelting:molten_brass` | Molten Brass |

All five fluids emit light level 8. Use `/gamerule doFireTick false` to disable fire spread. Items carrying molten metal data and Cooling Metal Lumps can be remelted for their recorded amounts without a separate melting recipe. Remelting requires `heated` heat.

## KubeJS Integration

The built-in plugin registers the `melting` recipe type when KubeJS is installed. See the [example script](../examples/kubejs/melting.js). Place scripts in the directory below.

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
| --- | --- | --- |
| `input` | Item ID, Ingredient, or tag | A single input item; prefix tags with `#namespace:tag` |
| `output` | Fluid or array of fluids | One to four `Fluid.of(...)` entries, measured in mB |
| `processing_time` | Integer | Ticks; defaults to 200 |
| `heat_requirement` | String | `'none'`, `'heated'`, or `'superheated'`; defaults to `'heated'` |

### Single Output

```js
ServerEvents.recipes(event => {
  event.recipes.createpoweredsmelting.melting(
    'minecraft:iron_pickaxe',
    Fluid.of('createpoweredsmelting:molten_iron', 256),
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
      Fluid.of('createpoweredsmelting:molten_brass', 85),
      Fluid.of('createpoweredsmelting:molten_iron', 85),
      Fluid.of('createpoweredsmelting:molten_copper', 63)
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

KubeJS Create lets you write Create recipes in the same script. The melting examples here require only KubeJS in addition to the base installation.

## Configuration

The configuration file is located at the following path.

```text
config/createpoweredsmelting-common.toml
```

These settings apply to all worlds in this instance.

| Setting | Default | Description |
| --- | --- | --- |
| Crucible internal capacity | 4000 mB | Total capacity of the crucible's multi-material buffer |
| Crucible minimum speed | 16 RPM | No melting below this speed |
| Crucible stress impact | 16 SU/RPM | Scales with shaft speed. Override with `stressValues` |
| Casting Table internal capacity | 2000 mB | Capacity of the table's molten-metal buffer |

Save the configuration and reload or restart the game after making changes.

## Compatibility and Scope

- See [Installation](../README.en.md#installation) for the supported range. Development uses NeoForge 21.1.248 and Create 6.0.10.
- Uses Create's `HEAT_LEVEL` system; no separate temperature or fuel system.
- Exposes standard NeoForge fluid capabilities (`IFluidHandler`) and uses Create's logistics.
- No dedicated AE2 integration.
- Recipes and balance may change during the 0.x series. Back up worlds before upgrading.

The crucible exposes extraction only on faces other than the shaft. With Create: Fluid Logistics 1.3.3 or later installed, it uses the integration’s multi-fluid tank. The four slots still share one capacity. Both implementations use the same save format.

## Building from Source

Use JDK 21 and run the appropriate command in the repository root. The built JAR appears in `build/libs/`.

| Platform | Build | Launch the development client |
| --- | --- | --- |
| Windows PowerShell | `.\gradlew.bat build` | `.\gradlew.bat runClient` |
| Linux / macOS | `./gradlew build` | `./gradlew runClient` |

Gradle downloads the build dependencies. Java sources are in `src/main/java/`. The game loads models, textures and recipes from `src/main/resources/`.
