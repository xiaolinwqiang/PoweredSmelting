# 动力熔炼 · 整合包与开发指南

[返回项目首页](../README.md) · [English](technical.en.md)

[配方与数据包](#配方与数据包) · [KubeJS](#kubejs-联动) · [配置](#配置) · [兼容性与边界](#兼容性与边界) · [从源码构建](#从源码构建)

## 配方与数据包

**从 144 mB/锭升级到 90 mB/锭**　内置金属配方按原用量的 5/8 换算，每种金属的结果分别向下取整到整 mB。数据包和 KubeJS 脚本需要同步调整熔化产量与浇注消耗，否则可能循环增殖。桶仍为 1000 mB，储罐容量、已存熔体和冷却金属团的记录量不变。取样器容量改为 90 mB，旧样本超出的部分可继续取出。

内置配方使用 JSON，可在数据包中覆盖或追加。Minecraft 1.21.1 的目录名为单数 `recipe`。

```text
data/<namespace>/recipe/melting/
data/<namespace>/recipe/casting/
```

### 熔化配方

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

- `ingredients`：一个物品或物品标签。
- `results`：一到四个流体结果。
- `processing_time`：单位 tick，20 tick = 1 秒。
- `heat_requirement`：`none`、`heated` 或 `superheated`。

### 浇注配方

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

- 第一个 ingredient 是铸型，第二个是带数量的流体标签。
- 铸型本身不会被消耗。
- `results` 可以带 `count`，例如粒铸型一次产出 4 个粒。

### 标签

- 铸型标签：`createpoweredsmelting:casting_molds`
- 熔体标签：`createpoweredsmelting:molten_<metal>`

将自定义铸型加入 `casting_molds`，并为它定义匹配的浇注配方。

### 流体 ID

| 流体 ID | 名称 |
| --- | --- |
| `createpoweredsmelting:molten_copper` | 熔融铜 |
| `createpoweredsmelting:molten_iron` | 熔融铁 |
| `createpoweredsmelting:molten_gold` | 熔融金 |
| `createpoweredsmelting:molten_zinc` | 熔融锌 |
| `createpoweredsmelting:molten_brass` | 熔融黄铜 |

五种熔体的亮度均为 8。使用 `/gamerule doFireTick false` 可关闭火焰蔓延。带有熔融金属数据的物品和冷却金属团可以按记录的金属量重熔，无需另设普通熔化配方。重熔需要 `heated` 热量。

## KubeJS 联动

安装 KubeJS 后，模组会自动注册 `melting` 配方类型。可参考[完整脚本](../examples/kubejs/melting.js)，将脚本放入以下目录。

```text
kubejs/server_scripts/
```

### 方法签名

```js
event.recipes.createpoweredsmelting.melting(
  input,
  output,
  processing_time,   // 可选，默认 200 tick
  heat_requirement   // 可选，默认 'heated'
)
```

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| `input` | 物品 ID、Ingredient 或标签 | 单个输入物品；标签写成 `#namespace:tag` |
| `output` | 流体或流体数组 | 一到四个 `Fluid.of(...)`，单位为 mB |
| `processing_time` | 整数 | tick；省略时 200 tick |
| `heat_requirement` | 字符串 | `'none'`、`'heated'`、`'superheated'`；省略时 `'heated'` |

### 单产物示例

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

### 多产物示例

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

### 删除与替换

KubeJS 的配方事件与其他配方一致，可以按配方 ID 删除内置配方：

```js
ServerEvents.recipes(event => {
  event.remove({ id: 'createpoweredsmelting:melting/create/iron_sheet' })
})
```

修改脚本后执行 `/reload`，或重启游戏。KubeJS 只负责熔化配方；浇注配方目前通过数据包 JSON 添加。

KubeJS Create 仅在同一脚本还需要编写 Create 配方时使用。本模组的熔化配方只需安装 KubeJS。

## 配置

配置文件路径如下。

```text
config/createpoweredsmelting-common.toml
```

这些设置适用于该实例的所有存档。

| 配置 | 默认值 | 说明 |
| --- | --- | --- |
| 动力坩埚内部容量 | 4000 mB | 坩埚的多材料缓冲总容量 |
| 动力坩埚最低转速 | 16 RPM | 低于该转速不熔炼 |
| 动力坩埚应力系数 | 16 SU/RPM | 实际应力消耗随转速变化，可通过 `stressValues` 配置覆盖 |
| 铸型台内部容量 | 2000 mB | 铸型台的熔体缓冲容量 |

修改后保存配置并重载或重启游戏。

## 兼容性与边界

- [安装](../README.md#安装)列出兼容范围。开发环境使用 NeoForge 21.1.248 和 Create 6.0.10。
- 加热复用 Create 的 `HEAT_LEVEL`，不新增温度或燃料系统。
- 对外使用标准 NeoForge 流体能力（`IFluidHandler`）和 Create 物流接口。
- 不内置 AE2 专用桥接。
- 0.x 版本仍可能调整配方与数值；升级前请备份世界。

坩埚只允许从非传动轴面抽取熔体。安装 Create: Fluid Logistics 1.3.3 或更高版本后，坩埚改用其多流体储罐，四个槽位仍共享总容量，两种实现使用相同的存档格式。

## 从源码构建

使用 JDK 21，在仓库根目录执行对应命令。构建产物位于 `build/libs/`。

| 平台 | 构建模组 | 启动开发客户端 |
| --- | --- | --- |
| Windows PowerShell | `.\gradlew.bat build` | `.\gradlew.bat runClient` |
| Linux / macOS | `./gradlew build` | `./gradlew runClient` |

Gradle 会下载构建依赖。Java 源码位于 `src/main/java/`，游戏使用的模型、贴图和配方位于 `src/main/resources/`。
