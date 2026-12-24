# 更新日志 · Changelog

本项目遵循"一天一个大版本"的快速迭代节奏，版本号规则 `0.主版本.修订`。

---

## v0.8.0 — 2026-12-24 · 高压冷凝器 + 副武器（追踪火箭 / 电磁网）+ 机兵三兵种 + 火 + 蒸汽联动

**第三升级线 · 高压冷凝器 `brassheart:condenser`（稀有）**
- 配方 `RBR / GSG / RBR`（R 红石、B 黄铜锭、G 铜齿轮、S 蓝宝石），64×64 物品贴图（`tools/gen_textures.py` 新增 `gen_condenser()`）。
- 效果：`up_condenser` 标记；**自然散热 ×1.6**（0.06 → 0.096/tick）、**泄压降温 ×1.35**（1.25 → 1.6875/tick）、**一切产热 ×0.75**（`MechManager.addHeat` 拆出 `addHeatRaw` / 对外 `addHeat`，含副武器）；**解锁副武器**。
- 机甲新外观部件 `up_condenser_boiler`：锅炉背后冷凝散热栅 + 冰绿凝视图窗（发光层 `glow="condense"`）+ 压条 / 托架 / 两条铜回流管。`tools/gen_mech_model.py` 确定性生成：PARTS 17 → 18、cuboid 153 → **159**、`MechModel.java` 299 行、`mech.png` / `mech_glow.png` 重新生成（前 153 盒沿用原随机流，老部件逐字节不变；新盒用独立 `default_rng(20261225)`）；形态图鉴 `17_brassheart_v0.5_机甲形态图鉴.png` 扩为 5 形态。

**副武器系统 `com.brassheart.mech.SecondaryManager`（需 已装冷凝器 + 锚定 + `weaponsReady`）**
- **追踪火箭**（`secondary = 0`，默认）：**X** 切换、**C** 发射；`ROCKET_COST 18` 气压 / `ROCKET_HEAT 8`（冷凝器后 6）/ `ROCKET_COOLDOWN 60` t；`ROCKET_DAMAGE 14`（爆心，`ROCKET_BLAST_RADIUS 3.2` 线性衰减到 40%）、`ROCKET_KNOCKBACK 0.85`、`ROCKET_SPEED 0.95` 格/t、`ROCKET_TURN_RATE 0.22` rad/t、`ROCKET_MAX_TICKS 140`（7 s 自爆）、`ROCKET_TARGET_RANGE 36`、`ROCKET_HIT_RADIUS 1.3`、点燃 `ROCKET_FIRE_SECONDS 4`；`List<Rocket>` 每 tick 推进，**锁定 36 格内最近的 `Monster`**（目标失效后 20 格内重锁）并限速转向追踪；命中 / 近炸 / 撞方块爆炸**只伤 `Monster`**（`playerAttack` 归因）、**不炸方块**；尾迹 SMOKE + FLAME + ELECTRIC_SPARK。
- **电磁网**（`secondary = 1`）：`NET_COST 22` / `NET_HEAT 10`（后 7.5）/ `NET_COOLDOWN 80` t；`NET_RANGE 18`、`NET_RADIUS 4.5`、`NET_DURATION 100` t、`NET_INTERVAL 10` t、`NET_DAMAGE 3`、缓慢 III 30 t（放大器 2）、高亮 Glowing 60 t；射线找落点后再向下 8 格找地面；每 10 t 对网内 `Monster` 伤害 + 缓慢 + 发光，外环电火花 + 每 4 t 内部电弧，到期 CLOUD + BEACON_DEACTIVATE。
- `clearAll()` 在服务器 `ticks == 0` 时清残留；玩家 NBT 新增 `secondary` / `rocket_cd` / `net_cd`，重生清两个冷却、保留 `secondary`（`up_condenser` 同其它升级一样跨会话保留）。
- 提示文案：`msg.brassheart.secondary_locked` / `secondary_switched` / `sec_cd` / `rocket_locked` / `rocket_fire` / `net_fire`。

**发条机兵 · 三兵种（`ClockworkSoldierEntity implements RangedAttackMob`）**
- `TrackedData<Integer> VARIANT`（NBT `Variant`）：**0 发条机兵**（28 HP / 攻 5 / 甲 4 / 速 0.25 / 经验 8，同 v0.7）；**1 发条弩炮机兵**（22 HP / 攻 4 / 甲 2 / 速 0.24 / 经验 10 / 跟随 32 → `ProjectileAttackGoal(1.0, 45, 20F)` 45 t 一发 `ArrowEntity` 4 伤害必暴击 + 蒸汽尾迹，额外掉 1–2 蓝宝石碎片）；**2 发条队长**（60 HP / 攻 8 / 甲 8 / 速 0.27 / 跟随 32 / 击退抗性 0.5 / 经验 20 / 模型 ×1.3，额外必掉 2–4 铜齿轮 + 1 锅炉核心 + 60% 1 蓝宝石，近战命中额外 EXPLOSION 粒子 + 爆炸音）。
- `SoldierMeleeGoal extends MeleeAttackGoal`（排除弩炮）；`BallistaShootGoal extends ProjectileAttackGoal`（仅弩炮）；自然生成（NATURAL / CHUNK_GENERATION 且 NBT 无 Variant）25% 弩炮、10% 队长；`/summon brassheart:clockwork_soldier ~ ~ ~ {Variant:1}` 可指定；`readCustomDataFromNbt` 先设 Variant 属性再 `super`（否则 60 血队长会被 28 上限截断）。
- `getName()` 本地化变体名（发条机兵 / 发条弩炮机兵 / 发条队长）；`renderScale()` 1.0 / 0.94 / 1.3；`ClockworkSoldierRenderer` 按 Variant 换贴图（`clockwork_ballista.png` 青蓝青铜、`clockwork_captain.png` 赤铜绯红，`tools/gen_mob_variants.py` 由原贴图 HSV 换色派生）+ `scale()`。

**火 + 蒸汽联动（`MechManager.startVent`）**
- 泄压爆发时：`le.isOnFire()` 的敌人伤害 3 → **7**（`VENT_FIRE_BONUS_DAMAGE 4`）→ `extinguish()` + 大团 CLOUD / LARGE_SMOKE + 灭火音；玩家周围 `VENT_FIRE_EXTINGUISH_RADIUS 3.5` 内 `AbstractFireBlock` 全部换成空气并出汽；任一发生提示 `msg.brassheart.vent_steam_fire`（带浇灭处数）。

**HUD / 网络 / 其它**
- HUD：有冷凝器时面板高 90 → 102；升级徽标三枚（`◆蓝宝石导管` / `◆加厚装甲` / `◆冷凝器`）；标题后缀 ` · 冷凝型`；副武器行 y+82「副武 追踪火箭 / 副武 电磁网」+「C 发射 · X 切换」；底部条加副武器冷却条（优先级 蓄力 > 脉冲 > 护盾 > 副武器，标签「副武器」）。
- 协议：`ACT_SECONDARY_SWITCH = 9`、`ACT_SECONDARY_FIRE = 10`、`FLAG_CONDENSER = 4`；sync 末尾追加 `int secondary` + `float secondaryCd`。`ClientMech` 新增 `secondary / secondaryCd / hasCondenser() / hasNet()`。
- 客户端：新键位 `KEY_SECONDARY_SWITCH`（X）、`KEY_SECONDARY_FIRE`（C）；`keyDown` 4 → 6；`pressed()` 兼容 `isPressed()` 上升沿 + `wasPressed()` 队列。
- `weaponsReady` 由 `checkWeaponsReady` 改名公开；`handleAction` 接 9 / 10；`tickServer` 起始清残留、扣 `rocket_cd / net_cd`；`tryApplyUpgrade` 加 `"condenser"` 分支；`sendStarterGuide` 追加 `msg.brassheart.guide.6`；`ModItems.CONDENSER` + `UpgradeItem` tooltip 三分支；`ModItemGroups` 收录。`zh_cn` / `en_us` 各 **152** 键；`gradle.properties mod_version=0.8.0`。
- 产物：`brassheart-0.8.0.jar` **557,474 B**，sha256 `eab6744ee9ea28fb5ca7fdae68086ef145dbfe79116019ad0ec3c27cd742960f`，145 条目。

**实机验收（Windows · Minecraft 1.20.1 Fabric · v0.8.0，存档 `新的世界 (1)`，创造 · 空中石台 `x -48..-8 / y125 / z 404..464`）**
- 冷凝器：右键安装 → 标题「Lv.3 完全体机甲 · 冷凝型」+ 三徽标 + 副武行 + 机甲右臂冰绿冷凝槽；提示「【高压冷凝器】/ 升级完成【高压冷凝器】…」。
- X 切换：两向回执正常；重登后 `secondary` 保留（电磁网），`anchored` 重登为 false。
- 电磁网：发射 气压 125 → **107**（−18）、温度 7/100、底部出现「副武器」冷却条并回收；地面蓝白电火花；3 只机兵中招全身红色高亮 + 缓慢；`/kill @e[type=brassheart:clockwork_soldier]` 1 分钟后返回「未找到实体」→ **3 只全部电死**（验证伤害与击杀）；气压回充 107 → 115。
- 追踪火箭：按 H（options 里改绑的发射键）→ 日志 `fire() mech=true cond=true anchored=true sec=0` → 提示「追踪火箭已锁定：发条弩炮机兵」→ 天空火焰尾迹出膛（截图）→ 命中近炸烟团（截图）→ 弩炮机兵着火焚烧（截图）；气压 125 → 111、温度 5/100、冷却条出现并回收至满。
- 三兵种：`/summon ... {Variant:2}` / `{Variant:1}` / `{Variant:0}` 分别显示名称「发条队长 / 发条弩炮机兵 / 发条机兵」；贴图（赤红 / 青蓝 / 黄铜）与体型（队长 ×1.3）在游戏内肉眼可辨（截图 26–28）。
- 火 + 蒸汽：`/setblock ... fire` ×3 + 火中召唤 NoAI 机兵 → 两只机兵着火焚烧（截图 29）；Z 在温度 0 / 4 时提示「锅炉温度正常，无需泄压」（阈值 `heat ≥ 5`）；**联动触发瞬间（7 伤 / 蒸灭 / 灭火 / 文案）本轮未能在实机拍到**——升温到 5 以上再按 Z 的间隙里测试被外部输入打断（见 ROADMAP §16.6 / §16.7），代码路径与常量已核对，下轮补验。
- 未实机验证：弩炮机兵真实射箭（ProjectileAttackGoal → `attack()`）、队长近战数值（8 伤 / 击退抗性 0.5）、自然生成的 25% / 10% 兵种概率。

---

## v0.7.0 — 2026-12-24 · 发条机兵 + 后勤三件套（储气罐 / 添煤器 / 维修工位）+ 优化修复

**新机械怪 · 发条机兵 `brassheart:clockwork_soldier`**
- 主世界夜晚 / 黑暗处自然生成（`BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MONSTER, 10, 1, 2)`；`ON_GROUND` + `MOTION_BLOCKING_NO_LEAVES` + `canSpawnInDark`），另有**发条机兵刷怪蛋**。
- 属性：28 HP、移速 0.25、攻击 5、护甲 4、跟随 28、经验 8；0.8×1.95 碰撞箱、0.45 影子；**51 cuboid** 六部件体素模型（头盔 / 躯干 / 双臂 / 双腿，黄铜盔甲 + 青蓝发光眼与胸核），128×128 贴图（`tools/gen_mob_clockwork.py` 生成）。
- 行为：近战（`MeleeAttackGoal 1.0`）、游荡、看向玩家、被打还手、主动锁定玩家；每 14 tick 烟囱冒 SMOKE（偶带 FLAME）；受击 ELECTRIC_SPARK + 铁砧声，命中 CLOUD + 铁傀儡攻击声，死亡 / 受伤 / 步伐都有金属音效。
- 掉落（`loot_tables/entities/clockwork_soldier.json`）：**铜齿轮 1–2 必掉**；**锅炉核心 ×1（50%）**；**蓝宝石碎片 1–2（40%）**。
- 继承 `HostileEntity`（原版即 `implements Monster`）→ 烟雾弹失明 / 缓慢、蒸汽雷触发、过热喷汽对它同样生效。

**新物品**
- **锅炉核心** `brassheart:boiler_core`（稀有材料，储气罐核心件）。
- **蓝宝石碎片** `brassheart:sapphire_shard`：4 个无序合成 → 1 颗**蓝宝石**（`sapphire_from_shards`）——蓝宝石第一次有了纯生存获取途径（打机兵 → 碎片 → 蓝宝石 → 蓝宝石导管）。
- **发条机兵刷怪蛋** `brassheart:clockwork_soldier_spawn_egg`。

**新方块 · 后勤三件套（共享 `SupplyStationBlock` + `SupplyStationBlockEntity`，`station/` 包）**
- **储气罐** `brassheart:pressure_tank`（容量 **400 气压**）：右键投入煤 +40 / 木炭 +32 / 暗铜燃料块 +120；每 5 tick 给 **6 格内**最近的气压未满机甲 **+2.0 气压**（= 0.4/tick，与背包自动烧煤同速），带 CLOUD 粒子。
- **添煤器** `brassheart:coal_feeder`（容量 **600 燃料**）：右键投料同上；每 5 tick 先把 2.0 燃料烧给 **5 格内**（`±4 / ±2 / ±4`）最近的未满储气罐，没有罐（或满了）→ 直接喂 **6 格内**的机甲锅炉。
- **维修工位** `brassheart:repair_station`（容量 **200 维修点**）：右键投铜锭 +10 点 / 黄铜锭 +15 点；每 10 tick（0.5 s）花 1 点给 **6 格内**最近耐久未满的机体 **+1 耐久**（下机甲后的待机机体、耐久 0 的损毁机体都能修）；ELECTRIC_SPARK 粒子 + 铁傀儡修复音。
- 三站都有比较器输出（`amount / capacity` 0–15）、方块实体 NBT（`Kind` / `Amount`）、破坏自掉（`survives_explosion`）；镐挖掘、硬度 3.5 / 3.0、金属音效；动作栏提示（投料 / 满仓 / 查看储量）。
- 合成：储气罐 `黄铜锭×4 + 锅炉核心`（` B /BGB/ B `）；添煤器 `铜锭 + 黄铜锭×4 + 铜齿轮`（` C /BGB/B B`）；维修工位 `黄铜锭×5 + 铁锭×2 + 铜齿轮`（`B B/IGI/BBB`）。

**优化与修复**
- 火环找落点 `findFireSpot`：上方方块除空气外也接受**可替换植被**（`isAir() || isReplaceable()`）→ 草丛 / 蕨 / 藤蔓里的火点不再被吞。
- 锅炉烧燃料 `burnFuel`：① 主手没有可烧燃料时**也查副手**（`getOffHandStack`）；② 先 `getName().copy()` 再 `decrement`，修复提示里燃料名显示成 `Air` 的文案 bug；新增 `fuelValueOf(ItemStack)` 统一查热值（与后勤站共用 `MechBalance.FUEL_*`）。
- `onJoin`：进入时若耐久 ≤ 0（损毁 / 待修机体），顺手 `clearModifiers()` + 清残留状态效果。
- 新手引导新增第 ⑤ 条：介绍发条机兵与后勤三件套（`msg.brassheart.guide.5`）；中英双语各 129 键。
- `MechBalance` 新增：`STATION_RANGE = 6.0`、`REPAIR_POINT_COPPER = 10`、`REPAIR_POINT_BRASS = 15`。

**实机验收（Windows · Minecraft 1.20.1 Fabric · v0.7.0 jar 505,146 B）**
- 储气罐投煤 → 「储气罐：煤炭 充入 +40 气压（40 / 400）」，`data get` = `40.0f`；锚定打 3 发霰弹后 40 → **19.8**（自动回补机甲）；添煤器投煤 40 → 6 秒后储气罐 **19.8 → 59.8**、添煤器归 **0.0**。
- 维修工位投铜 → 「维修工位：+10 维修点（10 / 200）」；生存模式 `/damage @s 6 minecraft:generic` 后耐久 120/125 → 124/125 → **125/125**，工位剩 `4.0f`。
- 发条机兵：召唤 2 只、近景特写、生存模式下主动贴身攻击（耐久 125 → 115 → 105，每击 −10）；`/kill` 掉铜齿轮，`data get` 核验 `{id:"brassheart:gear", Count: 2b}`。
- 截图 10 张收入 `docs/images/screenshots/13..22_v07_*.jpg`。

---

## v0.6.0 — 2026-12-24 · RK 大炮重做 + 153-cuboid 机甲 + 材质包 3.0.1

**新特性 · RK 大炮（原黄铜脉冲炮重做，锚定后长按 R）**
- 现在它真的是一门「大炮」：炮弹沿视线飞出，**命中方块或落空就在命中点爆炸**——`World.createExplosion(TNT)`，真实**破坏方块**、掉落方块物品、范围伤害与击退；**命中生物**先结算 10→24 直击伤害（导管 ×1.2）再爆炸。
- 爆炸威力随蓄力 `1.0 → 2.3`（`PULSE_BLAST_POWER_MIN/MAX`，实机对 3 格土墙炸出 3×2 大洞）。
- 爆炸后铺出**双环火带**：内圈 `R`、外圈 `R+0.9`，`R = 3.4 → 5.6` 格（`PULSE_FIRE_RING_MIN/MAX`），每圈 30 个采样点（`PULSE_FIRE_RING_POINTS`），沿地表逐点找可点火位置（`findFireSpot ±4 格`；空中/水面退化为下方 ±10 格找地表）。
- **点燃**：火环 `R+1` 格内所有活体 `setOnFireFor(6 秒)`（`PULSE_FIRE_SECONDS`），包括玩家自己（机甲护甲照常结算）。
- 表现：EXPLOSION_EMITTER + 48 FLAME + 26 LARGE_SMOKE + 10 LAVA；`ENTITY_GENERIC_EXPLODE 1.7/0.7` + `ENTITY_BLAZE_SHOOT` + `ITEM_FIRECHARGE_USE`；枪口 FLAME/CLOUD + 轰雷声。
- 提示语改为「RK 大炮命中：%s 伤害 · 爆炸炸方块 + 一圈火环」；按键名「RK 大炮 · 黄铜脉冲炮（长按蓄力，命中爆炸+火环）」。
- 数值不变：耗气 30（导管 25）、升温 +15、冷却 5 s。**蒸汽霰弹炮完全未改动**（4×4.5、20 格、7°、0.5 s）。

**模型 · 97 → 153 cuboid（`tools/gen_mech_model.py` 重新生成 mech.png / mech_glow.png / MechModel.java）**
- 按策划案 4 张机甲概念图补细节：头顶蒸汽哨阀 + 后脑冷却管、腰腹两侧铜框青蓝发光槽、背部两颗外露传动齿轮、前臂两条青蓝发光导管 + 肩甲前铜边、大拳套 7×3.25×7 + 拇指 等（v0.5 起分两批加入）。
- 四形态升级外观预览：`deliverables/previews/17_brassheart_v0.5_机甲形态图鉴.png`；153-box 四视图 `14_brassheart_v0.4_机甲新模型.png`（已按 v0.6 重渲染）。

**配套材质包 NebulaCream 3.0.1（10 张用户参考图）**
- 蒸汽奇幻版：10 树种树叶 64×64（密叶 + 黄铜齿轮环 + 铜线叶脉 + 青蓝晶石 / 橙金火星）；草方块、矮草、高草、蕨、藤蔓、仙人掌、小麦、红/棕蘑菇一并重绘。
- 修「实机树叶灰白」两处根因：① Sodium 内置 `"fabric"` 资源包自带灰白 `*_leaves.png` 且优先级高于用户包 → `options.txt` 中 NebulaCream 必须排在 `fabric` 之后；② 原版树叶贴图靠群系 `tintindex` 染色（沼泽 `foliage_color=#6A7039` 会染成橄榄褐）→ 为 10 种树叶新增无 tint 的 `cube_all` 模型（只换 `models/block/*_leaves.json`，不动 blockstate），显示贴图原色。
- 两版 zip 各 1564 文件：`NebulaCream-3.0.1-SteamFantasyOverworld-mc1.20.1.zip`（1,258,339 B）/ `NebulaCream-3.0.1-RealisticLeaves-mc1.20.1.zip`（1,222,610 B）。
- 未并入：四叶草参考图（原版无对应方块）；Word 中的工具/方块概念图仅作 `docs/images/concept/` 展示。

**文档**
- `docs/images/concept/` 收入策划案 37 张概念图（工具 10、植被 10、方块 10、机甲 4、HUD 3）；`docs/images/screenshots/` 收入 v0.6.0 实机截图 12 张；新增 `docs/ROADMAP.md`（完整开发日志，含踩坑）。

---

## v0.5.0 — 2026-12-24 · 黄铜决斗场 + 新手引导 + HUD 改版 + 手感重调

**新增**
- **黄铜决斗场蓝图** `brassheart:arena_blueprint`（4/组，稀有）：右键以脚下为中心一键生成 **33×33** 决斗场——3 层石砖地基、抛光黑石地板 + 黄铜外圈 + 凿纹内圈 + 中央黄铜纹章 / 十字 / 4 盏地灯、3 格黄铜围墙、四面 3 格宽大门 + 门柱海晶灯、四角 9 格高灯塔、上方 12 格清空。配方：黄铜锭×2 + 纸×2 + 铜齿轮（` B /PGP/ B `）。
- **新手礼包 + 引导**：每存档第一次进入送机甲核心×1、暗铜燃料块×2、铜锭×4，并弹标题「《铜芯》Brassheart」+ 4 条指南；首次上机甲再给 3 条操作提示。NBT 新增 `starter_given`、`guide_mech`。
- **HUD 改版**：顶部型号标题（`初代机甲 · 标准型` / `Lv.2 蓝宝石型` / `Lv.2 重装型` / `Lv.3 完全体机甲`）、右上角 `G / 核心 下机甲`、底部进度条文字标签（蓄力 / 脉冲 / 护盾）、未升级提示。

**改动**
- **下机甲两条路**：G 键之外，手持机甲核心再右键也能退出（`tryToggleMech` → `exitMech`），两者都保留耐久与气压。
- **手感重调（`MechBalance`）**：
  - 蒸汽霰弹炮：弹丸 3→**4**、单发 4→**4.5**、射程 12→**20 格**、散布 6°→**7°**。
  - 脉冲炮：满蓄力 50→**24 tick（1.2 s）**、最短 10→**5 tick（0.25 s）**、冷却 160→**100 tick（5 s）**、伤害 8→**10** / 20→**24**、射程 20→**32** / 40→**64 格**。
  - 液压拳：伤害 7→**9**、射程 3.2→**4.5 格**、击退 1.25→**1.35**、命中盒扩张 0.6→**0.85**。
- **模型**：大拳套 4.5³ → 7×3.25×7 + 拇指；前臂 / 肘环加粗；升级外观件重做（蓝宝石导管四路发光带白热芯线、加厚装甲多块外板）。

---

## v0.4.1 — 2026-12-24 · 高密度机甲模型修复版

**修复**
- 修复 v0.4.0 的机甲"皮肤外露 / 模型缺失 / 贴图错位"：1.20.1 原版 `ModelPart.Cuboid` 的盒式 UV 覆盖面积按「模型单位 × textureScale⁻¹」计算，改为 `cuboid(..., new Dilation(0), 0.25F, 0.25F)` 且 `.uv()` 传 `u/4, v/4`（打包器按 4 对齐），等效 4 texel/单位。
- 582 个面运行时 UV 与生成器数据 100% 一致、图集覆盖率 100%。

**内容（相对 0.3.2）**
- `tools/gen_mech_model.py`（约 800 行）：一份数据三处输出——`mech.png`（1024² 逐面绘制）、`mech_glow.png`（1024² 仅发光像素）、`MechModel.java`（`TexturedModelData.of(data, 1024, 1024)`），另附 numpy 软件光栅化四视图预览。
- 机甲模型升级为 **7 个部件、97 个 cuboid**：头盔 16 / 躯干 13 / 锅炉 18 / 双臂各 13 / 双腿各 12；全部 0.25 单位吸附，货架打包（97 盒占高 332/1024）。
- `MechFeatureRenderer` 追加 `RenderLayer.getEyes(GLOW)` 第二遍加色绘制：眼罩、胸口核心蓝宝石、炉栅、压力表盘、烟囱余烬、小腿指示灯**夜间自发光**。
- `gradle.properties`：`mod_version=0.4.1`。

---

## v0.4.0 — 2026-12-24 · 高密度机甲模型（内部构建，未发布）

- 首次引入 97 cuboid / 1024² 图集 / 发光层方案。
- 因未向 `cuboid()` 传 `textureScale`，实机出现皮肤外露与贴图错位，已被 0.4.1 取代。

---

## v0.3.2 — 2026-12-24 · 烟雾视觉定稿

- 烟雾粒子重做：0.3.0 的 `LARGE_SMOKE` 又小又稀 → 0.3.1 试 `CAMPFIRE_COSY_SMOKE`×3 + `CLOUD`×4 → **0.3.2 定稿：每 tick 8 团 = 6 团 `CAMPFIRE_COSY_SMOKE`（从云底 0~1.4 格冒出、每 tick 上浮 0.07、寿命 80~130t）+ 2 团 `CLOUD` 贴地**，8 秒堆成 4.5 格半径、四五格高的浓烟柱。
- 蒸汽雷爆炸的烟改用 `CAMPFIRE_COSY_SMOKE`×26。

## v0.3.1 — 2026-12-24

- 烟雾粒子第一轮调整（`CAMPFIRE_COSY_SMOKE` + `CLOUD`）。

## v0.3.0 — 2026-12-24 · 陷阱线：蒸汽雷 + 烟雾弹 + 联动

**新增**
- 烟雾弹 `brassheart:smoke_bomb`（16/组）：右键投掷，最远 12 格；半径 4.5 格、8 秒（160 tick）烟幕；烟内每 10 tick 对 `Monster` 施加失明 70t + 缓慢 II 50t。
- 烟雾云 `SmokeCloudState`：世界级 `PersistentState`（`data/brassheart_smoke_clouds.dat`），NBT 计时、不依赖实体。
- 蒸汽雷 `brassheart:steam_mine`（方块 + 方块实体）：1 秒引信武装、2.2 格触发、4.0 格 9 伤（边缘线性衰减 35%）、击退 1.1；**烟内引爆 5.5 格 13 伤**。
- 配方：烟雾弹（火药×2 + 木炭×2 + 齿轮 → 2）、蒸汽雷（黄铜锭×3 + 齿轮 + 火药 → 2）。
- 新增程序化贴图：`gen_steam_mine()`（32×32）、`gen_smoke_bomb()`（64×64）。

**修复**
- 气压耗到 0 后下/上机甲白送 50 气压 → 去掉 `pressure <= 0` 分支，只有解体后 `needs_refill` 才补 50。
- 护盾 HUD 倒计时条不收缩 → `sync` 追加 `shieldFrac`，HUD 显示剩余秒数并按真实比例收缩。
- 蒸汽雷爆炸伤害源不再把受害者当作直接实体。

---

## v0.2.2 — 2026-12-24 · 散热数值修正

- `COOL_NATURAL` 0.25 → **0.06 / tick**（5/s → 1.2/s）；`COOL_OVERHEAT_NATURAL` 0.05 → **0.03 / tick**。
- 原因：0.2.0 实测霰弹 +3 温/发 × 2 发/秒 追不上 5/s 的自然散热，过热与泄压实际永远触发不了。
- 效果：连续扫射约 20 发（≈12 秒）到 100 过热；半蓄力脉冲 +15 温后 1.5 秒内仍 ≥5，Z 可正常触发。

## v0.2.1 — 2026-12-24 · 键位冲突修复

- 泄压 / 护盾默认键由 X / C 改为 **Z / B**（X、C 是原版"读取/保存快捷栏"）。
- 客户端改为 `isPressed()` 上升沿 + `wasPressed()` 双通道检测，键位冲突时也能触发。
- 修复「下机甲再上机甲气压被补到 50」：正常下机甲保留真实气压，仅解体后重新点火补 50。

## v0.2.0 — 2026-12-24 · 护盾 / 喷汽 / 液压拳 / 升级

**新增**
- **蒸汽护盾（B）**：挡下所有弹射物（`IS_PROJECTILE` 或来源 `ProjectileEntity`），8 气压/秒、最长 12 秒，展开期间禁开火。
- **泄压喷汽（Z）**：开阀瞬间 4.5 格蒸汽爆发（3 伤 + 击退 1.15；机动形态自身反推 0.45），随后 1.25 温/tick 降温，最长 5 秒，期间武器锁定。
- **液压拳（机动形态左键）**：3.2 格、7 伤、击退 1.25，耗 6 气压 / 升 2 温 / 1 秒冷却。
- **永久升级**：蓝宝石导管（气压上限 +25、脉冲耗气 30→25、伤害 ×1.2）、加厚黄铜装甲（耐久上限 +25、护甲 +4），右键安装，HUD 显示 ◆ 标签。
- 枪口特效与音效（FLAME/CLOUD/LAVA、END_ROD 光束、闪电/爆炸音效）。
- 锚定姿态渲染：第三人称下双腿外展 roll ±0.34、双臂外张、整体下移 0.10。
- 新增带 ◆ 标签的 HUD 状态行、蓄力条移至面板底部、数值改为「当前/上限」。

**修复 / 改进**
- 第一人称不再绘制自身外甲（避免挡视野）。
- 机甲贴图重画：暗铜/钢灰底 + 黄铜镶边 + 铆钉 + 面板缝，发光眼缝、胸口蓝宝石舷窗、背部炉栅、肩甲圆顶、钢拳套、钢靴。
- 网络/数据：`sync` 追加 `shield`、`flags`、`shieldFrac`；`action` 新增 7=护盾、8=液压拳；玩家 NBT 新增 `shield`、`shield_ticks`、`punch_cd`、`vent`、`up_sapphire`、`up_armor`、`needs_refill`。

---

## v0.1.0 — 2026-12-24 · 首个可玩版本

**工程骨架**
- Fabric 1.20.1（loom 1.10.5、yarn 1.20.1+build.10、loader 0.16.14、fabric-api 0.92.13），包 `com.brassheart`，modid `brassheart`，Java 17。

**内容**
- 物品 5：机甲核心、黄铜锭、铜齿轮、蓝宝石、暗铜燃料块；方块 1：黄铜块（9↔1）；独立创造页签「铜芯 Brassheart」。
- 配方：黄铜锭（铜锭+金粒）、齿轮（黄铜锭×4+铁锭）、机甲核心（黄铜锭×4+红石×4+齿轮）、暗铜燃料块（煤×4+黄铜锭）。
- 玩家变形：右键上机甲、G 下机甲、耐久 ≤0 解体（抗性 II）；
- 状态机：机动 ↔ 锚定（V，锁位置 + 免击退 + 解锁武器）；
- 技能：蒸汽霰弹炮（3×4 伤、5 气压、3 温、0.5 s）、黄铜脉冲炮（8→20 伤、20→40 格、30 气压、15 温、8 s 冷却）；
- 资源：气压 0–100（起步 50）、温度 0–100、耐久 100；燃料自动燃烧（煤 40 / 木炭 32 / 暗铜燃料块 120 @ 0.4/tick）；过热锁武器并自伤 + 周期喷汽；Z 泄压；背伤 ×1.5；维修（铜 +10 / 黄铜 +15）；
- 移动：×0.75 移速、+12 护甲、+1.0 击退抗性、不溺水、1 格自动跨步；
- 网络：`brassheart:action`（C2S）、`brassheart:sync`（S2C）；玩家 NBT 附件 `brassheart:mech`；
- HUD：左上角气压/温度/耐久三条 + 状态行 + 蓄力条；2 个自定义状态效果图标；中英双语本地化；
- 渲染：`MechFeatureRenderer` 外甲层（7 个 part，128×128 贴图）；
- 工具：`tools/gen_textures.py` 程序化生成物品 64×64、方块 32×32、图标 18×18 贴图。

---

## 后续计划（v0.9+）

- 袭击联动：波次里混入发条机兵 / 弩炮机兵 / 队长，掉落更多锅炉核心。
- 轨道滑行五态状态机（评审遗留 ⑧）。
- 锚定后左键对空 / 对无目标也能开火（不再依赖 AttackBlock / AttackEntity 回调）；副武器键位冲突自检（X/C 与原版快捷栏键）。
- 实机补验：弩炮机兵射箭、队长近战、火 + 蒸汽联动触发瞬间、自然生成兵种概率。
- 材质包：四叶草替代物、工具/方块概念图并入可选包。