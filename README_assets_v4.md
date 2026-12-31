# v1.3 美术资源契约：精密制造台 `precision_fab_*`（光刻机外观 · 3 高 × 2 宽 × 4 长 多方块）

生成脚本：`tools/gen_assets_v4.py`（幂等，只新增文件，不改 v1.0 / v1.1 / v1.2 既有资源）。
目标平台：MC 1.21.11 / NeoForge 21.11.48，modId `industry`。
本轮**只产出方块美术资源（贴图 / 模型 / blockstate / 物品定义 / 预览）与本契约**；Java、配方、战利品表、语言文件均未改动，**也不做 GUI**（功能/槽位/流程未定，避免做出错的 UI）。

预览图（`build/previews/`）：

| 文件 | 内容 |
|---|---|
| `previews_v4_facades.png` | 正面立面（左）+ 背面立面（右），6× 放大 |
| `previews_v4_iso_front.png` | 24 格整机等轴测 · 正面视角（正面 + 右端面 + 屋顶） |
| `previews_v4_iso_rear.png` | 24 格整机等轴测 · 背面视角（背面 + 左端面 + 屋顶） |
| `previews_v4_textures.png` | 12 张方块贴图一览 |
| `previews_v4_layout.png` | 三层结构分层图（每格 id 缩写 + 朝向） |

---

## 一、总览

- 整机 = **24 格** = 长 4（`dx=0..3`）× 宽/纵深 2（`dz=0` 正面排、`dz=-1` 背面排）× 高 3（`dy=-1 / 0 / +1`）。
- **8 个新方块 id**，全部是 4 向朝向方块（`facing`，`orientable_with_bottom`），**正面贴图 = `facing` 那一面**。
- 分工：正面排是光刻机操作面（控制列 / 铭牌+装载窗列 / 两列白色门板 / 深色底座，朝外 `facing`）；背面排是检修面（百叶散热检修板 8 + 能源接口 1 + 底座 3，朝外 `facing.getOpposite()`）；左右两端与屋顶由共享侧板 `precision_fab_side` / 共享顶板 `precision_fab_top` 拼出（2 格 × 3 层端面、4 × 2 屋顶）。
- 配色取自参考照片：白色机柜门 + 竖向门缝、深蓝灰底座 + 底部散热裙边、白面板蓝字铭牌、四色信号灯塔、操作台（屏幕 / 绿色进度条 / 按钮排 / 黄心红圈急停）、深色装载窗里的两台红提手 FOUP 晶圆盒、（背面）百叶散热窗 + 铜环能源插座。

---

## 二、方块清单（8 个 id）

| 方块 id | 数量 | 角色 / 位置 | front 贴图 | side | top |
|---|---:|---|---|---|---|
| `precision_fab_controller` | 1 | **核心**：操作台面板（屏幕+指示灯+按钮+急停）。正面排·中层·`dx=0`。BE / GUI / 右击入口挂它 | `precision_fab_controller_front` | `precision_fab_side` | `precision_fab_top` |
| `precision_fab_signal` | 1 | 信号灯塔面板（红/橙/绿/蓝 四色灯）。正面排·顶层·`dx=0` | `precision_fab_signal_front` | `precision_fab_side` | `precision_fab_top` |
| `precision_fab_brand` | 1 | 铭牌面板（蓝字 `AXIS` + 型号 `NX-4`）。正面排·顶层·`dx=1` | `precision_fab_brand_front` | `precision_fab_side` | `precision_fab_top` |
| `precision_fab_window` | 1 | 晶圆装载窗（深色窗口 + 两台红提手 FOUP）。正面排·中层·`dx=1` | `precision_fab_window_front` | `precision_fab_side` | `precision_fab_top` |
| `precision_fab_panel` | 4 | 白色机柜门板（右下黄色门联锁按钮）。正面排·`dx=2,3` 的顶层+中层 | `precision_fab_panel_front` | `precision_fab_side` | `precision_fab_top` |
| `precision_fab_service` | 8 | 背面检修板（三条百叶散热窗 + 检修把手 + 小铭牌）。背面排·顶层+中层 × 4 列 | `precision_fab_service_front` | `precision_fab_side` | `precision_fab_top` |
| `precision_fab_port` | 1 | **能源接口**：铜环大电流插座 + 冷却/动力管线 + 状态灯。背面排·底层·`dx=1` | `precision_fab_port_front` | `precision_fab_side` | `precision_fab_top` |
| `precision_fab_base` | 7 | 深色底座（顶压线 + 底部散热格栅 + 小铭牌）。正面排底层 ×4 + 背面排底层 `dx=0,2,3` | `precision_fab_base_front` | `precision_fab_base_side` | `precision_fab_base_top` |

合计：1+1+1+1+4+8+1+7 = **24 格**。
（`bottom` 一律 = 各自的 `side` 贴图。）

---

## 三、结构表（`facing = south` 基准，核心为原点）

坐标约定（以核心 `precision_fab_controller` 为原点 `(0,0,0)`，**核心放置时 `facing` 朝放置者**，与 `precision_table` / `digital_mining_machine` 一致）：

- `dx = +1` 方向 = `facing.getCounterClockWise()`（`facing=south` 时即 **+X 东**，面向正面时操作者的右手边）
- `dz = +1` 方向 = `facing`（正面朝外）；`dz = -1` = `facing.getOpposite()`（背面）
- `dy` = 垂直（`-1` 底层 / `0` 中层 / `+1` 顶层）

对任意 `facing` 的通用写法：`pos = corePos + dx * facing.getCounterClockWise() + dz * facing + dy * UP`。

### `dy = +1` 顶层

| | dx=0 | dx=1 | dx=2 | dx=3 |
|---|---|---|---|---|
| `dz = 0`（正面排，facing = `facing`，朝外） | `precision_fab_signal` | `precision_fab_brand` | `precision_fab_panel` | `precision_fab_panel` |
| `dz = -1`（背面排，facing = `facing.getOpposite()`，朝外） | `precision_fab_service` | `precision_fab_service` | `precision_fab_service` | `precision_fab_service` |

### `dy = 0` 中层（核心所在层）

| | dx=0 | dx=1 | dx=2 | dx=3 |
|---|---|---|---|---|
| `dz = 0`（正面排，朝外） | **`precision_fab_controller`（核心）** | `precision_fab_window` | `precision_fab_panel` | `precision_fab_panel` |
| `dz = -1`（背面排，朝外） | `precision_fab_service` | `precision_fab_service` | `precision_fab_service` | `precision_fab_service` |

### `dy = -1` 底层

| | dx=0 | dx=1 | dx=2 | dx=3 |
|---|---|---|---|---|
| `dz = 0`（正面排，朝外） | `precision_fab_base` | `precision_fab_base` | `precision_fab_base` | `precision_fab_base` |
| `dz = -1`（背面排，朝外） | `precision_fab_base` | **`precision_fab_port`** | `precision_fab_base` | `precision_fab_base` |

> 校验建议：24 格逐一核对「位置 + id + 该格自己的 `facing`」；任何一格缺失/错位/朝向错 → 整机不工作。
> 能源规则（同 `digital_mining_port` 思路，Java 侧待实现）：整机只有 1 个 `precision_fab_port`，**只有贴在它 `front`（朝外那面 / 背面排即朝 `facing.getOpposite()` 方向）的电线 / 蓄电器 / 发电机 / 变压器才给整机供电**，其余 23 格任何面都不导电。
> 右击 `precision_fab_controller`（核心）开界面；结构不完整时提示。

---

## 四、贴图清单（`textures/block/`，全部 16×16 RGBA）

| 文件 | 说明 |
|---|---|
| `precision_fab_controller_front.png` | 操作台：深色屏幕（文字行 + 两条绿色进度条 + 青色细线）、右侧指示灯列（绿/琥珀/青）、底部按钮排（黄/蓝/灰）+ 3×3 急停蘑菇头（红圈黄心） |
| `precision_fab_signal_front.png` | 白色面板 + 四色信号灯塔（自上而下红/橙/绿/蓝，灰白顶盖与底座，塔身居中 x=5..10） |
| `precision_fab_brand_front.png` | 白色面板 + 蓝色字标 `AXIS`（5px 高，x=1..13）+ 小字 `NX-4`（3px 高，y=9..11） |
| `precision_fab_window_front.png` | 内凹深色观察窗（x=1..14, y=2..13）+ 两台 FOUP 晶圆盒（x=2..6 / x=9..13，红提手 y=5..6，盒体 y=7..11，青色状态灯） |
| `precision_fab_panel_front.png` | 白色门板 + (11,11)-(12,12) 黄色门联锁按钮（与 `precision_fab_side` 共用竖缝语言） |
| `precision_fab_service_front.png` | 白色检修板：三条百叶散热窗（x=2..13, y=2..9）+ 左小铭牌 (3..7, 11..12) + 右检修把手凹槽 (8..13, 10..13) |
| `precision_fab_port_front.png` | 能源接口：白壳内凹暗槽 + 铜环插座（圆心 (5.5, 7.0) 半径 3.6，金触点 2×2）+ 右两根管线（蓝/琥珀，y=3..7）+ 状态灯 + 底部黄黑警示条（x=2..9, y=11） |
| `precision_fab_base_front.png` | 深蓝灰底座：顶压线（y=3/4）+ 底部竖向散热格栅（y=10..13）+ 左下小铭牌 (3..6, 6..7) |
| `precision_fab_side.png` | 白机身侧板（端面用）：横向拼缝 y=7/8 + 左右受光/压暗边。**左/右端面 × 上下 2 排 = 2×2 白侧板** |
| `precision_fab_top.png` | 白色屋顶板：检修盖压印方框 (4..12) + 四角螺栓 (6/9)。4×2 铺满屋顶 |
| `precision_fab_base_side.png` | 深色底座侧板：顶压线 + 拼缝（y=6/7）+ 底部格栅 |
| `precision_fab_base_top.png` | 底座顶面（正常被上层挡住，隐藏面） |


---

## 五、模型 / blockstate / 物品定义

8 个 id 全部同构：

- `blockstates/<id>.json`：4 变体 `facing=east/north/south/west` → `industry:block/<id>`，`y` 分别 `90 / 0 / 180 / 270`。
- `models/block/<id>.json`：`parent: minecraft:block/orientable_with_bottom`，`textures: {top, bottom(=side), side, front}`（见第二节表）。
- `models/item/<id>.json`：`parent: industry:block/<id>`（物品栏图标 = 方块 3D 模型自动渲染，无需 item 贴图）。
- `items/<id>.json`：`{"model": {"type": "minecraft:model", "model": "industry:item/<id>"}}`。

---

## 六、UI（本轮不产出）

按需求方要求，**不制作 GUI 贴图**——精密制造台的功能、槽位数量、能量/流体接口、按钮与流程都尚未确定，凭猜做的界面很可能整体返工。
待功能定稿后，按现有 `precision_table.png`（176×166）的 `panel / inv_grid / draw_recess / stamp_arrow` 一套画法补即可，风格与现有 GUI 保持一致。

## 七、美术说明 / 可替换点

1. 品牌字标是**原创的 `AXIS` / `NX-4`**，只沿用光刻机「白面板 + 蓝色粗字标 + 小号型号字」的排版语言，未直接使用 ASML 商标；要换字只改 `tools/gen_assets_v4.py` 的 `tex_brand_front()` 里两行 `stamp_text(...)` 与 `GLYPH_BIG / GLYPH_TINY` 字模后重跑脚本。
2. 与参考照片的对应：白色高门板 + 竖向门缝 ✓ / 深蓝灰底座 + 散热裙边 ✓ / 蓝字铭牌 ✓ / 四色信号灯塔 ✓ / 操作台屏幕（文字行 + 绿进度条 + 按钮 + 急停）✓ / 深色装载窗 + 两台红提手 FOUP ✓ / 门板黄色联锁按钮 ✓ /（背面）百叶散热窗 + 铜环能源插座 ✓。
3. 省略项（16px 预算内取舍）：照片右侧**凸起的顶部机柜**没做——要做需给顶层若干格换成非满格 `elements` 模型（会牵动碰撞箱/轮廓，像 `digital_mining_parts` 那样单独处理）；门板把手、侧面铰链、底座大检修窗等更细细节省略。
4. 白色机柜门**上下不封边**（只在左右缘画竖缝），所以上下相邻两格在游戏里拼成连续的高白墙，不会出现一格一格的横缝；`precision_fab_top` 四面按「左上亮、右下暗」处理，4×2 铺满屋顶时有规律接缝。

---

## 八、Java / 数据侧待实现（不在本轮范围，供后续实现 AI 参考）

- 注册 8 个 `HorizontalDirectionalBlock` 子类方块（`registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH))`、`codec() = simpleCodec(...)`、`getStateForPlacement` 取 `context.getHorizontalDirection().getOpposite()`），`ModItems.block(block)` 进创造栏。
- `precision_fab_controller` 挂 `BlockEntity` + `Menu` + `Screen`；右击核心开界面（GUI 贴图待功能定稿后再补）。
- 结构校验：按第三节模板以核心 + 朝向展开 24 格；破坏任意格 → 停机/失效。
- 能源：仅 `precision_fab_port` 的 front 面（朝外）可接电（`EnergyEndpoint` / `EnergyNetwork.pullFromStorages` 同现有机器写法）。
- 数据：`gen_data.py` 的 `BLOCKS_ALL` 加这 8 个 id（自动得战利品/镐标签）；zh_cn/en_us 语言 key（建议中文名：精密制造台（核心）/ 信号灯塔面板 / 铭牌面板 / 晶圆装载窗 / 机柜门板 / 检修板 / 能源接口 / 底座，id 不变即可）；配方另行设计。
