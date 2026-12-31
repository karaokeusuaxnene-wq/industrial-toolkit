# Industry (`industry`) 美术与资源包清单

本目录资源由单文件幂等脚本 [`tools/gen_assets.py`](tools/gen_assets.py)（仅使用 Python 标准库与 Pillow）生成，目标平台为 **Minecraft 1.21.11 / NeoForge 21.11.48**。

---

## 1. 产物总览与数量统计（第 1 轮返修后）

| 目录 / 文件 | 数量 | 说明 |
|---|---:|---|
| `src/main/resources/pack.mcmeta` | 1 | `pack_format: 31` |
| `src/main/resources/META-INF/neoforge.mods.toml` | 1 | NeoForge `[21.11.0,)` / MC `[1.21.11]` 元数据 |
| `src/main/resources/assets/industry/icon.png` | 1 | 模组图标（128×128 RGBA：齿轮 + 钻头 + 闪电） |
| `src/main/resources/assets/industry/blockstates/` | 29 | 27 个方块 + 2 个流体方块（`crude_oil`, `refined_oil`） |
| `src/main/resources/assets/industry/models/block/` | 30 | 27 个方块 + `electric_lamp_on` + 2 个流体粒子模型 |
| `src/main/resources/assets/industry/models/item/` | 51 | 27 个方块物品模型 + 24 个纯物品模型 |
| `src/main/resources/assets/industry/items/` | 51 | 1.21.4+ 物品模型定义（27 方块物品 + 24 物品） |
| `src/main/resources/assets/industry/textures/block/` | 42 | 38 张方块贴图（16×16 RGBA）+ 4 张流体贴图（`still` 16×16 / `flow` 32×32 RGBA） |
| `src/main/resources/assets/industry/textures/item/` | 24 | 24 张透明底物品图标（16×16 RGBA） |
| `src/main/resources/assets/industry/textures/entity/boat/` | 2 | `iron_boat.png`、`powered_iron_boat.png`（128×64 RGBA） |
| `src/main/resources/assets/industry/textures/gui/container/` | 8 | 8 张容器 GUI 贴图（256×256 RGBA，新增 `fuel_inlet.png`） |
| `src/main/resources/assets/industry/lang/` | 2 | `zh_cn.json` & `en_us.json`（各 93 个 key，UTF-8 无 BOM） |
| **资源包总计 (`src/main/resources/`)** | **242** | **77 PNG + 164 JSON/mcmeta + 1 TOML** |
| `build/previews/` | 5 | `previews_blocks.png`、`previews_items.png`、`previews_guis.png`、`previews_boats.png`、`previews_pipes.png` |
| `tools/gen_assets.py` | 1 | 可重复运行的幂等资源生成脚本 |
| `README_assets.md` | 1 | 本文档 |
| **总交付文件数** | **249** | 不含已有的 `tools/_ref/` 参考素材 |

---

## 2. 资源清单

### 2.1 方块与流体（27 方块 + 2 流体）

- **cube_all（13）**：`small_combustion_engine`、`heat_engine_unit`、`fuel_inlet`、`power_output`、`energy_storage`、`advanced_energy_storage`、`super_energy_storage`、`chemical_plant`、`mining_machine`、`bread_maker`、`electric_oven`、`small_crusher`、`creative_energy`
- **自定义管线模型（5）**：`copper_wire`、`gold_wire`、`low_resistance_wire`、`superconductor_wire`、`logistics_pipe`
  - 3 个 box：`[5,0,5]→[11,16,11]`、`[0,5,5]→[16,11,11]`、`[5,5,0]→[11,11,16]`
  - 贴图采用横向（X 轴 = 管长，两端节环 + 中央细分节线）、纵向（Y 轴 = 圆柱明暗分布），各面显式配置 `uv: [0, 0, 16, 16]`（竖向与 Z 顶面配 `rotation: 90`）以对齐各轴管长。
- **自定义天线模型（3，P2 分档差异化造型）**：
  - `basic_wireless_transmitter`：底座 `[4,0,4]→[12,4,12]` + 单杆 `[7,4,7]→[9,14,9]` + 绿色信标顶端 `[6.5,14,6.5]→[9.5,16,9.5]`
  - `advanced_wireless_transmitter`：底座 + 主杆 `[7,4,7]→[9,15,9]` + 下横臂 `[2,8,7]→[14,10,9]` + 上横臂 `[4,12,7]→[12,14,9]` + 顶端 `[7,15,7]→[9,16,9]`（青色端点指示灯）
  - `high_freq_wireless_transmitter`：宽底座 `[3,0,3]→[13,4,13]` + 发射柱 `[6.5,4,6.5]→[9.5,11,9.5]` + 顶圆盘 `[2,11,2]→[14,13,14]` + 聚焦环 `[4,13,4]→[12,14.5,12]` + 尖端 `[7,14.5,7]→[9,16,9]`（青紫发光环）
- **cube_bottom_top（5 × 3 贴图 = 15 张）**：`small_tank`、`medium_tank`、`large_tank`、`chemical_bomb`、`c4_bomb`（各含 `_side.png` / `_top.png` / `_bottom.png`）
- **双状态方块（1 × 2 贴图）**：`electric_lamp`（`lit=false` → `electric_lamp.json` 使用 `electric_lamp_off.png`；`lit=true` → `electric_lamp_on.json` 使用 `electric_lamp_on.png`）
- **流体（2 × 2 贴图 = 4 张）**：`crude_oil`、`refined_oil`（各含 `_still.png` 16×16、` _flow.png` 32×32，block model 为 `{"textures":{"particle":"industry:block/<f>_still"}}`）

### 2.2 物品（24 个，16×16 RGBA 透明底）

`crude_oil_bucket`、`refined_oil_bucket`、`paddle`、`iron_boat`、`powered_iron_boat`、`chemical_gunpowder`、`plastic`、`carbon_dust`、`slag`、`waste_ore`、`low_purity_iron_ore`、`low_purity_copper_ore`、`low_purity_gold_ore`、`plastic_explosive`、`flour`、`bread_dough`、`bread`、`iron_dust`、`copper_dust`、`gold_dust`、`alkane_fuel`、`steel_ingot`、`wrench`、`multimeter`

### 2.3 船实体贴图（2 个，128×64 RGBA）

- `textures/entity/boat/iron_boat.png`（钢灰→白高光阶，保留透明通道）
- `textures/entity/boat/powered_iron_boat.png`（暗铁→古铜橙阶 + 炉火点缀，保留透明通道）

### 2.4 语言文件（93 个 key，中英完全一致）

- `block.industry.*`：27 个方块 + 2 个流体方块（29 个）
- `fluid_type.industry.*`：2 个流体类型（`crude_oil`、`refined_oil`）
- `item.industry.*`：24 个纯物品
- `container.industry.*`：15 个容器标题（14 个有容器方块 + `large_engine`）
- `itemGroup.industry`：创造模式物品栏标签（1 个）
- `gui.industry.*`：22 个界面/状态文本 key

---

## 3. GUI 坐标契约（Java Screen / Menu 对接规范）

所有 GUI 画布均为 **256×256 RGBA**，主面板从 `(0, 0)` 开始，宽度均为 **176**。

### 3.1 通用 Sprite 区（位于面板右侧 `x >= 176`）

| Sprite | 尺寸 | 左上角坐标 | 说明 |
|---|---:|---|---|
| 进度箭头空槽 | 24×17 | `(176, 0)` | 灰色 `(118,118,118)` 多边形 `(0,6),(13,6),(13,1),(23,8),(13,16),(13,11),(0,11)` |
| 进度箭头填充 | 24×17 | `(200, 0)` | 橙色 `(232,158,56)` + 左上高光 `(255,210,120)` |
| 火焰空槽 | 14×14 | `(176, 20)` | 暗灰 `(100,100,100)` 火苗轮廓 |
| 火焰填充 | 14×14 | `(192, 20)` | 底黄白→中橙→顶橙红渐变火苗 |
| 无线信号（未激活） | 12×12 | `(176, 40)` | 灰色天线图标 |
| 无线信号（已激活） | 12×12 | `(192, 40)` | 绿色天线图标 |

### 3.2 槽位与凹陷格约定

- **物品槽位 `(sx, sy)`**：为菜单槽位坐标（16×16 物品格左上角），贴图上 18×18 槽位底框绘制在 `(sx-1, sy-1)`。
  - 标准玩家背包 27 格：`x = 8 + col*18, y = 84 + row*18`（`row = 0,1,2`）
  - 标准快捷栏 9 格：`x = 8 + col*18, y = 142`
- **凹陷格 `(x, y), w×h`**：表格坐标为深色内腔 `(24,24,28)` 区域（Java 端可直接按 `(x, y, w, h)` 覆盖填充色），1px 凹陷边框（上/左 `(50,50,54)`、下/右 `(235,235,235)`）绘制在其外围 `(x-1, y-1, w+2, h+2)`。

### 3.3 各 GUI 面板坐标表

| GUI 文件 | 画布/面板 | 内容坐标（菜单槽位坐标，均已含 1px 偏移） |
|---|---|---|
| `appliance.png` | 面板 176×166 | 输入槽 `(56,35)`、输出槽 `(116,35)`；箭头 sprite 贴在 `(80,35)`（24×17），初始画空槽，Java 端会叠加填充；面板 `(8,6)` 画 12×12 灰色无线信号图标；背包/快捷栏标准 |
| `fuel_inlet.png` | 面板 176×166 | 3×3 燃料槽 `(62/80/98, 20/38/56)`；左上 `(8,6)` 弱对比漏斗装饰图标；背包/快捷栏标准 |
| `energy_storage.png` | 面板 176×110 | 竖直能量槽凹陷框：左上 `(80,18)`，16×56；无物品槽；无玩家背包；文字由 Java 画在 `(8,84)` 附近 |
| `storage_tank.png` | 面板 176×110 | 竖直液体槽凹陷框：左上 `(80,18)`，18×60；无物品槽；文字 Java 画在 `(8,86)` |
| `small_combustion_engine.png` | 面板 176×120 | 燃料槽 `(56,36)`；火焰 sprite 贴 `(57,18)`；横向能量槽凹陷框：左上 `(86,36)`，68×12；文字 Java 画在 `(8,84)` |
| `large_engine.png` | 面板 176×120 | 无槽位；右侧竖直燃料槽凹陷框：左上 `(148,20)`，12×54；文字 Java 画在 `(8,24)` 起多行 |
| `chemical_plant.png` | 面板 176×190 | 3 个输入槽 `(24,20)` `(42,20)` `(60,20)`；输出槽 `(140,20)`；箭头 sprite 贴 `(92,21)`；液体输入槽凹陷框：左上 `(24,50)`，16×48；液体输出槽凹陷框：左上 `(140,50)`，16×48；竖直能量槽凹陷框：左上 `(68,50)`，8×48；背包 3 行菜单坐标 `y=108/126/144`，快捷栏 `y=166` |
| `mining_machine.png` | 面板 176×244 | 3 条水平滑条凹槽（凹陷格 100×8）：左上分别在 `(56,22)`、`(56,38)`、`(56,54)`（左侧 `x=8..50` 留给 Java 画标签，右侧 `x=160` 起留给数值文字）；横向能量槽凹陷框：左上 `(8,70)`，72×8；状态文字 Java 画在 `(8,82)`；燃料槽 `(148,68)`，火焰 sprite 贴 `(128,70)`；3×9 产出仓槽位菜单坐标 `x=8+col*18, y=100+row*18`（`row=0,1,2 → 100/118/136`）；背包 3 行菜单坐标 `y=162/180/198`，快捷栏 `y=222` |

---

## 4. 第 1 轮返修改动记录与自检结果

### 4.1 本轮改动内容
- **P0 — 新增 `fuel_inlet.png`**：按 176×166 面板生成 3×3 燃料槽 `(62/80/98, 20/38/56)` 与标准背包/快捷栏，并在 `(8,6)` 放置弱对比 12×12 漏斗装饰图标。
- **P1 — 物品重绘**：
  - `iron_boat.png`、`powered_iron_boat.png`：手工整理 16×16 船形与桨位像素、统一 1px 深色外描边，去掉碎噪点；动力铁船采用暗铁 + 古铜 + 烟囱 + 橙色炉火点缀。
  - `paddle.png`：加宽加扁椭圆形桨叶（约占画面 40%）+ 1px 中脊高光线 + 木柄与深色描边。
  - `wrench.png`：加粗约 3px 杆身、深钢色主体、清晰 U 形双爪开口及铜橙手柄点缀。
  - `plastic.png`：重绘为 3 颗圆润弧面浅蓝白聚合物颗粒，去除冰晶尖角。
  - `chemical_gunpowder.png` / `carbon_dust.png`：化学火药改为土黄/灰黄底 + 亮黄绿颗粒 + 1 颗橙色火星点；碳粉保留纯炭黑并增加灰白石墨反光条纹。
- **P1 — 管线 5 张贴图重绘与预览**：`copper_wire`、`gold_wire`、`low_resistance_wire`、`superconductor_wire`、`logistics_pipe` 全部按横向管长、纵向圆柱立体高光、两端 1px 节环与 `x=8` 细分节线重画；`low_resistance_wire` 仅在中间画窄红石环带；`logistics_pipe` 改为等距金属波纹加强筋 + 橙色标识点；新增 `build/previews/previews_pipes.png` 验证 4 连排与 16×6 管面效果。
- **P1 — GUI 基础装饰**：8 张 GUI 统一补充 `y=3..14` 浅标题栏色带 `(208,208,208)` 与 `y=15` 1px 分隔线、右上 `(161,5)` 8×8 极简角标，以及 `chemical_plant.png` 槽/条间极浅管道导引线，**所有槽位与凹陷槽坐标零移动**。
- **P2 — 可选项执行情况**：
  - 已完成 P2-1：三档无线传能器拆分为「单杆 / 双横臂 / 圆盘聚焦环」三套独立 `elements` 模型与 16×16 贴图。
  - 已完成 P2-2：新增 128×128 模组图标 `assets/industry/icon.png`（齿轮 + 钻头 + 闪电）。
  - 跳过 P2-3（流体 `*_still.png` 4 帧动画 `.mcmeta`），以保持 `crude_oil_still.png` / `refined_oil_still.png` 严格符合 `PROMPT_art_assets.md` §1 的 16×16 尺寸约定。

### 4.2 自检结果
连续两次运行 `python industry/tools/gen_assets.py`（输出完全一致，`errors: []`）：
- **文件数统计**：`png_count = 77`、`json_count = 164`（含 `pack.mcmeta`）、`other_count = 1`（`META-INF/neoforge.mods.toml`），`src/main/resources/` 共 **242** 个文件；预览图 **5** 张。
- **引用完整性**：29 个 `blockstates`、30 个 `models/block`、51 个 `models/item`、51 个 `items` 全部引用闭环无缺失；`zh_cn.json` 与 `en_us.json` 各 **93** 个 key 完全一致。
- **GUI 坐标点位抽查**：脚本内置逐像素核查全部 **8** 张 GUI 贴图的关键槽位 `(139,139,139)` / 槽框 `(55,55,55)`、凹陷格内腔 `(24,24,28)` / 边框 `(50,50,54)`/`(235,235,235)` 以及 sprite 区像素，全部精确命中。
- **人工看图验收**：已用 `read_file`（ViewImage）逐张查验 `previews_blocks.png`、`previews_items.png`、`previews_guis.png`、`previews_boats.png`、`previews_pipes.png` 与 `icon.png`。
