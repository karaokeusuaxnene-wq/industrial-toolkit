# v1.4 美术资源契约：全息核心机 `holo_core_*`（3×3×3 = 27 格 · 深色机箱 + 绿色屏幕 + 顶部悬浮光环）

生成脚本：`tools/gen_assets_v5.py`（幂等，只新增文件，不改 v1.0 ~ v1.3 既有资源）。
目标平台：MC 1.21.11 / NeoForge 21.11.48，modId `industry`。
本轮**只产出方块美术资源（贴图 / 模型 / blockstate / 物品定义 / 预览）与本契约**；Java、配方、语言未改；**不做 GUI**（功能未定）。

预览图（`build/previews/`）：

| 文件 | 内容 |
|---|---|
| `previews_v5_iso_a.png` | 27 格整机等轴测 · 南+东面 + 屋顶 + 悬浮光环 |
| `previews_v5_iso_b.png` | 整机等轴测 · 北+西面 + 屋顶 + 悬浮光环（验证四面对称无误） |
| `previews_v5_facades.png` | 南 / 东 / 北 / 西 四个立面（48×48，6× 放大） |
| `previews_v5_textures.png` | 17 张贴图一览 |
| `previews_v5_layout.png` | 三层 3×3 平面布局图（每格 id 缩写 + facing，北在上） |

---

## 一、总览

- 整机 = **27 格 = 3 × 3 × 3**；**9 个方块 id**，全部为 4 向朝向方块（`facing`，`orientable_with_bottom`），**正面贴图 = `facing` 那一面**。
- 另有 **1 个可选件 `holo_core_ring`**（顶部悬浮光环，非满格 `elements` 模型，**不计入 27 格**，见第六节）。
- 视觉：深色枪灰机箱（每格带倒角边框与螺栓）+ 荧光绿数据屏 / 柱状图 / 旋钮仪表 + 绿色竖灯条立柱 + 黄黑警示带底座 + 顶心发光绿芯 + 顶部悬浮绿色光环（参考图核心特征）。
- 四面完全对称：每面的三行三列都是 `[角块] [边心块] [角块]`；正面/背面（南北）中层 = 主显示屏，左/右面（东西）中层 = 旋钮控制台。

---

## 二、方块清单（9 个 id + 1 可选件）

| 方块 id | 数量 | 位置 / 角色 | front | side | top | bottom |
|---|---:|---|---|---|---|---|
| `holo_core_controller` | 1 | **核心**：顶层正中 `(1,2,1)`，顶面 = 发光绿芯。BE / GUI / 右击入口挂它 | `casing_side` | `casing_side` | `holo_core_controller_top` | `casing_top` |
| `holo_core_vent` | 4 | 顶层四边心 `(1,2,2)(1,2,0)(2,2,1)(0,2,1)`，facing 朝外 | `holo_core_vent_front`（数据条屏） | `casing_side` | `holo_core_vent_top`（百叶散热栅） | `casing_top` |
| `holo_core_corner_top` | 4 | 顶层四角 | `holo_core_corner_top_front`（右缘立柱 + 柱状图屏） | `holo_core_corner_top_side`（左缘立柱 + 文本行屏） | `holo_core_corner_top_top`（立柱顶盖 + 绿灯） | `casing_top` |
| `holo_core_screen` | 2 | 中层**南 / 北**边心 `(1,1,2)` facing south、`(1,1,0)` facing north | `holo_core_screen_front`（主显示屏） | `casing_side` | `casing_top` | `casing_top` |
| `holo_core_console` | 2 | 中层**东 / 西**边心 `(2,1,1)` facing east、`(0,1,1)` facing west | `holo_core_console_front`（三旋钮 + 读数槽） | `casing_side` | `casing_top` | `casing_top` |
| `holo_core_corner_mid` | 4 | 中层四角 | `holo_core_corner_mid_front`（双旋钮 + 读数条） | `holo_core_corner_mid_side`（百叶窗 + 指示灯） | `casing_top` | `casing_top` |
| `holo_core_base` | 4 | 底层四边心 `(1,0,2)(1,0,0)(2,0,1)(0,0,1)`，facing 朝外 | `holo_core_base_front`（指示灯 + 散热槽 + 黄黑警示带） | `casing_side` | `casing_top` | `casing_top` |
| `holo_core_corner_base` | 4 | 底层四角 | `holo_core_corner_base_front`（右缘脚垫 + 警示带） | `holo_core_corner_base_side`（左缘脚垫 + 警示带） | `casing_top` | `casing_top` |
| `holo_core_casing` | 2 | 内部填充：`(1,1,1)` 中心、`(1,0,1)` 底层中心（底面可见 = 电路板） | `casing_side` | `casing_side` | `casing_top` | `holo_core_casing_bottom` |
| `holo_core_ring` | 0~1（可选） | 顶部悬浮光环，非结构必需，见第六节 | —（专用 elements 模型） | | | |

> 表中 `casing_side / casing_top` 即 `holo_core_casing_side` / `holo_core_casing_top`。
> 合计核心 27 格：controller 1 + vent 4 + corner_top 4 + screen 2 + console 2 + corner_mid 4 + base 4 + corner_base 4 + casing 2 = **27**。

---

## 三、3×3×3 布局表

绝对坐标：`x` 0..2（西→东）、`y` 0..2（底→顶）、`z` 0..2（北→南）；**正面 = 南（+Z）**。
相对核心 `(1,2,1)` 的偏移：`dx = x-1 ∈ {-1,0,1}`，`dy = y-2 ∈ {-2,-1,0}`，`dz = z-1 ∈ {-1,0,1}`（`dz=+1` = 正面向外 = `facing` 方向）。

### `y = 2` 顶层（`dy = 0`）

| | x=0（dx=-1） | x=1（dx=0） | x=2（dx=+1） |
|---|---|---|---|
| z=0 北（dz=-1） | `corner_top` · facing **north** | `vent` · facing **north** | `corner_top` · facing **east** |
| z=1 中（dz=0） | `vent` · facing **west** | **`controller`（核心）** · facing south | `vent` · facing **east** |
| z=2 南（dz=+1，正面） | `corner_top` · facing **west** | `vent` · facing **south** | `corner_top` · facing **south** |

### `y = 1` 中层（`dy = -1`）

| | x=0 | x=1 | x=2 |
|---|---|---|---|
| z=0 北 | `corner_mid` · facing **north** | `screen` · facing **north** | `corner_mid` · facing **east** |
| z=1 中 | `console` · facing **west** | `casing` · facing south | `console` · facing **east** |
| z=2 南（正面） | `corner_mid` · facing **west** | `screen` · facing **south** | `corner_mid` · facing **south** |

### `y = 0` 底层（`dy = -2`）

| | x=0 | x=1 | x=2 |
|---|---|---|---|
| z=0 北 | `corner_base` · facing **north** | `base` · facing **north** | `corner_base` · facing **east** |
| z=1 中 | `base` · facing **west** | `casing` · facing south | `base` · facing **east** |
| z=2 南（正面） | `corner_base` · facing **west** | `base` · facing **south** | `corner_base` · facing **south** |

### facing 规则（实现时按此算，不要手抄表）

- **边心块**（`vent / screen / console / base`）：`facing` = 该格**朝外**的方向（它所在那一面的法线）。
- **角块**（`corner_top / corner_mid / corner_base`）：`facing` 取「使该角落在 front 贴图那一面的**右下角**」的方向——
  `SE（dx=+1, dz=+1）→ south`；`SW（dx=-1, dz=+1）→ west`；`NE（dx=+1, dz=-1）→ east`；`NW（dx=-1, dz=-1）→ north`。
  等价性质（由 4 向旋转自动成立）：角块 front 贴图出现在 `facing` 面的**右列**，side 贴图出现在 `facing.getCounterClockWise()` 面的**左列**，立柱恰好落在立方体的那条竖棱上。**四个角共用同一套贴图**，不需要镜像变体。
- **通用朝向公式**（任意 `facing`，核心为原点）：`pos = corePos + dx*facing.getCounterClockWise() + dz*facing + dy*UP`；格子自身的 facing 只需把上面 `facing=south` 的表按 `facing` 整体旋转（`north / east / west` 分别对应 `facing.getOpposite() / getClockWise() / getCounterClockWise()`），不必重新推导。
- 校验建议：27 格逐一核对「位置 + id + facing」；核心可右击开界面（若做）；破坏任意格 → 停机/失效。

---

## 四、贴图清单（`textures/block/`，全部 16×16 RGBA，共 17 张）

| 文件 | 说明 |
|---|---|
| `holo_core_casing_side.png` | 通用深色机壳：倒角边框 + 四角螺栓 + 中腰接缝 + 散热短槽（隐藏面 / 边心块侧面用） |
| `holo_core_casing_top.png` | 通用深色顶板：内嵌方框 + 中心点（隐藏顶面 / 底面用） |
| `holo_core_casing_bottom.png` | 底面：暗板 + 橙金电路走线（横平竖直 + 焊盘/过孔）+ 底部黄黑条（底层中心格底面可见） |
| `holo_core_controller_top.png` | **顶心发光绿芯**：暗金属座 + 菱形同心光环（暗槽 → 中绿环 → 亮绿环 → 白绿核心）+ 十字亮线，是整机视觉中心 |
| `holo_core_vent_top.png` | 顶面：内凹百叶散热栅（6 片）+ 绿色指示灯 |
| `holo_core_vent_front.png` | 顶层边心正面：数据条屏（标题点 + 5 根细柱 + 基线）+ 底部 3 颗指示灯 |
| `holo_core_screen_front.png` | 中层南/北边心：主显示屏（标题 + 5 根柱状图 + 右侧信息列 + 底部按键/黄灯） |
| `holo_core_console_front.png` | 中层东/西边心：三只圆形旋钮（5×5，带绿色刻度）+ 两条读数槽（绿色填充段） |
| `holo_core_corner_top_front.png` | 顶角·正面：**右缘** 3px 立柱（竖向绿灯条 y=2..13，y=6..9 最亮）+ 小柱状图屏 |
| `holo_core_corner_top_side.png` | 顶角·侧面：**左缘** 3px 立柱（同上绿灯条）+ 文本行屏（5 行长短不一的绿色字条） |
| `holo_core_corner_top_top.png` | 顶角顶面：左上（本地坐标）立柱顶盖 + 绿灯 + 散热短槽 |
| `holo_core_corner_mid_front.png` | 中角·正面：右缘立柱 + 双旋钮 + 读数条 + 指示灯 |
| `holo_core_corner_mid_side.png` | 中角·侧面：左缘立柱 + 小型百叶窗（7 行）+ 指示灯 |
| `holo_core_base_front.png` | 底层边心正面：指示灯条 + 散热槽 + **黄黑 45° 警示带**（y=9..13，`(x+y)%8<3` 取黄，周期 8 整除 16 → 跨格连续） |
| `holo_core_corner_base_front.png` | 底角·正面：右缘**脚垫立柱**（加宽 3px，带黄黑段）+ 警示带 |
| `holo_core_corner_base_side.png` | 底角·侧面：左缘脚垫立柱 + 警示带 |
| `holo_core_ring.png` | 悬浮光环专用：上下暗金属、中间绿色发光带（y=7 最亮）、左右端接缝暗块 + 螺栓 |

---

## 五、模型 / blockstate / 物品定义

9 个方块 id 同构：

- `blockstates/<id>.json`：4 变体 `facing=east/north/south/west` → `industry:block/<id>`，`y` 分别 `90 / 0 / 180 / 270`。
- `models/block/<id>.json`：`parent: minecraft:block/orientable_with_bottom`，`textures: {top, bottom, side, front}`（见第二节表）。
- `models/item/<id>.json`：`parent: industry:block/<id>`（物品栏 3D 图标，无需 item 贴图）。
- `items/<id>.json`：`{"model": {"type": "minecraft:model", "model": "industry:item/<id>"}}`。

---

## 六、可选件：顶部悬浮光环 `holo_core_ring`（用户标注「可以选做」）

- `models/block/holo_core_ring.json`：`parent: minecraft:block/block`，**8 个 elements** 拼成八边形环——
  4 根正向条（N/S/W/E，`from/to` 见文件）+ 4 根 45° 斜条（2 根 +X 基准条、2 根 −X 基准条，各绕 `origin [8, 10.8, 8]` 旋转 `45 / -45`，均为 MC 允许的角度）。
  环位于方块空间 **y = 10.0 .. 11.6**，环心 `(8, 10.8, 8)`，中径 6px（0.375 格）、条宽 1.6px、单段半长 2.8px → 八边形顶点半径 ≈ 6.6px（直径约 0.83 格），内孔直径约 0.65 格。
- `blockstates/holo_core_ring.json`：单变体 `{"": {"model": "industry:block/holo_core_ring"}}`（无 facing）；`models/item`、`items` 同其它方块（先按普通方块给了物品定义，若不用可忽略）。
- 贴图 `holo_core_ring.png`（每根条 6 面都用它）。
- **两种用法（Java 侧二选一）**：
  - A. 当作第 4 层方块放在核心正上方 `(1,3,1)`：方块属性需无碰撞（`noCollission()`，或 `noOcclusion + 自定义 VoxelShape 为空`）；不参与 27 格结构校验。
  - B. 不注册方块，仅用 `BlockEntityRenderer` 渲染该模型（`ModelBlockRenderer.renderModel` / `BlockRenderDispatcher`）并叠一个缓慢旋转动画；此时 `blockstates / items / models/item` 三个文件可删。
- 未做（可选后续）：光环→核心的绿色光束、环绕粒子（Java 侧粒子/渲染，成本低）。

---

## 七、UI

**不产出 GUI**——核心机的功能、槽位、能量/流体等均未定，等定稿后按现有 `precision_table.png`（176×166）那套画法补。

---

## 八、Java / 数据侧待实现（不在本轮范围）

- 9 个方块的注册（`HorizontalDirectionalBlock` 子类 + `simpleCodec` + `getStateForPlacement` 朝放置者；`ModItems.block` 进创造栏）；可选 `holo_core_ring`。
- `holo_core_controller` 的 `BlockEntity` + `Menu` + `Screen`；右击核心开界面；27 格结构校验（第三节）。
- 数据：`gen_data.py` 的 `BLOCKS_ALL` 加 9 个 id（自动得战利品/镐标签）；zh_cn / en_us 语言 key（建议：全息核心机（核心）/ 顶盖散热板 / 角柱（上/中/下）/ 主显示屏 / 控制台 / 警示底座 / 机壳 / 悬浮光环，id 不变即可）；配方另行设计。
- 可选：光环的粒子/光束与旋转动画（BER）。
