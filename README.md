# Create: Powered Smelting

简体中文 | [English](README.en.md)

用旋转动力熔化金属，把熔体当成真正的流体运输，再用机械冲压浇注成锭、粒和板。

Melt metals with rotational power, move them as fluid, and cast them back into ingots.

---

## 简介

**Create: Powered Smelting（动力熔炼）** 是 Minecraft 1.21.1 / NeoForge 上的 Create 附属模组。它把「回收旧金属」拆成一条完整的 Create 产线：

1. **动力坩埚**消耗旋转动力和热量，把物品熔成熔融金属；
2. 熔融金属是标准 NeoForge 流体，可用桶、管道、泵和流体储罐运输；
3. **铸型台**接收熔体，由上方两格的 Create 动力冲压机完成真实冲压，产出锭、粒或板。

模组不新增温度系统，不新增多方块炉，也不内置 AE2 专用桥接。加热、动力、物流全部复用 Create 原有体系。

## 特性

- **五种金属**：铜、铁、金、锌、黄铜，各有熔融流体、1000 mB 标准桶和冷凝块。
- **两种机器**：动力坩埚负责熔化，铸型台负责浇注；两者都使用 Create 的旋转动力与烈焰燃烧室热量。
- **真实冲压**：铸型台不会自己产出。上方的 Create 动力冲压机必须完成一次实际冲压周期。
- **可复用铸型**：锭铸型、粒铸型、板铸型放入后不会被消耗。
- **持续产出**：冲压结果留在输出槽，继续冲压会一直堆叠，直到这一叠达到存储上限。
- **复合回收**：一个物品可以在配方中声明最多四种熔融金属产出；耐久物品按剩余耐久折算回收量。
- **熔体有物理表现**：可放置、会流动、会发光、会像岩浆一样灼烧实体并引燃可燃方块；遇水凝固成对应金属的冷凝块。
- **扳手拆卸**：手持机械动力扳手潜行右击，可拆下动力坩埚、铸型台和五种冷凝块。冷凝块按原有规则返还 1000 mB 冷却团。
- **可选联动**：安装 Create: Fluid Logistics 1.3.3 后，坩埚使用其多流体储罐，仍为四槽共享容量，只允许从外部抽取。用空铜桶从非传动轴面取液，再将铜桶对准装有匹配铸型的铸型台注入。未安装时沿用内置储罐，存档格式相同。
- **冷凝块可回收**：用铁镐采集冷凝块会得到一枚 1000 mB 的稳定冷却团，放回坩埚可全额重熔。
- **JEI 支持**：熔化与浇注都有独立配方页，熔化页会显示所需热源等级。
- **Ponder 教程**：两个机器都带 Create Ponder 场景。
- **KubeJS 支持**：提供类型化的 `melting` 配方 schema，可直接在脚本里增删熔炼配方。
- **数据驱动**：所有熔炼与浇注配方都是普通数据包 JSON，可用数据包覆盖或追加。

## 环境要求

| 项目 | 版本 |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.219 或更高（开发基线 21.1.248） |
| Create | 6.0.10 至 6.0.x（`[6.0.10, 6.1.0)`） |
| Java | 21 |

可选联动：

| 模组 | 用途 |
|---|---|
| JEI | 查看熔化与浇注配方 |
| KubeJS | 用脚本添加熔炼配方 |
| KubeJS Create | 与 Create 配方写在同一个脚本里（非必需） |

## 安装

1. 安装 Minecraft 1.21.1 与对应版本的 NeoForge。
2. 把 Create 和本模组的 jar 放进 `mods/`。
3. 需要配方查看或脚本联动时，再放入 JEI / KubeJS。
4. 启动游戏。

本模组只依赖 NeoForge、Minecraft 和 Create；JEI 与 KubeJS 都是可选联动。

## 快速开始

### 合成

**动力坩埚**

```text
铜板  安山机壳  铜板
安山机壳  工作盆  安山机壳
铜板  安山机壳  铜板
```

**铸型台**

```text
铜板  安山合金  铜板
安山合金  安山机壳  安山合金
黑曜石  黑曜石  黑曜石
```

**铸型**（无序合成）

- 锭铸型：安山合金 + 3 个石头
- 粒铸型：安山合金 + 2 个石头
- 板铸型：安山合金 + 铁板 + 3 个石头

**熔融金属取样器**：Create 过滤器 + 铜板。

### 一条最小产线

1. 在动力坩埚下方放一座烈焰燃烧室，背面接轴输入旋转动力。
2. 右键把要熔的金属物品放进坩埚；空手右键取回。
3. 用动力泵把熔体从坩埚送进 Create 流体储罐，或直接用桶取 1000 mB。
4. 在铸型台放入铸型，用注液器、动力泵或桶把熔体送进去。
5. 手持 Create 动力冲压机，按住 Shift 右击铸型台顶面，即可将冲压机放在**正上方两格**。中间一格留给冲压臂，再给冲压机接入旋转动力。
6. 冲压完成后空手右键取出成品，再右键取回铸型。

> 只接管道没有压力，熔体不会自己流动。容器之间转移流体需要动力泵。

## 机器与机制

### 动力坩埚

- **动力输入**：背面轴。最低转速默认 **16 RPM**；转速只决定熔炼速度。16 RPM 为 1× 速度，更高转速按比例加快。
- **热量输入**：正下方的烈焰燃烧室。任何带有 Create `HEAT_LEVEL` 属性的热源都有效，包括附属模组的热源。
- **投料**：右键放入整叠物品；只接受有熔化配方的物品、冷却团，或带熔融金属组件的物品。空手右键取回。
- **输出**：内部多材料缓冲，默认总容量 4000 mB。空桶右键可取 1000 mB；取样器右键可取样本，用于设置 Create 智能流体管道的过滤。
- **拆除**：内部熔体会以冷却团形式掉落，不会凭空消失。
- **护目镜**：显示当前缓冲中的每种熔体及容量。

配方决定所需热量（`none` / `heated` / `superheated`）和加工时间。合金按整块熔回同种熔体；模组不会根据物品名或合成树猜测材料组成。

### 铸型台

- **铸型槽**：只接受 `createpoweredsmelting:casting_molds` 标签里的物品，默认是锭、粒、板三种铸型；铸型不消耗。
- **熔体输入**：Create 注液器、动力泵/管道、桶都可以。内部缓冲默认 2000 mB，只接受当前铸型能浇注的金属，避免卡死。
- **冲压**：正上方两格必须有一台 Create 动力冲压机，并且完成一次真实冲压周期。冲压机没转、被拆掉或没有真正压下时，铸型台不会产出。
- **热量**：若浇注配方要求热量，铸型台下方同样需要烈焰燃烧室。
- **输出**：成品进入输出槽。空手右键先取成品，再右键取铸型；输出槽堆满后停止产出。
- **计量**：64 mB 熔体压出 4 粒；144 mB 压出 1 锭或 1 板。
- **护目镜**：显示缓冲量、当前铸型和冲压状态。

### 熔融金属

五种熔体都是标准流动流体：

| 流体 ID | 名称 |
|---|---|
| `createpoweredsmelting:molten_copper` | 熔融铜 |
| `createpoweredsmelting:molten_iron` | 熔融铁 |
| `createpoweredsmelting:molten_gold` | 熔融金 |
| `createpoweredsmelting:molten_zinc` | 熔融锌 |
| `createpoweredsmelting:molten_brass` | 熔融黄铜 |

- 标准桶容量 **1000 mB**。
- 可放置为世界中的流体源，流动较慢，亮度 8。
- 站在熔体里会像岩浆一样受到火焰伤害并被点燃。
- 可燃方块紧邻熔体时会被引燃；`/gamerule doFireTick false` 会关闭这一蔓延。
- 水源接触熔体**源方块**会把它变成对应金属的冷凝块；流动中的熔体会直接消失，不能按格刷冷凝块。

### 冷凝块与冷却团

- 五种冷凝块：铜、铁、金、锌、黄铜。
- 用铁镐或更好的镐采集，掉落一枚 **1000 mB** 的对应冷却团。
- 冷却团放回动力坩埚可全额重熔；重熔需要 `heated` 热量，但不需要匹配普通熔炼配方。
- 冷却团在创造模式物品栏中可直接取用，默认按 1000 mB 处理。

## 配方与数据包

所有内置配方都是普通 JSON。数据包路径遵循 1.21.1 的**单数**目录名：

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
      "amount": 144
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

- 第一个 ingredient 是铸型，第二个是带数量的流体标签。
- 铸型本身不会被消耗。
- `results` 可以带 `count`，例如粒铸型一次产出 4 个粒。

### 标签

- 铸型标签：`createpoweredsmelting:casting_molds`
- 熔体标签：`createpoweredsmelting:molten_<metal>`

把自定义铸型加入 `casting_molds`，就能让它被铸型台接受。

## KubeJS 联动

模组内置 KubeJS 插件，注册了类型化的 `melting` 配方 schema。安装 KubeJS 后无需额外配置，脚本放进：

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
|---|---|---|
| `input` | 物品 ID、Ingredient 或标签 | 单个输入物品；标签写成 `#namespace:tag` |
| `output` | 流体或流体数组 | 一到四个 `Fluid.of(...)`，单位为 mB |
| `processing_time` | 整数 | tick；省略时 200 tick |
| `heat_requirement` | 字符串 | `'none'`、`'heated'`、`'superheated'`；省略时 `'heated'` |

### 单产物示例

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

### 多产物示例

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

### 删除与替换

KubeJS 的配方事件与其他配方一致，可以按配方 ID 删除内置配方：

```js
ServerEvents.recipes(event => {
  event.remove({ id: 'createpoweredsmelting:melting/create/iron_sheet' })
})
```

修改脚本后执行 `/reload`，或重启游戏。KubeJS 只负责熔化配方；浇注配方目前通过数据包 JSON 添加。

## JEI 与 Ponder

- **JEI**：安装后会出现「熔化」和「浇注」两个配方分类。熔化页会显示输入物品、熔体产出，以及所需热源等级（加热 / 超级加热）。
- **Ponder**：手持动力坩埚或铸型台，按 Create 默认的 Ponder 键（默认 `W`）打开场景。两个场景分别演示投料、背面动力、泵送熔体、遇水冷凝，以及放铸型、真实冲压和持续产出。

## 配置

配置文件位于：

```text
config/createpoweredsmelting-common.toml
```

可调项：

| 配置 | 默认值 | 说明 |
|---|---|---|
| 动力坩埚内部容量 | 4000 mB | 坩埚的多材料缓冲总容量 |
| 动力坩埚最低转速 | 16 RPM | 低于该转速不熔炼 |
| 动力坩埚应力 | 16 SU | 可通过 `stressValues` 配置覆盖 |
| 铸型台内部容量 | 2000 mB | 铸型台的熔体缓冲容量 |

修改后保存配置并重载或重启游戏。

## 源码与本地资料

本项目只维护仓库根目录这一份源码，不再保留重复的 `opensource/` 工程。`src/`、构建脚本、自有模型与工具随项目提交；第三方参考资料、含第三方贴图的模型、内部审阅文件及备份集中在 `local-only/`，不提交或打包。

Gradle 依赖仍由 Maven 下载，`.gradle/`、`build/`、`run/` 和 IDE 配置不入库。具体目录边界与提交前校验见 [SOURCE.md](SOURCE.md)。第三方依赖是否允许再分发，以各自许可证为准。

## 从源码构建

需要 JDK 21。在仓库根目录执行：

```bash
# Linux / macOS
./gradlew build

# Windows
gradlew.bat build
```

产物：

```text
build/libs/createpoweredsmelting-1.21.1-<version>.jar
```

开发环境运行客户端：

```bash
./gradlew runClient
```

## 兼容性与边界

- 只面向 Minecraft 1.21.1 / NeoForge / Create 6.0.10。
- 加热复用 Create 的 `HEAT_LEVEL`，不新增温度或燃料系统。
- 对外使用标准 NeoForge 流体能力（`IFluidHandler`）和 Create 物流接口。
- 不内置 AE2 专用桥接。
- 0.x 版本仍可能调整配方与数值；升级前请备份世界。

## 许可与致谢

本项目以 **LGPL-3.0-or-later** 授权，与 `META-INF/neoforge.mods.toml` 中的声明一致。完整文本见 [LICENSE](LICENSE)，版权与第三方依赖说明见 [NOTICE](NOTICE)。

- 作者：xiaolinwqiang / AI
- 基于 [NeoForge](https://neoforged.net/)、[Create](https://github.com/Creators-of-Create/Create)、[Ponder](https://github.com/Creators-of-Create/Ponder)、[Registrate](https://github.com/tterrag1098/Registrate) 与 [Flywheel](https://github.com/Engine-Room/Flywheel) 构建。
- 感谢 Create 及其附属模组社区提供的 API、文档与参考实现。
