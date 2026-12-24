# 技术说明 · Technical Notes

> 面向想读代码 / 二次开发的读者。对应版本 **v0.6.0**，Fabric 1.20.1 + Yarn 映射。

---

## 1. 架构总览

```
                    ┌──────────────────────────── 客户端 (client/) ───────────────────────────┐
 按键/点击 ───────► BrassheartClient ──► C2S brassheart:action (byte) ─┐
                    │   · KeyBinding: V R Z B G                             │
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
                    └────────────────────────────────────────────────────────────────────────┘
```

## 2. 模块清单

| 文件 | 职责 |
|---|---|
| `BrassheartMod.java` | 注册方块/物品/效果/创造页签/网络/数据附件；挂接服务端事件 |
| `mech/MechBalance.java` | 全部数值常量（唯一数值来源） |
| `mech/MechData.java` | 取得/初始化玩家 NBT 附件 `brassheart:mech`（`copyOnDeath`） |
| `mech/MechManager.java` | 状态机、技能（含 RK 大炮 `firePulseBlast`）、资源 tick、伤害拦截、维修、升级、新手引导 |
| `arena/ArenaBuilder.java` | 黄铜决斗场生成器：33×33 地板 / 3 格围墙 / 四面大门 / 四角灯塔 / 清空上方 12 格（v0.5） |
| `mech/ModNetworking.java` | `action` 与 `sync` 两个通道的协议编解码 |
| `registry/ModItems.java` | 10 个物品（含 `MechCoreItem`、`UpgradeItem`、`ArenaBlueprintItem` 内部类） |
| `registry/ModBlocks.java` | 黄铜块、蒸汽雷方块与方块实体类型 |
| `registry/ModEffects.java` | `mech_mode`、`anchored` 两个状态效果（仅用于渲染/判定） |
| `registry/ModItemGroups.java` | 创造模式物品栏页签「铜芯 Brassheart」 |
| `trap/SmokeBombItem.java` | 烟雾弹投掷逻辑（射线找落点，最远 12 格） |
| `trap/SmokeCloudState.java` | 烟雾云世界存档（`PersistentState`）、tick 计时、debuff 与 `isInSmoke()` |
| `trap/SteamMineBlock.java` / `SteamMineBlockEntity.java` | 蒸汽雷放置、引信、触发与爆炸 |
| `client/BrassheartClient.java` | 按键、点击拦截、网络接收、台阶辅助 |
| `client/ClientMech.java` | 客户端状态快照单例 |
| `client/MechHud.java` | HUD 渲染：型号标题行 + 三条资源 + 状态行 + 升级标记 + 带标签的进度条（蓄力 / 脉冲冷却 / 护盾） |
| `client/MechFeatureRenderer.java` | 玩家外甲层：第一遍 cutout + 第二遍 EYES 发光层；锚定姿态变换 |
| `client/MechModel.java` | **自动生成**的 153-cuboid 模型定义（`TexturedModelData`） |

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
| `brassheart:action` | C2S | `byte`：1 锚定 / 2 泄压 / 3 下机甲 / 4 霰弹 / 5 蓄力开始 / 6 蓄力结束 / 7 护盾 / 8 液压拳 |
| `brassheart:sync` | S2C | `bool mech, anchored, overheated, venting, shield` → `int flags`（1 蓝宝石导管 / 2 加厚装甲）→ `float pressure, heat, durability, charge(0..1 或 -1), pulseCd(0..1), shieldFrac(0..1)` |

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
- `gen_textures.py` 输出：10 个物品贴图（64×64，v0.5 新增 `arena_blueprint.png`）、`brass_block.png` 与 `steam_mine.png`（32×32）、两个状态效果图标（18×18）。
- `gen_mech_model.py` 输出：`mech.png`、`mech_glow.png`、`MechModel.java`（153 cuboid），以及 `deliverables/previews/` 下的四视图 / 四形态图鉴（仓库外）。
- 材质包工程独立于模组：`resourcepack-nebula-cream/tools/{gen_leaves_v4.py, gen_steam_overworld_v4.py, gen_pack_v2.py, build_packs_v30.py}`（不在本仓库）。
- CI：[`.github/workflows/build.yml`](../.github/workflows/build.yml) 在 push / PR 时自动 `gradle build` 并上传 `build/libs/*.jar` 为 artifact；推送 `v*` 标签时 `release` job 用 `softprops/action-gh-release` 发布 Release。

## 5. 已知限制 / 以后想做的

- 第一人称隐藏自身外甲（`MechFeatureRenderer` 对本地玩家第一人称直接 return）。
- `MechModel` 使用 `TexturedModelData` 而非 `EntityModel` 的官方分层装备管线，玩家皮肤仍会被渲染器绘制在机甲内部（被外甲完全遮住）。
- 暂时没有 Mixin；如果将来要拦"护盾反弹弹射物"或"轨道滑行"，再评估 Mixin 方案。
- 烟雾判定只认 `Monster`；可配置化（白名单/标签）留给后续版本。
- RK 大炮的爆炸与火环完全走原版 `createExplosion(TNT)` + `AbstractFireBlock.getState`，因此在 `mobGriefing false` 时不破坏方块、`doFireTick false` 时火不灭；没有做"仅玩家自己可破坏"的领地保护钩子。
- 配套材质包 NebulaCream 3.0.1（仓库外）为 10 种树叶加了无 `tintindex` 的 `cube_all` 模型：这是为了绕开"群系染色把贴图染成橄榄褐"与"Sodium 内置 `fabric` 包灰白叶贴图覆盖用户包"两处问题；副作用是该材质包下树叶不再随群系变色（暖温带 / 沼泽同色）。