# 工业动力 · Industrial Toolkit

为 **Minecraft 1.21.11（NeoForge 21.11.48）** 打造的工业科技模组：发电与输电、变压器与蓄电器、大型内燃机、自动采矿机与 3×3×3 数字采矿机、精密制造台、三级玻璃物流管道、化工与硅加工链、C4 爆破、自动农机……所有交互界面中英双语。

> 内置 **玩法指导手册**（`书 + 铜锭` 合成），右键即可翻阅 8 页图文说明，包括每台机器的用法与排查方法。

## 内容一览

### 能量与输电
- **小型内燃机**（5 W / 25%）、**燃油发电机组**（35 W / 35%）、**创造能源**（100 W）
- **大型内燃机**（多方块）：1 个电能出口 + 1 个进料口 + 1~64 个热机单元面相邻连通；理论 10n W，效率 0.8×(1−0.5ⁿ)。
  ⚠ 特性：**热机单元不能低于进料口**，否则电能出口无法识别整机结构。
- **电线四档**：铜 / 金 / 低阻 / 超导（损耗 0.6→1.0，容量 2000→16000 EU，功率 20→480 W，整网按最差一根算，与长度无关）
- **变压器三档**：40 / 80 / 480 W，损耗 5% / 4% / 3%，正面输出、其余面输入
- **蓄电器三级**：10 万 / 50 万 / 250 万 EU
- **无线传能器三档**：8 / 16 / 32 格，效率 30% / 15% / 5%，放在蓄电器正上方取电

### 采矿与加工
- **采矿机**：钢 / 钨钢 / 超导钻头三档，X/Y 半径 + Z 高度区间 + 启停，27 格产出仓
- **3×3×3 数字采矿机**：单物品放置生成整机，额外带「筛选槽」（只挖会掉落指定物品的方块）；27 格任意一格可接电、右键任意格开界面
- **矿石**：硫、硝、钨；粉碎机磨粉；熔炉/高炉炼锭
- **加工链**：高纯硅 → 电子元件 → 处理器；**精密制造台**（单物品生成 24 格整机）
- **化工厂**：化学火药、钨钢等

### 物流与流体
- **物流管道三级**：1 / 2 / 3 单位每秒（1 单位 = 1 个物品 或 200 mB 流体）
- 透明玻璃管外观 + 三态彩色法兰：**红环 = 无状态**、本色环 = 输出（从相邻机器产出槽抽）、**收细蓝环 = 输入**（送进相邻容器）
- **扳手右键管道**打开配置界面逐面设置输出/输入/无状态与 9 格过滤白名单
- 抽取规则：模组机器只抽产出槽、熔炉类只从底面抽产物、普通容器整箱可抽
- 物品在管内的流动全程可见；泵、储罐（小/中/大）、管道搬流体

### 其它
- **爆破采矿**：化学炸弹、C4（点燃后不受重力）、遥控起爆器（最多绑定 8 个）
- **2×2 自动农机**、小家电（面包机 / 电烤箱 / 粉碎机 / 电灯）、自动化炼药台
- **铁船 / 动力铁船**（精炼油驱动）
- 工具：扳手、万用表

## 安装

1. 安装 Minecraft **1.21.11** + **NeoForge 21.11.48**（或更高兼容版本）
2. 将 `industry-1.0.0.jar` 放入 `.minecraft/mods/`
3. 启动游戏即可；没有必需依赖模组

## 快速开始

1. 合成 **玩法指导手册**（书 + 铜锭），右键翻阅
2. 做一台 **小型内燃机** + 几根 **铜线** + **蓄电器** 起步
3. 升级到 **大型内燃机** / **变压器**，再做 **采矿机** 与 **物流管道**

## 链接

- 源码与更新日志：https://github.com/karaokeusuaxnene-wq/industrial-toolkit
- 问题反馈：https://github.com/karaokeusuaxnene-wq/industrial-toolkit/issues

## English

**Industrial Toolkit** is a NeoForge 1.21.11 technology mod: power generation & multi-tier wires/transformers/accumulators, wireless power, large combustion engine multiblock, automatic miners and a 3×3×3 digital mining machine, precision fabrication, tiered glass logistics pipes with visible item flow and per-face configuration, chemistry/silicon processing chains, C4 blasting, auto farming and more. An in-game Guide Book (8 pages, zh/en) is included.
