# 技术说明 · Technical Notes

> 面向想读代码 / 二次开发的读者。对应版本 **v0.4.1**，Fabric 1.20.1 + Yarn 映射。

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
                    │ MechManager（约 1050 行，全部玩法逻辑）                                  │
                    │   · tryEnterMech / toggleAnchor / exitMech / ejectMech                  │
                    │   · shootShotgun / startCharge / releaseCharge / doPunch / toggleShield │
                    │   · startVent / tryApplyUpgrade / tryRepair / tickPlayer                │
                    │ MechData → 玩家 NBT 附件 brassheart:mech（fabric-data-attachment-api-v1）│
                    └────────────────────────────────────────────────────────────────────────┘
```

## 2. 模块清单

| 文件 | 职责 |
|---|---|
| `BrassheartMod.java` | 注册方块/物品/效果/创造页签/网络/数据附件；挂接服务端事件 |
| `mech/MechBalance.java` | 全部数值常量（唯一数值来源） |
| `mech/MechData.java` | 取得/初始化玩家 NBT 附件 `brassheart:mech`（`copyOnDeath`） |
| `mech/MechManager.java` | 状态机、技能、资源 tick、伤害拦截、维修、升级 |
| `mech/ModNetworking.java` | `action` 与 `sync` 两个通道的协议编解码 |
| `registry/ModItems.java` | 9 个物品（含 `MechCoreItem`、`UpgradeItem` 两个内部类） |
| `registry/ModBlocks.java` | 黄铜块、蒸汽雷方块与方块实体类型 |
| `registry/ModEffects.java` | `mech_mode`、`anchored` 两个状态效果（仅用于渲染/判定） |
| `registry/ModItemGroups.java` | 创造模式物品栏页签「铜芯 Brassheart」 |
| `trap/SmokeBombItem.java` | 烟雾弹投掷逻辑（射线找落点，最远 12 格） |
| `trap/SmokeCloudState.java` | 烟雾云世界存档（`PersistentState`）、tick 计时、debuff 与 `isInSmoke()` |
| `trap/SteamMineBlock.java` / `SteamMineBlockEntity.java` | 蒸汽雷放置、引信、触发与爆炸 |
| `client/BrassheartClient.java` | 按键、点击拦截、网络接收、台阶辅助 |
| `client/ClientMech.java` | 客户端状态快照单例 |
| `client/MechHud.java` | HUD 渲染（三条资源 + 状态行 + 蓄力条 + 护盾倒计时） |
| `client/MechFeatureRenderer.java` | 玩家外甲层：第一遍 cutout + 第二遍 EYES 发光层；锚定姿态变换 |
| `client/MechModel.java` | **自动生成**的 97-cuboid 模型定义（`TexturedModelData`） |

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

### 3.4 模型与贴图管线（v0.4）

`tools/gen_mech_model.py` 用一份纯 Python 的"盒子 + 材质"数据同时产出：

1. `mech.png`（1024×1024 RGBA）：每个 cuboid 的 6 个面按 `FACE_SHADE` 做三段渐变、抖动、拉丝、倒角、接缝、铆钉与格栅绘制；
2. `mech_glow.png`（1024×1024）：只保留发光像素（眼罩、核心宝石、炉栅、表盘、余烬、腿灯），alpha 以外全透明；
3. `MechModel.java`：`ModelPartBuilder.cuboid(x,y,z,w,h,d,new Dilation(0), 0.25F, 0.25F).uv(u//4, v//4)`；
4. 四视图预览图（numpy 软件光栅化）。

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
- `gen_textures.py` 输出：9 个物品贴图（64×64）、`brass_block.png` 与 `steam_mine.png`（32×32）、两个状态效果图标（18×18）。
- `gen_mech_model.py` 输出：`mech.png`、`mech_glow.png`、`MechModel.java`，以及 `deliverables/previews/` 下的四视图预览（仓库外）。
- CI：[`.github/workflows/build.yml`](../.github/workflows/build.yml) 在 push / PR 时自动 `gradle build` 并上传 `build/libs/*.jar` 为 artifact。

## 5. 已知限制 / 以后想做的

- 第一人称隐藏自身外甲（`MechFeatureRenderer` 对本地玩家第一人称直接 return）。
- `MechModel` 使用 `TexturedModelData` 而非 `EntityModel` 的官方分层装备管线，玩家皮肤仍会被渲染器绘制在机甲内部（被外甲完全遮住）。
- 暂时没有 Mixin；如果将来要拦"护盾反弹弹射物"或"轨道滑行"，再评估 Mixin 方案。
- 烟雾判定只认 `Monster`；可配置化（白名单/标签）留给后续版本。