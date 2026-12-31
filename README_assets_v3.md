# v1.2 美术资源契约（数字采矿机 3×3×3 / 精密加工台 / 高纯硅·电子元件·处理器）

> ⚠️ 已被 v1.6 取代：数字采矿机的界面契约改为 200×244（采矿机布局 + 筛选槽），见 `README_assets_v6.md`；本文件「四、GUI 坐标契约」里的数字采矿机 240×240 一节已作废（precision_table 176×166 一节仍有效）。


生成脚本：`tools/gen_assets_v3.py`（幂等；只动 v1.2 自己的产物，不动 v1.0/v1.1 资源）。
预览：`previews_v3_dmm_iso.png`（3×3×3 拼装等轴测）、`previews_v3_dmm_bottom.png`（底面 3×3，绿色接口在正中）、`previews_v3_blocks.png`、`previews_v3_items.png`、`previews_v3_guis.png`。

## 一、数字采矿机 = 3×3×3 多方块（27 格，核心正面朝南为例；核心 4 向旋转时整套位置跟着转）

```
顶层 y+2   [机壳-顶] [机壳-顶] [机壳-顶]
           [机壳-顶] [面板]   [机壳-顶]        ← 顶面正中 = 绿色发光面板（朝上）
           [机壳-顶] [机壳-顶] [机壳-顶]
中层 y+1   [机壳]    [机壳]    [机壳]
           [面板]    [机壳]    [面板]          ← 左中/右中/后中 = 面板；前中 = 核心
           [机壳]    [核心]    [机壳]
底层 y     [机壳-底] [机壳-底] [机壳-底]
           [机壳-底] [接口]   [机壳-底]        ← 底面正中 = 能量接口（facing=down，朝下）
           [机壳-底] [机壳-底] [机壳-底]
```

| 方块 id | 角色 | 数量 | 状态 / 贴图 |
|---|---|---|---|
| `digital_mining_machine` | **核心**（正面 = 黄黑边方框 + 暗屏，facing 4 向，朝外） | 1（中层前中） | 4 向 blockstate；`orientable_with_bottom`：front=`digital_mining_machine_front.png`，其余面用机壳/底板贴图 |
| `digital_mining_port` | **能量接口**（front = 绿色发光插座，facing **6 向**；只有这一面接电线才供电） | 1（底层正中，facing=down） | 6 向 blockstate（down:x90、up:x270、4 水平）；front=`digital_mining_port_front.png` |
| `digital_mining_panel` | **发光面板**（绿色发光方框，无状态） | 4（中层左/右/后中 各朝外 + 顶层正中朝上） | `cube_all` → `digital_mining_panel.png` |
| `digital_mining_frame` | **机壳**（深浅灰嵌板），blockstate 属性 `layer=bottom/mid/top` 三种外观 | 21（底层 8 + 中层 5 + 顶层 8） | `digital_mining_frame_bottom/mid/top` 三个模型：bottom 侧面底部黄黑警示条（`digital_mining_frame_bottom_side.png`）；top 顶面散热格栅（`digital_mining_vent_top.png`）；mid 纯面板（`digital_mining_frame.png`）；底面平板 `digital_mining_plate.png` |

- **机壳 layer 自动**（Java 侧待实现）：`DigitalMiningFrameBlock` 带 `EnumProperty<Layer>` 默认 mid；`onPlace/updateShape` 或每若干 tick 按「正下方是否还是同类方块」→ 没有下方邻居 = bottom；「正上方是否还是同类方块」→ 没上方邻居 = top；否则 mid。玩家只需要放同一种机壳。
- **能量接口规则**：整机只能有 1 个 `digital_mining_port`，且必须位于底层正中、facing=down；只有贴着它「端口面（down，即机器正下方那格）」的电线/蓄电器/发电机能给整机供电，其余任何方块面不导电。
- **结构校验**：3×3×3 共 27 格全为该四种方块；数量 1 核心 + 1 接口 + 4 面板 + 21 机壳，位置按上表（随核心朝向旋转）。右击核心开界面。

## 二、精密加工台（1×1×1）

`precision_table`：facing 4 向（正面朝放置者）；`precision_table_{front,side,top}.png`（底面复用 side）；`orientable_with_bottom`。

## 三、物品（16×16 透明底）

- `high_purity_silicon` 高纯硅（银蓝晶块）
- `electronic_component` 电子元件（绿色 PCB + 芯片 + 金手指）
- `processor` 处理器（黑体金脚 + 青色发光核心）

## 四、GUI 坐标契约（未变）

### 精密加工台 `precision_table.png`（画布 256×256，面板 176×166）
| 元素 | 坐标（相对面板） |
|---|---|
| 能量槽（可填充区） | x=20..29, y=24..67（`draw_recess(20,24,10,44)`） |
| 输入槽 ×2 | (48,28)、(68,28) |
| 输出槽 | (124,28) |
| 箭头底图 | (94,29)，24×17 |
| 箭头填充 sprite | 画布 (200,0) 起 24×17 |
| 玩家背包 | (8,84) 三行；快捷栏 (8,142) |

### 数字采矿机 `digital_mining_machine.png`（画布 256×256，面板 240×240）
| 元素 | 坐标（相对面板） |
|---|---|
| 状态框（深色凹槽） | 内部 x=10..113, y=18..79（`draw_recess(10,18,104,62)`） |
| 绿色对勾 | 已烘焙在 (102,21)，9×8 |
| 钻头槽 / 燃料槽 / 筛选槽 | (16,58) / (40,58) / (64,58) |
| 按钮 ×4（已烘焙底框） | x=120..177，y=18 / 34 / 50 / 66，各 58×14 |
| 能量槽（可填充区） | x=200..209, y=18..79 |
| 闪电图标 | 已烘焙在 (214,22)，10×16 |
| 产出仓 3×9 | 槽锚点 x=40+18c，y=88+18r |
| 玩家背包 | x=40+18c，y=148/166/184；快捷栏 y=206 |
