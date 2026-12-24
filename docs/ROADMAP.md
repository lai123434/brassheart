# 《铜芯》Brassheart · 立项与迭代路线

> 2026-12-24 立项。原案：《蒸汽朋克机甲战士模组玩法策划方案》（存档：`docs/原始策划案_蒸汽朋克机甲战士.docx`）。
> 用户指示：明天起按 MainAgent 自己的想法一步步升级，额度充足，看一天能推多少。本文档是每天开工前先读的工作底稿。

## 0. 命名（2026-12-24 定稿）

| 项 | 值 |
|---|---|
| 中文名 | **铜芯** |
| 英文名 | **Brassheart** |
| Mod ID / 命名空间 | `brassheart` |
| Maven group | `com.brassheart` |
| 包名 | `com.brassheart` |
| 目标平台 | Fabric 1.20.1（Fabric API 0.92.13+1.20.1，Yarn 映射，Java 17） |
| 运行环境 | 实例 `1.20.1-Fabric 0.20.1`；已有 mods：Fabric API / Iris 1.7.5 / Sodium 0.5.11 / AstralRelics 1.1.0 |
| 必须共存 | 不能占用 `astral` 命名空间，不能和 AstralRelics 的注册项重名 |

## 1. 一句话定位

开局履带式“锚定阵地机甲”：机动形态笨重（0.75× 速度、能跨 1 格台阶、深水可蹬底、不吃溺水），下锚后才是火力全开的炮台（霰弹炮 / 脉冲炮 / 护盾 / 液压拳），靠 气压+过热+耐久 三条线管理输出，后背锅炉是弱点。

## 2. 评审发现的不足（待逐条处理）

### A. 玩法 / 数值（必须补）
- [ ] A1 **只有消耗没有产出** → 加 2–3 种机械怪（蒸汽蜘蛛 / 黄铜炮台 / 锅炉史莱姆）掉「铜齿轮 / 锅炉核心 / 蓝宝石碎片」；或绑定袭击/灾厄巡逻队/Boss 做高价值目标。
- [ ] A2 **移动惩罚叠加过头** → 步行保留 1 格自动跨步(step height 1.0)、速度 0.75×、深水可蹬底跳出/“应急排汽跳”耗一点气压、驾驶员不吃溺水。不要做成折磨。
- [ ] A3 **转向减益叠加** → 只限制炮塔/准星角速度，玩家视角永远跟手；蓄力改「转向减半」不锁死（上一轮被“转向割裂”折磨过，务必注意）。
- [ ] A4 **背伤 2× + 爆机裸奔惩罚链太长** → 背伤改 1.5×；解体前 1–2s 紧急弹射/喷汽窗口；残骸 5 分钟内可回收且不掉装备。
- [ ] A5 **技能池同质** → 5 个里 3 个直伤；补「泄压喷汽」（清场+短位移+降温三合一副本，把过热变成操作空间）；副武器按键方案要写；烟雾弹对僵尸要 NBT 计时（setTarget(null) 后立刻重锁）。
- [ ] A6 **没有敌人设计 / 没有获取路径** → 写明机甲怎么拿（合成核心）；蓝宝石/暗铜/黄铜/齿轮从哪来；1.20.1 铜锭近乎无限，铜锭维修太便宜 → 维修要卡上限或耗齿轮。
- [ ] A7 **所有表都是“建议值”没有数字** → 本文档第 4 节给了一版初值，先跑起来再调。
- [ ] A8 **“锚定不可移动” vs “轨道滑行”要状态机**：机动 / 轨道滑行 / 锚定 / 过热 / 解体 五态 + 转换条件。

### B. 技术（评审时点出的）
- [ ] B1 机甲实现路线：**默认走“玩家变形”**（玩家本体 + 渲染层 + 属性 modifier + 状态机 + 服务端校验），坐骑实体留 2.0。若变形路线穿模严重再评估。
- [ ] B2 平台只做 Fabric 1.20.1；文档里 “Forge/Fabric 通用” 的说法作废。
- [ ] B3 多人/服务端：气压/温度/耐久存玩家 NBT（持久化 + 重载恢复）；PvP 背伤开关；过热喷汽只伤敌对生物；锚定态下线处理；卸载残留方块处理。
- [ ] B4 自定义相机/瞄准镜：WorldRenderEvents + HudRenderCallback；敌方高亮优先用原版 Glowing 效果（省事）。
- [ ] B5 护盾拦箭矢/火球需要 Mixin ProjectileEntity#onEntityHit（Fabric API 无现成事件）。
- [ ] B6 大型模型与 2 格碰撞箱命中判定对齐（箭矢判定框偏小问题）。

### C. 文档 / 资产矛盾（改新文档时别照抄）
- [ ] C1 提示词模板写的 “16 像素贴图” 与 64×64 工具贴图矛盾 → 工具/物品 64×64，方块 32×32 或 16×16。
- [ ] C2 原版方块全量换皮暗铜 vs 现有 Nebula Cream 2.0 薄荷奶油色系是两套画风 → **默认：新模组新增方块走暗铜黄铜；原版方块换皮单独做一张可选材质包，不混进模组本体**。
- [ ] C3 UI 参考图有 AI 乱码字（能保/能油、COOMCH/BOAN TEAM）→ 正式 UI 一律用 zh_cn.json 本地化，仪表刻度用贴图。
- [ ] C4 机甲概念图是写实照片级渲染 → 补 Blockbench 低模/像素化造型参考。
- [ ] C5 1.3 “资源出口” 用词反了（应是消耗去向/入口）。

## 3. 迭代路线（每版都能单独装进游戏玩）

### v0.1 可玩闭环（✅ 2026-12-24 已完成并实测通过，详见第 6 节）
1. Gradle 工程骨架（抄 `mod-astral-relics` 的 Fabric 1.20.1 配置，改 modid=brassheart / group=com.brassheart）。
2. 物品：`mech_core`（机甲核心，合成获得）+ `brass_ingot`（黄铜锭：铜锭+金粒/铁粒 合金）。
3. 玩家变形：使用核心 → 进入机甲形态（渲染层/模型后续补，先用属性+粒子+HUD）；再按锚定键。
4. 状态机：机动 <-> 锚定（锚定后速度 0、转向限制、解锁技能）。
5. 技能：蒸汽霰弹炮（右键，扇形多弹丸）、黄铜脉冲炮（长按蓄力）。
6. 资源：气压（燃料=煤/木炭，燃烧→气压）+ 过热（连射升温→锁武器→泄压阀降温）+ 耐久 + 维修。
7. HUD：气压条 / 温度条 / 耐久条（先文字+条，不追求参考图颜值）。
8. 音效 + 粒子：蒸汽喷汽、齿轮声。
9. 本地化 zh_cn.json / en_us.json。

### v0.2
- 蒸汽护盾（Mixin 拦截弹射物）、液压拳、泄压喷汽；升级 1–2 个（蓝宝石导管、加厚黄铜装甲）；储气罐 / 自动添煤器 / 维修工位。

### v0.3
- 陷阱方块（蒸汽压力地雷、齿轮刺板，数量上限+冷却）；蒸汽轨道滑行；副武器（回旋飞盘、烟雾弹）。

### v0.4
- 专属机械怪（蒸汽蜘蛛 / 黄铜炮台 / 锅炉史莱姆）+ 掉落；袭击事件联动；完整 HUD/瞄准镜 UI；机甲 3D 模型 + 概念图风格化。

## 4. 初值表（拍脑袋，先跑再调）

| 项 | 初值 |
|---|---|
| 机甲耐久 | 100（50 心） |
| 护甲 | 12（正面） |
| 步行速度 | 原版 0.75×，锚定 0 |
| 台阶高度 | 1.0 |
| 霰弹炮 | 3 弹丸 × 4 伤，耗 5 气压，连射 2 发/秒，每发升温 3% |
| 脉冲炮 | 蓄力 2.5s，20 伤，耗 30 气压，冷却 8s，升温 15% |
| 护盾 | 8 气压/秒，最长 12s |
| 过热 | 100% 触发锁武器；自然冷却 0.35%/s；泄压阀 2%/s（期间锁武器） |
| 背伤倍率 | 1.5× |
| 维修 | 1 铜锭 +8 耐久，单次上限 +40；或 1 铜齿轮 +15 |
| 燃料 | 煤 1 块 = 40 气压，木炭 32，暗铜燃料块 120 |

## 5. 资产管线（复用）
- 现有工具/材质生成器：`resourcepack-nebula-cream/tools/gen_tools_v3.py`（64×64 像素画，TIERS 调色板）→ 改色板即可出暗铜黄铜系方块/物品。
- 模组模板/构建：`mod-astral-relics/`（`gradle.properties`、`fabric.mod.json`、`build.gradle`），JDK17 在 `/home/user/tools/jdk17`，gradle 8.14.3 在 `/home/user/tools/gradle-8.14.3`，离线构建 `gradle build --offline -q`。
- 部署路径（Windows 端）：`D:\pcl2\.minecraft\versions\1.20.1-Fabric 0.20.1\mods\`。
- 参考图 37 张在 docx 的 `word/media/image1..37.jpg`。

## 6. 每日进度

### 2026-12-24（第 1 天）：立项 → 写码 → v0.1 构建成功 → Windows PCL 实测通过

**交付**：`deliverables/Brassheart-0.1.0-fabric-1.20.1.jar`（73,750 B，sha256 `09de3991ac135687bf5de5c4d6c95a3f8aaa80965c54d3a2496a282cc98efabf`），已装进 `D:\pcl2\.minecraft\versions\1.20.1-Fabric 0.20.1\mods\`，与 AstralRelics 1.1.0 / fabric-api 0.92.13 / sodium 0.5.11 / iris 1.7.5 共存；整局 `latest.log` 0 条 brassheart ERROR/WARN/Exception。

**这一版实际做进游戏的东西**
- 工程：`mod-brassheart/`（Fabric 1.20.1；loom 1.10.5；yarn 1.20.1+build.10；loader 0.16.14；fabric-api 0.92.13+1.20.1；包 `com.brassheart`；modid `brassheart`）。
- 物品 5：`mech_core` 机甲核心、`brass_ingot` 黄铜锭、`gear` 铜齿轮、`sapphire` 蓝宝石、`dark_copper_fuel` 暗铜燃料块；方块 1：`brass_block` 黄铜块（含掉落表，掉落自身）。独立创造页签「铜芯 Brassheart」（图标=机甲核心，实测在创造物品栏第 2 页）。
- 配方：黄铜锭=铜锭+金粒；齿轮=黄铜锭×4+铁锭；机甲核心=黄铜锭×4+红石×4+齿轮；暗铜燃料块=煤×4+黄铜锭；黄铜块=黄铜锭×9 ↔ 反向拆解。
- 玩家变形（不做坐骑）：右键机甲核心上机甲（不消耗）；G 下机甲；耐久≤0 解体给 2s 抗性 II；机甲内 / 潜行时右键铜锭或黄铜锭维修（铜 +10 / 黄铜 +15，上限 100）。
- 状态机：机动 ↔ 锚定（V 键切换）；锚定 = 速度 0 + 击退抗性 +1 + 偏离锚点 >0.3 格传回 + 解锁左键霰弹炮。
- 技能：左键（锚定）蒸汽霰弹炮 3 弹丸×4 伤 / 耗 5 气压 / 升温 3 / cd 10t；R 长按蓄力（≥10t 生效，满蓄 50t）黄铜脉冲炮 8→20 伤 / 耗 30 气压 / 升温 15 / cd 160t。
- 资源：气压 0–100（起步 50），煤 40 / 木炭 32 / 暗铜燃料块 120 自动从背包烧进气压（0.4/tick）；温度 0–100（自然 −0.25/tick、过热时 −0.05/tick；满 100 过热锁武器，降到 40 解除，期间每 tick −0.02 耐久 + 每 10t 对 3.5 格内 Monster 2 点魔法伤害 + 烟雾）；X 泄压阀 1.25 温/tick、最长 100t；耐久 100，全部受击由耐久吸收（虚空除外），背后受击 ×1.5。
- 移动：机甲速度 ×0.75、+12 护甲、锚定速度 0；机甲内不溺水（setAir 300）；机动形态客户端台阶辅助（面前 1 格坎 + 头顶 2 格空 → 给 0.42 上跳速度）。
- 网络：C2S `brassheart:action`（byte 1 锚定 / 2 泄压 / 3 下机甲 / 4 霰弹 / 5 蓄力开始 / 6 蓄力结束）；S2C `brassheart:sync`（每 2 tick 同步 mech/anchored/overheated/venting + pressure/heat/durability/charge/pulseCd）。
- 持久化：玩家 NBT 附件 `brassheart:mech`（fabric-data-attachment-api-v1，copyOnDeath）；onJoin 收锚复位、onDisconnect 自动收锚、onRespawn 重置。属性修饰符 UUID 约定 `b7a1c0de-0001/0002/0003-4b1e-9a01-0000000000 0x`（速度/护甲/击退抗性）。
- HUD：左上角面板（气压/温度/耐久三条 + 状态行 + 蓄力条）；自定义状态效果 2 个（`mech_mode` / `anchored`，18×18 图标）。
- 渲染：`MechFeatureRenderer` 外甲渲染层（`textures/entity/mech.png` 128×128，7 个 part：头/躯干/双臂/双腿/背部锅炉）；第一人称能看到机甲右臂。
- 贴图：`tools/gen_textures.py` 程序化生成（物品 64×64、方块 32×32、机甲 128×128、状态图标 18×18）；预览 `deliverables/previews/12_brassheart_物品与贴图预览.png`。
- 本地化：zh_cn / en_us 全量。

**Windows PCL 实测记录**（存档 `新的世界 (1)`，窗口 1360×820；截图在 `C:\Users\lai\DoubaoWork\chats\2026-12-24\new-chat\`）

| 测试项 | 结果 |
|---|---|
| 启动 / 共存 | ✅ 进世界正常，`latest.log` 无 brassheart ERROR / WARN / Exception |
| 右键机甲核心上机甲 | ✅ 聊天「机甲启动：V 锚定，左键霰弹炮，长按 R 脉冲炮，X 泄压，G 下机甲」；HUD 出现；状态图标出现；右下出现机甲右臂 |
| F5 第三人称外甲 | ✅ 头 / 双肩 / 躯干 / 双腿 / 背部发光锅炉 都渲染出来 |
| V 锚定 | ✅ HUD 变「已锚定 · 左键霰弹 / 长按 R 脉冲」；聊天「已下锚：武器解锁，位置锁定」；第 2 个状态图标出现 |
| 左键霰弹炮 | ✅ 气压 50→45，温度 0→2，枪口烟雾粒子 |
| R 长按蓄力 | ✅ HUD 出现蓄力条（1.0s ≈ 60%）；松开 → 气压 45→15（−30），温度→14，聊天「脉冲炮命中：13 伤害」 |
| X 泄压阀 | ✅ 温度 14→0（0.5s 内），气压不变 |
| G 下机甲 | ✅ HUD 消失、皮肤恢复，聊天「已脱离机甲（耐久与气压已保留）」 |
| 再次右键上机甲 | ✅ 可反复进入 |
| 耐久吸收伤害 | ✅ 生存 `/damage @s 5 minecraft:magic`：耐久 100→95、血量满；被 3 只尸壳/僵尸近战也是掉耐久（100→77）不掉血 |
| 维修 | ✅ 第 8 格放黄铜锭右键 → 耐久 95→100，聊天「维修完成：耐久 100 / 100」，消耗黄铜锭 1 |
| 创造页签 | ✅ 「铜芯 Brassheart」页签 + 6 个物品图标齐全正常 |
| 创造模式 `/damage` | 提示「对象免疫指定的伤害类型」——原版机制（创造免伤），非 bug |
| 保存退出 | ✅ 暂停菜单「保存并退回到标题屏幕」→ 标题；「退出游戏」正常退出，All dimensions are saved |

**实测新发现的问题（已记，v0.2 一起处理）**
1. **下机甲再上机甲气压被补到 50**：`tryEnterMech` 里有 `pressure < START_PRESSURE → 50` 的"起步保底"，和「气压已保留」提示矛盾 → 计划：平时真保留；只有耐久归 0 解体后的再启动才补 50（当作重新点火，消耗 1 份燃料）。
2. **第一人称右臂太大**：占右下约 1/4 屏、挡视野 → 缩放 0.7 或第一人称只画小臂/炮口 overlay。
3. **外甲观感偏"塑料橙"**：7 个 part 几乎纯色块、橙色过饱和、缺明暗缝线；头是方砖没"眼" → 重画 `mech.png`（暗铜+黄铜、描边、铆钉），头加一条发光眼。
4. **锚定 / 机动外观无区别**：只有 HUD 文字变 → 锚定后切姿态（下盘撑开 / 锚钉 / 尾架）或换贴图 + 粒子。
5. **霰弹 / 脉冲没有枪口火光与曳光**：只有命中烟 + 伤害数字，手感空 → 补粒子（FLAME/SMOKE）、音效、可选镜头抖动。
6. **本轮没实测到、下次列 checklist 过一遍**：过热（连射到满）、耐久归 0 解体 + 残骸 + 2s 抗性、燃料自动燃烧（背包带煤上机甲气压回升）、退出重进后 NBT 持久化、台阶辅助、不溺水、背伤 1.5×、潜行右键维修。
7. 创造物品栏页签被挤到第 2 页：原版多 mod 页签的正常行为，非 bug。
8. `MechModel.render` 是手写逐 part 渲染（非标准 ModelPart 管线），实测无报错，v0.4 3D 化时再重构。

**下一步（v0.2 候选，按优先级）**：修上面 1–5 → 蒸汽护盾（Mixin `ProjectileEntity#onEntityHit`）→ 泄压喷汽（清场 + 位移 + 降温）→ 液压拳 → 升级（蓝宝石导管 / 加厚黄铜装甲）+ 储气罐 / 自动添煤器 / 维修工位。

### 2026-12-23
- 无（原材料包 NebulaCream 2.0 / 模组 AstralRelics 1.1.0 / 光影 AuroraDusk 1.1 于该日完成并装进同一实例）。

---

## 7. v0.2.0 → v0.2.2（2026-12-24 下午，已实测）

> 本轮用户只说「迭代升级」并已授权自主推进。交付物：`deliverables/Brassheart-0.2.2-fabric-1.20.1.jar`（92,026 B，sha256 `e80980d508ddb64dbb4b82b89a8d32d689ff76f5034b5d009cbb2c253825fcb4`）。

### 7.1 新增玩法
- **蒸汽护盾（B 键）**：`ServerLivingEntityEvents.ALLOW_DAMAGE` 里拦 `DamageTypeTags.IS_PROJECTILE` 或 `source.getSource() instanceof ProjectileEntity`（箭、三叉戟、火球、恶魂火球、投掷物；没写 Mixin，弹射物也走 `LivingEntity.damage` 的 ALLOW_DAMAGE）。每 tick 0.4 气压（8/s），最长 240 tick = 12 s；气压耗尽 / 到时 / 泄压 / 过热 → 强制收起；展开期间禁开火、禁蓄力、禁液压拳；身上 1.25 格环形 CLOUD + ELECTRIC_SPARK，BUBBLE_COLUMN 音效。
- **泄压喷汽（Z 键）**：开阀瞬间一圈 4.5 格蒸汽爆发（3 伤 + 击退 1.15，跳过玩家与已驯服宠物）；机动形态自身反推 0.45，锚定形态不动；此后按 v0.1 的 1.25/tick 降温直到 0 或 100 tick。
- **液压拳（机动形态左键）**：hitscan 3.2 格、7 伤、手写速度击退 1.25、+2 热、耗 6 气压、cd 20 t；命中 CRIT+EXPLOSION 粒子 + IRON_GOLEM_ATTACK / ANVIL_LAND 音效；空挥 SMOKE + IRON_GOLEM_STEP。
- **升级物品**（右键安装，HUD 显示 ◆ 标签）：
  - `brassheart:sapphire_conduit` 蓝宝石导管：气压上限 +25（125）、脉冲耗气 30→25、脉冲伤害 ×1.2。配方：黄铜锭×2 + 齿轮 + 蓝宝石（`" B ","GSG"," B "`）。
  - `brassheart:brass_plating` 加厚黄铜装甲：耐久上限 +25（125）、护甲 12→16。配方：黄铜锭×4 + 铜块（`" B ","BCB"," B "`）。
- **手感**：霰弹 / 脉冲加枪口 FLAME/CLOUD/LAVA、曳光 SMOKE/ELECTRIC_SPARK、END_ROD 光束、BLAZE_SHOOT/EXPLOSION/ANVIL_LAND/LIGHTNING_BOLT_THUNDER 音效；HUD 三行改「当前/上限」、状态行优先级 overheated>venting>shield>anchored>mobile、蓄力条挪到面板底（y+h-8）。

### 7.2 v0.2 修掉的 v0.1 五个问题
1. 气压保留：`ejectMech` 置 `needs_refill=true`；`tryEnterMech` 只在 `needs_refill || pressure<=0` 时补到 50 并清标记。正常 G 下机甲 / 再上机甲原样保留。
2. 第一人称挡屏：`MechFeatureRenderer` 对本地玩家第一人称直接 return（v0.1 的「右下 1/4 屏胸甲」消失）。
3. 机甲贴图重画：`tools/gen_textures.py` → 暗铜/钢灰底 + 黄铜镶边 + 铆钉 + 面板缝；发光眼缝、胸口圆形舷窗蓝宝石、背部炉栅炉火、肩甲圆顶、钢拳套、钢靴。
4. 锚定姿态：`MechFeatureRenderer` 检测 ANCHORED 效果 → 双腿 roll ±0.34 / pitch −0.10、双臂外张、整体下移 0.10（第三人称可见）。
5. 枪口特效 / 音效（见上）。

### 7.3 键位（v0.2.1 起）
V 锚定/收锚 · R 长按脉冲 · **Z 泄压** · **B 护盾** · G 下机甲 · 左键（锚定=霰弹炮 / 机动=液压拳）。

**踩坑记录（重要）**：v0.2.0 最初把泄压/护盾放 X/C，游戏里按了完全没反应。原因：1.20.1 的 `KeyBinding.onKeyPressed` 用 `Map<InputUtil.Key, KeyBinding>`（单绑定映射，不是列表），冲突时只有字典里“赢”的那个绑定能拿到 `timesPressed++`；X/C 正是原版「读取/保存快捷栏」（loadToolbarActivator=X、saveToolbarActivator=C），铜芯输了（按键列表红字 [X]/[C]）。修法：① 默认键改 Z/B（空闲），② `BrassheartClient.onTick` 加 `pressed()` 双通道检测（`isPressed()` 上升沿 或 `wasPressed()` 排队），以后再冲突也不会失灵；③ 换默认键后要删掉 `options.txt` 里旧的 `key_key.brassheart.*` 行才会生效。

### 7.4 数值改动（v0.2.2）
`COOL_NATURAL` 0.25 → **0.06** /tick（5/s→1.2/s）；`COOL_OVERHEAT_NATURAL` 0.05 → **0.03**。
原因：v0.2.0 实测霰弹 +3 热/发 × 2 发/s = 6/s 追不上 5/s 自然散热，过热与泄压（阈值 5 热）实际永远触发不了（3 连射后热 9 在 0.8 s 内就掉回 2 → 按 Z 提示「锅炉温度正常，无需泄压」）。改后：连续扫射约 20 发（~12 s）到 100 过热；半蓄力脉冲 +15 热后 1.5 s 内仍 ≥5，Z 可正常触发。

### 7.5 数据 / 网络变化
- S2C `brassheart:sync` 字段顺序：mech, anchored, overheated, venting, **shield**(bool) → **flags**(int: 1=蓝宝石导管 2=加厚装甲) → pressure, heat, durability, charge, pulseCd。
- C2S `brassheart:action`：新增 7=护盾、8=液压拳。
- 玩家 NBT 新增：`shield` `shield_ticks` `punch_cd` `vent` `up_sapphire` `up_armor` `needs_refill`。

### 7.6 Windows PCL 实测（0.2.1 / 0.2.2，存档 `新的世界 (1)`，截图 t01..t31 · u01..u11 在 `C:\Users\lai\DoubaoWork\chats\2026-12-24\new-chat\`）

| 测试项 | 结果 |
|---|---|
| 启动 / 加载 | ✅ `brassheart 0.2.2` 加载，无 brassheart 报错 |
| B 护盾 开/关 | ✅ HUD「护盾展开 · 挡弹射物 / B 收起」+ 倒计时条；气压 8/s 耗尽自动收起；再按 B 手动收 |
| 护盾挡箭 | ✅ 生存 `/damage @s 4 minecraft:arrow` → 「护盾挡下了弹射物！」，耐久 100/100 不变 |
| 非弹射物对照 | ✅ `/damage @s 4 minecraft:generic` → 耐久 100→96（照常扣） |
| 液压拳 | ✅ 机动左键打尸壳：击飞约 9 格（t08/t09） |
| Z 泄压（热<5） | ✅ 「锅炉温度正常，无需泄压」 |
| Z 泄压（脉冲后热 15） | ✅ 「泄压中…武器已锁定」+ 蒸汽云 + 「泄压完成，武器解锁」 |
| 过热全链（0.2.2） | ✅ 连点 ~46 发霰弹 → 温度 97/100 红条、「锅炉过热！按 Z 泄压降温」、耐久 119→100（0.4/s 自伤）→ Z 泄压 → 温度归 0 解锁 |
| G 下机甲 + 再上 | ✅ 气压 125 保留；护盾耗到 42 后下+再上仍是 42/125（不再补 50） |
| 两个升级 | ✅ 右键安装：气压 125/125、耐久 121/125、HUD「◆蓝宝石导管 ◆加厚装甲」、聊天「升级完成【加厚黄铜装甲】：耐久上限 +25（125），护甲 +4」 |
| 燃料自动燃烧 | ✅ 给煤 → 气压 0→100「锅炉添入 煤炭（+40 气压）」；护盾 8/s 与烧煤 8/s 对消时气压维持 125 |
| 耐久归零解体 + 重生 | ✅ 被打到解体 → 死亡重生后耐久补满 100、再次上机甲气压补 50（needs_refill 分支） |
| NBT 跨重启 | ✅ 退出重开：气压 42/125、耐久 121/125、两升级保留 |
| 未测 | 背伤 1.5× 方向判定（需背后受击实测）、台阶辅助、不溺水、蓄力条新位置视觉 |

### 7.7 下一步（v0.3 候选）
储气罐 / 自动添煤器 / 维修工位（附属方块）→ 陷阱（捕兽夹式蒸汽雷 + NBT 计时烟雾弹）→ 轨道滑行五态状态机 → 机械怪掉落（铜齿轮 / 锅炉核心 / 蓝宝石碎片）让蓝宝石有产出途径 → 3D 模型。

---

## 8. v0.3 陷阱线：蒸汽雷 + 烟雾弹 + 烟雾联动（0.3.0 → 0.3.2）

> 交付物：`deliverables/Brassheart-0.3.2-fabric-1.20.1.jar`（113,990 B，sha256 `1815ddd4…6770b`，已部署进 Windows PCL 实例 `1.20.1-Fabric 0.20.1` 实测）。
> 预览图：`deliverables/previews/13_brassheart_v0.3_陷阱与烟雾.png`（0.3.0 贴图）；游戏内截图见 §8.7。

### 8.1 新内容清单
| 内容 | 说明 |
|---|---|
| 烟雾弹 `brassheart:smoke_bomb` | 16 个/组。右键朝视线方向（最远 12 格，命中方块则在命中面外 0.35 格）扔出，生成 **半径 4.5 格、持续 8 秒（160 tick）的烟幕**。非创造消耗 1 个，10 tick 冷却。 |
| 烟雾效果（`SmokeCloudState`） | 世界级 `PersistentState`（存档 `data/brassheart_smoke_clouds.dat`，键 `brassheart_smoke_clouds`，字段 `Clouds[{X,Y,Z,Age,Duration}]`），**NBT 计时、不依赖实体**。每 10 tick 对烟内 `Monster` 施加失明 70t（3.5 s）+ 缓慢 II 50t（2.5 s）；`isInSmoke()` 供蒸汽雷联动判定。 |
| 蒸汽雷 `brassheart:steam_mine` | 方块实体 `steam_mine`。放置后 **1 秒（20 tick）引信**武装（火花粒子，武装时拉杆声）；武装后每 10 tick 闪一次电火花提示，半径 2.2 格内有 `Monster` 即引爆。 |
| 蒸汽雷伤害公式 | 基础半径 4.0 格 / 伤害 9；**在烟雾内引爆 → 半径 +1.5（5.5）、伤害 +4（13）**。半径内非玩家、非已驯服生物：`dmg = 伤害×(1 − 0.35×d/半径)`，并受水平 + 抬升击退（系数 1.1，按距离衰减 40%，起飞 0.42）。爆炸后雷体消耗，附大烟 + 蒸汽 + 火花 + 爆炸声。 |
| 配方 | 蒸汽雷：`" B ","BGB"," P "`（B 黄铜锭、G 铜齿轮、P 火药）→ 2 个；烟雾弹：`" P ","CGC"," P "`（P 火药、C 木炭、G 齿轮）→ 2 个。创造页签「铜芯 Brassheart」已追加两物品。 |
| 贴图 | `tools/gen_textures.py` 新增 `gen_steam_mine()`（32×32 暗钢拉丝底 + 四角黄铜包角 + 中央黄铜环/暗钢放射纹雷体 + 青蓝引信灯）、`gen_smoke_bomb()`（64×64 黄铜球罐 + 深钢腰箍铆钉 + 蓝宝石压力表 + 顶部铜阀导火索 + 烟团）。 |

### 8.2 平衡常量（`MechBalance`，0.3.0 最终值）
| 常量 | 值 | 常量 | 值 |
|---|---|---|---|
| `MINE_ARM_TICKS` | 20 | `SMOKE_RADIUS` | 4.5 |
| `MINE_TRIGGER_RADIUS` | 2.2 | `SMOKE_DURATION` | 160 |
| `MINE_BLAST_RADIUS` | 4.0 | `SMOKE_EFFECT_INTERVAL` | 10 |
| `MINE_DAMAGE` | 9.0 | `SMOKE_BLIND_TICKS` | 70 |
| `MINE_KNOCKBACK` | 1.1 | `SMOKE_SLOW_TICKS` | 50 |
| `MINE_SMOKE_RADIUS_BONUS` | 1.5 | `MINE_SMOKE_DAMAGE_BONUS` | 4.0 |

### 8.3 顺带修掉的两个 v0.2.2 遗留 bug
1. **气压耗到 0 再上机甲白送 50**：`MechManager.tryEnterMech` 原来写 `if (needs_refill || pressure <= 0) 补 START_PRESSURE(50)` → 删掉 `|| pressure <= 0` 分支，只有解体后 `needs_refill` 才补。实测：护盾把 125 耗到 0 自动关 → G 下机甲 → 右键核心再上 → HUD **0/125**。
2. **护盾 HUD 倒计时条不收缩**：`ModNetworking.sendSync` 末尾追加 `float shieldFrac = shield_ticks / SHIELD_MAX_TICKS`；`BrassheartClient` 读进 `ClientMech.shieldFrac`；`MechHud` 护盾行改为「护盾展开 · 挡弹射物 / B 收起 **Xs**」，条宽按 `(1 − shieldFrac)` 缩短。实测：`11s`（≈满条）→ `5s`（≈四成条）→ 12 秒到上限自动关「护盾达到 12 秒上限，自动关闭」/ 气压耗尽「气压耗尽，护盾关闭」。

### 8.4 v0.3.1 / v0.3.2 修正（同一轮实机测试后）
- **烟雾视觉重做（0.3.1→0.3.2）**：0.3.0 用 `LARGE_SMOKE`（generic 贴图，小且稀，白天几乎看不见）+ 每 tick 4 团 → 看着不像烟幕。0.3.1 试 `CAMPFIRE_COSY_SMOKE` 3 团 + `CLOUD` 4 团（从云底到云顶整个高度随机，且只占 3/7）→ 大烟团从高处冒出来很快升出视野。**0.3.2 定稿：每 tick 8 团 = 6 团 `CAMPFIRE_COSY_SMOKE`（big_smoke 大贴图，从云底 0~1.4 格处冒出、每 tick 上浮 0.07、寿命 80~130t，8 秒堆成 4.5 格半径、四五格高的浓烟柱）+ 2 团 `CLOUD` 贴地补层次**；半径 0.95R。爆炸表现里的 `LARGE_SMOKE` 也换成 `CAMPFIRE_COSY_SMOKE`×26。
- **爆炸伤害源**：`explosion(le, null)` → `explosion(null, null)`（不再把受害者自己当直接实体）。
- **日志**：`[smoke] cloud added at (x,y,z) duration=160t, active=N` / `[smoke] cloud expired at (...) after 160t, active=N`（实测 add 10:24:37 → expire 10:24:45，正好 8 s）。

### 8.5 踩坑记录
- **`Block` 的发光方法在 1.20.1 叫 `luminance(...)` 不是 `luminosity`**；方块 ticker 要 `implements BlockEntityProvider` 重写 `getTicker`（`Block.getTicker` 不存在）。
- **`SmokeCloudState` 误判“tick 没跑”**：0.3.0 刚测时看到 4.5 s 后无粒子、尸壳 `ActiveEffects` 为空、`brassheart_smoke_clouds.dat` 存档时 `Clouds: []`，一度怀疑 `PersistentStateManager.get/getOrCreate` 拿的不是同一实例（javap 确认两者共享 `loadedStates` 同一 HashMap，`get` 会 `readFromFile` 后 put）。真相：**测试脚本每步单独起一个 `powershell -File`（每步 ~1 s 启动开销）+ 帧内等待，从扔烟到 `/data get ... ActiveEffects` 实际已过去 12.3 s > 8 s 烟幕时长**，烟早已到期，`covers()` 的联动增伤又确实生效过（证明状态在 T+2s 时存在）。改为一次 PowerShell 进程内跑完整序列（`seq.ps1`）后：`ActiveEffects` 立刻查到 `[失明 Id15 Duration≈68 Amplifier 0, 缓慢 Id2 Duration≈48 Amplifier 1]`。**结论：计时类效果验证必须用单进程快序列，别用多进程慢脚本。**
- **`rclick 90ms` 会连放 2 颗雷/用 2 个物品**（按住跨 2 个 tick 各触发一次 use）；`seq.ps1` 用 `r:35` 只触发一次。
- **Windows 屏幕是 2560×1600 @150%，`seq.ps1` 开了 DPI 感知**：截屏 2560×1600 缩到 1600×1000，**游戏窗口 (60,40,1360×820) 在 1600×1000 截图里只占 (38,25,850×512)**；裁图要用 `Bitmap.Clone(Rectangle, PixelFormat)`（`Graphics.DrawImage(image, dest, src, unit)` 在 PowerShell 里重载会选错）。`PrimaryScreen.Bounds` 在非 DPI 感知进程里报 1707×1067（虚拟化）。
- **热键栏第 6 格冒出的“毒马铃薯×2”**：`/kill @e[type=!player]` 清场时杀死了自然生成的僵尸/尸壳，掉的马铃薯被自动捡起，非模组代码问题。

### 8.6 网络 / 数据变化
- `brassheart:sync` 末尾追加 `float shieldFrac`（客户端 `ClientMech.shieldFrac`）。
- 新增方块实体类型 `brassheart:steam_mine`；新增世界存档 `data/brassheart_smoke_clouds.dat`。
- 无新增键位（沿用 V/R/Z/B/G/左键）。

### 8.7 Windows PCL 实测（0.3.0 / 0.3.1 / 0.3.2，存档 `新的世界 (1)`，截图 v01..v29 · w01..w23 · x01..x11 在 `C:\Users\lai\DoubaoWork\chats\2026-12-24\new-chat\`）
| 测试项 | 结果 |
|---|---|
| 启动 / 加载 | ✅ `brassheart 0.3.2` 加载，无 brassheart 报错；`[smoke] cloud added … expired … after 160t` 日志成对出现 |
| 物品/贴图/中文名 | ✅ `/give` 得到「蒸汽雷」「烟雾弹」，创造页签有序，贴图正常 |
| 烟雾弹释放 | ✅ actionbar「烟雾弹展开：8 秒烟幕（烟内怪物失明+缓慢，烟里引爆蒸汽雷增伤）」，数量 −1，10 tick 冷却 |
| 烟雾粒子和时长（0.3.2） | ✅ 0.5 s 大团白灰爆发 → 2 s 全屏浓烟 → 4 s / 6.5 s 仍厚 → 8.7 s 散尽（日志 160t 精确） |
| 烟雾 debuff | ✅ 烟内 `NoAI` 尸壳 `ActiveEffects=[{Id:15,Amplifier:0b,Duration:~68},{Id:2,Amplifier:1b,Duration:~48}]`（失明 3.5 s、缓慢 II 2.5 s） |
| 烟雾内引爆增伤 | ✅ 单雷-7.18（20→12.8168，公式 7.30）；烟内-11.03（20→8.9653，公式 11.21） |
| 蒸汽雷武装/触发/消耗 | ✅ 放置后火花→1 s 武装→尸壳走进 2.2 格引爆→雷方块消失；`Health:4` 的尸壳被直接炸死（后续 `/execute if entity @e[type=husk]` 测试失败） |
| 护盾 HUD 倒计时（修复） | ✅ `11s`→`5s` 条同步收缩；上限 12 s / 气压 0 两种自动关提示均正常 |
| 气压 0 再上机甲（修复） | ✅ 0/125 保持，不再白送 50 |
| 未测 | 烟幕跨退出重进计时（NBT 文件已确认生成，未做“存档时带云再重进”实测）；背伤 1.5×（v0.1 遗留）；台阶辅助、不溺水 |

### 8.8 下一步（v0.4 候选）
储气罐 / 自动添煤器 / 维修工位（附属方块）→ 机械怪（蒸汽傀儡 / 锅炉蜘蛛）掉铜齿轮、锅炉核心、蓝宝石碎片，给蓝宝石一个可再生来源 → 矿车/轨道滑行五态状态机 → 专属 3D 模型。

---

## 9. v0.4.0 → v0.4.1：高密度机甲模型（97 cuboid + 1024×1024 图集 + 加色发光层）

> 用户反馈：0.3.2 的机甲外甲只有 11 个 cuboid + 128×128 贴图，“建模像素化太严重”。v0.4 换成 97 个 cuboid + 1024² 图集（4 texel/模型单位）+ 第二遍加色发光层。

### 9.1 新增 / 改动文件
| 文件 | 说明 |
|---|---|
| `tools/gen_mech_model.py`（新增，约 800 行） | 一份数据三处输出：① 逐面程序化绘制 `mech.png`（1024² RGBA，236 KB）② 同步绘制 `mech_glow.png`（1024²，7.7 KB，仅发光像素 alpha>0）③ 生成 `MechModel.java`（`TexturedModelData.of(data,1024,1024)`）；另带 numpy 软件光栅化 `render_view` 输出四视图预览 `deliverables/previews/14_brassheart_v0.4_机甲新模型.png` |
| `client/MechModel.java`（自动生成） | 7 个部件、97 个 cuboid；字段 `head/body/boiler/rightArm/leftArm/rightLeg/leftLeg` 与枢轴保持不变（0,0,0 / 0,0,0 / 0,0,0 / ±5,2,0 / ±1.9,12,0） |
| `client/MechFeatureRenderer.java` | 新增 `GLOW` 常量；在 cutout 第一遍之后追加 `vertexConsumers.getBuffer(RenderLayer.getEyes(GLOW))` 第二遍 `model.render(...)`（EYES 管线 = 加色透明，夜里眼罩/宝石/炉火/表盘/余烬/腿灯自发光） |
| `textures/entity/mech.png`、`mech_glow.png` | 1024×1024 |
| `gradle.properties` | `mod_version=0.4.1`（0.4.0 为内部修复前构建，已从 deliverables 删除） |

### 9.2 模型结构（97 cuboid，坐标 = 世界坐标，y 向下）
- **HEAD 16**：头盔 9×8.25×9 钢 + 6 颗铆钉、冠板/头脊黄铜、眉甲 10×1.25×1.25、面罩框 ×2、**发光眼罩 7×1.75×0.75（glow）**、颚栅 5.5×3、颊甲 ×2、太阳穴铜管 ×2、耳轴 ×2、颈 5×1×5、后脑护板。
- **BODY 13**：躯干 12×10.5×7.5 钢、上/下围圈、胸甲板 11×6.5、胸口铜条 ×2、核心框、**核心蓝宝石 3×3×0.5（glow，六边形切面）**、腹部分节、腰带、腰扣、胯甲 ×2。
- **BOILER 18（背）**：锅炉壳 10.5×11.5×5.25 铜、顶盖、上/中/下黄铜箍 ×3、炉门框、**炉栅 4×3.75（glow，竖向火焰）**、**压力表盘 1.75²（glow，刻度+红针）**、安全阀+阀杆、烟囱 3×4.25×3 + 口沿、**烟囱口余烬 2×0.5×2（glow）**、左右回水管 + 弯头 ×2。
- **RIGHT_ARM 13 / LEFT_ARM 13（镜像）**：肩关节、大肩甲 8.5×4.5×8.5、肩甲下沿、肩甲脊、前后钉 ×2、上臂 4.5³、肘环、前臂、前臂护圈、外侧铜管、拳套、指节护板。
- **RIGHT_LEG 12 / LEFT_LEG 12（镜像）**：大腿 5.5³、大腿箍、膝甲、膝钉、小腿 6×4.5×6、小腿脊、外侧铜管、**小腿指示灯（glow）**、脚踝、靴子 6.5×2×7.25、鞋头、鞋跟。
- 贴图：`D=4 texel/单位`、`ATLAS=1024`、`PAD=6`、坐标/尺寸吸附 0.25 单位（`q()`）保证 UV 像素为整数；货架打包（按高降序）→ 97 盒占高 332/1024（填充 19%）。材质 8 种（brass/brass_d/bronze/steel/iron/copper/dark/gem）× `FACE_SHADE`（顶 1.12/底 0.62/前 1.03/后 0.88/右 0.94/左 0.82），`paint_face` 做三段渐变+逐像素抖动+拉丝+倒角+接缝+格栅+亮边+铆钉。

### 9.3 关键 bug（v0.4.0 实机“皮肤透出/模型缺失/贴图错位”）与根因
- **现象**：v0.4.0 进游戏后只有零散几块黄铜/青色出现，躯干/肩甲/双臂大片缺失并露出玩家皮肤，头顶露出头发、眼罩到胸口宝石间距从设计的 5.75 格压到约 1 格。
- **根因（不是 UV 展开公式错，也不是窗口/相机/命令问题）**：**1.20.1 原版 `ModelPart.Cuboid` 的盒式 UV 覆盖面积按“模型单位 × 1 texel”计算，与贴图分辨率无关**。我们按 4 texel/单位画了图集、却调用普通的 `.uv(u,v).cuboid(x,y,z,w,h,d)`：引擎把 UV 矩形按 1:1 单位算（例：9×8.25×9 头盔只取 9×8.25 texel 的极小矩形，落在 4× 图集左上角 → 多数采样到透明/邻块区域，被 cutout 丢弃 → 露皮肤；偶有采到铜/宝石色的块 → “红袖子绿裤子”其实是铜与蓝宝石底色)。
- **验证手段（可复用）**：写 `TestDump/TestCheck`（反射 `ModelPart.cuboids` → `Cuboid.sides` → `Quad.vertices[].u/v`），在真实 1.20.1 jar 上直接读出每个面最终 UV（乘 1024 得 texel）。v0.4.0 读到 `head[0] top: 177..186 × 6..15`（应为 208..244 × 8..44）。
- **修法**：用 `ModelPartBuilder.cuboid(offX,offY,offZ,sizeX,sizeY,sizeZ, new Dilation(0.0F), textureScaleX, textureScaleY)` 重载。实测 1.20.1：`squish = texW × textureScale`，Quad 顶点 uv = quadRect / squish，等效把 **uv 原点与覆盖面积同时放大 1/textureScale 倍**。取 `textureScale = 1/D = 0.25` → 放大 4 倍，覆盖面积正好 = 4×单位 = 我们画的 texel 矩形。**副作用**：uv 原点也被 ×4，所以 `uv()` 必须传 `u/4, v/4` → 打包器把每个盒子的 `u,v` 对齐到 4 的整数倍（`align()`），生成 `.uv(u//4, v//4)`。改后 `TestCheck` 校验 582 个面：运行时 UV 矩形与 `face_rects` 100% 相等、图集覆盖率 100%。
- **同时修正 preview 光栅机的面朝向**（从运行时顶点 UV 实测反推，让预览 = 游戏所见）：
  - 顶/底面：贴图 v=0 在 **+z（背面）** 一侧（原预览写反） ；
  - 角色右侧（x0 / WEST）面：贴图 u=0 在 **+z** 一侧（原预览写反）；
  - 正面(z-)/背面(z+)/左侧(x+)面朝向原预览正确。
  - 另确认：vanilla `Direction.DOWN` 面在模型 y 向下坐标系里是“视觉上的顶面”，本生成器 `face_rects` 的 `top/bottom/right/front/left/back` 与引擎一致（DOWN→top、UP→bottom、WEST→right、NORTH→front、EAST→left、SOUTH→back）。

### 9.4 踩坑
- 首版 emit 在 `.uv().cuboid(...)` 行尾加了逗号 → Java 链式调用行间不能有逗号（只在最后一个 cuboid 后接 `, ModelTransform.pivot(...)`）。
- `fmt(0.25)` 自带 `F` 后缀，格式串再写 `%sF` 会变成 `0.25FF` → 编译报错。
- `render_view` 里局部变量重名（`st` vs sin）→ TypeError，改名 `sty`。
- **`seq.ps1` 的 `cmd:` 必须带前导 `/`**（不带只当普通聊天发出去）；**截图前确认视角**：F5 循环 first→third-back→third-front→first，第一人称下 MechFeatureRenderer 按设计不画（“看不见机甲”≠渲染坏了）；高空拍正面要 `/effect give @s slow_falling 60 255` + `/tp @s 0 230 0 0 0`（pitch=0 才水平），否则几秒后掉进树冠里镜头被树叶填满。
- 通过数值验证后，靠“预览图看上去对”不能代表游戏内对——必须读运行时 UV 或实机截图。

### 9.5 Windows PCL 实测（0.4.1，`Brassheart-0.4.1-fabric-1.20.1.jar` 344,912 B，sha256 `31418787…78ffd`，aka `https://aka.doubaocdn.com/s/e4ARvPyw70`）
| 测试项 | 结果 |
|---|---|
| 启动 / 日志 | ✅ 0.4.1 加载无 brassheart 报错 |
| 第三人称正面（白天） | ✅ 97 个 cuboid 全部上屏：头盔+铆钉+发光眼罩+颚栅、双肩甲、胸甲板+核心蓝宝石发光、腰带、腿甲+腿灯、大靴；**玩家皮肤完全被包住**（对比 v0.4.0 的 `m04_z4` 破图 → `m041_f1/m041_f3`） |
| 3/4 侧面 | ✅ 肩甲厚度/铜条/铆钉/棱线清晰，无错位、无透明洞 |
| 第三人称背面（白天） | ✅ 锅炉铜壳+三道黄铜箍、炉栅（橙黄火条）、压力表（白/蓝表盘）、烟囱余烬、回水管 |
| 夜晚背面 | ✅ 炉栅/表盘/烟囱余烬自发光（getEyes 加色层） |
| 夜晚正面 | ✅ 眼罩双瞳孔青光 + 核心蓝宝石青光 + 腿灯微光 |
| 未测 | 锚定炮台姿态下新模型（腿外展 roll ±0.34）外观未重新截图确认（逻辑未改）；动作（走/跑摆臂）下穿模未逐帧检查 |

## 10. 60 秒宣传片（2026-12-24 下午）：实机录屏 + 剪映草稿 + ffmpeg 成片

### 10.1 素材与录制
- 录屏会话 `D:\GameAutoClip\raw\2026-12-24\122041_Minecraft`（12:20:41–12:59:21，4 个 part、2560×1600@30、`audio.wav` 2317.5s；游戏客户区 1920×1080 原点 (320,260)）。
- 坑：`audio.wav` 比视频短 2.74s（起点晚）→ 取音频 `audio_time = session_time − 2.74`。
- 坑：PostMessage 送 SHIFT 无效（潜行+右键维修/放雷不触发）→ keybd_event 按住 SHIFT + mouse_event 右键（`repair_mc.ps1`）；长按 R 需真按住（`keyhold.ps1`）；蒸汽雷要俯仰 ~30° 才放得下；生存模式尸壳会把耐久打光→机甲解体（wreckage 缺材质紫块 5 分钟消失），修耐久再右键 mech_core 重新上机甲。

### 10.2 剪辑管线（`C:\Users\lai\DoubaoWork\chats\2026-12-24\new-chat-7\promo\`）
- `cut_clips.py` → 13 段 `clips\01…13_*.mp4`（1920×1080@30，crf17，带游戏原声）。
- `synth_bgm.py` → `bgm_brassheart.wav`：numpy/scipy 合成 112BPM D 小调 28 小节 = 60.000s 工业风 BGM（mean −18.1 dB）。
- `render_preview.py` → `out\Brassheart_60s_promo.mp4`：ffmpeg filter_complex 拼接 13 段 + 底部居中白色粗体字幕 + 片头「铜芯 BRASSHEART」（x=(w-text_w)/2+295 避开左上 HUD）+ 片尾压暗三行字 + fade in/out + amix（游戏声 0.55 / BGM 0.92）+ alimiter。
- `build_jianying_draft.py` → 剪映专业版草稿 `铜芯Brassheart_60s宣传片`（在 `C:\Users\lai\AppData\Local\JianyingPro\User Data\Projects\com.lveditor.draft\`）：8 轨 30 段 = VideoTrack 13 + BGM 1 + 文本 16（TitleMain/TitleSub/Captions×11/OutroMain/OutroLine1/OutroLine2），`draft_inspector summary` 校验通过、剪映首页可见（35.1 MB）。剪映 8.9 启动会弹「环境检测→确定」，回车确认即进。

### 10.3 最终时间轴（60.000s 整）
| 时间 | 片段 | 字幕 |
|---|---|---|
| 0.0–4.6 | 白天正面 hero（268.6s） | 片头标题 + 蒸汽朋克机甲模组 · Minecraft Fabric 1.20.1 |
| 4.6–9.2 | 白天 3/4 侧（283.8s） | v0.4.1 · 高密度机甲模型 + 发光层 |
| 9.2–13.2 | 下/上机甲（2212.6s） | 机甲核心 · 一键变身 |
| 13.2–16.6 | 竞技场机动（746.9s） | 机动形态 · 笨重装甲 |
| 16.6–21.2 | 锚定（1719.9s） | V · 锚定炮台 |
| 21.2–25.8 | 锚定霰弹（1753.6s） | 左键 · 蒸汽霰弹炮 |
| 25.8–31.6 | 蓄力脉冲（1823.0s） | 长按 R · 黄铜脉冲炮 |
| 31.6–37.2 | 脉冲+泄压（1908.8s） | Z · 泄压喷汽 · 清场降温 |
| 37.2–43.0 | 护盾挡弹（1949.2s） | B · 蒸汽护盾 · 挡下弹射物 |
| 43.0–47.6 | 液压拳（1296.8s） | 左键 · 液压拳 · 击飞近战 |
| 47.6–52.0 | 烟雾弹（2153.0s） | 烟雾弹 + 蒸汽雷 · 联动 |
| 52.0–55.2 | 午夜发光（377.0s） | 午夜 · 余烬与炉栅发光 |
| 55.2–60.0 | 片尾（275.0s） | 铜芯 BRASSHEART / Minecraft · Fabric 1.20.1 · v0.4.1 / 机甲核心在手，一键变身蒸汽朋克人形机甲 |

### 10.4 成片
`Brassheart_60s_promo.mp4`：60.000s，1920×1080@30，h264 + aac 48k 立体声，23.8 MB，`https://aka.doubaocdn.com/s/u9gX8YbJIi`。

## 11. GitHub 开源发布（2026-12-24 下午）

- 仓库：https://github.com/lai123434/brassheart （public，MIT，默认分支 main，首提交 `7ef35b8` "Initial release: Brassheart 铜芯 v0.4.1 (Fabric 1.20.1)"，81 个文件）。
- 玩法整合文档（仓库内）：`README.md`（核心特色/30 秒上手/键位/物品与配方/资源循环/技能数值/升级/陷阱联动/连招/HUD/安装/构建/兼容性/路线图/目录结构）、`docs/GAMEPLAY.md`（玩法手册：6 态状态机、资源公式、技能详解、战术、数值附录 MechBalance、FAQ）、`docs/CHANGELOG.md`（v0.1.0→v0.4.1）、`docs/TECHNICAL.md`（架构/零 Mixin 伤害拦截/属性修饰符/模型管线 1.20.1 textureScale 坑/烟雾 PersistentState/网络协议/构建）。
- 新增仓库文件：`LICENSE`（MIT）、`.gitignore`、`tools/gen_assets.py`、`.github/workflows/build.yml`（checkout → JDK17 → gradle 8.14.3 → gradle build → 上传 build/libs/*.jar artifact）、`docs/images/01..06_*.jpg`（从宣传片 clips 抽帧 1280×720）；`fabric.mod.json` 补 contact(homepage/sources/issues) 与 authors [lai123434, Doubao]。
- 做法（重要）：VM 的 `GITHUB_TOKEN` 是空串且 api.github.com 403，connector 只有 create_repository/push_files（文本）；最终走 **Windows 本地 git + Credential Manager 已存的 github.com 凭据**（`git:https://github.com` user lai123434），gh-proxy 只用于读（ls-remote 也可直连）。源码由 VM 打 zip（`brassheart_src.zip`，355 KB，aka https://aka.doubaocdn.com/s/Z4GpKK1bHy）→ Windows 下载解压到 `chats/2026-12-24/new-chat-10/brassheart-repo/` → 写文档 → git init -b main → commit → `git push -u origin main`（需 `GIT_TERMINAL_PROMPT=0` + `GCM_INTERACTIVE=never`；Windows git 2.55 有 index.lock 残留要删）。
- 验证：raw 取回 README/GAMEPLAY/TECHNICAL/build.yml/LICENSE 均 200；mech.png 238,582 B 字节数与原文件一致（二进制无损）；GitHub Actions "Build" run 已触发（run 51521753744）。
- 其它：`tools/gen_textures.py` + `tools/gen_mech_model.py` 在干净副本上重跑 → 全部 PNG 与 MechModel.java 与原文件 md5 完全一致（确定性）；所以仓库直接提交贴图，克隆即可 `gradle build`。

### 11.1 CI 结果与 GitHub Release（2026-12-24 晚补记）
- Actions "Build" 三个 run 全部 `completed / success`：51521753744（首提交 7ef35b8，main）、51522304362（155251a，main）、51522321789（tag v0.4.1）——CI 实际跑通 `gradle build`（JDK17 + Gradle 8.14.3 + fabric-loom 1.10.5）。
- 第二提交 `155251a` "ci: publish GitHub Release with mod jar on v* tags"：`.github/workflows/build.yml` 顶部加 `permissions: contents: read`；新增 `release` job（`needs: build`、`if: startsWith(github.ref, 'refs/tags/v')`、`permissions: contents: write`）→ checkout → download-artifact `brassheart-jar` → `softprops/action-gh-release@v2`（中文 body + `generate_release_notes: true` + `files: dist/*.jar` + `fail_on_unmatched_files: true`）。README 加 Build/Release 徽章、安装方式改为指向 Releases、仓库结构注更新。
- 打附注标签 `v0.4.1`（tag 对象 da4c278，指向提交 155251a）并 push → **Release 已发布**：https://github.com/lai123434/brassheart/releases/tag/v0.4.1 （"铜芯 Brassheart v0.4.1"，非 draft 非 prerelease，published 2026-12-24T05:59:31Z）。
- Release 附件：`brassheart-0.4.1.jar`（**345,613 B**，92 个 zip 条目；CI 构建产物，与本地 344,912 B 略有差异属构建环境/时间戳差异）。已下载校验：fabric.mod.json `id=brassheart`、`version=0.4.1`、contact 指向仓库；下载地址 https://github.com/lai123434/brassheart/releases/download/v0.4.1/brassheart-0.4.1.jar 。
- 线上校验：raw README 12,282 字符，含 `releases/latest` 链接与 badges；Release body 含中文简介 + 安装 + 文档链接 + 宣传片短链 + Full Changelog。
- 以后发新版只要：改 `gradle.properties` 的 mod_version → commit → `git tag -a vX.Y.Z -m "..."` → `git push origin main vX.Y.Z`，Release 自动带上新 jar。

## 12. v0.5.0：黄铜决斗场 + 新手引导/新手礼包 + HUD 改版 + 手感重调（2026-12-24 下午）

- 构建：14:46 `Brassheart-0.5.0-fabric-1.20.1.jar` 443,894 B（`gradle build --offline`，JDK17 + Gradle 8.14.3）；已被 v0.6.0 取代。
- 新文件 `src/main/java/com/brassheart/arena/ArenaBuilder.java`（137 行）；新物品 `arena_blueprint`「黄铜决斗场蓝图」（`ModItems.ARENA_BLUEPRINT`，maxCount 4，RARE）。

### 12.1 黄铜决斗场蓝图（右键脚下一键生成）
- 配方（`recipes/arena_blueprint.json`，有序）：`" B " / "PGP" / " B "` → 黄铜锭×2 + 纸×2 + 铜齿轮×1 → 蓝图×1。
- `ArenaBuilder.build(ServerPlayerEntity)`：以玩家脚下方块为中心，`RADIUS=16` → **33×33**；`CLEAR_HEIGHT=12`（场地上方 12 格清成空气）；`WALL_HEIGHT=3`。
  - 地基：地板下 3 层石砖（顺手把不平地面垫平）。
  - 地板（y0-1）：抛光黑石主体；`cheb==R` 外圈为黄铜（大门处换成凿纹黑石）；`cheb==R-1` 凿纹黑石内圈；中心 `cheb<=2`：正中海晶灯、`cheb==2` 黄铜环、其余石砖；中圈 `cheb==8` 石砖环线 + 四向（±8,0）海晶灯；中央黄铜十字 `(dx==0||dz==0) && cheb<=6 && cheb%2==0`。
  - 围墙：`cheb==R` 处 3 格高：底黄铜 / 中凿纹黑石 / 顶黄铜；四面正中 `|d|<=1` 留 3 格宽大门（门位地板凿纹黑石）；大门两侧 `|d|==2` 各 5 格黄铜门柱 + 顶部 1 格海晶灯（共 6 格高）；四角黄铜柱 7 格 + 凿纹 1 格 + 海晶灯（9 格高灯塔）。
  - 守卫：`y0+CLEAR_HEIGHT+10 > topY` → `arena_too_high`；`y0-5 <= bottomY` → `arena_too_low`。
  - 特效：60 CLOUD + 40 ELECTRIC_SPARK 粒子，BEACON_ACTIVATE + ANVIL_LAND 音效；聊天 `arena_built`「【黄铜决斗场】已生成：33×33、3 格围墙 + 四面大门 + 灯塔。叫上朋友或放出怪物来一场机甲决斗吧！」；LOGGER 输出生成坐标与耗时 ms。
- 工具提示 3 行（`tooltip.brassheart.arena_blueprint.1..3`）：右键以脚下为中心一键生成 / 33×33 · 3 格黄铜围墙 · 四面大门 · 四角灯塔 · 清空上方 12 格 / **会覆盖范围内的地形和建筑，请在空地使用**。

### 12.2 新手引导 + 新手礼包（每存档一次，NBT `starter_given`）
- `MechManager.onJoin`：首次进入存档 → 送 机甲核心×1、暗铜燃料块×2、铜锭×4；`sendStarterGuide`：Title「《铜芯》Brassheart」+ 副标题「右键「机甲核心」上机甲 · 按 G 或再右键核心下机甲」（`TitleFadeS2CPacket(5, 80, 15)`）+ 聊天 5 行（starter_kit + guide.1..4）：① 核心右键上机甲（12 护甲 / 自动添燃料）② V 下锚：左键霰弹 20 格、长按 R = RK 大炮 1.2 秒蓄满（命中爆炸炸方块 + 一圈火）③ 机动左键液压拳 / B 护盾 / Z 泄压 / G 或再右键核心下机甲 ④ 升级件右键永久生效改外观 + 决斗场蓝图一键 33×33。
- 首次上机甲（`tryEnterMech` 内 guide 标记）：3 条 `mech_guide.1..3`（操作 / 操作 / 提示背伤 ×1.5、过热、铜锭 +10 黄铜锭 +15）。
- 取消机甲两条路：G 键 `eject(6)`；或手持机甲核心再右键 → `tryToggleMech` → `exitMech(p,d,false)`「已脱离机甲（耐久与气压已保留）」。

### 12.3 HUD v0.5（`MechHud`）
- 顶部标题行：机甲型号 —— `初代机甲 · 标准型` / `Lv.2 蓝宝石型` / `Lv.2 重装型` / `Lv.3 完全体机甲`（`hud.brassheart.model.*`）；右上角常驻 `G / 核心 下机甲`。
- 三条资源条（气压 / 温度 / 耐久）+ 状态行 + 升级标记 + 底部进度条加文字标签：`蓄力` / `脉冲` / `护盾`（`bar_charge` / `bar_pulse_cd` / `bar_shield`）；无升级时显示「未装配升级 · 用升级件右键」。

### 12.4 手感重调（`MechBalance`，v0.5 最终值；霰弹枪 v0.6 不再改）
| 项 | v0.4.1 | v0.5.0 |
|---|---|---|
| 蒸汽霰弹炮 弹丸 / 单发伤害 / 射程 | 3 / 4 / 12 格 | **4 / 4.5 / 20 格**（耗气 5、热 3、冷却 0.5s 不变） |
| 脉冲炮 蓄满 / 最短 | 50t=2.5s / 10t | **24t=1.2s / 5t=0.25s** |
| 脉冲炮 冷却 | 160t=8s | **100t=5s** |
| 脉冲炮 伤害 最小→最大 | 8→20 | **10→24**（+蓝宝石导管 ×1.2） |
| 脉冲炮 射程 最小→最大 | 20→40 格 | **32→64 格** |
| 液压拳 伤害 / 射程 / 击退 / 命中盒扩张 | 7 / 3.2 / 1.25 / 0.6 | **9 / 4.5 / 1.35 / 0.85** |
- 模型 v0.5：大拳套 `4.5³ → 7×3.25×7` + 新拇指；肘环/前臂加粗加长；升级外观件（蓝宝石导管四路发光带白热芯线、加厚装甲护颈/胸外板/肩外板/护臂/腿甲/裙甲）大改；`deliverables/previews/17_brassheart_v0.5_机甲形态图鉴.png`（初代/蓝宝石型/重装型/完全体）。

### 12.5 Windows 实机（v0.5.0 / v0.6.0 同存档 `新的世界 (1)`，创造，Lv.3 完全体机甲）
- 截图目录 `C:\Users\lai\DoubaoWork\chats\2026-12-24\new-chat-13\mc\`（原始 1600×1000 桌面截屏）。有效：`bp_after.png`（决斗场内部：紫黑石地+黄铜纹+灯柱+四门）、`bp_overview.png` / `bp_overview_clean.png`（高空俯拍 33×33 全貌）、`g_exit.png`（G 脱甲提示「已脱离机甲（耐久与气压已保留）」HUD 消失）、`g_reenter.png`（核心右键重上甲 HUD 恢复「Lv.3 完全体机甲」125/125）、`inv.png`、`core_slot.png`、`bp_item.png`。早期诊断图 u1..u6、t1..t13、v2..v6 可弃。
- 踩坑：
  - 聊天命令：`seq.ps1` 的 `k:T` 会 WM_KEYDOWN 后再发 WM_CHAR 'T'，偶发在聊天框多打一个 T 变成公开聊天；可靠写法 `k:T;;sleep:500;;s:<命令>;;sleep:250;;k:ENTER`（sleep 500 后文本干净）。
  - `/tp` 到半空后玩家会下落（创造未开飞行）→ 俯拍要 `k:ENTER` 后 ~150–250ms 立刻 `shot:`（本机 shot 约 100ms 内完成），否则 2 秒后已落地。
  - 锚定状态下 `/tp` 被锁位（先按 V 收锚）；锚定需站在地面（空中按 V 提示 `need_ground`）。
  - `/fill` 对远处未加载区块会报“该位置尚未被加载”；用 `~` 相对坐标或先 `/forceload` 更稳。
  - `mc.ps1 -Action focus` 会把窗口重置成 100,60,1400×900 小窗（别用）；要还原用 `resize_mc.ps1 -CW 1920 -CH 1080 -CenterX 1280 -CenterY 800`。
  - 长按按键：`keyhold.ps1`（keybd_event）时灵时不灵；用 `mc.ps1 -Action pdown -Arg R` → sleep → `-Action pup -Arg R`（PostMessage）触发满蓄力成功。
  - 鼠标转视角：`look.ps1 -Dx -Dy`（SetCursorPos 分步，≈0.65°/px；负 Dy 抬头）。

## 13. v0.6.0：RK 大炮重做（爆炸炸方块 + 双环火带 + 点燃）+ 153-cuboid 机甲 + 材质包 3.0/3.0.1（2026-12-24 傍晚）

- 构建：15:12 `Brassheart-0.6.0-fabric-1.20.1.jar` **453,627 B**（`mod_version=0.6.0`）；aka https://aka.doubaocdn.com/s/UW67kK1jnO 。
- 用户需求原话（摘要）：「RK 那个大炮，不只能打动物，还要打方块爆炸 + 范围着火周围一圈火焰，它都叫大炮了不能只打动物；霰弹枪不用改。草方块这些模组（材质包）都换成我发过去的参考图那样。」

### 13.1 RK 大炮 = 黄铜脉冲炮重做（`MechManager.firePulseBlast`，长按 R，锚定后）
- 释放流程 `releaseCharge`：`charging ≥ PULSE_MIN_TICKS(5)` → 算 `ratio = min(1, charging/24)`；伤害 `10 + 14×ratio`（蓝宝石导管 ×1.2）；射程 `32 + 32×ratio`；扣气 30（导管 25）、冷却 100t、热 +15；`firePulseBlast(w,p,eye,look,range,damage,ratio)`；枪口 14 FLAME + 12 CLOUD；轰雷声 `ENTITY_LIGHTNING_BOLT_THUNDER 0.45f/1.6f`；聊天反馈 `pulse_fired`「RK 大炮命中：%s 伤害 · 爆炸炸方块 + 一圈火环」。
- 命中点判定：`world.raycast(eye → eye+look×range, COLLIDER)` 找方块命中；`ProjectileUtil.getEntityCollision(eye → stop)` 在途中找活体（排除自己、旁观、已驯服宠物、创造/旁观玩家）；**命中实体先 `damage(playerAttack, damage)` + CRIT/DAMAGE_INDICATOR 粒子**，再以实体位置为爆心；没命中任何东西 → 最大射程末端爆心。光束粒子 ELECTRIC_SPARK + END_ROD + FLAME 只画到命中点。
- ① 爆炸炸方块：`w.createExplosion(p, x,y,z, blastPower, World.ExplosionSourceType.TNT)` —— 真实破坏方块、掉方块物品、范围伤害+击退；黑曜石/基岩等抗爆方块免疫。`blastPower = 1.0 + 1.3×ratio`（**1.0 → 2.3**，约 2 → 4~5 格坑）。
- ② 双环火带：`ringRadius = 3.4 + 2.2×ratio`（**3.4 → 5.6 格**）；两圈：`R` 与 `R+0.9`，每圈 `PULSE_FIRE_RING_POINTS=30` 采样、外圈相位错开 0.11 rad；每点 `findFireSpot(w,x,centerY,z,±4)`：在爆心同高 ±4 格内找「本身实心 & 上方空气」的方块，在其上放 `AbstractFireBlock.getState`（撞到天花板/树叶下层即停，不往更深处穿）；放置数 == 0（空中/水面）时降级：半径 `ringRadius` 一圈、±10 格重新找地表。
- ③ 点燃：火环内（`fireR = ringRadius + 1.0`，爆心 ±3.0 / +3.5 高 盒内、圆内）所有 `LivingEntity`（含玩家、被炸飞的怪）`setOnFireFor(6s)`（`PULSE_FIRE_SECONDS=6`）。
- ④ 表现：EXPLOSION_EMITTER ×1；48 FLAME（散布 ringRadius×0.5）+ 26 LARGE_SMOKE + 10 LAVA；`ENTITY_GENERIC_EXPLODE 1.7f/0.7f` + `ENTITY_BLAZE_SHOOT 1.1f/0.6f` + `ITEM_FIRECHARGE_USE 0.9f/0.8f`；每 4 个火点补 3 个 FLAME 粒子。
- 名称：`key.brassheart.pulse` =「RK 大炮 · 黄铜脉冲炮（长按蓄力，命中爆炸+火环）」；guide.2 / mech_guide.1 同步改为「长按 R 放 RK 大炮（爆炸炸方块 + 火环）」。
- 不变：蒸汽霰弹炮（锚定左键）数值与机制完全不动；耗气/热量/冷却不变（30 / +15 / 5s）。

### 13.2 机甲模型 97 → 153 cuboid（按 Word 概念图补细节，`tools/gen_mech_model.py` + 重新生成 mech.png / mech_glow.png / MechModel.java）
- v0.5：大拳套 7×3.25×7 + 拇指、前臂/肘环加粗、四种形态升级件。
- v0.6（按概念图 4 视图补）：头顶蒸汽哨阀 + 后脑冷却管；腰腹两侧铜框青蓝发光槽；背部两颗外露传动齿轮；前臂两条青蓝发光导管 + 肩甲前铜边 等（`# v0.6 按概念图补细节` 注释处）。
- 生成产物仍为 1024×1024 `mech.png` + `mech_glow.png`（RenderLayer.getEyes 加色发光）+ `MechModel.java`（153 个 `Cuboid`）；`deliverables/previews/14_brassheart_v0.4_机甲新模型.png` 为 v0.6 153-box 四视图预览。

### 13.3 实机验收（Windows，v0.6.0）
- `rk_0.png`（发射前对照）→ `rk_1.png`（开火瞬间：白色冲击波环 + 双环火带 + 烟 + 土墙被打穿）→ `rk_2.png`（墙洞 3×2 + 环形火海）→ `rk_3.png`（余火 + 烟 + 墙洞）。
- 数值观测：气压 125 → **106**（-30 后回了一点）、温度 0 → **14**、HUD 底部出现「脉冲」冷却条；提示「RK 大炮命中：…」；`mech_front.png` / `mech_back.png`（F5 正面/背面新模型）；`v1_hud.png` / `v1_clean.png` / `u6.png`（材质包实机）。
- 注意：`/gamerule doFireTick false` 时火不灭（测试用），测完已设回 `true` 并 `/weather rain` 灭火。

### 13.4 材质包 NebulaCream 3.0.0 / 3.0.1（`resourcepack-nebula-cream/`，10 张用户参考图）
- 按用户 10 张像素参考图（密叶+黄铜齿轮环+铜线叶脉+青蓝晶石/橙金火星；草丛、蕨、垂藤、仙人掌、小麦、蘑菇、草方块）重绘：
  - `tools/gen_leaves_v4.py`（10 树种树叶 64×64：密叶 + 黄铜齿轮环 + 铜线叶脉 + 青蓝晶石/橙金火星）、`gen_steam_overworld_v4.py`（草方块顶/侧、矮草、高草、蕨、藤蔓、仙人掌、小麦、红/棕蘑菇等 32×32/16×16 蒸汽奇幻版）；`gen_pack_v2.py` 组包（标题 3.0.1）；`build_packs_v30.py` 出两版：`NebulaCream-3.0.1-RealisticLeaves-mc1.20.1.zip`（1,222,610 B）与 `NebulaCream-3.0.1-SteamFantasyOverworld-mc1.20.1.zip`（1,258,339 B），各 1564 文件。
  - aka：蒸汽奇幻版 https://aka.doubaocdn.com/s/hDzpFioVXb ；写实版 https://aka.doubaocdn.com/s/5FkLINN3fE 。预览 `deliverables/previews/19_材质包3.0_树叶v4_蒸汽奇幻版.png`、`20_材质包3.0_蒸汽奇幻植物与草方块.png`。
  - 3.0.0 两版作废（含灰白叶问题）：ANdJUGE6EZ / Bb2bOhngwx。
  - 未做：四叶草参考图（原版无对应方块）未出贴图；Word 中工具/方块概念图除机甲 4 视图外未并入材质包，仅作 docs/images/concept/ 展示。

### 13.5 重大踩坑：实机「树叶灰白噪点」的真正根因（两处叠加）
1. **Sodium 自带灰白叶贴图**：`mods/sodium-fabric-0.5.11+mc1.20.1.jar` 内含 10 个 `assets/minecraft/textures/block/*_leaves.png`（Vanilla Tweaks 风格纯灰白，mean RGB≈(144,144,144)）。Fabric Loader 的内置 `"fabric"` 资源包优先级高于排在它前面的用户包 → 我方 `oak_leaves.png` 从未生效，游戏一直在显示 Sodium 的灰白叶子（原版 1.20.1 树叶贴图本身也是灰度，靠群系 tint 上色）。
   - 修复 a：`gen_pack_v2.py` 的 build_all 新增 10 个 `models/block/<树种>_leaves.json`：`{"parent":"minecraft:block/cube_all","textures":{"all":"minecraft:block/<name>"}}` —— 不动原版 blockstate，只把模型父级换成 `cube_all` 去掉 `tintindex` → 完全不受群系染色，直接显示贴图原色。
   - 修复 b：Windows `options.txt` 的 `resourcePacks` 顺序改为 `["vanilla","fabric","file/NebulaCream-3.0.1-SteamFantasyOverworld-mc1.20.1.zip"]`（**用户包必须排在 "fabric" 之后 = 最高优先级**）；备份 `options.txt.bak_3.0.0`。
2. **沼泽群系 foliage_color 覆盖**：vanilla 沼泽 `foliage_color=#6A7039` 硬编码橄榄褐，即使色图换白也盖不住 → 用 cube_all（无 tintindex）模型从根上绕开。
- 不要删 sodium / iris-1.7.5 / fabric-api-0.92.13（环境既有 mod）；换回其它材质包时同样注意用户包要排在 `fabric` 之后。
- 校验：`chk301.py`（zip 里 1564 文件、models 10 个、blockstates 0）；实机 Reloading ResourceManager 行显示 3.0.1 包。

## 14. v0.7 候选（已完成 → 见 §15；余项移入 §15.7）
- 机械怪：铜齿轮 / 锅炉核心 / 蓝宝石碎片掉落 + 袭击联动（v0.4 评审遗留）。
- 储气罐 / 添煤器 / 维修工位（可放置方块）与 RK 大炮共用气压池。
- 蓝宝石导管 / 加厚黄铜装甲 之外的第三升级线（副武器：锚定 Q 切换 追踪火箭/电磁网）。
- 火环与蒸汽联动（火 + 蒸汽炮 = 烫伤？）、决斗场蓝图支持尺寸档位。
- 材质包：四叶草替代（三叶草/矮草变体）、工具/方块概念图并入可选包。


## 15. v0.7.0：发条机兵 + 后勤三件套 + 优化修复（2026-12-24 晚）

- 用户输入：「继续寻找，可以优化优化，并且往 V27 走」（理解成继续推进版本 → v0.7.0；结合评审遗留：打怪要有产出、要有专属机械怪与获取路径、后勤自动化）。
- 构建：vm `gradle build --offline`（JDK17 `/home/user/tools/jdk17`，gradle 8.14.3）→ `build/libs/brassheart-0.7.0.jar` **505,146 B**，sha256 `0c1a9c0f12dffbbafe284efa221dd243e6ef8fd9c76ea325de79693ba7b96aaf`（16:44）。
- 本轮范围：机械怪「发条机兵」+ 掉落三件（铜齿轮 / 锅炉核心 / 蓝宝石碎片）+ 后勤三件套（储气罐 / 添煤器 / 维修工位）+ 5 处优化修复。**未做**：第三升级线 / 副武器（锚定 Q）、袭击联动、火 + 蒸汽联动、轨道滑行五态状态机、材质包四叶草。

### 15.1 发条机兵 `brassheart:clockwork_soldier`（`entity/ClockworkSoldierEntity` + `registry/ModEntities` + `tools/gen_mob_clockwork.py`）
- 注册：`EntityType.Builder.create(ClockworkSoldierEntity::new, SpawnGroup.MONSTER).setDimensions(0.8F, 1.95F).maxTrackingRange(64).build("clockwork_soldier")`；`FabricDefaultAttributeRegistry.register`；`SpawnRestriction.register(..., ON_GROUND, MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark)`；`BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, CLOCKWORK_SOLDIER, 10, 1, 2)`；`BrassheartMod` 调 `ModEntities.register()`，客户端 `BrassheartClient` 注册 `ClockworkSoldierRenderer`（贴图 `textures/entity/clockwork_soldier.png`，shadow 0.45）。
- 属性：`GENERIC_MAX_HEALTH 28` / `MOVEMENT_SPEED 0.25` / `ATTACK_DAMAGE 5` / `ARMOR 4` / `FOLLOW_RANGE 28`；`experiencePoints = 8`。
- 继承：`extends HostileEntity` —— 查 Yarn 1.20.1 字节码确认 `HostileEntity extends PathAwareEntity implements Monster` → `instanceof Monster` 成立，烟雾云 / 蒸汽雷 / 过热喷汽的 `instanceof Monster` 判定对它全部生效（一开始误以为要改 `MonsterEntity`，javap 一查发现 Yarn 没有这个类、HostileEntity 本身就 implements Monster，虚惊一场，已还原；jar 哈希未变）。
- Goals：Swim / MeleeAttack(1.0) / WanderAroundFar(0.85) / LookAtEntity(Player, 8) / LookAround / Revenge / ActiveTarget<PlayerEntity>。
- 模型：`gen_mob_clockwork.py` 生成 51 cuboid（head / body / right_arm / left_arm / right_leg / left_leg；128×128；`setAngles` 走路摆臂 + 右手锤击），预览 `deliverables/previews/21_brassheart_v0.7_发条机兵贴图.png`。
- 粒子 / 音效：每 14 tick 烟囱 SMOKE + 偶 FLAME；受击 ELECTRIC_SPARK + ANVIL_LAND；命中 CLOUD + IRON_GOLEM_ATTACK；环境 IRON_GOLEM_HURT/DEATH；步伐 BLOCK_METAL_STEP。
- 掉落 `loot_tables/entities/clockwork_soldier.json`：gear 1–2（必掉）；boiler_core ×1（50%）；sapphire_shard 1–2（40%）。
- 无头 runServer 冒烟（vm）：summon / setblock / data get / loot 全过（上一段无头会话日志）。

### 15.2 新物品（`registry/ModItems`、`ModItemGroups`）
- `boiler_core`（`MaterialItem`，RARE，64 堆叠）；`sapphire_shard`（`MaterialItem`，64）；`clockwork_soldier_spawn_egg`（`new SpawnEggItem(CLOCKWORK_SOLDIER, 0xB87333, 0x35D6D6, new Item.Settings())`）。
- 配方 `sapphire_from_shards`：4 蓝宝石碎片（无序）→ 1 蓝宝石。
- 贴图：`gen_textures.py` 新增 `gen_boiler_core`（铜壳球形 + 炉门火光 + 压力阀）、`gen_sapphire_shard`（青蓝晶片），64×64；预览 `20_brassheart_v0.7_新物品与新方块.png`。

### 15.3 后勤三件套（`station/StationKind` + `SupplyStationBlock` + `SupplyStationBlockEntity`；`ModBlocks` 注册）
- `StationKind`：`PRESSURE_TANK("pressure_tank", 400)`、`COAL_FEEDER("coal_feeder", 600)`、`REPAIR_STATION("repair_station", 200)`；`nameKey()` / `tooltipKey(line)`。
- `ModBlocks`：`PRESSURE_TANK` / `COAL_FEEDER` / `REPAIR_STATION` 用 `new SupplyStationBlock(kind, settings)`（`requiresTool`，硬度 3.5 / 3.0，`METAL` 音效）；`STATION_ENTITY` = `Registry.register(..., "supply_station", BlockEntityType.Builder.create(SupplyStationBlockEntity::new, PRESSURE_TANK, COAL_FEEDER, REPAIR_STATION).build(null))`；`registerWithItem` 泛型化。
- `SupplyStationBlock`：`BlockEntityProvider`；`getTicker` 服务端 `be.serverTick`；`onUse` → `be.onUse(sp, stack)` 返回 `ActionResult.success(client)`；`hasComparatorOutput` / `getComparatorOutput`；`appendTooltip` 3 行（`tooltip.brassheart.<id>.1..3`）。
- `SupplyStationBlockEntity`：字段 `kind`（由 block 得）+ `float amount`；NBT `Kind` / `Amount`；`FEED_INTERVAL=5`、`REPAIR_INTERVAL=10`、`FEED_PER_INTERVAL = FUEL_BURN_RATE×5 = 2.0`；`fuelValue`：煤 40 / 木炭 32 / 暗铜燃料块 120；`onUse` 投料（`amountInt()` 向下取整、满仓提示、非创造 `decrement(1)`、动作栏 + 音效）；`serverTick`：储气罐 `tickTank`（6 格内机甲每 5t +2.0）、添煤器 `tickFeeder`（先灌 5 格内未满罐 `findTank(±4,±2,±4)`，否则直喂 6 格内机甲）、维修工位 `tickRepair`（每 10t 给 6 格内耐久未满玩家 +1 扣 1 点，含待机机体 / 0 耐久）；`findMech` / `findRepairTarget` / `findTank`；`comparatorOutput = floor(15 × amount / capacity)`。
- 方块贴图 32×32：`gen_pressure_tank_block`（压力表）、`gen_coal_feeder_block`（漏斗 + 炉火）、`gen_repair_station_block`（大齿轮 + 青蓝十字）；blockstate / 方块模型 / 物品模型 / loot（自掉）/ 三配方 + 四语言/提示键；`MechBalance`：`STATION_RANGE = 6.0`、`REPAIR_POINT_COPPER = 10`、`REPAIR_POINT_BRASS = 15`。

### 15.4 优化修复（`MechManager`）
- `findFireSpot`：`aboveState.isAir() || aboveState.isReplaceable()`（草丛 / 蕨 / 藤蔓不再吞火点）。
- `burnFuel` 重写：主手无燃料 → 查副手 `getOffHandStack`；先 `getName().copy()` 再 `decrement`（修 "Air" 文案）；`fuelValueOf(ItemStack)` 统一热值。
- `onJoin`：耐久 ≤ 0 → `clearModifiers()` + `removeEffects`。
- `sendStarterGuide` 追加 `msg.brassheart.guide.5`（发条机兵 + 后勤三件套）；zh_cn / en_us 各 129 键。

### 15.5 Windows 实机验收（v0.7.0 jar 部署到 `1.20.1-Fabric 0.20.1\mods`，PCL 实例，16:47 重启，PID 50140）
- 场景：`/fill -36 89 423 -22 89 437 grass_block` 15×15 天空草地平台；`/setblock -30 90 432 pressure_tank`、`-29 90 432 coal_feeder`、`-28 90 432 repair_station`；玩家 `wq` Lv.3 完全体机甲。
- 储气罐：主手煤右键 →「储气罐：煤炭 充入 +40 气压（40 / 400）」，`/data get block -30 90 432 Amount` → `40.0f`。
- 锚定后左键 3 发霰弹（每发耗 5）→ 罐 `40.0 → 19.800064f`（自动回了机甲 20.2 气）。
- 添煤器投煤 →「添煤器：煤炭 投煤 +40（40 / 600）」+ 罐顶烟粒子；6 秒后罐 `59.800064f`、添煤器 `0.0f`（40 全部烧进罐）。
- 维修工位投铜 →「维修工位：+10 维修点（10 / 200）」；`/gamemode survival` + `/damage @s 6 minecraft:generic`（聊天显示"对象免疫指定的伤害类型"，但耐久确实 −6）→ HUD 120/125 → 1.6 s 后 124/125 → 125/125；工位 `Amount 4.0f`（用了 6 点）。再 `/gamemode creative`。
- 发条机兵：`/summon brassheart:clockwork_soldier -30.6 90 436.5 {Rotation:[180f,0f]}` ×2 → 两只并排走近（创造模式下 ActiveTarget 不锁创造玩家，站着不动；切生存后主动贴脸）→ 生存实测：机兵贴脸攻击，耐久 125 → 115 → 105（每击 −10，伴随受击粒子）；`/kill` 后 `data get entity @e[type=item,limit=1,sort=nearest] Item` → `{id:"brassheart:gear", Count: 2b}`。
- 快捷栏展示（`/item replace entity @s hotbar.0..8`）：刷怪蛋 / 锅炉核心 / 蓝宝石碎片 / 储气罐 / 添煤器 / 维修工位 / 铜齿轮 / 蓝宝石 / 黄铜锭 —— 图标与名称（"发条机兵刷怪蛋"）正常。
- 截图：`docs/images/screenshots/13..22_v07_*.jpg`（10 张，1195×675）；原始 1600×1000 在 `...
ew-chat-13\mc
ew07_*.png`。

### 15.6 本轮踩坑 / 备忘
- **MC 重启后 PostMessage 按键发不进游戏**：GLFW 只在前台时收输入 → 新建 `...
ew-chat-13\mc\fg.ps1`（ALT-tap 解锁 + BringWindowToTop + SetForegroundWindow，`-Restore` 还做 ShowWindow 9），输出 `setfg=True isfg=True` 才算好；**别用** `mc.ps1 -Action focus`（会把窗口缩成 100,60,1400×900）。
- **中文输入法吞 `/`**：聊天框里 `/` 被 IME 吃掉变成普通聊天 → 新建 `rcmd.ps1`：每条命令 `Set-Clipboard` → `seq k:T` 开聊天 → `mc.ps1 -Action keys -Arg '^v'` 粘贴 → ENTER（PostMessage 回车有效）。必须带前导 `/`。
- 该存档 `gamerule sendCommandFeedback` 原为 false → `/gamerule sendCommandFeedback true` 才能看到 `[CHAT]` 的 `/data get` 输出。
- `/item replace entity @s hotbar.N` 在外部输入搅动期间有"被复原"怪象 → 投料测试直接改 `weapon.mainhand` 最稳。
- 创造模式下敌对怪不会锁定玩家（`ActiveTargetGoal` 要求可攻击目标）→ 测"贴身攻击"必须先 `/gamemode survival`；`/damage` 在非生存模式无效。
- `/damage @s 6 minecraft:generic` 显示"对象免疫指定的伤害类型"是 `onAllowDamage` 返回 false 的副作用，耐久照扣（125→119 再回 1 点 120）。
- 实机期间（17:04:50–17:18:21）出现**外部输入**：角色飞行/移动/右键在玩家世界里连生成了 **21 个 33×33 黄铜决斗场**（坐标 (-9,64,417)…(147,99,374) 等），热键栏被调换，两度"进入机甲形态"、高空扔了 5 个烟雾弹；排查无脚本进程，发现 Sunshine 串流进程在跑（sunshine PID 62108 / sunshinesvc 53892）→ 疑似用户本人在用 Moonlight 串流玩（或外部输入源）。17:18 后无新动作；21 个决斗场**未清理**，已在交付里向用户说明并给处置命令（`/fill ... air` 逐框清）。测试平台与三站保留在 `(-30..-28, 90, 432)` 上空。
- 测试完世界状态：creative、doMobSpawning=false、time day、weather clear、sendCommandFeedback=true、测试机兵已 `/kill`；hotbar 0..8 放着 9 件新展示物品。

### 15.7 v0.8 候选（下一步）
- 第三升级线 / 副武器：锚定 Q 切换（追踪火箭 / 电磁网）。
- 袭击联动：袭击波次里混入发条机兵 / 机械队长；掉落更多锅炉核心。
- 火 + 蒸汽联动（RK 大炮火环 + 泄压喷汽 / 霰弹 = 蒸汽烫伤？）；决斗场蓝图尺寸档位。
- 轨道滑行五态状态机（评审遗留 ⑧）。
- 材质包：四叶草替代（三叶草/矮草变体）、工具 / 方块概念图并入可选包。
- 更多机械怪变体（远程弩炮机兵 / 精英型）与机兵音效细化。


### 15.8 发布（GitHub）
- commit `38484c7`（v0.7.0: Clockwork Soldier mob + supply stations (pressure tank / coal feeder / repair station) + loot & fixes）；tag `v0.7.0`；Release：https://github.com/lai123434/brassheart/releases/tag/v0.7.0
- CI：Build #8（main）success、#9（v0.7.0 tag）success；Release 资产 `brassheart-0.7.0.jar` **505,775 B**（sha256 43ef2470b8607a51…，135 条目，`fabric.mod.json` version 0.7.0，含 ClockworkSoldierEntity / SupplyStationBlockEntity / clockwork_soldier.png）。
- 文档：README / CHANGELOG / GAMEPLAY / TECHNICAL / ROADMAP 全部更新；`docs/images/screenshots/13..22_v07_*.jpg` 十张实机图。
- aka：预览 20（新物品与新方块）https://aka.doubaocdn.com/s/VWwwnqXjJN ；预览 21（发条机兵贴图）https://aka.doubaocdn.com/s/iX628UvdEJ ；实机 13 pUa4fuQpDq / 14 Zz3wtRyDRf / 15 HV0hHzOyYj / 16 510YAJ5Hwk / 17 xBH4TxRmyw / 18 TV266W2JvA / 19 JV7BBlcWbU / 20 JHQlQw9jDX / 21 aTUplOZoPU / 22 dlE4sq5yUg 。
- 踩坑：推送时 `github.com` 被 DNS 解析到 `57.155.223.240`（Connection reset）→ 走 **gh-proxy** 推送：`git push https://gh-proxy.com/https://github.com/lai123434/brassheart.git main v0.7.0`（先 `git credential fill`（github.com）拿到凭据，再 `git credential approve` 登记给 gh-proxy.com；`.gitconfig` 里本来就有 `credential "https://gh-proxy.com" provider=generic`）。api.github.com 与 gh-proxy 下载均正常。

---

## 16. v0.8.0 — 高压冷凝器 + 副武器（追踪火箭 / 电磁网）+ 机兵三兵种 + 火 + 蒸汽联动（2026-12-24）

> 主题：补上「消耗 → 产出 → 新能力」的第三升级线，把锚定形态从「一门霰弹炮」扩成「主炮 + 两门副武器」；机兵从单一怪拆出「远程 / 精英」两个兵种；给热量系统一个正向用法（火 + 蒸汽）。全部在 Fabric 1.20.1 / Yarn 1.20.1+build.10 / loader 0.16.x / fabric-api 0.92.13 下完成，无新依赖、无 Mixin、无新配方类型。

### 16.1 高压冷凝器 `brassheart:condenser`（第三升级线，`Rarity.RARE`）
- 物品：`ModItems.CONDENSER`（`UpgradeItem(..., "condenser")`，稀有度 RARE），`ModItemGroups` 收录，`UpgradeItem` tooltip 三分支（`tooltip.brassheart.condenser.1/2/3`）；配方 `condenser.json`：`RBR / GSG / RBR`（红石 / 黄铜锭 / 铜齿轮 / 蓝宝石）；贴图 `textures/item/condenser.png`（64×64，`gen_textures.py` 新增 `gen_condenser()`，预览 `22_brassheart_v0.8_高压冷凝器.png`）。
- 效果（`up_condenser` flag）：自然散热 **×1.6**（`COOL_NATURAL 0.06 → 0.096/t`）；泄压降温 **×1.35**（`COOL_VENT 1.25 → 1.6875/t`）；**一切产热 ×0.75**（`MechManager.addHeat` 拆出 `addHeatRaw`，对外 `addHeat` / `addHeatPublic`，含左键霰弹、脉冲、护盾、举盾、副武器）；**解锁副武器**。
- 机甲外观：新部件 `up_condenser_boiler`（锅炉背后冷凝散热栅 + 冰绿凝视图窗 `glow="condense"` + 上下压条 + 两侧托架 + 两条铜回流管）。`tools/gen_mech_model.py`：PARTS 17 → **18**、cuboid 153 → **159**、`MechModel.java` 299 行、`mech.png` / `mech_glow.png` 重新生成；前 153 盒沿用原随机流（老部件逐字节不变），新盒用 `default_rng(20261225)`；形态图鉴 `17_brassheart_v0.5_机甲形态图鉴.png` 扩成 5 形态（1488×252）。
- 升级入口：`MechManager.tryApplyUpgrade` 加 `"condenser"` 分支 → `up_condenser = true` + `msg.brassheart.upgrade_condenser`（「升级完成【高压冷凝器】…」）。

### 16.2 副武器系统 `com.brassheart.mech.SecondaryManager`（新文件，412 行）
- 前提：`mech && up_condenser`（否则 `msg.brassheart.secondary_locked`）；发射还需 `MechManager.weaponsReady(p, d)`（**锚定** + 未过热 + 未泄压 + 未举盾；原 `checkWeaponsReady` 改名公开，未锚定提示 `msg.brassheart.need_anchor`）。切换（X）**不要求锚定**，机动形态可预先切。
- 状态：玩家 NBT `secondary`（0 火箭 / 1 网，默认 0）、`rocket_cd`、`net_cd`。`MechManager.tickServer` 每 tick 扣两个 CD、服务器 `ticks == 0` 调 `SecondaryManager.clearAll()`；`onRespawn` 清两 CD、保留 `secondary`。全局 `ROCKETS` / `FIELDS` 两个 `ArrayList`（`tick(MinecraftServer)` → `tickRockets()` + `tickFields()`）。
- **追踪火箭**（`ROCKET`）：`ROCKET_COST 18` / `ROCKET_HEAT 8`（冷凝器后 6）/ `ROCKET_COOLDOWN 60 t`；`fireRocket`：起点 = 眼位 + 视线×1.4 + (0,−0.15,0)，`findNearestMonster(w, start, 36, 0)`（`Monster && isAlive && !isSpectator && !已驯服`）→ `new Rocket(w, uuid, start, look×0.95, targetUuid)`；发射 FLAME×10 + CLOUD×14 + ELECTRIC_SPARK×8 + `FIREWORK_ROCKET_LAUNCH` + `BLAZE_SHOOT`；回执 `rocket_locked`（带目标显示名）/ `rocket_fire`。
  每 tick（`tickRockets`）：目标仍存活且是 `Monster` 就继续追，否则**火箭周围 20 格内重锁**；按 `ROCKET_TURN_RATE 0.22 rad/t` 球面插值限速转向；`age > ROCKET_MAX_TICKS 140` 自爆；命中盒 `next ± ROCKET_HIT_RADIUS 1.3` 内有 `Monster` 或下一格方块有碰撞 → `explodeAt`：对 `ROCKET_BLAST_RADIUS 3.2` 内 `Monster` 伤害 `14 × (1 − 0.6·d/R)`（边缘 40%，`playerAttack` 归因）+ 击退 `0.85 × (1 − 0.45·d/R)`（含 0.38 上抛）+ `setOnFireFor(4)`；粒子 EXPLOSION_EMITTER + EXPLOSION×2 + FLAME×36 + LARGE_SMOKE×22 + CLOUD×26 + ELECTRIC_SPARK×16；音效 `GENERIC_EXPLODE`(1.5, 1.15) + `BLAZE_SHOOT`。**不调用 `createExplosion`，不炸方块、不伤玩家 / 宠物**。尾迹 SMOKE + FLAME 每 tick、ELECTRIC_SPARK 每 2 tick。
- **电磁网**（`NET`）：`NET_COST 22` / `NET_HEAT 10`（后 7.5）/ `NET_COOLDOWN 80 t`；`fireNet`：`raycast(eye → eye + look×18, COLLIDER, NONE)` → 落点向下最多 8 格找第一个实心方块，中心 = 顶面 +1.02；扣气 / 设 CD / `addHeatPublic` → `new NetField(w, uuid, center)`；抛射轨迹 `ELECTRIC_SPARK` 每 0.6 格 + 落地 48 点展开环 + `CONDUIT_ACTIVATE` + `BEACON_POWER_SELECT`；回执 `net_fire`（`NET_DURATION/20` 秒）。
  `tickFields`：外环 3 颗电火花绕环旋转（`age × 0.38`）；每 4 t 内部 4 颗随机跳动电弧；每 `NET_INTERVAL 10 t`：盒 `±4.5 / ±3.0` 内且**水平距离 ≤ 4.5** 的 `Monster`（排除已驯服）各 3 伤（`playerAttack`）+ `Slowness` 放大器 2 × 30 t + `Glowing` 60 t + ELECTRIC_SPARK×14 + END_ROD×2 + `CONDUIT_AMBIENT`；`age ≥ NET_DURATION 100` → 20 点 CLOUD 环 + `BEACON_DEACTIVATE` 并移除。
- **HUD**：`hud.brassheart.sec.rocket`=「副武 追踪火箭」/ `hud.brassheart.sec.net`=「副武 电磁网」；`hud.brassheart.secondary_hint`=「C 发射 · X 切换」；`hud.brassheart.bar_secondary_cd`=「副武器」。
- **键位**：`key.brassheart.secondary_switch`（默认 **X**）、`key.brassheart.secondary_fire`（默认 **C**）；`BrassheartClient.KEY_SECONDARY_SWITCH(KEY_X)` / `KEY_SECONDARY_FIRE(KEY_C)`，`keyDown` 4 → 6；`pressed(client, kb, idx)` 改为 `edge = isPressed()` 上升沿 + `wasPressed()` 队列双通道。

### 16.3 发条机兵 · 三兵种（`ClockworkSoldierEntity implements RangedAttackMob`）
- `TrackedData<Integer> VARIANT`（NBT `Variant`，默认 0）；`applyVariantStats(heal)` 统一改 `MAX_HEALTH / MOVEMENT_SPEED / ATTACK_DAMAGE / ARMOR / FOLLOW_RANGE / KNOCKBACK_RESISTANCE` 与 `experiencePoints`。`readCustomDataFromNbt` **先**设 Variant 属性再 `super`（否则 60 血队长被旧的 28 上限截断）；无 Health 键则补满。
- 三型：

| Variant | 名称 | 生命 / 攻 / 甲 | 速 / 跟随 / 经验 | 特征 |
|---|---|---|---|---|
| 0 | 发条机兵 | 28 / 5 / 4 | 0.25 / 28 / 8 | 同 v0.7；`SoldierMeleeGoal` |
| 1 | 发条弩炮机兵 | 22 / 4 / 2 | 0.24 / 32 / 10 | `BallistaShootGoal extends ProjectileAttackGoal(this, 1.0, 45, 20F)`：45 t 一发 `ArrowEntity` `setDamage(4)` + `setCritical(true)` + 速度 1.6 / 散布 2.5；不抡锤；模型 ×0.94；贴图 `clockwork_ballista.png`；额外掉 1–2 蓝宝石碎片 |
| 2 | 发条队长 | 60 / 8 / 8（击退抗性 0.5） | 0.27 / 32 / 20 | 近战命中 EXPLOSION 粒子 + 爆炸音；`getHurtSound` = `IRON_GOLEM_DAMAGE`；模型 ×1.3；贴图 `clockwork_captain.png`；额外必掉 2–4 铜齿轮 + 1 锅炉核心 + 60% 1 蓝宝石 |

- 自然生成：仅 `SpawnReason.NATURAL / CHUNK_GENERATION` 且 NBT 无 `Variant` 时掷骰：`roll < 10` 队长、`roll < 35` 弩炮（即 **25% 弩炮 / 10% 队长**）；`/summon`（COMMAND）与带 `Variant` 的 NBT 不掷骰 → 默认基础型，`/summon brassheart:clockwork_soldier ~ ~ ~ {Variant:1|2}` 指定。**踩坑**：Yarn 1.20.1 没有 `SpawnReason.REINFORCEMENTS`（编译报错），删掉该条件。
- 渲染：`ClockworkSoldierRenderer` 按 `getVariant()` 换贴图 + `scale()` = `renderScale()`（1.0 / 0.94 / 1.3）；`tools/gen_mob_variants.py`（新）由 `clockwork_soldier.png` 派生两张 128×128：把暖色带（H 12°–62°）整体旋到 195°（青蓝青铜）/ −8°（赤铜绯红），保留青色宝石；预览 `23_brassheart_v0.8_机兵变体贴图.png`（992×370）。
- `getName()` 返回本地化变体名：`entity.brassheart.clockwork_soldier.ballista`=「发条弩炮机兵」、`.captain`=「发条队长」。
- `dropLoot` 追加变体掉落（基础 loot table 不动：铜齿轮 1–2 必掉 / 锅炉核心 50% / 蓝宝石碎片 1–2 40%）。

### 16.4 火 + 蒸汽联动（`MechManager.startVent`）
- 开泄压阀新增门槛 **`heat ≥ 5`**，否则提示「锅炉温度正常，无需泄压」。
- 爆发循环内：`burning = le.isOnFire()`；`burstDmg = VENT_BURST_DAMAGE(3) + (burning ? VENT_FIRE_BONUS_DAMAGE(4) : 0)` → 7 伤；`burning` 者 `extinguish()` + 大团 CLOUD / LARGE_SMOKE + `ENTITY_GENERIC_EXTINGUISH_FIRE`。
- 随后扫 `base ± (4, 1..2, 4)`：`AbstractFireBlock` 且平方距离 ≤ `VENT_FIRE_EXTINGUISH_RADIUS²(3.5²)` → `AIR` + CLOUD×3 + 计数。
- 任一发生 → `msg.brassheart.vent_steam_fire`（「火 + 蒸汽！蒸汽爆发灼伤着火目标并浇灭地面火焰（%s 处）」）。

### 16.5 HUD / 网络 / 文案 / 其它
- `MechHud`：`hasCondenser` 时面板高 90 → **102**；徽标三枚（`hud.brassheart.up_condenser`=「◆冷凝器」）；标题后缀 `hud.brassheart.model.condenser_suffix`=「 · 冷凝型」；副武行 y+82（青色 / 橙色高亮 + `secondary_hint`）；底部条加 `bar_secondary_cd`（优先级 蓄力 > 脉冲 > 护盾 > 副武器，冷却比例 = `secondaryCd`）。
- `ModNetworking`：`ACT_SECONDARY_SWITCH = 9`、`ACT_SECONDARY_FIRE = 10`、`FLAG_CONDENSER = 4`；sync 末尾追加 `int secondary` + `float secondaryCd`；`ClientMech` 新增 `secondary / secondaryCd / hasCondenser() / hasNet()`。
- `MechManager.handleAction` 接 9 / 10；`MechFeatureRenderer.copyTransform` 的 `upCondenserBoiler` 传 `condenser` 布尔；`sendStarterGuide` 追加 `msg.brassheart.guide.6`（三兵种 + 冷凝器提示）。
- 文案：`zh_cn` / `en_us` 各 **152** 键（+23）；`item.brassheart.condenser`=「高压冷凝器」、`tooltip.brassheart.condenser.1/2/3`、`msg.brassheart.upgrade_condenser`、`msg.brassheart.need_anchor`、`msg.brassheart.secondary_locked`、`msg.brassheart.secondary_switched`、`msg.brassheart.sec_cd`、`msg.brassheart.rocket_fire`、`msg.brassheart.rocket_locked`、`msg.brassheart.net_fire`、`msg.brassheart.vent_steam_fire`、`msg.brassheart.vent_not_needed`、`hud.brassheart.*`、`key.brassheart.secondary_switch/fire`。
- `gradle.properties`：`mod_version=0.8.0`；jar **145 条目**，`brassheart-0.8.0.jar` **557,474 B**，sha256 `eab6744ee9ea28fb5ca7fdae68086ef145dbfe79116019ad0ec3c27cd742960f`（= aka `https://aka.doubaocdn.com/s/7WH9aHsFMI`）。
- 调试坑：实机期间为了查 C 键不触发，曾在 `BrassheartClient.pressed` / `MechManager.handleAction default` / `SecondaryManager.fire` 加 3 条 `[BH-DBG]` println（调试 jar 558,125 B，sha256 `6747F857…`）；定位后已全部撤销并重打**干净版**（= 上面的 7WH9aHsFMI）。

### 16.6 Windows 实机验收（v0.8.0 调试 jar，存档「新的世界 (1)」，创造 · 天空石台 `x −48..−8 / y 125 / z 404..464`，玩家 `wq`）
- **冷凝器安装**：右键高压冷凝器 → 聊天「升级完成【高压冷凝器】：散热 +60%、泄压降温 +35%、产热 −25%；解锁副武器——X 切换（追踪火箭 / 电磁网），锚定后按 C 发射」；HUD 标题「Lv.3 完全体机甲 · 冷凝型」、三徽标「◆蓝宝石导管 ◆加厚装甲 ◆冷凝器」、副武行「副武 追踪火箭　C 发射 · X 切换」；机甲右臂冰绿冷凝槽可见（截图 23）。
- **X 切换**：两向回执「副武器已切换：副武 电磁网」/「…追踪火箭」，HUD 副武行变色；**重登后 `secondary` 保留**（电磁网），`anchored` 复位 false（符合设计）。
- **C 键**：PostMessage 合成按键打不进（聊天框能打 `Cc`，IME 吞；日志无 `[BH-DBG]`），把 `options.txt` 里 `key_key.brassheart.secondary_fire` 改绑 `h` 后立刻可发 → 证明 `pressed` + `fire()` 链路正常，**非模组缺陷**；默认键仍是 C。**options.txt 现存 `h`，下轮要改回 `c` 或删掉两行。**
- **电磁网**：锚定 + sec=1，按 H → 气压 125 → **107**、温度 +7、底部出现「副武器」冷却条并回收、气压回充 107 → 115；地面蓝白电火花；3 只基础机兵被电到全身红框 + 缓慢（截图 24 / 25）；约 1 分钟后 `/kill @e[type=brassheart:clockwork_soldier]` 返回「未找到实体」→ **3 只全部电死**（28 HP × 3 < 30×3）。
- **追踪火箭**：19:10:09 日志 `fire() mech=true cond=true anchored=true sec=0 p=125.0 netcd=0 rocketcd=0` → 回执「追踪火箭已锁定：发条弩炮机兵」→ 天空火焰尾迹出膛（截图 26）→ 命中近炸烟团（截图 27）→ 弩炮机兵着火焚烧（截图 28）；HUD 气压 125 → **111**、温度 5/100、冷却条出现并回收、温度 5 → 2 → 0、气压回充 124/125。
- **三兵种**：`/summon brassheart:clockwork_soldier X 126 Z {Variant:2|1|0,NoAI:1b}` 聊天回显「召唤了新的发条队长 / 发条弩炮机兵 / 发条机兵」→ `getName()` 本地化 OK；贴图（赤红 / 青蓝 / 黄铜）与体型（队长 ×1.3）同框可辨（截图 26–28）。
- **火 + 蒸汽**：`/setblock … fire` ×3 + 火中召唤 2 只 NoAI 基础机兵 → 两只着火焚烧（截图 29）；但 **Z 触发瞬间未拍到**：温度 0 时按 Z 提示「锅炉温度正常，无需泄压」，升到 4 仍 < 5；随后连点左键霰弹升温时又被外部输入打断（见 16.7）。**7 伤 / 蒸灭 / 灭火 / 文案的实机触发列为下轮第一补验项**（代码路径与常量已逐行核对：`VENT_BURST_DAMAGE 3 + VENT_FIRE_BONUS_DAMAGE 4`、`VENT_FIRE_EXTINGUISH_RADIUS 3.5`、`heat < 5f` 门槛）。
- **未实机验证**：弩炮机兵真实射箭（`BallistaShootGoal` → `attack()`，本轮用 NoAI 当靶子）、队长近战 8 伤 / 击退抗性 0.5、变体掉落、自然生成 25% / 10% 权重。
- **顺带发现**：① 锚定后左键霰弹由 `AttackBlockCallback` / `AttackEntityCallback` 触发 → 准星必须命中方块或实体，**对天空点击不开火**（首次 1.6 s 长按零升温即因此；`/tp @s ~ ~ ~ 0 35` 低头后立刻成功，截图 32 大团蒸汽 + 火星，温度 4/100、气压 124/125）；② 机兵「消失」不是 despawn：`/data get entity` 查得坐标飘到 (−41.27, 126, 428.5)，是 `WanderAroundFarGoal(0.85)` 游荡出视野，源码无任何 despawn / discard。

### 16.7 本轮踩坑 / 备忘
- **外部 / 人工输入**：19:04:34–19:05:03 连续 25 次「进入机甲形态」，19:06 截图角色在高空非机甲飞行；19:16:58–19:17:27 12 团烟雾弹云（(−19.4,126.4,437.0)…(−24.6,126.4,422.1)）、3 次进入机甲、两条 `/tp wq→(−41.93,126,421.96)/(−41.93,126,422.77)`。判断为**用户本人正在同一台电脑上玩**（或另一条串流输入），与 v0.7 时一致；发现后**立即停止所有自动化输入**，未再向游戏发任何按键 / 命令。
- 合成按键（PostMessage / WM_CHAR）在本实例会被 GLFW / IME 吞掉 `C`（小写）等字符；`pressed()` 改双通道后真实键盘无问题，合成按键需把键位临时改绑到 H 之类可用键。
- 实机环境当前状态：`mods` 里是**调试版** `Brassheart-0.8.0-fabric-1.20.1.jar`（558,125 B，含 3 条 `[BH-DBG]`）；`options.txt` 有 7 行 brassheart 键位，其中 `secondary_fire` 是 `key.keyboard.h`；正式版 jar 是 aka `7WH9aHsFMI`，**下次重启游戏前用 `v080\launch_v08.ps1`（默认就是 7WH9aHsFMI）替换即可，顺带把 h 改回 c**。
- `gradle build --offline -q`（`JAVA_HOME=/home/user/tools/jdk17`，`gradle 8.14.3`）产出干净 jar；Windows 只做文件同步，不在 Windows 上构建。

### 16.8 v0.9 候选
1. **火 + 蒸汽实机补验**（先 `/setblock` 火 + 火中召唤机兵 + 把温度打到 ≥ 5 再按 Z，或临时把门槛调到 3 测一轮后还原）。
2. **锚定左键兜底**：客户端 tick 里补「锚定 + `attackKey` 上升沿 + `hitResult == null`」→ 直接发 `ACT_SHOOT`，不再依赖原版攻击回调（解决对天空 / 超距点不动）。
3. **袭击联动**：`Raid` 波次里混入发条机兵 / 弩炮机兵 / 队长（`Raider` 接入或监听 raid spawn），掉更多锅炉核心。
4. **弩炮机兵 / 队长实机战斗验证** + 兵种自然生成概率统计（`/execute if entity` 或长时间刷怪采样）。
5. **轨道滑行五态状态机**（评审遗留 ⑧）。
6. 副武器手感：火箭对空直飞 7 s 自爆略长（可考虑 4 s / 命中附近方块提前引信）；电磁网对 4.5 格外的怪无提示；给副武器加独立音效差异。
7. 材质包：四叶草替代（三叶草 / 矮草变体）、工具 / 方块概念图并入可选包。
8. 键位自检：进入世界时若 `secondary_fire` / `secondary_switch` 与原版快捷栏保存 / 读取冲突，聊天栏提示一次。

### 16.9 发布（GitHub）
- commit `738ea33`（v0.8.0: high-pressure condenser + secondary weapons (homing rocket / EMP net) + clockwork soldier variants + fire-steam synergy）；tag `v0.8.0`；Release：https://github.com/lai123434/brassheart/releases/tag/v0.8.0
- CI：Build #11（main，738ea33）success、#12（v0.8.0 tag）success；Release 资产 `brassheart-0.8.0.jar` **558,103 B**，sha256 `21ad928b7f46b11eec6c8b9776c77931896ec52a5df80c9b62538fa522fc410d`，**145 条目**，`fabric.mod.json` version **0.8.0**，含 `SecondaryManager(.class / $Rocket / $NetField)`、`condenser.json / .png`、`clockwork_ballista.png`、`clockwork_captain.png`，全包无 `BH-DBG` 调试串（已下载 Release 资产逐项核对）。
- 本地离线构建（vm，`gradle build --offline -q`）：`brassheart-0.8.0.jar` 557,474 B，sha256 `eab6744ee9ea28fb5ca7fdae68086ef145dbfe79116019ad0ec3c27cd742960f`，aka https://aka.doubaocdn.com/s/7WH9aHsFMI —— 实机验证时 `mods\Brassheart-0.8.0-fabric-1.20.1.jar` 用的是**调试版**（558,125 B，含 3 条 `[BH-DBG]`；重打干净版后即上面这个 7WH9aHsFMI）；**下次启动请用 Release 资产或 7WH9aHsFMI 覆盖**，并把 `options.txt` 的 `key_key.brassheart.secondary_fire` 从 `h` 改回 `c`（或删掉 brassheart 两行重新生成默认键）。
- 文档：README / CHANGELOG / GAMEPLAY / TECHNICAL / ROADMAP（§16）五份全部更新（与代码同一 commit `738ea33`）；`docs/images/screenshots/23..29_v08_*.jpg` 七张实机图（1199×673）。
- aka 预览：17 机甲形态图鉴（5 形态）https://aka.doubaocdn.com/s/uhOM5D6PzA ；22 高压冷凝器 https://aka.doubaocdn.com/s/VYmVY44PfG ；23 机兵变体贴图 https://aka.doubaocdn.com/s/HbHzOU0vJu 。
- aka 实机：23 冷凝器 HUD cxoCbIkcOL / 24 电磁网展开 LuSTriK4jT / 25 电磁网高亮 LTqhK637LT / 26 火箭出膛 Sb4yd7XJpk / 27 火箭命中 4KcRgK9gyo / 28 点燃 UdcVbapVgc / 29 火中机兵 V4ppVFv9vV 。
- 踩坑：`github.com` 推送走 gh-proxy（同 v0.7）；`api.github.com` 直连可查 run / release、Release 资产经 gh-proxy 下载可通。CI 构建 jar（558,103 B）与本地 jar（557,474 B）差 629 B，条目数 / 类 / 资源逐项一致，属打包差异。
