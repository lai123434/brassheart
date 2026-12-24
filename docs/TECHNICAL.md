# 技术说明 · Technical Notes

> 面向想读代码 / 二次开发的读者。对应版本 **v0.7.0**，Fabric 1.20.1 + Yarn 映射。

---

## 1. 架构总览

```
                    ┌──────────────────────────── 客户端 (client/) ───────────────────────────┐
 按键/点击 ───────► BrassheartClient ──► C2S brassheart:action (byte) ─┐
                    │   · KeyBinding: V R Z B G + X(副武切换) C(副武发射)   │
                    │   · AttackBlock / AttackEntity 拦截（左键 = 开火/出拳）│
                    │   · isPressed() 上升沿 + wasPressed() 双通道检测      │
                    │   · 1 格台阶辅助（tryStepUp）                          │
                    │                                                       ▼
                    │ MechHud ◄── ClientMech ◄── S2C brassheart:sync ◄── ModNetworking
                    │ （左上角面板）  （本地状态快照）                        ▲
                    │                                                       │
                    │ MechFeatureRenderer（外甲层 + EYES 发光层）            │
                    └───────────────────────────────────────────────────────┼───────────────┘
                                                                            │
                    ┌──────────────────────────── 服务端 (mech/) ───────────┴───────────────┐
                    │ BrassheartMod（入口）                                                  │
                    │   · ServerLivingEntityEvents.ALLOW_DAMAGE → MechManager.onAllowDamage  │
                    │   · ServerTickEvents.END_SERVER_TICK → MechManager.tickServer + SmokeCloudState
                    │   · UseItemCallback → tryRepair（维修）                                 │
                    │   · ServerPlayerEvents / ServerPlayConnectionEvents → onRespawn/onJoin/onDisconnect
                    │                                                                        │
                    │ MechManager（约 1200 行，全部玩法逻辑）                                  │
                    │   · tryEnterMech / tryToggleMech / toggleAnchor / exitMech / ejectMech  │
                    │   · shootShotgun / startCharge / releaseCharge / firePulseBlast / findFireSpot │
                    │   · doPunch / toggleShield / startVent / tryApplyUpgrade / tryRepair / tickPlayer │
                    │ ArenaBuilder（黄铜决斗场生成器，33×33）                                   │
                    │ 新手引导：onJoin → 新手礼包 + sendStarterGuide（每存档一次）              │
                    │ MechData → 玩家 NBT 附件 brassheart:mech（fabric-data-attachment-api-v1）│
                    │ station/SupplyStation*（v0.7 三站方块 + 方块实体：ticker 补气 / 输气 / 维修）│
                    │ entity/ClockworkSoldierEntity（v0.7 发条机兵；v0.8 三兵种 Variant + RangedAttackMob）│
                    │ mech/SecondaryManager（v0.8 副武器：追踪火箭 / 电磁网）                │
                    └────────────────────────────────────────────────────────────────────────┘
```

## 2. 模块清单

| 文件 | 职责 |
|---|---|
| `BrassheartMod.java` | 注册方块/物品/效果/创造页签/网络/数据附件；挂接服务端事件 |
| `mech/MechBalance.java` | 全部数值常量（唯一数值来源） |
| `mech/MechData.java` | 取得/初始化玩家 NBT 附件 `brassheart:mech`（`copyOnDeath`） |
| `mech/MechManager.java` | 状态机、技能（含 RK 大炮 `firePulseBlast`；v0.8 泄压火 + 蒸汽联动）、资源 tick（`addHeat` 冷凝器减免 + `addHeatRaw`）、伤害拦截、维修、升级（`"condenser"` 分支）、`weaponsReady`（公开，未锚定提示 `need_anchor`）、新手引导（guide.6） |
| `arena/ArenaBuilder.java` | 黄铜决斗场生成器：33×33 地板 / 3 格围墙 / 四面大门 / 四角灯塔 / 清空上方 12 格（v0.5） |
| `mech/ModNetworking.java` | `action` 与 `sync` 两个通道的协议编解码 |
| `registry/ModItems.java` | 13 个物品 + 刷怪蛋（含 `MechCoreItem`、`UpgradeItem`、`ArenaBlueprintItem`、`MaterialItem` 内部类；v0.7 新增锅炉核心 / 蓝宝石碎片 / 发条机兵刷怪蛋） |
| `registry/ModBlocks.java` | 黄铜块、蒸汽雷、**后勤三件套**（`PRESSURE_TANK` / `COAL_FEEDER` / `REPAIR_STATION`，`SupplyStationBlock`）与方块实体类型（`STATION_ENTITY` = `brassheart:supply_station`，三站共用） |
| `registry/ModEntities.java` | v0.7：`brassheart:clockwork_soldier` 实体类型注册、属性绑定、`SpawnRestriction`（`ON_GROUND` + `MOTION_BLOCKING_NO_LEAVES` + `canSpawnInDark`）、`BiomeModifications.addSpawn`（主世界怪物群，权重 10、1–2 只） |
| `entity/ClockworkSoldierEntity.java` | v0.7 发条机兵 → v0.8 三兵种：`extends HostileEntity implements RangedAttackMob`；`TrackedData<Integer> VARIANT`（NBT `Variant`）+ `Variant` 初始属性套用（`applyVariantStats`）；goals：Swim / `SoldierMeleeGoal`（基础 + 队长，排除弩炮）/ `BallistaShootGoal`（仅弩炮，`ProjectileAttackGoal(1.0, 45, 20F)`）/ Wander 0.85 / LookAtPlayer / LookAround / Revenge / ActiveTarget；`attack()` 射 4 伤必暴击 `ArrowEntity` + 蒸汽尾迹；`initialize` 自然生成掷兵种（25% 弩炮 / 10% 队长）；`getName()` 变体名；`renderScale()` 1.0/0.94/1.3；`dropLoot` 变体追加掉落 |
| `mech/SecondaryManager.java`（v0.8） | 副武器：`fire(ServerPlayerEntity)`（按 `secondary` 分派 `fireRocket` / `fireNet`）、`switchWeapon`、`tick(MinecraftServer)`（驱动 `tickRockets()` / `tickFields()`）、`clearAll()`（清空 `ROCKETS` / `FIELDS`）、`findNearestMonster(...)`、`explodeAt(...)`；`Rocket` / `NetField` 内部状态类 |
| `station/StationKind.java` | v0.7 三站枚举：`PRESSURE_TANK(400)` / `COAL_FEEDER(600)` / `REPAIR_STATION(200)`，提供 `nameKey()` / `tooltipKey(line)` |
| `station/SupplyStationBlock.java` | v0.7 三站共用方块（`BlockEntityProvider`）：`onUse` → `be.onUse(sp, stack)`、比较器输出、3 行 tooltip、服务端 ticker |
| `station/SupplyStationBlockEntity.java` | v0.7 三站共用方块实体：`Amount`（float）+ `Kind`；`tickTank` / `tickFeeder` / `tickRepair`；`findMech` / `findRepairTarget` / `findTank` |
| `registry/ModEffects.java` | `mech_mode`、`anchored` 两个状态效果（仅用于渲染/判定） |
| `registry/ModItemGroups.java` | 创造模式物品栏页签「铜芯 Brassheart」 |
| `trap/SmokeBombItem.java` | 烟雾弹投掷逻辑（射线找落点，最远 12 格） |
| `trap/SmokeCloudState.java` | 烟雾云世界存档（`PersistentState`）、tick 计时、debuff 与 `isInSmoke()` |
| `trap/SteamMineBlock.java` / `SteamMineBlockEntity.java` | 蒸汽雷放置、引信、触发与爆炸 |
| `client/BrassheartClient.java` | 按键（v0.8 新增 `KEY_SECONDARY_SWITCH = X`、`KEY_SECONDARY_FIRE = C`，`keyDown` 4 → 6）、点击拦截、网络接收、台阶辅助 |
| `client/ClientMech.java` | 客户端状态快照单例（v0.8 新增 `secondary` / `secondaryCd` / `hasCondenser()` / `hasNet()`） |
| `client/MechHud.java` | HUD 渲染：型号标题行 + 三条资源 + 状态行 + 升级标记 + 带标签的进度条（蓄力 / 脉冲冷却 / 护盾） |
| `client/MechFeatureRenderer.java` | 玩家外甲层：第一遍 cutout + 第二遍 EYES 发光层；锚定姿态变换 |
| `client/MechModel.java` | **自动生成**的 18 部件 / **159-cuboid** 模型定义（`TexturedModelData`；v0.8 新增 `up_condenser_boiler`：PARTS 17 → 18、cuboid 153 → 159） |
| `client/ClockworkSoldierModel.java` | v0.7 **自动生成**的发条机兵 51-cuboid 模型（head / body / right_arm / left_arm / right_leg / left_leg；`setAngles` 走路摆臂 + 右手锤击） |
| `client/ClockworkSoldierRenderer.java` | 发条机兵渲染器：按 `getVariant()` 换贴图 `clockwork_soldier.png` / `clockwork_ballista.png`（青蓝青铜）/ `clockwork_captain.png`（赤铜绯红），`scale()` = `renderScale()`（1.0 / 0.94 / 1.3）、影子 0.45 |

## 3. 关键实现点

### 3.1 伤害拦截（不用 Mixin）

`ServerLivingEntityEvents.ALLOW_DAMAGE` 在 `LivingEntity.damage` 内触发，因此：

- 机甲形态下：拦截一切伤害（`DamageTypes.OUT_OF_WORLD` 除外），把伤害量（含背伤 ×1.5）从耐久里扣除并返回 `false`（玩家不掉血）。
- 护盾展开且来源属于 `DamageTypeTags.IS_PROJECTILE` 或 `source.getSource() instanceof ProjectileEntity` → 直接 `return false` 并播放挡弹特效。

> 早期方案设想用 Mixin 拦 `ProjectileEntity#onEntityHit`，实际验证 Fabric API 的 `ALLOW_DAMAGE` 已足够覆盖箭、三叉戟、火球、恶魂火球等弹射物，故最终实现**零 Mixin**。

### 3.2 属性修饰符

三个 `EntityAttributeModifier` 使用固定 UUID（`b7a1c0de-0001/0002/0003-4b1e-9a01-00000000000x`）：移速（`MULTIPLY_TOTAL -0.25`）、护甲（`+12`，装甲升级 +4）、击退抗性（`+1.0`）。进入/锚定/退出时重新 `applyModifiers`，下机甲或重生时 `clearModifiers`。

### 3.3 锚定锁位

锚定瞬间记录 `ax/ay/az`；每 tick 将速度置零、`fallDistance = 0`，若偏移平方 > 0.09（0.3 格）则 `requestTeleport` 拉回。

### 3.4 模型与贴图管线（v0.4 → v0.5 → v0.6）

`tools/gen_mech_model.py` 用一份纯 Python 的"盒子 + 材质"数据同时产出：

1. `mech.png`（1024×1024 RGBA）：每个 cuboid 的 6 个面按 `FACE_SHADE` 做三段渐变、抖动、拉丝、倒角、接缝、铆钉与格栅绘制；
2. `mech_glow.png`（1024×1024）：只保留发光像素（眼罩、核心宝石、炉栅、表盘、余烬、腿灯、v0.5 起的导管发光带），alpha 以外全透明；
3. `MechModel.java`：`ModelPartBuilder.cuboid(x,y,z,w,h,d,new Dilation(0), 0.25F, 0.25F).uv(u//4, v//4)`；
4. 四视图预览图 / 四形态图鉴（numpy 软件光栅化）。

**cuboid 数量**：v0.4 基线 97 → v0.5 大拳套（4.5³ → 7×3.25×7）+ 拇指 + 前臂 / 肘环加粗、升级外观件（导管发光带 / 装甲外板）→ **v0.6 按策划案 4 张概念图补细节后 153 个**：头顶蒸汽哨阀 + 后脑冷却管、腰腹两侧铜框青蓝发光槽、背部两颗外露传动齿轮、前臂两条青蓝发光导管 + 肩甲前铜边等（生成器里以 `# v0.6 按概念图补细节` 注释标出）。

**1.20.1 的坑（重要）**：`ModelPart.Cuboid` 的盒式 UV 面积按 `模型单位 × textureScale⁻¹` 计算，与图集分辨率无关。图集按 4 texel/单位绘制时，必须调用带 `textureScale` 的重载并传 `1/4 = 0.25F`（等效 uv 原点与覆盖面积同时放大 4 倍），同时 `.uv()` 传 `u/4, v/4`。否则引擎只采样图集左上角的一小块 → 透明像素被 cutout 丢弃 → 皮肤外露。

发光层做法：`MechFeatureRenderer` 在 cutout 渲染之后，再用 `vertexConsumers.getBuffer(RenderLayer.getEyes(GLOW))` 以加色透明管线重新画一遍模型（`getEyes` 即末影之眼/蜘蛛眼的发光管线），只有 `mech_glow.png` 中 alpha > 0 的像素会被点亮。

### 3.5 烟雾云计时（v0.3）

`SmokeCloudState extends PersistentState`，存档键 `brassheart_smoke_clouds`（文件 `data/brassheart_smoke_clouds.dat`），字段 `Clouds[{X,Y,Z,Age,Duration}]`。`tickAll(server)` 每 tick 推进 `Age` 并移除到期云；每 10 tick 对云内 `Monster` 施加失明/缓慢；`isInSmoke(world, pos)` 供蒸汽雷查询。**不依赖实体**，退出重进依然计时。

烟雾粒子：每 tick 8 团 = 6 × `CAMPFIRE_COSY_SMOKE`（大烟贴图）+ 2 × `CLOUD`，水平半径 0.95R、从云底 0~1.4 格冒出并上浮。

### 3.6 蒸汽雷

`SteamMineBlock implements BlockEntityProvider`，`getTicker` 返回方块实体 ticker：放置后 20 tick 武装（火花粒子 + 拉杆声），武装后每 10 tick 闪一次电火花，检查 2.2 格内 `Monster` 后引爆。爆炸伤害公式 `dmg = 基础伤害 × (1 − 0.35 × d / 半径)`，并对范围内非玩家、非已驯服生物施加水平 + 抬升击退（系数 1.1，按距离衰减 40%，起飞 0.42）。

### 3.7 网络协议

| 通道 | 方向 | 内容 |
|---|---|---|
| `brassheart:action` | C2S | `byte`：1 锚定 / 2 泄压 / 3 下机甲 / 4 霰弹 / 5 蓄力开始 / 6 蓄力结束 / 7 护盾 / 8 液压拳 / **9 副武器切换 / 10 副武器发射（v0.8）** |
| `brassheart:sync` | S2C | `bool mech, anchored, overheated, venting, shield` → `int flags`（1 蓝宝石导管 / 2 加厚装甲 / **4 高压冷凝器（v0.8，`FLAG_CONDENSER`）**）→ `float pressure, heat, durability, charge(0..1 或 -1), pulseCd(0..1), shieldFrac(0..1)` → **`int secondary`（0 火箭 / 1 网）+ `float secondaryCd`（0..1，v0.8 追加）** |

每 2 tick（`p.age % 2 == 0`）同步一次；状态变化时（进入/锚定/受伤/升级等）立即同步。

### 3.8 RK 大炮：爆炸炸方块 + 双环火带 + 点燃（v0.6，`MechManager.firePulseBlast`）

长按 R → `startCharge`（记录 `charging=0`）→ 每 tick `charging+1` 直到 `PULSE_CHARGE_TICKS=24` → 松开 `releaseCharge`：

1. `charging < PULSE_MIN_TICKS(5)` → 取消；否则 `ratio = charging / 24`；`damage = 10 + 14×ratio`（`up_sapphire` 时 ×1.2）；`range = 32 + 32×ratio`；扣气 30（导管 25）、`pulse_cd = 100`、`addHeat(15)`。
2. **命中判定**：`world.raycast(eye → eye+look×range, COLLIDER, NONE)` 得方块命中点 `stop`；`ProjectileUtil.getEntityCollision(w, p, eye, stop, stretchBox, 过滤)` 找途中活体（排除自己、旁观、已驯服宠物、创造/旁观玩家）。命中实体：先 `le.damage(playerAttack, damage)` + CRIT / DAMAGE_INDICATOR 粒子，以实体位置为爆心；否则以 `stop` / 射程末端为爆心。
3. **爆炸**：`w.createExplosion(p, x, y, z, (float) blastPower, World.ExplosionSourceType.TNT)`，`blastPower = PULSE_BLAST_POWER_MIN(1.0) + 1.3×ratio`（→ 2.3）。原版 TNT 爆炸源负责破坏方块、掉落、范围伤害与击退；抗爆方块自动免疫；遵循 `mobGriefing`。
4. **双环火带**：`ringRadius = 3.4 + 2.2×ratio`（→ 5.6）。`for ring in 0..1`：`rr = ringRadius + ring×0.9`，`30` 个采样点（`a = 2π i/30 + ring×0.11`），`findFireSpot(w, x, centerY, z, 4)` 在爆心同高 ±4 格内找「实心 & 上方空气」的位置，`w.setBlockState(fp, AbstractFireBlock.getState(w, fp), 3)`。撞到非空气方块（天花板 / 树叶下层）立即返回 null 不再向下找。若一整圈都没点着（`placed == 0`，爆心在空中 / 水面）：退化为 `ringRadius` 一圈、上下 ±10 格找地表。
5. **点燃**：`fireR = ringRadius + 1.0`，`Box(±fireR, y−3.0 … y+3.5, ±fireR)` 内所有 `LivingEntity`（`isAlive()`、非旁观）满足 `squaredDistanceTo(hitPos) ≤ fireR²` → `setOnFireFor(PULSE_FIRE_SECONDS=6)`（**包括玩家自己**）。
6. **表现**：`EXPLOSION_EMITTER×1`、`FLAME×48`（散布 ringRadius×0.5）、`LARGE_SMOKE×26`、`LAVA×10`；每 4 个火点补 3 个 FLAME；音效 `ENTITY_GENERIC_EXPLODE 1.7/0.7`、`ENTITY_BLAZE_SHOOT 1.1/0.6`、`ITEM_FIRECHARGE_USE 0.9/0.8`；枪口 `FLAME×14 + CLOUD×12` + `ENTITY_LIGHTNING_BOLT_THUNDER 0.45/1.6`；光束 ELECTRIC_SPARK + END_ROD + FLAME 每 1.25 格采样。
7. 聊天反馈 `msg.brassheart.pulse_fired`「RK 大炮命中：%s 伤害 · 爆炸炸方块 + 一圈火环」。

> 设计取舍：没有手写方块破坏循环，直接复用原版 `World.createExplosion(..., TNT)` —— 掉落、抗爆、`mobGriefing`、进度统计、模组方块兼容全部白拿；火带与点燃则是自写的"沿地表铺环"（原版爆炸不会留火）。

### 3.9 黄铜决斗场生成器（v0.5，`arena/ArenaBuilder`）

`ArenaBuilder.build(ServerPlayerEntity p)` 由 `ArenaBlueprintItem#use` 调用（返回 `SUCCESS` 时消耗 1 个；创造模式不消耗）：

- 常量：`RADIUS=16`（33×33）、`CLEAR_HEIGHT=12`、`WALL_HEIGHT=3`；玩家脚下方块 `c` 为圆心，`y0 = c.getY()`。
- 守卫：`y0 + 12 + 10 > w.getTopY()` → `arena_too_high`；`y0 − 5 ≤ w.getBottomY()` → `arena_too_low`。
- 双重循环 `dx, dz ∈ [−16, 16]`：先铺 `y0−1, y0−2, y0−3` 三层石砖地基；`y0−1` 按 `cheb = max(|dx|,|dz|)` 选地板（见 README / GAMEPLAY 规格表）；`y0…y0+11` 清成空气；`cheb == 16` 处砌围墙 / 门柱 / 四角灯塔（黄铜块 `ModBlocks.BRASS_BLOCK`，凿纹黑石 `CHISELED_POLISHED_BLACKSTONE`，海晶灯 `SEA_LANTERN`）。
- 收尾：`CLOUD×60 + ELECTRIC_SPARK×40` 粒子、`BLOCK_BEACON_ACTIVATE` + `BLOCK_ANVIL_LAND` 音效、`arena_built` 聊天提示、`LOGGER.info` 记坐标与耗时 ms。`setBlockState(..., 2)` 带客户端同步；方块更新标志 2 不触发邻接更新（性能友好）。

### 3.10 新手引导 / 新手礼包（v0.5，`MechManager.onJoin` / `tryEnterMech`）

- `onJoin`：若 `!d.getBoolean("starter_given")` → 置 true、`giveItemStack` 机甲核心×1 + 暗铜燃料块×2 + 铜锭×4、`sendStarterGuide(p)`（`TitleS2CPacket` + `SubtitleS2CPacket` + `TitleFadeS2CPacket(5,80,15)` + 5 行 `sendMessage`）。
- `tryEnterMech`：若 `!d.getBoolean("guide_mech")` → 置 true 并发送 3 条 `mech_guide.1..3`。
- 两个标记都在玩家 NBT 附件里，按存档各一次；老存档升级后第一次进入也会收到礼包。

### 3.11 发条机兵（v0.7，`entity/ClockworkSoldierEntity` + `tools/gen_mob_clockwork.py`）

- **注册**：`ModEntities.CLOCKWORK_SOLDIER`（`EntityType.Builder.create(..., SpawnGroup.MONSTER).setDimensions(0.8F, 1.95F).maxTrackingRange(64)`）；`BrassheartMod` 启动时调用 `ModEntities.register()`；客户端 `BrassheartClient` 里 `EntityRendererRegistry.register` 挂 `ClockworkSoldierRenderer`。
- **自然生成**：`BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, CLOCKWORK_SOLDIER, 10, 1, 2)` —— 主世界所有群系、怪物群权重 10、1–2 只一组；`SpawnRestriction.register(..., ON_GROUND, MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark)`。
- **形态**：继承 `HostileEntity` —— 在 Yarn 1.20.1 里 `HostileEntity extends PathAwareEntity implements Monster`，所以 `instanceof Monster` 判定（烟雾云 `SmokeCloudState`、蒸汽雷 `SteamMineBlockEntity`、过热喷汽 `MechManager`）**对它全部生效**；无需额外 Mixin 或接口声明。
- **AI goals**（`initGoals`）：`SwimGoal`、`MeleeAttackGoal(this, 1.0, true)`、`WanderAroundFarGoal(0.85)`、`LookAtEntityGoal(player, 8)`、`LookAroundGoal`、`RevengeGoal`、`ActiveTargetGoal<PlayerEntity>`。
- **外观**：`gen_mob_clockwork.py` 一份数据产出 `ClockworkSoldierModel.java`（51 cuboid = 头盔 / 躯干 / 双臂 / 双腿，`textureScale 0.25`，与机甲同一套盒式 UV 技巧）+ `clockwork_soldier.png`（128×128：黄铜盔甲、青蓝发光眼与胸核）+ 预览 PNG。
- **粒子 / 音效**：`tick()` 每 14 tick 在背后烟囱位置 `spawnParticles(SMOKE, …)`，偶发 `FLAME`；受击 `ELECTRIC_SPARK` + `ANVIL_LAND`；命中 `CLOUD` + `IRON_GOLEM_ATTACK`；环境音 `IRON_GOLEM_HURT/DEATH`、步伐 `BLOCK_METAL_STEP`。
- **掉落**（`loot_tables/entities/clockwork_soldier.json`）：pool1 `brassheart:gear` 1–2（必掉）；pool2 `brassheart:boiler_core` ×1（`random_chance 0.5`）；pool3 `brassheart:sapphire_shard` 1–2（`random_chance 0.4`）。

### 3.12 后勤三件套（v0.7，`station/SupplyStationBlock` + `SupplyStationBlockEntity` + `StationKind`）

三个方块共用一个方块类、一个方块实体类与一个 `BlockEntityType`（`brassheart:supply_station`）；`kind` 由所属方块（`SupplyStationBlock.kind()`）决定并在构造时缓存；NBT 只存 `Kind`（string）与 `Amount`（float）。`getTicker` 只在服务端运行 `be.serverTick(world, pos)`，用 `world.getTime() % FEED_INTERVAL` / `% REPAIR_INTERVAL` 分频以减少实体扫描。

| 类型 | 容量 | 周期 | 行为 |
|---|---|---|---|
| `PRESSURE_TANK` | 400 | 每 5 tick | `tickTank`：`findMech(sw, pos, true)` 找 **6 格内**（`STATION_RANGE`，平方距离）最近、在机甲形态、耐久 > 0、气压未满的玩家 → 转移 `min(FEED_PER_INTERVAL, amount, 缺额)` 气压（`FEED_PER_INTERVAL = FUEL_BURN_RATE × 5 = 2.0`），`ModNetworking.sendSync` 同步 HUD；每 20 tick 在罐顶 `CLOUD` 粒子 |
| `COAL_FEEDER` | 600 | 每 5 tick | `tickFeeder`：先 `findTank`（`BlockPos.iterate(pos±(4,2,4))` 内最近未满的 `PRESSURE_TANK`）→ 把 2.0 燃料转进罐；找不到罐（或已满）→ 退化为直接给 6 格内机甲补压（同 `tickTank` 逻辑） |
| `REPAIR_STATION` | 200 | 每 10 tick | `tickRepair`：`amount ≥ 1` 时 `findRepairTarget`（6 格内最近、`durability < maxDurability` 的玩家，**不要求**在机甲里）→ `durability + 1`、`amount − 1`；`ELECTRIC_SPARK` 粒子；每 40 tick 播 `ENTITY_IRON_GOLEM_REPAIR` |

- **投料** `onUse(ServerPlayerEntity, ItemStack)`：储气罐 / 添煤器用 `fuelValue(stack)`（煤 40 / 木炭 32 / 暗铜燃料块 120），维修工位用铜锭（`REPAIR_POINT_COPPER = 10`）/ 黄铜锭（`REPAIR_POINT_BRASS = 15`）；非创造模式才 `stack.decrement(1)`；投入量 = `min(热值, 容量 − 当前)`，动作栏 `sendMessage(..., true)` 显示结果，外加音效；其它物品右键只显示当前储量。
- **比较器**：`hasComparatorOutput = true`，`getComparatorOutput = floor(15 × amount / capacity)`（夹在 0..15）。
- **自带掉落**：`loot_tables/blocks/{pressure_tank,coal_feeder,repair_station}.json`（`survives_explosion` 自掉）。
- **配方**：`pressure_tank` ` B /BGB/ B `（B 黄铜锭，G 锅炉核心）；`coal_feeder` ` C /BGB/B B`（C 铜锭，G 铜齿轮）；`repair_station` `B B/IGI/BBB`（I 铁锭）；`sapphire_from_shards`（4 蓝宝石碎片无序 → 蓝宝石）。

### 3.13 v0.7 优化 / 修复点

1. `MechManager.findFireSpot`：火点上方判定由 `aboveState.isAir()` 放宽为 `aboveState.isAir() || aboveState.isReplaceable()` —— 草丛、蕨、藤蔓、雪层等可替换方块不再拦住火环。
2. `MechManager.burnFuel` 重写：先查主手 `getMainHandStack()`，没有可烧燃料再查副手 `getOffHandStack()`；`fuelValueOf(ItemStack)` 统一查热值；提示用的物品名先 `getName().copy()` 再 `decrement(1)`（原来的 `getName()` 返回的是随堆叠数量变化的实时文本，减到 0 后渲染成 `Air`）。
3. `MechManager.onJoin`：若 `durability ≤ 0`，补一次 `clearModifiers()` + 清除残留状态效果（防止上次退出时卡着修饰符 / 效果）。
4. `sendStarterGuide` 追加 `msg.brassheart.guide.5`（发条机兵 + 后勤三件套提示）；`zh_cn.json` / `en_us.json` 各 129 键。
5. `MechBalance` 新增 `STATION_RANGE = 6.0`、`REPAIR_POINT_COPPER = 10`、`REPAIR_POINT_BRASS = 15`。

### 3.14 高压冷凝器与副武器（v0.8，`mech/SecondaryManager` + `ModItems.CONDENSER`）

- **升级件**：`CONDENSER = register("condenser", new UpgradeItem(..., "condenser"))`（`Rarity.RARE`），配方 `condenser.json`：`RBR/GSG/RBR`（R 红石、B 黄铜锭、G 铜齿轮、S 蓝宝石）；`UpgradeItem.tooltip` 三分支；`MechManager.tryApplyUpgrade` 加 `"condenser"` 分支 → `up_condenser = true` + `msg.brassheart.upgrade_condenser`。
- **产热减免**：`MechManager.addHeat(p, d, x)` 乘 `CONDENSER_HEAT_GAIN_MULT(0.75)`（`up_condenser` 时）再调 `addHeatRaw`；`addHeatPublic` 供外部 / 副武器调用。**散热**：自然散热 `COOL_NATURAL × 1.6`（`tickPlayer`）；泄压 `COOL_VENT × 1.35`（`vent > 0` 分支）。
- **解锁与发射**：`SecondaryManager.switchWeapon(p)`（X）：`mech && up_condenser` 即可切换（**机动形态也能预先切**，未装冷凝器 → `secondary_locked`），`next = (secondary == NET ? ROCKET : NET)` → 存 NBT + 拨杆音 + 回执 `secondary_switched`（`hud.brassheart.sec.net` / `hud.brassheart.sec.rocket`）+ `sendSync`。`SecondaryManager.fire(p)`（C）：未装冷凝器 → `secondary_locked`；`!MechManager.weaponsReady(p, d)` → 直接返回（`weaponsReady` 负责提示 未锚定 `need_anchor` / 过热 / 泄压中 / 护盾展开中）；按 `secondary` 分派 `fireRocket` / `fireNet`。
- **`fireRocket`**：`rocket_cd > 0` → `sec_cd`（剩余秒，向上取整）；`pressure < ROCKET_COST` → `no_pressure` + 铁砧音；否则扣 18 气、`rocket_cd = 60`、`addHeatPublic(…, ROCKET_HEAT)`；起点 = 眼位 + 视线 × 1.4 + (0, −0.15, 0)；`findNearestMonster(w, start, 36, 0.0)`（`Monster && isAlive() && !isSpectator() && !已驯服`）→ `ROCKETS.add(new Rocket(w, uuid, start, look × 0.95, targetUuid))`；发射 FLAME ×10 + CLOUD ×14 + ELECTRIC_SPARK ×8 + `FIREWORK_ROCKET_LAUNCH` + `BLAZE_SHOOT`；回执 `rocket_locked`（带目标名）/ `rocket_fire`。
- **`fireNet`**：冷却 / 气压检查同理（`net_cd` / `NET_COST 22` / `NET_HEAT 10`）；`w.raycast(RaycastContext(eye, eye + look × NET_RANGE, COLLIDER, NONE, p))` 取落点 `center`，再从落点方块向下最多 8 格找第一个实心方块，中心落在其顶面 +1.02；`FIELDS.add(new NetField(w, p.getUuid(), center))`；抛射轨迹一串 `ELECTRIC_SPARK`（每 0.6 格一点）+ 落地 48 点电火花展开环 + `CONDUIT_ACTIVATE` + `BEACON_POWER_SELECT`；回执 `net_fire`（「电磁网已展开：4.5 格内持续 5 秒…」）。
- **Rocket tick**（`tickRockets`）：每 tick `pos += dir × ROCKET_SPEED`；目标仍存活且是 `Monster` 就继续追，否则**在火箭周围 20 格内重新索敌**；按 `ROCKET_TURN_RATE(0.22 rad/t)` 球面插值限速转向（`t = min(1, TURN_RATE / ang)`）；命中盒 `next ± ROCKET_HIT_RADIUS(1.3)` 内有 `Monster`，或下一格方块有碰撞箱 → `explodeAt()`：对 `ROCKET_BLAST_RADIUS(3.2)` 内 `Monster` 按距离线性衰减 `14 × (1 − 0.6·d/R)`（边缘 40%）伤害（`playerAttack` 归因）+ 击退 `0.85 × (1 − 0.45·d/R)`（并给 0.38 的向上分量）+ `setOnFireFor(4s)`；粒子 EXPLOSION_EMITTER ×1 + EXPLOSION ×2 + FLAME ×36 + LARGE_SMOKE ×22 + CLOUD ×26 + ELECTRIC_SPARK ×16，音效 `ENTITY_GENERIC_EXPLODE` + `BLAZE_SHOOT`，**不调用 createExplosion，不炸方块**；到 `ROCKET_MAX_TICKS(140)` 自爆。尾迹每 tick SMOKE + FLAME，每 2 tick ELECTRIC_SPARK。
- **NetField tick**（`tickFields`）：外环 3 颗 `ELECTRIC_SPARK` 随 `age × 0.38` 旋转；每 4 t 内部 4 颗随机跳动电弧；每 `NET_INTERVAL(10)` t 对**水平距离 ≤ `NET_RADIUS(4.5)`、中心上下 ±3 格**的 `Monster`（排除已驯服）：3 伤（`playerAttack`）+ `Slowness III`（放大器 2，30 t）+ `Glowing`（60 t）+ 电火花 ×14 / END_ROD ×2 + `CONDUIT_AMBIENT`；到期 20 点 CLOUD 环 + `BEACON_DEACTIVATE`。
- **持久化 / 清理**：NBT `secondary` / `rocket_cd` / `net_cd`；`tickRockets` / `tickFields` 内清理世界已卸载 / 过期（`age > ROCKET_MAX_TICKS` / `≥ NET_DURATION`）的条目；`MechManager` 每 tick 扣 `rocket_cd` / `net_cd`，服务器 `ticks == 0` → `SecondaryManager.clearAll()`；`onRespawn` 清两个冷却。

### 3.15 机兵三兵种（v0.8，`ClockworkSoldierEntity.Variant`）

- `TrackedData<Integer> VARIANT`（`DataTracker.registerData(..., INTEGER)`，初始 0）；`setVariant` / `applyVariantStats(heal)` 统一改 6 条属性（`MAX_HEALTH` / `MOVEMENT_SPEED` / `ATTACK_DAMAGE` / `ARMOR` / `FOLLOW_RANGE` / `KNOCKBACK_RESISTANCE`）与 `experiencePoints`。
- `readCustomDataFromNbt`：**先**读 `Variant` → `dataTracker.set` + `applyVariantStats(false)`，**再** `super.readCustomDataFromNbt`（Health 才不会被旧的 28 上限截断）；无 `Health` 键时补满。
- `initialize`：仅 `SpawnReason.NATURAL` / `CHUNK_GENERATION` 且 `entityNbt == null || !contains("Variant")` 时掷骰：`roll < 10` 队长，`roll < 35` 弩炮。（Yarn 1.20.1 无 `SpawnReason.REINFORCEMENTS` 常量，未列。）`/summon` 默认 SpawnReason.COMMAND 不掷骰 → 默认基础型，NBT `{Variant:1/2}` 指定。
- AI：`SoldierMeleeGoal extends MeleeAttackGoal(1.0, false)`、`BallistaShootGoal extends ProjectileAttackGoal(this, 1.0, 45, 20.0F)`，`canStart / shouldContinue` 均按 `getVariant()` 过滤；`attack(LivingEntity, float)` 生成 `ArrowEntity(sw, this)`：`setDamage(4)`、`setCritical(true)`、`setVelocity(dx, dy + horiz×0.012, dz, 1.6F, 2.5F)`、`ITEM_CROSSBOW_SHOOT` + CLOUD + ELECTRIC_SPARK 枪口粒子。
- 渲染：`ClockworkSoldierRenderer.getTexture()` 按 Variant 选三张贴图之一；`scale()` 用 `entity.renderScale()`；贴图由 `tools/gen_mob_variants.py` 把原 `clockwork_soldier.png` 的暖色带（H 12°–62°）整体旋到目标色相：弩炮 195°（青蓝青铜）、队长 −8°（赤铜绯红），保留青色宝石。
- 掉落：基础 loot table 不变；`dropLoot` 追加——队长 `GEAR×2..4`、`BOILER_CORE×1`、60% `SAPPHIRE×1`；弩炮 `SAPPHIRE_SHARD×1..2`。`tryAttack` 对队长追加 EXPLOSION 粒子 + 爆炸音；`getHurtSound` 队长用 `IRON_GOLEM_DAMAGE`。

### 3.16 火 + 蒸汽联动（v0.8，`MechManager.startVent`）

`startVent` 的蒸汽爆发循环里对每个受击 `le`：`boolean burning = le.isOnFire();` `burstDmg = VENT_BURST_DAMAGE + (burning ? VENT_FIRE_BONUS_DAMAGE : 0)` → 伤害后若 `burning`：`le.extinguish()`、`fireSynergy = true`、CLOUD ×16 + LARGE_SMOKE ×6 + `ENTITY_GENERIC_EXTINGUISH_FIRE`。随后遍历 `BlockPos.iterate(base ± (4, 1..2, 4))`：`AbstractFireBlock` 且平方距离 ≤ `VENT_FIRE_EXTINGUISH_RADIUS²(3.5²)` → 换 `AIR` + CLOUD ×3 + `fireOut++`。`fireSynergy || fireOut > 0` 时 `msg(p, "msg.brassheart.vent_steam_fire", fireOut)`。

### 3.17 其余 v0.8 改动清单

1. `MechHud`：`hasCondenser` 时面板高 90 → 102；徽标三枚；标题后缀 `hud.brassheart.model.condenser_suffix`；副武行 y+82（`hud.brassheart.sec.rocket` / `sec.net` + `secondary_hint`）；底部条加 `bar_secondary_cd`（优先级 charge > pulseCd > shield > secondaryCd）。
2. `MechFeatureRenderer.copyTransform`：`upCondenserBoiler` 传 `condenser` 布尔；`MechModel` 新部件 `up_condenser_boiler`（发光层 `glow="condense"` 冰绿）。
3. `BrassheartClient.pressed(client, kb, idx)`：`down = currentScreen == null && kb.isPressed(); edge = down && !keyDown[idx]; while (kb.wasPressed()) queued = true; return edge || queued;`——`isPressed()` 上升沿与 `wasPressed()` 队列双通道（合成按键 / 输入法干扰时仍能触发）。
4. `sendStarterGuide` 追加 `msg.brassheart.guide.6`（三兵种 + 冷凝器 / 副武器提示）；`zh_cn` / `en_us` 各 152 键。
5. `gradle.properties`：`mod_version=0.8.0`。

## 4. 构建与资源生成

```bash
gradle build --no-daemon       # fabric-loom 1.10.5, Gradle 8.14.3, JDK 17（克隆即可构建）
```

重新生成全部程序化资源（可选）：

```bash
python -m pip install numpy pillow
python tools/gen_assets.py     # gen_textures.py → gen_mech_model.py
```

- 仓库已提交贴图与模型图集（`mech.png` / `mech_glow.png`）及 `MechModel.java`；`tools/` 下的生成器可确定性复现它们（逐字节一致）。
- `gen_textures.py` 输出：13 个物品贴图（64×64，v0.5 新增 `arena_blueprint.png`，v0.7 新增 `boiler_core.png` / `sapphire_shard.png`）、方块贴图（32×32：`brass_block.png`、`steam_mine.png`，v0.7 新增 `pressure_tank.png` / `coal_feeder.png` / `repair_station.png`）、两个状态效果图标（18×18）。
- `gen_mech_model.py` 输出：`mech.png`、`mech_glow.png`、`MechModel.java`（18 部件 / 159 cuboid；v0.8 新盒 `default_rng(20261225)`，前 153 盒随机流不变），以及 `deliverables/previews/` 下的四视图 / 五形态图鉴（仓库外）。
- `gen_mob_clockwork.py`（v0.7）输出：`ClockworkSoldierModel.java`（51 cuboid）、`clockwork_soldier.png`（128×128，`assets/brassheart/textures/entity/`）与预览 `deliverables/previews/21_brassheart_v0.7_发条机兵贴图.png`。
- `gen_mob_variants.py`（v0.8）输出：`clockwork_ballista.png`、`clockwork_captain.png`（128×128）与预览 `deliverables/previews/23_brassheart_v0.8_机兵变体贴图.png`；`gen_textures.py` 新增 `gen_condenser()` → `textures/item/condenser.png` + 预览 `22_brassheart_v0.8_高压冷凝器.png`。
- 材质包工程独立于模组：`resourcepack-nebula-cream/tools/{gen_leaves_v4.py, gen_steam_overworld_v4.py, gen_pack_v2.py, build_packs_v30.py}`（不在本仓库）。
- CI：[`.github/workflows/build.yml`](../.github/workflows/build.yml) 在 push / PR 时自动 `gradle build` 并上传 `build/libs/*.jar` 为 artifact；推送 `v*` 标签时 `release` job 用 `softprops/action-gh-release` 发布 Release。

## 5. 已知限制 / 以后想做的

- 第一人称隐藏自身外甲（`MechFeatureRenderer` 对本地玩家第一人称直接 return）。
- `MechModel` 使用 `TexturedModelData` 而非 `EntityModel` 的官方分层装备管线，玩家皮肤仍会被渲染器绘制在机甲内部（被外甲完全遮住）。
- 暂时没有 Mixin；如果将来要拦"护盾反弹弹射物"或"轨道滑行"，再评估 Mixin 方案。
- **锚定左键霰弹依赖原版回调**：`ACT_SHOOT` 由 `AttackBlockCallback` / `AttackEntityCallback` 发出，准星射线落空（对天空 / 超距）时原版不触发回调 → 不发射（v0.9 拟在客户端 tick 里补一条「锚定 + attackKey 上升沿 + hitResult == null」的兜底）。
- 副武器（追踪火箭 / 电磁网）只认 `Monster` 且不破坏方块；追踪火箭 36 格索敌、无目标时直飞 7 s 自爆。`secondary` 跨会话保留，但锚定不跨会话（重登后需重新按 V 才能发射）。
- 机兵三兵种：弩炮机兵的 `ProjectileAttackGoal` 射箭路径与队长近战数值（8 伤 / 击退抗性 0.5）**尚未在实机中逐项验证**（v0.8 实机验证了兵种命名、贴图、体型、召唤与自然生成掷骰代码路径）；自然生成概率 25% / 10% 未经统计采样。
- 火 + 蒸汽联动的触发瞬间（7 伤 / 蒸灭 / 灭火 / 文案）在实机里未拍到（见 ROADMAP §16.6）；代码路径与常量已核对。
- 烟雾判定只认 `Monster`；可配置化（白名单/标签）留给后续版本。（发条机兵继承 `HostileEntity`，原版 `HostileEntity implements Monster`，因此天然被烟雾 / 蒸汽雷 / 过热喷汽识别。）
- RK 大炮的爆炸与火环完全走原版 `createExplosion(TNT)` + `AbstractFireBlock.getState`，因此在 `mobGriefing false` 时不破坏方块、`doFireTick false` 时火不灭；没有做"仅玩家自己可破坏"的领地保护钩子。
- 后勤三件套只读写本模组 `MechData`（玩家 NBT `brassheart:mech`），不暴露 API 给其它模组的能量 / 机器；`findMech` 只匹配在机甲形态（`mech=true`）且耐久 > 0 的玩家（维修工位例外：待机机体也能修）。
- 发条机兵 AI 使用原版 goals；无自定义寻路、无远程攻击、无群组战术。刷怪权重 10 是全群系统一的，可通过数据包 / 其它模组调整。
- 配套材质包 NebulaCream 3.0.1（仓库外）为 10 种树叶加了无 `tintindex` 的 `cube_all` 模型：这是为了绕开"群系染色把贴图染成橄榄褐"与"Sodium 内置 `fabric` 包灰白叶贴图覆盖用户包"两处问题；副作用是该材质包下树叶不再随群系变色（暖温带 / 沼泽同色）。