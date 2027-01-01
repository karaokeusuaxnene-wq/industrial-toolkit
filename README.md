# 工业动力 (Industry) v1.1 — MC 1.21.11 / NeoForge 21.11.48

Minecraft 1.21.11（NeoForge 21.11.48）科技模组（modid `industry`）：能源与电网（内燃机 / 电线 / 变压器 / 蓄电器 / 无线）、采矿机（三档钻头 + 三维范围 + 启停，同时支持机内直燃）、石油化工与储罐、物流管道与过滤、2×2 自动农机、炸药与爆破采矿、动力铁船，以及并入的「自动化炼药台」。

- **成品**：`build/out/industry-1.0.0.jar`（GitHub Releases 里也附了一份），丢进 `mods/` 即可。
- **源码**：`src/main/java/com/toolkit/industry/`（101 个 java 文件）；**资源**：`src/main/resources/`（495 个文件：贴图 / 模型 / 语言 / 配方 / 掉落 / 世界生成）。
- **脚本**：`tools/gen_assets.py`、`tools/gen_assets_v2.py`（美术：生成 PNG + 模型，可重复运行）、`tools/gen_wire_models.py`（电线 multipart 模型）、`tools/gen_data.py`（配方 / 掉落 / 标签 / 矿脉世界生成 / 语言补充 / GUI 修补）、`tools/build.py`（javac 直接编译打包，无需 Gradle）、`tools/launch_selftest.py`（进存档自动自检）。

### 构建说明
不走 Gradle：`tools/build.py` 用本机 Minecraft 实例里的 javac 21 + 两个反混淆 jar（`minecraft-client-patched`、`neoforge-21.11.48-universal`）+ `libraries/` 编译打包，脚本顶部有本机路径常量，换机器按注释改即可。生成脚本 `gen_*.py` 同理。

---

## 一、玩法总览

### 能量单位
- 能量 `EU`，功率 `W` = `EU/t`（20 tick = 1 秒）。燃料能量 = 原版燃烧时间 × 20（煤 32,000 EU）。
- **电线网络**：只由电线方块面相邻连成的整块；**损耗 = 网络内最低传导系数（与长度无关，只乘一次）**；通过上限也取最低一根；总缓冲 = 各线容量之和。发电/蓄电器送电进网络时乘一次系数；用电器从网络取电不再扣；发电/蓄电器/变压器贴着用电器时直接推电（无损）。
- **无线**：小家电内置接收；采矿机 / 蓄电器 / 化工厂 / 变压器等只能物理连接。

### 发电
| 设备 | 说明 |
|---|---|
| 小型内燃机 | 1 格燃料槽；理论 20 EU/t × 25% → 净输出 **5 W**；1 煤 = 32,000 EU → 1600 t = 8,000 EU；GUI 带玩家背包 |
| 大型内燃机 | 多方块：**电能出口**（控制器，右键开面板）+ **进料口**（9 格燃料槽）+ **1..64 个热机单元**，面相邻连通、无外壳。理论 `10n W`，效率 `0.8×(1−0.5ⁿ)`（n=1 40%, 2 60%, 3 70%, 5 77.5%, 10 79.92%…），净输出 `round(10n×η)` |
| 燃油发电机组 | 烧**精炼油**：35 W、效率 35%，内罐 4,000 mB、电缓冲 2,000 EU；3.125 mB/t，1 桶 ≈ 11,200 EU（约 320 秒）；桶/管道/泵都能进油；电满待机，红石暂停 |
| 创造能源方块 | 仅创造，恒定 100 W（config `creativeOutput`） |

### 输电 / 蓄电
| 电线 | 系数 | 单根容量 | 通过上限 |
|---|---|---|---|
| 铜线 | 0.6 | 2,000 EU | 20 W |
| 金线 | 0.7 | 4,000 EU | 40 W |
| 低阻线 | 0.85 | 8,000 EU | 80 W |
| 超导线 | 1.0 | 16,000 EU | 480 W |

| 蓄电器 | 容量 | 最大充/放 |
|---|---|---|
| 蓄电器 | 100,000 EU | 20 W |
| 高级蓄电器 | 500,000 EU | 60 W |
| 超级蓄电器 | 2,500,000 EU | 150 W |

蓄电器可充可放、比较器按电量输出、红石信号暂停；顶部可放无线传能器。

电线外观：2px 细线缆（线芯 + 六向细臂）只在接电线/接机器的方向伸出，接机器那一侧显示钢制接头（4×4 套筒 + 6×6 法兰）；方块带六面 `none/wire/machine` 状态，`tools/gen_wire_models.py` 生成 multipart 模型。

### 变压器（三档，拆网络）
| 变压器 | 额定通过 | 自身损耗 | 合成 |
|---|---|---|---|
| 变压器 `transformer` | 40 W | 5% | 铁锭×4 + 铜线×4 + 钢锭 |
| 高压变压器 `hv_transformer` | 80 W | 4% | 变压器 + 钢锭×2 + 塑料×2 + 金线×2 |
| 超高压变压器 `ehv_transformer` | 480 W | 3% | 高压变压器 + 钢锭×2 + 塑料×2 + 超导线×2 |

- 放下去时的**正面（朝向玩家）= 输出侧**，其余五面 = 输入侧，单向；内部缓冲 800 EU；进缓冲时扣自身损耗。
- 两侧的电线天然是两个独立网络：`超导线主干(480 W) → 超高压变压器 → 铜线支路(20 W)` 才成立，支路再差也拖不累主干。
- 实际吞吐 = min(变压器额定, 各侧网络自己上限)；红石暂停；扳手右键看档位与输出面朝北/南/东/西。

### 无线
| 传能器 | 半径 | 损耗 | 最大发射 |
|---|---|---|---|
| 基础 | 8 | 30% | 20 W |
| 进阶 | 16 | 15% | 60 W |
| 高频 | 32 | 5% | 150 W |

必须放在蓄电器正上方；从下方蓄电器抽电，向范围内小家电分配；每台小家电接收上限 10 W、缓冲 200 EU。

### 采矿机（v1.1 重做）
- **槽位**：钻头槽（只收三档钻头）+ 燃料槽 + 27 格产出仓；GUI 200×244。
- **范围**：四个滑条——**X 半径、Y 半径**（水平面，0..50，覆盖 (2X+1)×(2Y+1) 矩形，X=Y=1 → 3×3，2 → 5×5，对应游戏 X/Z 轴）；**Z 最低、Z 最高**（**绝对高度 -64..320**，默认都等于机器自身高度；挖的是高度落在区间内的那一段柱体）。自身格跳过。
- **开始/停止按钮**（右栏）：停止后不扫描、不耗电、不烧机内燃料，状态显示「已停止」；开关存进机器 NBT。
- **钻头**（没装钻头不工作，状态红字「未装钻头」）：

| 钻头 | 速度倍率 | 最大功率 | 硬度上限 | 耐久 | 备注 |
|---|---|---|---|---|---|
| 钢钻头 `steel_drill` | ×1.0 | 120 W | 30 | 1,200 | 钢锭×3 + 铁锭（有序 `S/SSS/I`） |
| 钨钢钻头 `tungsten_drill` | ×1.8 | 240 W | 60 | 4,000 | 钢钻头 + 钨钢锭×3（无序） |
| 超导钻头 `superconductor_drill` | ×3.0 | 480 W | 60 | 10,000 | 钨钢钻头 + 钨钢锭×2 + 超导线×2 + 塑料×2（无序）+ **时运 III** |

  - 每挖一块耗 1 耐久（硬度 ≥ 20 的硬块耗 3），耐久归零钻头消失；可**翻新**（无序：旧钻头 + 材料 → 满耐久新钻头：钢=钢锭×2；钨钢=钨钢锭×2；超导=钨钢锭×2+超导线×1），也能用铁砧按对应材料修。
  - 石头满供电：钢 0.8 块/秒、钨钢 2.9、超导 9.6。
- **耗能**：每块 `max(50, 硬度×100) EU`（石头 150、深板岩/铁/煤 300、黑曜石 5000）；每 tick `work += 可用功率 × 钻头倍率`，满了挖掉进产出仓（满则暂停）。缓能 20,000 EU。
- 跳过空气 / 液体 / 带方块实体 / 硬度超过上限的方块。
- 机内燃料槽直燃：效率 15%、上限净 5 W（缓冲 < 200 时才烧）。红石暂停。产出槽可被管道抽走。
- 旧存档（28 格槽位 / 垂直半径 RangeZ）自动迁移。

### 新矿物（主世界矿脉，走 configured/placed feature + biome modifier）
| 矿 | 高度 | 矿脉 | 挖掘 | 掉落 |
|---|---|---|---|---|
| 硫矿石 `sulfur_ore` | y −16..64 | size 9 × 10/区块 | 石镐 | 硫磺粉 1~2（+时运，精准掉方块） |
| 硝石矿 `nitrate_ore` | y 0..80 | size 7 × 6/区块 | 石镐 | 硝石粉 1~2（+时运） |
| 钨矿石 `tungsten_ore`（深板岩） | y −64..−16 | size 4 × 3/区块 | 钻石镐 | 粗钨 1~2（+时运） |

- 粗钨 / 钨粉 → 熔炉 → 钨锭；粉碎机 粗钨 → 钨粉 ×2；化工厂 **钢锭 + 钨锭 + 碳粉 → 钨钢锭 ×2**（120 t / 1,200 EU）。

### 爆破采矿 + 遥控起爆器
- 本模组的炸弹（化学炸弹威力 6、C4 威力 10）爆炸时会统计范围内被炸掉的矿石方块，**按矿种补发产物**（铁/铜/金矿→粗矿，煤矿→煤，红石→红石×2，青金石→×2，钻石/绿宝石/远古残骸→×1，下界石英→×2，硫/硝/钨→对应粉/粗钨；前四类 25% 再 +1）。原版 TNT 不触发。
- 化学炸弹扫描半径 3、单次上限 16 份；C4 半径 4、上限 40 份；超出按离爆心最近优先截断。产物落在被炸矿块原位，动作栏提示「爆破采矿：获得 N 份矿物」。
- **遥控起爆器** `remote_detonator`：无序 `铁锭×2 + 铜线 + 红石×2 + 塑料`；右键化学炸弹/C4 绑定（最多 8 个，存物品 CustomData），右键空气/方块引爆 64 格内所有已绑炸弹（引信 15 t）；超距提示跳过；潜行+右键清空。

### 化工厂 / 储罐 / 石油 / 粉碎
- 流体：`石油 crude_oil`、`精炼油 refined_oil`（带桶）；储罐小 8,000 / 中 32,000 / 大 128,000 mB（桶装/取、管道、比较器）。
- 石油湖：主世界地下 `industry:oil_lake`（`minecraft:lake` 特征，rarity 1/40），不改原版岩浆湖。
- 化工厂（3 物品输入 + 1 输出 + 进/出液罐各 4,000 mB，10 W 有线）：

| 配方 | 输入 | 输出 | t / EU |
|---|---|---|---|
| 石油 | 木炭 1 + 煤炭 2 | 石油 1000 mB | 100 / 1000 |
| 精炼 | 石油 1000 mB | 精炼油 1000 mB + 烷烃燃料 1 | 100 / 1000 |
| 化学火药（旧） | 木炭 + 沙子 + 糖 | 化学火药 ×2 | 100 / 600 |
| 化学火药（新） | 硫磺粉 + 硝石粉 + 木炭 | 化学火药 ×3 | 100 / 600 |
| 塑料 | 烷烃燃料 1 + 煤炭 1 | 塑料 ×2 | 100 / 500 |
| 炼钢 | 铁锭 1 + 碳粉 1 | 钢锭 1 | 120 / 1200 |
| 钨钢 | 钢锭 1 + 钨锭 1 + 碳粉 1 | 钨钢锭 ×2 | 120 / 1200 |
| 提纯铁/铜/金 | 对应低纯矿石 2 | 粗铁/粗铜/粗金 1 | 80 / 800 |

- 烷烃燃料：6400 t（4× 煤）；碳粉：1280 t（0.8× 煤）——经 `furnace_fuels` 数据映射注册。
- 粉碎机：小麦→面粉；粗铁/铜/金/钨→对应粉 ×2；煤炭或木炭→碳粉 1；石头/圆石→矿渣 1；深板岩类→矿渣 2。
- 矿渣线：9 矿渣→1 废矿；4 废矿 + 1 矿粉→2 对应低纯矿；低纯矿×2→粗矿（化工厂）。
- 熔炉：铁/铜/金/钨粉→锭；粗钨→钨锭；面包胚→面包。

### 泵
- `pump`：6 W 有线（内缓 100 EU）；内罐 4,000 mB（只收石油/精炼油）；每 10 tick 抽掉相邻的一格油源方块（源块变空气，**油湖会抽干**）→ +1,000 mB，每桶耗 60 EU（config `pumpEuPerBucket`）；每 tick 向相邻储液设备/管道推 200 mB。GUI `pump.png`（液位条/能量条/状态）；比较器按液量。合成：铁锭×4 + 铜锭×2 + 活塞 + 塑料（无序）。

### 自动农机（2×2）
- 结构：**农机核心 ×1**（右键开界面）+ **农机机架 ×3**，同一高度拼成任意 2×2；缺块/形状不对 → 状态「结构不完整」。合成：核心 = 铁锭×4 + 铜锭×2 + 活塞×2 + 红石（无序）；机架 = 铁锭×2 + 玻璃×2（无序，需要 3 个）。
- 农田：核心/机架的 2×2 外沿贴到耕地即接上；在**机器所在层及其上下各一层**找起点（站在田边地面时耕地比机器低一层也能认到），同层做连通搜索（耕地 + 水渠可穿过，包括「一格空气、下方是水」的深水沟），上限 1024 格，每 2 秒重扫一次；界面显示「已连到农田：N 格」。
- 作业：12 W 有线；每 5 tick 做一次操作（60 EU/次）：先收成熟作物（产物进 18 格产出槽，满了停）并用种仓（或产出槽同种种子）补种；没成熟可收就找空耕地播种。种仓 9 格（小麦种子/胡萝卜/土豆/甜菜根）。产出可被管道抽走。

### 物流管道 / 扳手 / 万用表
- 管道每面：无 / 输出（抽相邻容器）/ 输入（送入相邻容器）；扳手右键该面循环切换。每输出面每 tick 最多 4 个物品、200 mB 流体；同一管道连通块内投到最近输入面容器。只搬物品和流体，不输电。
- **管道过滤**：**扳手 Shift+右键**某一面 → 打开该面 9 格过滤界面；槽里放什么就只搬什么（空 = 不过滤）；放「精炼油桶/石油桶」表示该面只过对应液体。
- 扳手右键大型内燃机 = 看结构状态；右键变压器 = 看档位/输出面；Shift+右键管道 = 过滤。
- 万用表右键电线/机器/管道/储罐 = 显示数值（电线显示网络系数、通过上限、容量、存量）。

### 小家电（无线）
面包机（4 W、80 t，面粉→面包胚）；电烤箱（6 W、100 t，烤肉/土豆/海带/面包胚→面包等）；小型粉碎机（5 W、60 t）；电灯（1 W，亮 15）。60 tick 无无线信号则暂停。

### 炸弹
- **化学炸弹**：工作台 = 十字 5 化学火药 + 四角 4 沙子；引信 80 t，威力 6.0。
- **塑胶炸弹**：化学火药×2 + 塑料 → 1；**C4**：塑胶炸弹 + 红石粉 + 纸 → 1；引信 60 t，威力 10.0。
- 自定义 `BombEntity extends PrimedTnt` 重写 `explode()` 参数化威力；渲染复用原版 TNT 渲染器；被爆炸波及会连锁。

### 铁船 / 动力铁船
- 铁船：5 铁锭（U 形）；2 座；速度上限约 0.8× 木船；血量 2 倍。
- 动力铁船：铁船 + 船桨×2 + 小型内燃机 + 拉杆。油箱 2,000 mB；**骑乘时右键**（空手 → 动作栏显示油量；持精炼油桶 → +1,000 mB、油桶变空桶；已满则提示）；满油 + 前进时加速到 2.5× 木船，每 6 tick 耗 1 mB；无油退化为 0.8×。油量用 SynchedEntityData 同步，NBT `OilFuel`；渲染用原版 `BoatRenderer` + 自定义层 `industry:boat/powered_iron_boat`。
- 骑乘右键的实现：客户端在 `InputEvent.InteractionKeyMappingTriggered` 拦下这次使用（不依赖准星射线是否打到脚下的船），发空负载 `industry:boat_refuel` 给服务端，由服务端按手里物品决定加油或报油量（`network/BoatRefuelPayload`、`network/NetworkHandler`）。

### 自动化炼药台（原 auto_brewery，已并入本模组）
- **方块**：`industry:auto_brewery`，创造栏「工业动力」；配方 `IGI / GBG / RDR`（铁锭、金锭、炼药台、红石、钻石）；非整格模型（29 cuboid、15 贴图，正面朝放置者）。
- **玩法**：左 5×5 输入区只收水瓶 + 酿造材料，中间 3 个酿造位 + 进度条 + 烈焰粉槽，右 4×5 成品区；右上角按钮选目标药水族，机器用游戏真实 `PotionBrewing` 数据建图自动规划最短步骤并自动选形态（红石→延长、萤石→强化，材料不够自动降级）；一批最多 3 瓶共享 1 份材料；1 烈焰粉 = 20 步；红石暂停、比较器、破坏掉落全部物品、存档续跑。
- **配置** `[brewing]`：`ticksPerStep=200`、`stepsPerBlazePowder=20`、`preferStrongOverLong=false`、`pauseOnRedstone=true`、`maxBatch=3`。
- **代码**：`com.toolkit.industry.brewery`（`BrewGraph`、`AutoBreweryBlock`、`AutoBreweryBlockEntity`、`AutoBreweryMenu`、`AutoBrewerySelfTest`）+ `client/AutoBreweryScreen`。
- **自检**：`python tools/launch_brewery_selftest.py`（`-Dindustry.brewery.selftest=1`，与 `industry.selftest` 不冲突）。

---

## 二、配置 `config/industry-common.toml`
- `energy`：smallEngineOutput=5, smallEngineEfficiency=0.25, largeUnitPower=10, **largeMaxUnits=64**, largeBaseEfficiency=0.4, creativeOutput=100, chemicalPlantPower=10
- `mining`：maxInput=120（仅兜底，实际上限看钻头）, buffer=20000, energyPerHardness=100, minCostPerBlock=50, internalPower=5, internalEfficiency=0.15, maxRange=50
- `machines`：pumpPower=6, pumpEuPerBucket=60, fuelGeneratorOutput=35, fuelGeneratorEfficiency=0.35, farmMachinePower=12
- `boat`：boatBaseSpeed=0.40, boatTicksPerMb=6
- `brewing`：见上节

## 三、已知偏差 / 验证状态
1. **碳粉配方**：小家电 GUI 只有 1 个输入槽，改为 **煤炭或木炭 1 个 → 碳粉 1 个**（每个损失 20% 热值），不是原定的「木炭+煤炭 → 2 碳粉」。
2. **小型内燃机 GUI**：`tools/gen_data.py` 把贴图从 176×120 扩展到 176×166 加玩家背包；重跑 `gen_assets.py` 会覆盖回去，需再跑一次 `gen_data.py`。
3. **自动验证**（`-Dindustry.selftest=1`，世界内真实 tick，日志 `[IndustrySelfTest] RESULT PASS`）：效率公式 η(1/2/3/5) 与 P(10)=79.92；创造能源→铜线→蓄电器 708 EU（验证入网损耗）；电线六面连接状态；大型内燃机（2 单元）结构/效率 0.6/燃料/→线→蓄电器 2065 EU；变压器链路 →蓄电器 1907 EU；泵抽油 1000 mB 且源块变空气；采矿机装钢钻头 3×3 挖 8 块出 8 圆石；化工厂出石油 1000 mB。
4. **加完「Z 绝对区间 / 开始-停止」后**，`SelfTest` 里补了 `zrange=200..200`、`stopped`、`zrange mined=10` 三组断言，编译通过但**未重跑自检**。
5. **人工实机反馈已确认**：动力铁船骑乘右键加油、采矿机/内燃机/化工厂等界面与文字显示、钻头挖掘、三档变压器与电网、泵、燃油机组、管道过滤、农机识别农田（修复「机器站在田边地面时耕地低一层检测不到」之后）。以下仍建议按验收清单过一遍：自动农机整田收割与补种、爆破采矿与遥控起爆器、石油湖在全新世界的生成、炸弹爆炸、铁船/动力铁船贴图手感、自动化炼药台在合并版上的整机流程。

## 四、手动验收清单（建议）
1. 创造标签「工业动力」全部物品/模型正常。
2. 采矿机：空钻头槽显示「未装钻头」；放钢钻头 → X=1、Y=1、Z 拉成机器层上下 → 贴创造能源挖矿；换钨钢/超导钻头更快；点「停止」停、再点「开始」继续。
3. 变压器：创造能源 → 铜线 → 变压器（正面朝输出侧）→ 铜线 → 蓄电器；万用表看两侧是两张网。
4. 采矿机产出仓 → 管道（Shift+右键设过滤）→ 箱子/粉碎机。
5. 泵丢进油湖接电 → 10 tick 抽 1 桶、源块变空气；接储罐/燃油机组；燃油机组烧精炼油看蓄电器涨电。
6. 2×2 农机贴田：种仓放种子、接 12 W 电 → 播种/收割；拆一块机架显示「结构不完整」。
7. 石头堆里埋矿 + 化学炸弹/C4，用遥控起爆器绑定后走远引爆 → 动作栏「爆破采矿：获得 N 份矿物」。
8. 化工厂：硫磺粉+硝石粉+木炭 → 化学火药×3；钢锭+钨锭+碳粉 → 钨钢锭×2；石油→精炼油+烷烃燃料。
9. 动力铁船：坐上去空手右键看油量；精炼油桶右键加油；跑一段看油量下降、速度变化。


---

## 五、v1.2 / v1.3 更新（物品链 · 精密制造台 · 数字采矿机）

### 物品链
- 玻璃 →（熔炉 200t / 高炉 100t）→ **高纯硅** `high_purity_silicon`
- 高纯硅 + 铁锭 →（无序）→ **电子元件** `electronic_component`
- 电子元件 + 金锭 →（精密制造台 100t / 800 EU）→ **处理器** `processor`
- 处理器 + 采矿机 →（无序）→ **数字采矿机核心** `digital_mining_machine`

### 精密制造台 `precision_fab_*`（4 宽 × 2 深 × 3 高 = 24 格多方块，正面 = 核心 facing 方向）
- 8 个方块：`precision_fab_controller`（核心，右键开 GUI）、`_port`（能源接口）、`_signal` `_brand` `_window` `_panel` `_service` `_base`（均 4 向朝向，朝向必须对）。
- 结构（核心为原点，dx 沿 facing 逆时针、dz 沿 facing，dy 向上）：
  - dy=+1：dz=0 → signal / brand / panel / panel；dz=-1 → service ×4
  - dy=0 ：dz=0 → **controller** / window / panel / panel；dz=-1 → service ×4
  - dy=-1：dz=0 → base ×4；dz=-1 → base / **port** / base / base
- 供电：只有贴在 `precision_fab_port` 正面（facing 方向、朝外那面）的电线/蓄电器/发电机/变压器才给整机供电；其余 23 格不导电。结构不全 → 状态「结构不完整」，不耗电不加工。
- 界面 `precision_fab.png`（176×166）：4 输入槽 (46,24)(64,24)(46,42)(64,42)、3 输出槽 (116,32)(134,32)(152,32)、能量条 x=20..29 y=24..67、进度箭头 (86,33)、状态行 (8,70)。10 W / 缓存 4000 EU；输入不区分顺序；断电进度保留。
- 配方：工作台 `ICI/GRG/ICI`（I 铁、C 电子元件、G 玻璃、R 红石块）→ 核心；`ICI/CRC/ICI`（I 铁、C 铜、R 红石块）→ 接口；门板/底座/检修板/装载窗/铭牌/信号灯塔各有无序配方；JEI 新增「精密制造台」分类。

### 数字采矿机 `digital_mining_*`（3×3×3 = 27 格多方块，核心正面 = facing）
- 4 个方块：`digital_mining_machine`（核心，中层正面中央，4 向）、`digital_mining_port`（能量接口，底层正中，facing=down）、`digital_mining_panel`（发光面板 ×4：中层左/右/后中 + 顶层正中）、`digital_mining_frame`（机壳 ×21，按上下邻居自动 `layer=bottom/mid/top` 切换外观）。
- 供电：只有贴在能量接口**正下方**（端口面）的电线/蓄电器/发电机才给整机供电。
- 功能 = 原采矿机全部功能（钻头槽 / 燃料槽 / 机内直燃 / X、Y 半径 + Z 绝对高度区间四条滑条 / 开始停止按钮 / 27 格产出仓 / 钻头磨损 / 时运）+ **筛选槽**：槽内放物品后只挖「用当前钻头挖掉后会掉落该物品」的方块（按掉落物匹配；空槽或筛选关 = 全部挖）；换筛选/钻头会重置扫描游标。UI 200×244：筛选槽 (175,100)，标签 (172,89)。缓存 8000 EU。
- 机壳/接口/面板/核心自身不会被挖掘（扫描时跳过同模组数字采矿机方块）。
- 配方：核心 = 处理器 + 采矿机；机壳 = 铁锭×2 + 玻璃 → 4；面板 = 玻璃×2 + 铜锭 + 红石 → 4；接口 = `GCG/CRC/GCG`（G 金、C 铜、R 红石块）。

### 备注
- v1.4 `holo_core_*`（全息核心机）目前只有美术资源，没有功能定义/配方/界面，本轮未注册。
- 旧的 `precision_table`（单格精密加工台）资源与 `precision_table.png` 仍保留在资源目录但未注册，由 `precision_fab` 取代。


---

## 六、22:15 修订：精密制造台 / 数字采矿机 改为单方块机器，补工具拓展配方

- **单方块化**：删掉多方块结构与全部外壳方块（`precision_fab_signal/brand/window/panel/service/port/base`、`digital_mining_port/panel/frame` 不再注册、不再有物品与配方）。
  - `precision_fab_controller`（物品名「精密制造台」）= 整台机器：放置 1 个方块即可，右键开 176×166 界面（4 输入 + 3 输出 + 能量条 + 进度箭头 + 状态行）；10 W、缓存 4000 EU；**任意面**贴电线/蓄电器/发电机都能供电（直接实现 EnergyEndpoint + 邻接蓄电器取电）。
  - `digital_mining_machine`（物品名「数字采矿机」）= 整台机器：放置 1 个方块即可，右键开 200×244 界面（四条范围滑条 + 钻头/燃料/筛选槽 + 开始/停止按钮 + 27 格产出仓）；**任意面**接电即可；功能与原采矿机一致 + 筛选槽（只挖「用当前钻头挖掉后会掉落该物品」的方块）。缓存 8000 EU。
  - 合成：精密制造台 = `ICI/GRG/ICI`（I 铁锭、C 电子元件、G 玻璃、R 红石块）；数字采矿机 = 处理器 + 采矿机（无序）。
- **工具拓展 (toolexpansion) 补配方**：`tools/add_toolexpansion_recipes.py` 往 `mods/toolexpansion-1.0.0.jar` 写入 77 条无序配方（原 jar 备份为 `toolexpansion-1.0.0.jar.orig`）：某一档的复合工具 = 该档对应原版单工具拼合，例如
  `木镐斧 = 木镐 + 木斧`、`铜镐尖斧 = 铜镐 + 铜斧 + 铜锄`、`下界合金镐斧铲锄 = 下界合金镐 + 斧 + 铲 + 锄`（档位：wood→木、stone→石、copper→铜、iron→铁、gold→金、diamond→钻石、netherite→下界合金）。
- 更多装备 (moreequipment) 的黑曜石/强化黑曜石四件套与强化黑曜石锭原本就有 9 条配方，未改动。


---

## 六、22:15 修订：精密制造台 / 数字采矿机 改为单方块机器，补工具拓展配方

- **单方块化**：删掉多方块结构与全部外壳方块（`precision_fab_signal/brand/window/panel/service/port/base`、`digital_mining_port/panel/frame` 不再注册、不再有物品与配方）。
  - `precision_fab_controller`（物品名「精密制造台」）= 整台机器：放置 1 个方块即可，右键开 176×166 界面（4 输入 + 3 输出 + 能量条 + 进度箭头 + 状态行）；10 W、缓存 4000 EU；**任意面**贴电线/蓄电器/发电机都能供电（直接实现 EnergyEndpoint + 邻接蓄电器取电）。
  - `digital_mining_machine`（物品名「数字采矿机」）= 整台机器：放置 1 个方块即可，右键开 200×244 界面（四条范围滑条 + 钻头/燃料/筛选槽 + 开始/停止按钮 + 27 格产出仓）；**任意面**接电即可；功能与原采矿机一致 + 筛选槽（只挖「用当前钻头挖掉后会掉落该物品」的方块）。缓存 8000 EU。
  - 合成：精密制造台 = `ICI/GRG/ICI`（I 铁锭、C 电子元件、G 玻璃、R 红石块）；数字采矿机 = 处理器 + 采矿机（无序）。
- **工具拓展 (toolexpansion) 补配方**：`tools/add_toolexpansion_recipes.py` 往 `mods/toolexpansion-1.0.0.jar` 写入 77 条无序配方（原 jar 备份为 `toolexpansion-1.0.0.jar.orig`）：某一档的复合工具 = 该档对应原版单工具拼合，例如
  `木镐斧 = 木镐 + 木斧`、`铜镐尖斧 = 铜镐 + 铜斧 + 铜锄`、`下界合金镐斧铲锄 = 下界合金镐 + 斧 + 铲 + 锄`（档位：wood→木、stone→石、copper→铜、iron→铁、gold→金、diamond→钻石、netherite→下界合金）。
- 更多装备 (moreequipment) 的黑曜石/强化黑曜石四件套与强化黑曜石锭原本就有 9 条配方，未改动。


---

## 七、22:24 修订：单个物品 → 摆出来是一整台大机器，挖掉任意一块掉回 1 个机器物品

- 物品仍是单个：创造标签里的 **精密制造台**（`precision_fab_controller`）与 **数字采矿机**（`digital_mining_machine`）。
- 右键地面放置：`item/MachinePlacerItem` 一次**生成整台多方块**（精密制造台 24 格 / 数字采矿机 27 格），消耗 1 个物品；位置按「基底正面那一排」为锚点、机器正面朝玩家；周围需要是空气/可替换方块，否则动作栏提示「空间不足」且不消耗。
- 结构件（precision_fab_signal/brand/window/panel/service/port/base、digital_mining_port/panel/frame）**重新注册**：没有物品、不在创造栏、没有配方、没有战利品表（`noLootTable()`），只作为整机的一部分存在；模型/方块状态由 `tools/gen_struct_blocks.py` 生成。
- 挖掘：`playerWillDestroy` 挂在核心与每种结构件上 —— 挖掉**任意一格**（核心或外壳）→ 由 `block/MachineStructures` 校验整机后把整台结构一并清除，并在被挖的位置掉出 **1 个对应的机器物品**（创造模式不掉；机器内物品照常掉出）。
- 数字采矿机不再会挖自己的结构件（扫描时跳过 4 种数字采矿机方块）。能量改为机器自身任意面接入（EnergyEndpoint），单方块即可。

---

## 八、结构件代理供电与开界面（修复「只有一处能接电、接上电点不开机器」）

- 问题根源：此前只有核心方块实体实现了 `EnergyEndpoint`，数字采矿机的机壳/发光面板/能量接口只是普通方块，**没有方块实体**，根本无法接电；而核心唯一露在外面的正面恰好又是开界面的点击面，电线贴上去后右键点到的是电线，机器点不开。
- 修复：
  - 新增 `block/MachinePartBlockEntity`（注册为 `machine_part` 方块实体类型，覆盖数字采矿机的 `port`/`panel`/`frame` 与精密制造台的 7 种外壳）。它只做代理：`energy/EnergyEndpointProxy.resolveEndpoint()` 解析到所属核心。
  - 所有端点判定统一改走 `energy/EnergyEndpoints.of(be)`：电线网络 `EnergyNetwork`（结算 / 直推 / 直放）、`WireBlock` 六向连接外观、`TransformerBlockEntity` 输出直推、`MultimeterItem` 读数全部支持代理。同一台机器被多根电线/多格同时贴到时按核心端点对象去重，不会重复请求多份功率。
  - **整机任意一格都能接电**：电线 / 蓄电器 / 发电机 / 变压器输出面贴在 27 格（精密制造台 24 格）任何一格的任意一面都有效。蓄电器直贴时核心按整机所有格子的六面相邻去重取电（`EnergyNetwork.pullFromStoragesAround`），同一台蓄电器只取一次、不超过其单 tick 放电功率。
  - **右键任意一格都能打开核心界面**：`MachineStructures.openDigitalMenu / openFabMenu`，机壳、发光面板、能量接口都生效。
  - 旧存档兼容：核心第一次 tick（或被右键时）调用 `MachineStructures.ensureDigitalParts / ensureFabParts`，用 `LevelChunk.getBlockEntity(pos, IMMEDIATE)` 给原本没有方块实体的结构件懒创建代理并绑定核心。
- 已验证：`tools/build.py` 编译打包通过，`tools/launch_test.py` 冒烟启动到声音引擎无报错。

---

## 九、物品名修复 + C4 点燃后不下落

- **物品名显示英文的原因**：这两台机器注册的是 BlockItem，物品名的翻译键是 `item.industry.digital_mining_machine` / `item.industry.precision_fab_controller`，而语言文件里只写了 `block.industry.*` 的键（物品键缺失 → 回退显示英文）。已在 `zh_cn.json` / `en_us.json` 与 `tools/gen_data.py` 的 EXTRA 中补齐两个物品键：数字采矿机 / 精密制造台。
- **C4 点燃后不受重力**：`BombBlock` 新增 `noFall` 字段（`chemical_bomb=false`、`c4_bomb=true`），`BombBlock.prime` 转交给 `BombEntity.setNoFall`；`BombEntity.tick` 在 noFall 时每 tick 清零速度并 `setNoGravity(true)`，下面方块被挖空也停在原地（水流 / 爆炸冲击也不推走）；`NoFall` 已写入实体存档。化学炸弹保持与原版点燃 TNT 一样受重力下落。

---

## 十、物流管道改版：透明玻璃管外观 + 三级速率 + 管内物品可见流动

- **三级管道**（`PipeTier` / `LogisticsPipeBlock(tier)`，共用方块实体类型 `logistics_pipe`）：
  - `logistics_pipe` 物流管道：**1 单位/秒**（配方不变：铁锭×2 + 玻璃 → 4）
  - `high_speed_logistics_pipe` 高速物流管道：**2 单位/秒**（物流管道×2 + 金锭 → 2）
  - `ultra_speed_logistics_pipe` 超高速物流管道：**3 单位/秒**（高速物流管道×2 + 钻石 → 2）
  - 「1 单位」= 1 个物品 或 200 mB 流体；每个输出面各自按秒累加额度（每 tick 加档位速率，满 20 转出 1 单位）。物品名称下方有 tooltip 标出速度与扳手用法。
- **外观**：透明玻璃管（`render_type: translucent`）+ 档位颜色方框法兰（基础银白 / 高速金 / 超高速青蓝）。`blockstates/<id>.json` 改为六面 multipart：中心 6px 玻璃核 + 六个方向各自的玻璃管臂（两端不封口，可透视）+ 端部四根法兰条；六面布尔属性由 `LogisticsPipeBlock.updateShape` 按相邻方块（管道 / 容器 / ItemPort / 流体容器）自动更新。贴图与模型全部由 `tools/gen_pipe_assets.py` 生成。
- **物品流动可见**：物品结算仍是瞬时的；每次搬运成功时，服务端沿「源管道 → 目的地管道」BFS 路径给每节管道写一条 `Visual`（物品、进入面、离开面、起始 tick、时长 = 档位 travelTicks），随方块更新包同步到客户端。客户端 `LogisticsPipeRenderer`（`BlockEntityRenderer<Pipe, PipeRenderState>` 新渲染管线，`ItemModelResolver.updateForTopItem` + `ItemStackRenderState.submit`）在玻璃管里绘制物品：直线管走直线、拐弯过中心折线，带缓慢自转，随 `level.getGameTime()` 连续运动。流体搬运不画物品。
- **旧存档**：已有管道方块读档后六向布尔默认 false，会在最近一次邻居更新时自动补齐管臂；旧贴图 `logistics_pipe.png` 与旧单块模型已删除。
- 其他：`ModItems` 三种管道改用 `item/PipeItem`（带 tooltip）；`gen_data.py` 增加两个新管道配方、战利品表/工具标签、物品/方块/提示语言键；`ClientEvents.registerRenderers` 注册 `LogisticsPipeRenderer`。
- 已验证：`tools/build.py` 通过；`tools/launch_test.py` 资源重载到声音引擎无模型/加载报错（未在游戏内实测外观与动画）。

---

## 十一、管道「从输出端抽」的槽位规则（修正抽错槽位）

- 旧实现：相邻方块是 `ItemPort` 用其 `extractSlots()`；否则只要实现 `Container` 就整箱所有槽都抽/都塞——导致原版熔炉会把输入/燃料也抽走、自动化炼药台和农机核心会把原料/种子抽走。
- 现规则（`LogisticsPipeBlockEntity.extractableSlots / insertableSlots / canInsertInto`）：
  1. **本模组机器（ItemPort）**：抽 = `extractSlots()`（产出槽）；塞 = `insertSlots()`。没有产出槽的机器（小型内燃机 `extractSlots()` 为空）抽不出任何东西。
  2. **原版熔炉类（AbstractFurnaceBlockEntity：熔炉/高炉/烟熏炉）**：只有底面（产出面）能抽产物槽；顶面/侧面视为输入/燃料面，不抽。
  3. **其他原版带面规则的容器（WorldlyContainer：漏斗、投掷器、酿造台等）**：抽 = `getSlotsForFace(面)` ∩ `canTakeItemThroughFace`；塞 = `getSlotsForFace(面)` ∩ `canPlaceItemThroughFace`。
  4. **普通容器（箱子/木桶/潜影盒等）**：没有输入输出之分，整箱可抽、有空位可塞。
- 补声明：`AutoBreweryBlockEntity`（炼药台）实现 `ItemPort`——抽成品槽 26..45，塞原料槽 0..24 + 燃料槽 25；`FarmCoreBlockEntity`（农机核心）实现 `ItemPort`——抽产出槽 9..26，塞种子槽 0..8。
- 注意：管道连接面决定语义——OUT 面要贴在机器的**输出面**（熔炉底面；本模组机器任意面，槽位由机器自身声明），送入口贴在目标容器/机器**输入面**。

---

## 十二、管道交互修正 + 三态外观（无状态红环 / 输出本色环 / 输入收细蓝环）

- **为什么之前「设了没效果」**：模式只能通过扳手右键「被点到的那个面」切换，而真正需要配置的面（贴着机器/箱子的那一面）被邻居方块挡死、根本点不到；能点到的多是朝空气或朝另一根管道的面，设了也没有作用。
- **新交互**：扳手**普通右键**管道 → 打开 `PipeConfigMenu` / `PipeConfigScreen`（176×132）：6 个方向各一行（方向名 + 模式按钮 + 过滤按钮）。
  - 点模式按钮（`clickMenuButton`，id=面序号）轮换该面：无状态 → 输出（从这面抽）→ 输入（送到这面），按钮文字用 红 / 白 / 浅蓝 区分；6 面模式经 `ContainerData` 同步到客户端。
  - 点「过滤」发 `OpenPipeFilterPayload`，服务端打开该面的 9 格过滤白名单（与扳手 Shift+右键同一界面）。
  - 扳手 Shift+右键仍保留：直接打开所点面的过滤。
- **三态外观**（`LogisticsPipeBlock` 新增 6 个 `*_state` 属性 0/1/2，`withConnections` 计算，`LogisticsPipeBlockEntity.syncPipeState()` 在模式变化后刷新方块状态）：面向非管道邻居的面按模式显示——无状态=**红环**；输出=档位本色环（白/金/青）；输入=**管臂逐级收细**（6px→4px）+ 末端**更小的蓝环**（外径 8px、内径 4px，原 10px）；面向另一根管道或未连接的面不显示状态（本色环 / 无管臂）。
- 生成脚本 `tools/gen_pipe_assets.py` 新增 `*_frame_none.png`（红）、`*_frame_in.png`（蓝）、`*_arm_<dir>_none.json`、`*_arm_<dir>_in.json`，blockstate 的 multipart 用 `{d:true, d_state:0/1/2}` 选模型。
- 语言：`container.industry.pipe_config`、`gui.industry.pipe_dir.*`、`gui.industry.pipe_mode.*`、`gui.industry.pipe_filter_btn`；更新工具提示。
- 备注：此次改完时用户自己的游戏正在运行，电脑内存吃紧，未再启动第二个游戏实例做冒烟测试（编译通过、模型 JSON 校验通过）。测试时请重启游戏加载新 jar。

---

## 十三、玩法指导手册（guide_book）+ 大型内燃机「热机单元不得低于进料口」规则

- **新物品 `guide_book` 玩法指导手册**：配方 `书 + 铜锭`（无序）；右键打开 8 页说明书界面（`client/GuideBookScreen`，340×212 羊皮纸面板，上一页/下一页按钮 + 页码，Esc 关闭，`isPauseScreen=false`）。
  页面内容（中英双语，语言键 `guide.industry.pN.title/body`，`\n` 分段自动折行）：1 能量与发电；2 电线/变压器/蓄电器/无线传能；3 大型内燃机（含下方新规则）；4 采矿与加工链；5 数字采矿机与爆破；6 物流管道三级与三色环/配置界面；7 流体/农业/其它设备；8 工具与常见问题排查。
- **大型内燃机新规则**（`PowerOutputBlockEntity.validate`）：BFS 校验时记录热机单元的最低 Y，若存在单元 Y < 进料口 Y（热机单元低于进料口）→ 结构无效（`valid=false`），与用户描述的特性一致；`message.industry.engine_invalid` 提示补上该条件。
- 资源：`tools/gen_guide_assets.py` 生成 `textures/item/guide_book.png`、`models/item/guide_book.json`、`items/guide_book.json`。

---

## 十四、修复：矿物与石油湖完全不生成（biome_modifier 数据路径错误）

- 现象：用户新建世界跑图，解析 4992 个已生成区块（`saves/新的世界 (1)/region`）统计方块调色板：原版铁/煤/钻石矿均有，但 `industry:sulfur_ore` / `nitrate_ore` / `tungsten_ore` / `crude_oil` 全部为 0。
- 根因：`tools/gen_data.py` 把 4 个 biome modifier 写到了 `data/neoforge/biome_modifier/*.json`。资源路径的命名空间是 `data/` 后第一段；写到 `data/neoforge/...` 后资源 ID 是 `neoforge:biome_modifier/xxx.json`，而数据包注册表目录前缀是 `neoforge/biome_modifier`（来自注册表键 `neoforge:biome_modifier`），loader 按 path 前缀匹配不到 → 4 个 modifier 全部没有加载，configured/placed feature 本身正确但没被注入生物群系。
- 修复：改写为 `data/industry/neoforge/biome_modifier/*.json`（与 integrateddynamics 等模组的正确写法一致），删除旧 `data/neoforge/biome_modifier/`。
- 影响：旧世界已生成的区块不会补矿；装新 jar 后**新生成区块**（或新建世界）才有硫/硝/钨矿与石油湖。
- 已重新编译并部署（677,531 字节）；`data/neoforge/data_maps/item/furnace_fuels.json` 经对照 other mods 确认路径正确，无需改动。
