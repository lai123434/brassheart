package com.brassheart.mech;

import com.brassheart.BrassheartMod;
import com.brassheart.registry.ModEffects;
import com.brassheart.registry.ModItems;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * 《铜芯》服务器端机甲逻辑：变形、锚定、技能、护盾、升级、过热、燃料、耐久、同步。
 *
 * v0.2 新增：蒸汽护盾（C 键）、泄压喷汽爆发、液压拳（机动左键）、两种永久升级。
 */
public final class MechManager {
    private MechManager() {
    }

    private static final UUID SPEED_ID = UUID.fromString("b7a1c0de-0001-4b1e-9a01-000000000001");
    private static final UUID ARMOR_ID = UUID.fromString("b7a1c0de-0002-4b1e-9a01-000000000002");
    private static final UUID KB_ID = UUID.fromString("b7a1c0de-0003-4b1e-9a01-000000000003");

    // ------------------------------------------------------------------ 事件入口

    public static void tickServer(MinecraftServer server) {
        // v0.8：每个存档 tick 从 0 开始——清掉上一个世界残留的副武器模拟体
        if (server.getTicks() == 0) {
            SecondaryManager.clearAll();
        }
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            try {
                tickPlayer(p);
            } catch (Exception ex) {
                BrassheartMod.LOGGER.error("tickPlayer failed for {}", p.getName().getString(), ex);
            }
        }
        // v0.8 副武器：追踪火箭推进 / 电磁网放电
        SecondaryManager.tick(server);
    }

    public static boolean onAllowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayerEntity p)) {
            return true;
        }
        NbtCompound d = MechData.get(p);
        if (!d.getBoolean("mech")) {
            return true;
        }
        if (source.isOf(DamageTypes.OUT_OF_WORLD)) {
            return true; // /kill、虚空照常
        }
        // v0.2 蒸汽护盾：展开期间挡下一切弹射物（箭、火球、三叉戟、恶魂火球……）
        if (d.getBoolean("shield")
                && (source.isIn(DamageTypeTags.IS_PROJECTILE) || source.getSource() instanceof ProjectileEntity)) {
            ServerWorld sw = p.getServerWorld();
            Vec3d from = source.getSource() != null ? source.getSource().getPos() : p.getPos().add(0, 1.2, 0);
            Vec3d dir = p.getPos().subtract(from);
            if (dir.lengthSquared() > 1e-4) {
                dir = dir.normalize();
            }
            sw.spawnParticles(ParticleTypes.CLOUD, p.getX() + dir.x * 0.9, p.getY() + 1.2 + dir.y, p.getZ() + dir.z * 0.9,
                    10, 0.25, 0.25, 0.25, 0.05);
            sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, p.getX() + dir.x * 0.9, p.getY() + 1.2, p.getZ() + dir.z * 0.9,
                    6, 0.25, 0.25, 0.25, 0.08);
            sw.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(),
                    SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.PLAYERS, 0.9F, 1.3F);
            msg(p, "msg.brassheart.shield_block");
            return false;
        }
        float mult = 1f;
        var attacker = source.getAttacker();
        if (attacker != null && attacker != p) {
            Vec3d to = attacker.getPos().subtract(p.getPos());
            to = new Vec3d(to.x, 0, to.z);
            Vec3d look = p.getRotationVec(1f);
            look = new Vec3d(look.x, 0, look.z);
            if (to.lengthSquared() > 1e-4 && look.lengthSquared() > 1e-4
                    && to.normalize().dotProduct(look.normalize()) < -0.25) {
                mult = MechBalance.BACKSTAB_MULT;
            }
        }
        float cost = Math.max(1f, amount) * mult;
        float dur = Math.max(0f, d.getFloat("durability") - cost);
        d.putFloat("durability", dur);

        ServerWorld w = p.getServerWorld();
        w.spawnParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1.4, p.getZ(), 8, 0.4, 0.5, 0.4, 0.12);
        w.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(),
                SoundEvents.ENTITY_IRON_GOLEM_HURT, SoundCategory.PLAYERS, 0.6F, 1.15F);

        if (dur <= 0f) {
            ejectMech(p, d);
        } else if (mult > 1f) {
            msg(p, "msg.brassheart.backstab", (int) Math.ceil(dur));
        }
        ModNetworking.sendSync(p, d);
        return false;
    }

    public static void onJoin(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        if (d.getBoolean("mech")) {
            if (d.getFloat("durability") <= 0f) {
                // 上次下线时已经处于损毁状态
                d.putBoolean("mech", false);
                d.putBoolean("anchored", false);
                clearModifiers(p); // v0.7：顺手清掉残留的机甲属性修饰符
                removeEffects(p);
            } else {
                d.putBoolean("anchored", false); // 跨会话不保持锚定
                d.putInt("charging", -1);
                applyModifiers(p, d);
                refreshEffects(p, d);
            }
        } else {
            clearModifiers(p);
            removeEffects(p);
        }
        d.putBoolean("shield", false);
        d.putInt("shield_ticks", 0);
        // v0.5 新手礼包：每个存档第一次进服送 1 个机甲核心 + 2 块暗铜燃料 + 4 个铜锭（修机甲用），并弹一次上手引导
        if (!d.getBoolean("starter_given")) {
            d.putBoolean("starter_given", true);
            p.giveItemStack(new ItemStack(ModItems.MECH_CORE));
            p.giveItemStack(new ItemStack(ModItems.DARK_COPPER_FUEL, 2));
            p.giveItemStack(new ItemStack(Items.COPPER_INGOT, 4));
            sendStarterGuide(p);
        }
        ModNetworking.sendSync(p, d);
    }

    /** v0.5 首次进服引导：标题 + 4 行聊天提示 */
    public static void sendStarterGuide(ServerPlayerEntity p) {
        p.networkHandler.sendPacket(new TitleS2CPacket(Text.translatable("msg.brassheart.guide.title")));
        p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.translatable("msg.brassheart.guide.subtitle")));
        p.networkHandler.sendPacket(new TitleFadeS2CPacket(5, 80, 15));
        p.sendMessage(Text.translatable("msg.brassheart.starter_kit"), false);
        p.sendMessage(Text.translatable("msg.brassheart.guide.1"), false);
        p.sendMessage(Text.translatable("msg.brassheart.guide.2"), false);
        p.sendMessage(Text.translatable("msg.brassheart.guide.3"), false);
        p.sendMessage(Text.translatable("msg.brassheart.guide.4"), false);
        p.sendMessage(Text.translatable("msg.brassheart.guide.5"), false);
        p.sendMessage(Text.translatable("msg.brassheart.guide.6"), false);
    }

    public static void onDisconnect(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        if (d.getBoolean("anchored")) {
            d.putBoolean("anchored", false);
            d.putInt("charging", -1);
        }
        d.putBoolean("shield", false);
        d.putInt("shield_ticks", 0);
    }

    public static void onRespawn(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        d.putBoolean("mech", false);
        d.putBoolean("anchored", false);
        d.putBoolean("shield", false);
        d.putInt("shield_ticks", 0);
        d.putInt("charging", -1);
        d.putInt("vent", 0);
        d.putBoolean("overheated", false);
        d.putInt("rocket_cd", 0);
        d.putInt("net_cd", 0);
        if (d.getFloat("durability") <= 0f) {
            d.putFloat("durability", maxDurability(d));
        }
        clearModifiers(p);
        removeEffects(p);
        ModNetworking.sendSync(p, d);
    }

    // ------------------------------------------------------------------ 每 tick 逻辑

    private static void tickPlayer(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        if (!d.getBoolean("mech")) {
            float h = d.getFloat("heat");
            if (h > 0f) {
                d.putFloat("heat", Math.max(0f, h - 0.5f));
            }
            return;
        }
        if (p.isDead() || !p.isAlive()) {
            exitMech(p, d, true);
            return;
        }
        ServerWorld w = p.getServerWorld();

        refreshEffects(p, d);

        // 锚定：锁死位置
        if (d.getBoolean("anchored")) {
            p.setVelocity(Vec3d.ZERO);
            p.fallDistance = 0f;
            double dx = p.getX() - d.getDouble("ax");
            double dy = p.getY() - d.getDouble("ay");
            double dz = p.getZ() - d.getDouble("az");
            if (dx * dx + dy * dy + dz * dz > 0.09) {
                p.requestTeleport(d.getDouble("ax"), d.getDouble("ay"), d.getDouble("az"));
            }
        }
        // 机甲内不溺水
        if (p.getAir() < 250) {
            p.setAir(300);
        }

        if (d.getInt("shot_cd") > 0) {
            d.putInt("shot_cd", d.getInt("shot_cd") - 1);
        }
        if (d.getInt("pulse_cd") > 0) {
            d.putInt("pulse_cd", d.getInt("pulse_cd") - 1);
        }
        if (d.getInt("punch_cd") > 0) {
            d.putInt("punch_cd", d.getInt("punch_cd") - 1);
        }
        // v0.8 副武器冷却
        if (d.getInt("rocket_cd") > 0) {
            d.putInt("rocket_cd", d.getInt("rocket_cd") - 1);
        }
        if (d.getInt("net_cd") > 0) {
            d.putInt("net_cd", d.getInt("net_cd") - 1);
        }

        // 泄压阀 / 自然冷却
        int vent = d.getInt("vent");
        float heat = d.getFloat("heat");
        boolean condenser = d.getBoolean("up_condenser");
        if (vent > 0) {
            heat = Math.max(0f, heat - MechBalance.COOL_VENT * (condenser ? MechBalance.CONDENSER_COOL_VENT_MULT : 1f));
            vent -= 1;
            d.putFloat("heat", heat);
            d.putInt("vent", vent);
            d.putInt("charging", -1);
            w.spawnParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1.6, p.getZ(),
                    3, 0.35, 0.25, 0.35, 0.03);
            if (w.getTime() % 10 == 0) {
                w.playSound(null, p.getX(), p.getY() + 1.2, p.getZ(),
                        SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.PLAYERS, 0.5F, 1.3F);
            }
            if (vent <= 0 || heat <= 0f) {
                d.putInt("vent", 0);
                msg(p, "msg.brassheart.vent_done");
            }
        } else if (heat > 0f) {
            float rate = d.getBoolean("overheated") ? MechBalance.COOL_OVERHEAT_NATURAL : MechBalance.COOL_NATURAL;
            if (condenser) {
                rate *= MechBalance.CONDENSER_COOL_NATURAL_MULT; // v0.8 高压冷凝器：自然散热 +60%
            }
            d.putFloat("heat", Math.max(0f, heat - rate));
        }

        // 蒸汽护盾（v0.2）：每 tick 烧 0.4 气压（8/秒），最长 12 秒
        if (d.getBoolean("shield")) {
            int st = d.getInt("shield_ticks") + 1;
            float pr = Math.max(0f, d.getFloat("pressure") - MechBalance.SHIELD_COST_PER_TICK);
            d.putFloat("pressure", pr);
            d.putInt("shield_ticks", st);
            String offKey = null;
            if (d.getBoolean("overheated") || d.getInt("vent") > 0) {
                offKey = "msg.brassheart.shield_off";
            } else if (pr <= 0f) {
                offKey = "msg.brassheart.shield_no_pressure";
            } else if (st >= MechBalance.SHIELD_MAX_TICKS) {
                offKey = "msg.brassheart.shield_timeout";
            }
            if (offKey != null) {
                d.putBoolean("shield", false);
                d.putInt("shield_ticks", 0);
                msg(p, offKey);
                w.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(),
                        SoundEvents.ITEM_SHIELD_BREAK, SoundCategory.PLAYERS, 0.8F, 1.25F);
            } else {
                // 环形蒸汽 + 电火花（两圈）
                double ang = p.age * 0.45;
                for (int k = 0; k < 2; k++) {
                    double a = ang + k * Math.PI;
                    double rx = p.getX() + Math.cos(a) * MechBalance.SHIELD_RADIUS;
                    double rz = p.getZ() + Math.sin(a) * MechBalance.SHIELD_RADIUS;
                    w.spawnParticles(ParticleTypes.CLOUD, rx, p.getY() + 1.05, rz, 1, 0.04, 0.08, 0.04, 0.01);
                    w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, rx, p.getY() + 1.35, rz, 1, 0.02, 0.04, 0.02, 0.005);
                }
                if (p.age % 16 == 0) {
                    w.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(),
                            SoundEvents.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundCategory.PLAYERS, 0.35F, 1.6F);
                }
            }
        }

        // 过热：持续掉耐久 + 喷汽伤怪
        if (d.getBoolean("overheated")) {
            float dur = Math.max(0f, d.getFloat("durability") - MechBalance.OVERHEAT_SELF_DAMAGE);
            d.putFloat("durability", dur);
            if (p.age % 5 == 0) {
                w.spawnParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1.8, p.getZ(),
                        2, 0.3, 0.3, 0.3, 0.02);
            }
            if (p.age % MechBalance.OVERHEAT_STEAM_INTERVAL == 0) {
                Box box = p.getBoundingBox().expand(MechBalance.OVERHEAT_STEAM_RADIUS);
                for (LivingEntity le : w.getEntitiesByClass(LivingEntity.class, box, e -> e instanceof Monster && e.isAlive())) {
                    le.damage(p.getDamageSources().magic(), MechBalance.OVERHEAT_STEAM_DAMAGE);
                    w.spawnParticles(ParticleTypes.CLOUD, le.getX(), le.getY() + 1.0, le.getZ(), 4, 0.2, 0.2, 0.2, 0.04);
                }
            }
            if (d.getFloat("heat") < MechBalance.OVERHEAT_UNLOCK) {
                d.putBoolean("overheated", false);
                msg(p, "msg.brassheart.overheat_cooled");
            }
            if (dur <= 0f) {
                ejectMech(p, d);
                return;
            }
        }

        // 脉冲炮蓄力
        int charging = d.getInt("charging");
        if (charging >= 0) {
            if (!d.getBoolean("anchored") || d.getBoolean("overheated") || d.getInt("vent") > 0 || d.getBoolean("shield")) {
                d.putInt("charging", -1);
            } else {
                d.putInt("charging", Math.min(charging + 1, MechBalance.PULSE_CHARGE_TICKS));
            }
        }

        // 燃料 -> 气压
        burnFuel(p, d, w);

        if (d.getFloat("durability") <= 0f) {
            ejectMech(p, d);
            return;
        }

        if (p.age % 2 == 0) {
            ModNetworking.sendSync(p, d);
        }
    }

    private static void burnFuel(ServerPlayerEntity p, NbtCompound d, ServerWorld w) {
        float maxP = maxPressure(d);
        float pressure = d.getFloat("pressure");
        float fuel = d.getFloat("fuel");
        if (fuel > 0f && pressure < maxP) {
            float transfer = Math.min(Math.min(MechBalance.FUEL_BURN_RATE, fuel), maxP - pressure);
            d.putFloat("fuel", fuel - transfer);
            d.putFloat("pressure", pressure + transfer);
            if (p.age % 20 == 0) {
                w.spawnParticles(ParticleTypes.SMOKE, p.getX(), p.getY() + 2.3, p.getZ(), 2, 0.2, 0.15, 0.2, 0.01);
            }
        } else if (fuel <= 0f && pressure < maxP - 1f) {
            // 自动从背包添燃料：煤 40 / 木炭 32 / 暗铜燃料块 120（v0.7：副手也认；先取名字再扣数量，修掉最后一块时提示“Air”）
            ItemStack found = null;
            for (int i = 0; i < p.getInventory().size(); i++) {
                ItemStack s = p.getInventory().getStack(i);
                if (!s.isEmpty() && fuelValueOf(s) > 0f) {
                    found = s;
                    break;
                }
            }
            if (found == null && fuelValueOf(p.getOffHandStack()) > 0f) {
                found = p.getOffHandStack();
            }
            if (found != null) {
                float value = fuelValueOf(found);
                Text fuelName = found.getName().copy();
                if (!p.isCreative()) {
                    found.decrement(1);
                }
                d.putFloat("fuel", d.getFloat("fuel") + value);
                msg(p, "msg.brassheart.fuel_added", fuelName.getString(), (int) value);
            }
        }
    }

    /** 燃料价值：煤 40 / 木炭 32 / 暗铜燃料块 120，其它 0 */
    private static float fuelValueOf(ItemStack s) {
        if (s.isOf(Items.COAL)) {
            return MechBalance.FUEL_COAL;
        }
        if (s.isOf(Items.CHARCOAL)) {
            return MechBalance.FUEL_CHARCOAL;
        }
        if (s.isOf(ModItems.DARK_COPPER_FUEL)) {
            return MechBalance.FUEL_DARK_COPPER;
        }
        return 0f;
    }

    // ------------------------------------------------------------------ 上限（含升级）

    public static float maxPressure(NbtCompound d) {
        return MechBalance.MAX_PRESSURE + (d.getBoolean("up_sapphire") ? MechBalance.UPGRADE_PRESSURE_BONUS : 0f);
    }

    public static float maxDurability(NbtCompound d) {
        return MechBalance.MAX_DURABILITY + (d.getBoolean("up_armor") ? MechBalance.UPGRADE_DURABILITY_BONUS : 0f);
    }

    private static float pulseCost(NbtCompound d) {
        return d.getBoolean("up_sapphire") ? MechBalance.SAPPHIRE_PULSE_COST : MechBalance.PULSE_COST;
    }

    // ------------------------------------------------------------------ 变形 / 锚定 / 退出

    public static void tryEnterMech(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        if (d.getBoolean("mech")) {
            msg(p, "msg.brassheart.already_mech");
            return;
        }
        if (d.getFloat("durability") <= 0f) {
            msg(p, "msg.brassheart.mech_broken");
            return;
        }
        d.putBoolean("mech", true);
        d.putBoolean("anchored", false);
        d.putBoolean("shield", false);
        d.putInt("shield_ticks", 0);
        d.putInt("charging", -1);
        d.putInt("vent", 0);
        d.putBoolean("overheated", false);
        // v0.2.1：只有“首次点火 / 解体泄压后重新点火”（needs_refill）才补到起步 50；正常下机甲的气压原样保留
        // v0.3.0 修：去掉 `pressure <= 0` 白嫖分支——把气压耗到 0 再下/上机甲不再白送 50（背包有煤自动燃烧即可恢复）
        if (d.getBoolean("needs_refill")) {
            d.putFloat("pressure", MechBalance.START_PRESSURE);
        }
        d.putBoolean("needs_refill", false);
        applyModifiers(p, d);
        refreshEffects(p, d);

        ServerWorld w = p.getServerWorld();
        w.spawnParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1.0, p.getZ(), 24, 0.5, 0.8, 0.5, 0.05);
        w.playSound(null, p.getX(), p.getY(), p.getZ(),
                SoundEvents.ENTITY_IRON_GOLEM_REPAIR, SoundCategory.PLAYERS, 1.0F, 0.7F);
        msg(p, "msg.brassheart.enter_mech");
        if (!d.getBoolean("guide_mech")) {
            d.putBoolean("guide_mech", true);
            p.sendMessage(Text.translatable("msg.brassheart.mech_guide.1"), false);
            p.sendMessage(Text.translatable("msg.brassheart.mech_guide.2"), false);
            p.sendMessage(Text.translatable("msg.brassheart.mech_guide.3"), false);
        }
        ModNetworking.sendSync(p, d);
        BrassheartMod.LOGGER.info("{} 进入机甲形态", p.getName().getString());
    }

    /**
     * v0.5 机甲核心改成“开/关”一键切换：不在机甲 → 进入；已在机甲 → 退出（无论机动还是锚定状态）。
     * 这样除了 G 键，右键手里的机甲核心也能下机甲，解决“无法取消机甲”。
     */
    public static void tryToggleMech(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        if (d.getBoolean("mech")) {
            exitMech(p, d, false);
        } else {
            tryEnterMech(p);
        }
    }

    public static void toggleAnchor(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        if (!d.getBoolean("mech")) {
            msg(p, "msg.brassheart.not_in_mech");
            return;
        }
        ServerWorld w = p.getServerWorld();
        if (d.getBoolean("anchored")) {
            d.putBoolean("anchored", false);
            d.putInt("charging", -1);
            applyModifiers(p, d);
            w.playSound(null, p.getX(), p.getY(), p.getZ(),
                    SoundEvents.BLOCK_ANVIL_USE, SoundCategory.PLAYERS, 0.9F, 1.4F);
            w.spawnParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.3, p.getZ(), 12, 0.4, 0.15, 0.4, 0.03);
            msg(p, "msg.brassheart.unanchor");
        } else {
            if (!p.isOnGround()) {
                msg(p, "msg.brassheart.need_ground");
                return;
            }
            d.putBoolean("anchored", true);
            d.putBoolean("shield", false);
            d.putInt("shield_ticks", 0);
            d.putDouble("ax", p.getX());
            d.putDouble("ay", p.getY());
            d.putDouble("az", p.getZ());
            applyModifiers(p, d);
            w.playSound(null, p.getX(), p.getY(), p.getZ(),
                    SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.9F, 0.6F);
            w.spawnParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.4, p.getZ(), 30, 0.6, 0.25, 0.6, 0.06);
            msg(p, "msg.brassheart.anchor");
        }
        refreshEffects(p, d);
        ModNetworking.sendSync(p, d);
    }

    /** 玩家主动按 G 下机甲：保留真实的耐久与气压（v0.2 起不再被补到 50） */
    private static void exitMech(ServerPlayerEntity p, NbtCompound d, boolean silent) {
        d.putBoolean("mech", false);
        d.putBoolean("anchored", false);
        d.putBoolean("shield", false);
        d.putInt("shield_ticks", 0);
        d.putInt("charging", -1);
        d.putInt("vent", 0);
        d.putBoolean("overheated", false);
        clearModifiers(p);
        removeEffects(p);
        if (!silent) {
            p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(),
                    SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, SoundCategory.PLAYERS, 0.8F, 0.8F);
            msg(p, "msg.brassheart.exit_mech");
        }
        ModNetworking.sendSync(p, d);
    }

    /** 耐久归零：解体弹射（锅炉泄压 → 气压清零，重新点火时补到起步 50） */
    private static void ejectMech(ServerPlayerEntity p, NbtCompound d) {
        ServerWorld w = p.getServerWorld();
        d.putFloat("durability", 0f);
        d.putFloat("pressure", 0f);
        d.putBoolean("needs_refill", true);
        exitMech(p, d, true);
        w.spawnParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY() + 1.0, p.getZ(), 6, 0.6, 0.8, 0.6, 0.0);
        w.spawnParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.7, 0.9, 0.7, 0.08);
        w.playSound(null, p.getX(), p.getY(), p.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1.6F, 0.7F);
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, MechBalance.EJECT_RESIST_TICKS, 1));
        msg(p, "msg.brassheart.eject");
        BrassheartMod.LOGGER.info("{} 的机甲解体", p.getName().getString());
    }

    // ------------------------------------------------------------------ 技能

    private static void shootShotgun(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        if (!weaponsReady(p, d)) {
            return;
        }
        if (d.getInt("shot_cd") > 0) {
            return;
        }
        if (d.getFloat("pressure") < MechBalance.SHOTGUN_COST) {
            msg(p, "msg.brassheart.no_pressure");
            p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(),
                    SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.PLAYERS, 0.5F, 1.8F);
            return;
        }
        d.putFloat("pressure", d.getFloat("pressure") - MechBalance.SHOTGUN_COST);
        d.putInt("shot_cd", MechBalance.SHOTGUN_COOLDOWN);
        addHeat(p, d, MechBalance.SHOTGUN_HEAT);

        ServerWorld w = p.getServerWorld();
        Vec3d eye = p.getEyePos();
        Vec3d look = p.getRotationVec(1.0F);
        Vec3d muzzle = eye.add(look.multiply(1.15)).add(0, -0.25, 0);
        for (int i = 0; i < MechBalance.SHOTGUN_PELLETS; i++) {
            Vec3d dir = spread(look, MechBalance.SHOTGUN_SPREAD_DEG, w);
            // v0.2 曳光；v0.5 射程 20 格 → 曳光跟着拉长到 14 格（步长 1.5）
            for (double t = 1.0; t <= Math.min(14.0, MechBalance.SHOTGUN_RANGE - 2.0); t += 1.5) {
                Vec3d tp = eye.add(dir.multiply(t));
                w.spawnParticles(ParticleTypes.SMOKE, tp.x, tp.y, tp.z, 1, 0.0, 0.0, 0.0, 0.0);
                if (i == 1) {
                    w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, tp.x, tp.y, tp.z, 1, 0.02, 0.02, 0.02, 0.01);
                }
            }
            hitscan(w, p, eye, dir, MechBalance.SHOTGUN_RANGE, MechBalance.SHOTGUN_DAMAGE, 2.0);
        }
        // v0.2 枪口火光：火焰 + 浓烟 + 一圈火舌
        w.spawnParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, 8, 0.12, 0.1, 0.12, 0.09);
        w.spawnParticles(ParticleTypes.CLOUD, muzzle.x, muzzle.y, muzzle.z, 10, 0.15, 0.1, 0.15, 0.1);
        w.spawnParticles(ParticleTypes.LAVA, muzzle.x, muzzle.y, muzzle.z, 2, 0.08, 0.08, 0.08, 0.0);
        w.playSound(null, p.getX(), p.getY() + 1.2, p.getZ(),
                SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 0.75F, 0.55F);
        w.playSound(null, p.getX(), p.getY() + 1.2, p.getZ(),
                SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.PLAYERS, 0.6F, 1.5F);
        w.playSound(null, p.getX(), p.getY() + 1.2, p.getZ(),
                SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 0.45F, 0.7F);
    }

    private static void startCharge(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        if (!weaponsReady(p, d)) {
            return;
        }
        if (d.getInt("pulse_cd") > 0) {
            msg(p, "msg.brassheart.pulse_cd", (int) Math.ceil(d.getInt("pulse_cd") / 20.0));
            return;
        }
        if (d.getFloat("pressure") < pulseCost(d)) {
            msg(p, "msg.brassheart.no_pressure");
            return;
        }
        d.putInt("charging", 0);
    }

    private static void releaseCharge(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        int charging = d.getInt("charging");
        d.putInt("charging", -1);
        if (charging < 0) {
            return;
        }
        if (!weaponsReady(p, d)) {
            return;
        }
        if (charging < MechBalance.PULSE_MIN_TICKS) {
            msg(p, "msg.brassheart.charge_cancel");
            return;
        }
        float cost = pulseCost(d);
        if (d.getFloat("pressure") < cost) {
            msg(p, "msg.brassheart.no_pressure");
            return;
        }
        float ratio = Math.min(1f, charging / (float) MechBalance.PULSE_CHARGE_TICKS);
        float damage = MechBalance.PULSE_MIN_DAMAGE + (MechBalance.PULSE_MAX_DAMAGE - MechBalance.PULSE_MIN_DAMAGE) * ratio;
        if (d.getBoolean("up_sapphire")) {
            damage *= MechBalance.SAPPHIRE_PULSE_DAMAGE_MULT;
        }
        double range = MechBalance.PULSE_MIN_RANGE + (MechBalance.PULSE_MAX_RANGE - MechBalance.PULSE_MIN_RANGE) * ratio;

        d.putFloat("pressure", d.getFloat("pressure") - cost);
        d.putInt("pulse_cd", MechBalance.PULSE_COOLDOWN);
        addHeat(p, d, MechBalance.PULSE_HEAT);

        ServerWorld w = p.getServerWorld();
        Vec3d eye = p.getEyePos();
        Vec3d look = p.getRotationVec(1.0F);
        Vec3d muzzle = eye.add(look.multiply(1.2)).add(0, -0.2, 0);
        // v0.6 RK 大炮：命中点爆炸（炸方块）+ 周围一圈火环 + 点燃实体
        firePulseBlast(w, p, eye, look, range, damage, ratio);
        // 枪口火光
        w.spawnParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, 14, 0.18, 0.18, 0.18, 0.12);
        w.spawnParticles(ParticleTypes.CLOUD, muzzle.x, muzzle.y, muzzle.z, 12, 0.2, 0.2, 0.2, 0.12);
        w.playSound(null, p.getX(), p.getY() + 1.2, p.getZ(),
                SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 0.45F, 1.6F);
        msg(p, "msg.brassheart.pulse_fired", (int) damage);
    }

    /**
     * v0.6 RK 大炮核心：沿着视线找命中点（实体 > 方块 > 最大射程末端），在命中点——
     * ① 生成一次 TNT 级爆炸：真实破坏方块、范围伤害与击退，并掉落方块物品；
     * ② 在爆炸坑外沿铺两圈火焰（半径随蓄力 3.4→5.6 格，随地形起伏自动找地表）；
     * ③ 火环范围内的生物点燃 6 秒。
     */
    private static void firePulseBlast(ServerWorld w, ServerPlayerEntity p, Vec3d eye, Vec3d look,
                                       double range, float damage, float ratio) {
        Vec3d end = eye.add(look.multiply(range));
        BlockHitResult bhr = w.raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, p));
        Vec3d stop = (bhr != null && bhr.getType() == HitResult.Type.BLOCK) ? bhr.getPos() : end;
        Box stretchBox = p.getBoundingBox().stretch(look.multiply(range)).expand(1.0);
        EntityHitResult ehr = ProjectileUtil.getEntityCollision(w, p, eye, stop, stretchBox,
                e -> e instanceof LivingEntity && e.isAlive() && e != p && !e.isSpectator()
                        && !(e instanceof TameableEntity t && t.isTamed())
                        && !(e instanceof PlayerEntity other && (other.isCreative() || other.isSpectator())));

        Vec3d hitPos = stop;
        if (ehr != null && ehr.getEntity() instanceof LivingEntity le) {
            hitPos = ehr.getPos();
            le.damage(p.getDamageSources().playerAttack(p), damage);
            w.spawnParticles(ParticleTypes.CRIT, hitPos.x, hitPos.y, hitPos.z, 14, 0.2, 0.2, 0.2, 0.24);
            w.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, hitPos.x, hitPos.y, hitPos.z, 4, 0.1, 0.1, 0.1, 0.1);
        }
        // 光束粒子（只画到命中点）
        double beamLen = Math.max(1.5, eye.distanceTo(hitPos));
        for (double t = 1.5; t < beamLen; t += 1.25) {
            Vec3d pos = eye.add(look.multiply(t));
            w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 2, 0.05, 0.05, 0.05, 0.02);
            w.spawnParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 1, 0.02, 0.02, 0.02, 0.0);
            w.spawnParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 1, 0.03, 0.03, 0.03, 0.01);
        }
        double blastPower = MechBalance.PULSE_BLAST_POWER_MIN
                + (MechBalance.PULSE_BLAST_POWER_MAX - MechBalance.PULSE_BLAST_POWER_MIN) * ratio;
        double ringRadius = MechBalance.PULSE_FIRE_RING_MIN
                + (MechBalance.PULSE_FIRE_RING_MAX - MechBalance.PULSE_FIRE_RING_MIN) * ratio;
        BlockPos center = BlockPos.ofFloored(hitPos.x, hitPos.y, hitPos.z);

        // ① 爆炸：TNT 源 —— 破坏方块并掉落物品、范围伤害与击退（黑曜石/基岩等抗爆方块自动免疫）
        w.createExplosion(p, hitPos.x, hitPos.y, hitPos.z, (float) blastPower, World.ExplosionSourceType.TNT);

        // ② 爆炸坑外沿铺两圈火：内圈 R、外圈 R+0.9；沿地表逐点找可点燃位置
        int pts = MechBalance.PULSE_FIRE_RING_POINTS;
        int placed = 0;
        for (int ring = 0; ring < 2; ring++) {
            double rr = ringRadius + ring * 0.9;
            for (int i = 0; i < pts; i++) {
                double a = (Math.PI * 2.0 * i) / pts + ring * 0.11;
                int x = (int) Math.floor(hitPos.x + Math.cos(a) * rr);
                int z = (int) Math.floor(hitPos.z + Math.sin(a) * rr);
                BlockPos fp = findFireSpot(w, x, center.getY(), z, 4);
                if (fp != null) {
                    w.setBlockState(fp, AbstractFireBlock.getState(w, fp), 3);
                    placed++;
                    if ((i + ring) % 4 == 0) {
                        w.spawnParticles(ParticleTypes.FLAME, fp.getX() + 0.5, fp.getY() + 0.35, fp.getZ() + 0.5,
                                3, 0.25, 0.2, 0.25, 0.01);
                    }
                }
            }
        }
        if (placed == 0) {
            // 空中爆炸 / 水面：退而求其次，在落点下方最近地表点一圈火
            for (int i = 0; i < pts; i++) {
                double a = (Math.PI * 2.0 * i) / pts;
                int x = (int) Math.floor(hitPos.x + Math.cos(a) * ringRadius);
                int z = (int) Math.floor(hitPos.z + Math.sin(a) * ringRadius);
                BlockPos fp = findFireSpot(w, x, center.getY(), z, 10);
                if (fp != null) {
                    w.setBlockState(fp, AbstractFireBlock.getState(w, fp), 3);
                    placed++;
                }
            }
        }

        // ③ 火环内的活体点燃（含被炸飞的怪；玩家也会着火，穿机甲看护甲）
        double fireR = ringRadius + 1.0;
        Box fireBox = new Box(hitPos.x - fireR, hitPos.y - 3.0, hitPos.z - fireR,
                hitPos.x + fireR, hitPos.y + 3.5, hitPos.z + fireR);
        for (LivingEntity le : w.getEntitiesByClass(LivingEntity.class, fireBox,
                e -> e.isAlive() && !e.isSpectator())) {
            if (le.squaredDistanceTo(hitPos) <= fireR * fireR) {
                le.setOnFireFor(MechBalance.PULSE_FIRE_SECONDS);
            }
        }

        // 冲击波 + 火光表现
        w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, hitPos.x, hitPos.y, hitPos.z, 1, 0.0, 0.0, 0.0, 0.0);
        w.spawnParticles(ParticleTypes.FLAME, hitPos.x, hitPos.y + 0.4, hitPos.z,
                48, ringRadius * 0.5, 0.5, ringRadius * 0.5, 0.02);
        w.spawnParticles(ParticleTypes.LARGE_SMOKE, hitPos.x, hitPos.y + 0.6, hitPos.z,
                26, ringRadius * 0.45, 0.5, ringRadius * 0.45, 0.03);
        w.spawnParticles(ParticleTypes.LAVA, hitPos.x, hitPos.y + 0.4, hitPos.z, 10, 0.4, 0.3, 0.4, 0.0);
        w.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1.7F, 0.7F);
        w.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 1.1F, 0.6F);
        w.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 0.9F, 0.8F);
    }

    /**
     * 在 (x, z) 附近上下找一块「下方是实心方块、上方是空气或可替换植被」的位置用于点火。
     * v0.7：上方是矮草/高草/蕨/雪片这类可替换方块时直接顶掉点火 —— 以前遇到一格高草就 return null，
     * 草地上整圈火环会被零星植被挡掉一大截。
     */
    private static BlockPos findFireSpot(ServerWorld w, int x, int centerY, int z, int dyRange) {
        BlockPos.Mutable mp = new BlockPos.Mutable(x, centerY, z);
        for (int dy = dyRange; dy >= -dyRange; dy--) {
            mp.set(x, centerY + dy, z);
            if (w.isAir(mp)) {
                continue;
            }
            if (!w.getBlockState(mp).isSolidBlock(w, mp)) {
                continue;
            }
            BlockPos above = mp.up();
            BlockState aboveState = w.getBlockState(above);
            if (aboveState.isAir() || aboveState.isReplaceable()) {
                return above.toImmutable();
            }
            return null; // 撞到天花板/石头实心层，不往更深处找
        }
        return null;
    }

    /** v0.2 液压拳：机动形态左键，近距离重拳 + 击退 */
    private static void doPunch(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        if (!d.getBoolean("mech")) {
            return;
        }
        if (d.getBoolean("anchored")) {
            return; // 锚定时左键是霰弹炮
        }
        if (d.getBoolean("overheated")) {
            msg(p, "msg.brassheart.overheated");
            return;
        }
        if (d.getInt("vent") > 0) {
            msg(p, "msg.brassheart.venting");
            return;
        }
        if (d.getBoolean("shield")) {
            msg(p, "msg.brassheart.shield_busy");
            return;
        }
        if (d.getInt("punch_cd") > 0) {
            return;
        }
        if (d.getFloat("pressure") < MechBalance.PUNCH_COST) {
            msg(p, "msg.brassheart.no_pressure");
            p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(),
                    SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.PLAYERS, 0.45F, 1.8F);
            return;
        }
        ServerWorld w = p.getServerWorld();
        Vec3d eye = p.getEyePos();
        Vec3d look = p.getRotationVec(1.0F);
        Vec3d end = eye.add(look.multiply(MechBalance.PUNCH_RANGE));
        Box box = p.getBoundingBox().stretch(look.multiply(MechBalance.PUNCH_RANGE + 0.5)).expand(MechBalance.PUNCH_BOX_EXPAND);
        EntityHitResult ehr = ProjectileUtil.getEntityCollision(w, p, eye, end, box,
                e -> e instanceof LivingEntity && e.isAlive() && e != p && !e.isSpectator()
                        && !(e instanceof TameableEntity t && t.isTamed())
                        && !(e instanceof PlayerEntity other && (other.isCreative() || other.isSpectator())));

        d.putFloat("pressure", d.getFloat("pressure") - MechBalance.PUNCH_COST);
        d.putInt("punch_cd", MechBalance.PUNCH_COOLDOWN);
        addHeat(p, d, MechBalance.PUNCH_HEAT);

        if (ehr != null && ehr.getEntity() instanceof LivingEntity le) {
            le.damage(p.getDamageSources().playerAttack(p), MechBalance.PUNCH_DAMAGE);
            Vec3d dir = le.getPos().subtract(p.getPos());
            Vec3d h = new Vec3d(dir.x, 0, dir.z);
            if (h.lengthSquared() < 1e-4) {
                h = new Vec3d(look.x, 0, look.z);
            }
            if (h.lengthSquared() < 1e-4) {
                h = new Vec3d(0, 0, 1);
            }
            h = h.normalize();
            Vec3d v = le.getVelocity();
            le.setVelocity(v.x * 0.2 + h.x * MechBalance.PUNCH_KNOCKBACK, 0.42, v.z * 0.2 + h.z * MechBalance.PUNCH_KNOCKBACK);
            le.velocityModified = true;
            Vec3d hp = ehr.getPos();
            w.spawnParticles(ParticleTypes.CRIT, hp.x, hp.y, hp.z, 16, 0.25, 0.3, 0.25, 0.25);
            w.spawnParticles(ParticleTypes.EXPLOSION, hp.x, hp.y, hp.z, 1, 0.0, 0.0, 0.0, 0.0);
            w.playSound(null, le.getX(), le.getY(), le.getZ(),
                    SoundEvents.ENTITY_IRON_GOLEM_ATTACK, SoundCategory.PLAYERS, 0.9F, 0.9F);
            w.playSound(null, le.getX(), le.getY(), le.getZ(),
                    SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.6F, 1.1F);
        } else {
            Vec3d mp = eye.add(look.multiply(2.2));
            w.spawnParticles(ParticleTypes.SMOKE, mp.x, mp.y - 0.4, mp.z, 5, 0.12, 0.12, 0.12, 0.03);
            w.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(),
                    SoundEvents.ENTITY_IRON_GOLEM_STEP, SoundCategory.PLAYERS, 0.45F, 1.5F);
        }
    }

    /** v0.2 蒸汽护盾开关 */
    private static void toggleShield(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        if (!d.getBoolean("mech")) {
            msg(p, "msg.brassheart.not_in_mech");
            return;
        }
        ServerWorld w = p.getServerWorld();
        if (d.getBoolean("shield")) {
            d.putBoolean("shield", false);
            d.putInt("shield_ticks", 0);
            w.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(),
                    SoundEvents.ITEM_SHIELD_BREAK, SoundCategory.PLAYERS, 0.7F, 1.35F);
            w.spawnParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1.1, p.getZ(), 10, 0.9, 0.7, 0.9, 0.04);
            msg(p, "msg.brassheart.shield_off_manual");
        } else {
            if (d.getBoolean("overheated")) {
                msg(p, "msg.brassheart.overheated");
                return;
            }
            if (d.getInt("vent") > 0) {
                msg(p, "msg.brassheart.venting");
                return;
            }
            if (d.getFloat("pressure") < 6f) {
                msg(p, "msg.brassheart.no_pressure");
                return;
            }
            d.putBoolean("shield", true);
            d.putInt("shield_ticks", 0);
            d.putInt("charging", -1);
            w.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(),
                    SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.PLAYERS, 0.85F, 1.4F);
            w.spawnParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1.1, p.getZ(), 18, 0.85, 0.8, 0.85, 0.05);
            msg(p, "msg.brassheart.shield_on");
        }
        ModNetworking.sendSync(p, d);
    }

    public static boolean weaponsReady(ServerPlayerEntity p, NbtCompound d) {
        if (!d.getBoolean("mech")) {
            return false;
        }
        if (!d.getBoolean("anchored")) {
            msg(p, "msg.brassheart.need_anchor");
            return false;
        }
        if (d.getBoolean("overheated")) {
            msg(p, "msg.brassheart.overheated");
            return false;
        }
        if (d.getInt("vent") > 0) {
            msg(p, "msg.brassheart.venting");
            return false;
        }
        if (d.getBoolean("shield")) {
            msg(p, "msg.brassheart.shield_busy");
            return false;
        }
        return true;
    }

    private static void addHeat(ServerPlayerEntity p, NbtCompound d, float add) {
        // v0.8 高压冷凝器：一切产热 ×0.75
        if (d.getBoolean("up_condenser")) {
            add *= MechBalance.CONDENSER_HEAT_GAIN_MULT;
        }
        addHeatRaw(p, d, add);
    }

    /** v0.8：供副武器（SecondaryManager）调用的产热入口，同样吃冷凝器减免 */
    public static void addHeatPublic(ServerPlayerEntity p, NbtCompound d, float add) {
        addHeat(p, d, add);
    }

    private static void addHeatRaw(ServerPlayerEntity p, NbtCompound d, float add) {
        float heat = d.getFloat("heat") + add;
        if (heat >= MechBalance.MAX_HEAT) {
            heat = MechBalance.MAX_HEAT;
            d.putBoolean("overheated", true);
            d.putInt("charging", -1);
            d.putBoolean("shield", false);
            d.putInt("shield_ticks", 0);
            msg(p, "msg.brassheart.overheat");
            p.getServerWorld().playSound(null, p.getX(), p.getY() + 1.5, p.getZ(),
                    SoundEvents.BLOCK_LAVA_POP, SoundCategory.PLAYERS, 1.0F, 0.6F);
            p.getServerWorld().playSound(null, p.getX(), p.getY() + 1.5, p.getZ(),
                    SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.PLAYERS, 1.0F, 0.7F);
        }
        d.putFloat("heat", heat);
    }

    /** v0.2 泄压喷汽：开阀瞬间的一圈蒸汽爆发（清场 + 位移 + 降温），之后持续降温 */
    private static void startVent(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        if (!d.getBoolean("mech")) {
            msg(p, "msg.brassheart.not_in_mech");
            return;
        }
        if (d.getInt("vent") > 0) {
            msg(p, "msg.brassheart.venting");
            return;
        }
        if (d.getFloat("heat") < 5f) {
            msg(p, "msg.brassheart.vent_not_needed");
            return;
        }
        d.putInt("vent", MechBalance.VENT_DURATION);
        d.putInt("charging", -1);
        if (d.getBoolean("shield")) {
            d.putBoolean("shield", false);
            d.putInt("shield_ticks", 0);
        }
        ServerWorld w = p.getServerWorld();
        Vec3d look = p.getRotationVec(1.0F);

        // 蒸汽爆发：推开并灼伤周围生物（不伤玩家、不伤已驯服宠物）
        boolean fireSynergy = false;
        Box box = p.getBoundingBox().expand(MechBalance.VENT_BURST_RADIUS);
        for (LivingEntity le : w.getEntitiesByClass(LivingEntity.class, box,
                e -> e != p && e.isAlive() && !(e instanceof PlayerEntity)
                        && !(e instanceof TameableEntity t && t.isTamed()))) {
            if (le.getPos().distanceTo(p.getPos()) > MechBalance.VENT_BURST_RADIUS) {
                continue;
            }
            Vec3d dir = le.getPos().subtract(p.getPos());
            Vec3d h = new Vec3d(dir.x, 0, dir.z);
            if (h.lengthSquared() < 1e-4) {
                h = new Vec3d(look.x, 0, look.z);
            }
            if (h.lengthSquared() < 1e-4) {
                h = new Vec3d(1, 0, 0);
            }
            h = h.normalize();
            // v0.8 火 + 蒸汽联动：被蒸汽喷到的着火敌人额外灼伤 +4（熄灭并腾起一大团白汽）
            boolean burning = le.isOnFire();
            float burstDmg = MechBalance.VENT_BURST_DAMAGE + (burning ? MechBalance.VENT_FIRE_BONUS_DAMAGE : 0f);
            le.damage(p.getDamageSources().playerAttack(p), burstDmg);
            if (burning) {
                le.extinguish();
                fireSynergy = true;
                w.spawnParticles(ParticleTypes.CLOUD, le.getX(), le.getY() + 1.1, le.getZ(), 16, 0.4, 0.5, 0.4, 0.08);
                w.spawnParticles(ParticleTypes.LARGE_SMOKE, le.getX(), le.getY() + 1.3, le.getZ(), 6, 0.3, 0.4, 0.3, 0.05);
                w.playSound(null, le.getX(), le.getY() + 1.0, le.getZ(),
                        SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.PLAYERS, 0.85F, 1.6F);
            }
            if (le.isAlive()) {
                Vec3d v = le.getVelocity();
                le.setVelocity(v.x * 0.3 + h.x * MechBalance.VENT_BURST_KNOCKBACK, 0.36,
                        v.z * 0.3 + h.z * MechBalance.VENT_BURST_KNOCKBACK);
                le.velocityModified = true;
            }
            w.spawnParticles(ParticleTypes.CLOUD, le.getX(), le.getY() + 1.0, le.getZ(), 6, 0.25, 0.25, 0.25, 0.05);
        }
        // 自身位移：机动形态下被蒸汽反推一小步（锚定时纹丝不动）
        if (!d.getBoolean("anchored")) {
            Vec3d back = new Vec3d(-look.x, 0, -look.z);
            if (back.lengthSquared() > 1e-4) {
                back = back.normalize().multiply(MechBalance.VENT_BURST_SELF_PUSH);
                Vec3d v = p.getVelocity();
                p.setVelocity(v.x + back.x, Math.max(v.y, 0.0) + 0.12, v.z + back.z);
                p.velocityModified = true;
            }
        }
        // 环形蒸汽
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI * 2 / 28.0;
            w.spawnParticles(ParticleTypes.CLOUD, p.getX() + Math.cos(a) * 1.5, p.getY() + 1.0, p.getZ() + Math.sin(a) * 1.5,
                    1, 0.12, 0.18, 0.12, 0.08);
        }
        // v0.8 火 + 蒸汽联动：泄压瞬间把周围 3.5 格内的地面火焰全部浇灭（RK 大炮留下的火环会被蒸汽清掉）
        int fireOut = 0;
        int fr = (int) Math.ceil(MechBalance.VENT_FIRE_EXTINGUISH_RADIUS);
        BlockPos base = p.getBlockPos();
        for (BlockPos bp : BlockPos.iterate(base.add(-fr, -1, -fr), base.add(fr, 2, fr))) {
            if (w.getBlockState(bp).getBlock() instanceof AbstractFireBlock
                    && bp.getSquaredDistance(p.getX(), p.getY(), p.getZ()) <= MechBalance.VENT_FIRE_EXTINGUISH_RADIUS * MechBalance.VENT_FIRE_EXTINGUISH_RADIUS) {
                w.setBlockState(bp, net.minecraft.block.Blocks.AIR.getDefaultState(), 3);
                w.spawnParticles(ParticleTypes.CLOUD, bp.getX() + 0.5, bp.getY() + 0.4, bp.getZ() + 0.5, 3, 0.2, 0.15, 0.2, 0.04);
                fireOut++;
            }
        }
        w.spawnParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY() + 1.0, p.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        w.playSound(null, p.getX(), p.getY() + 1.2, p.getZ(),
                SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.PLAYERS, 1.3F, 0.7F);
        w.playSound(null, p.getX(), p.getY() + 1.2, p.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 0.7F, 1.4F);
        msg(p, "msg.brassheart.vent_start");
        if (fireSynergy || fireOut > 0) {
            msg(p, "msg.brassheart.vent_steam_fire", fireOut);
        }
        ModNetworking.sendSync(p, d);
    }

    // ------------------------------------------------------------------ 升级

    public static boolean tryApplyUpgrade(ServerPlayerEntity p, ItemStack stack, String kind) {
        NbtCompound d = MechData.get(p);
        ServerWorld w = p.getServerWorld();
        if ("sapphire".equals(kind)) {
            if (d.getBoolean("up_sapphire")) {
                msg(p, "msg.brassheart.upgrade_already");
                return true;
            }
            if (!p.isCreative()) {
                stack.decrement(1);
            }
            d.putBoolean("up_sapphire", true);
            d.putFloat("pressure", Math.min(maxPressure(d), d.getFloat("pressure") + 15f));
            upgradeFx(p, w, SoundEvents.BLOCK_CONDUIT_ACTIVATE, ParticleTypes.ELECTRIC_SPARK);
            msg(p, "msg.brassheart.upgrade_sapphire");
        } else if ("condenser".equals(kind)) {
            if (d.getBoolean("up_condenser")) {
                msg(p, "msg.brassheart.upgrade_already");
                return true;
            }
            if (!p.isCreative()) {
                stack.decrement(1);
            }
            d.putBoolean("up_condenser", true);
            upgradeFx(p, w, SoundEvents.BLOCK_BEACON_ACTIVATE, ParticleTypes.SNOWFLAKE);
            w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.2, p.getZ(), 18, 0.5, 0.6, 0.5, 0.06);
            msg(p, "msg.brassheart.upgrade_condenser");
        } else if ("armor".equals(kind)) {
            if (d.getBoolean("up_armor")) {
                msg(p, "msg.brassheart.upgrade_already");
                return true;
            }
            if (!p.isCreative()) {
                stack.decrement(1);
            }
            d.putBoolean("up_armor", true);
            d.putFloat("durability", Math.min(maxDurability(d), d.getFloat("durability") + 25f));
            upgradeFx(p, w, SoundEvents.BLOCK_ANVIL_USE, ParticleTypes.CRIT);
            msg(p, "msg.brassheart.upgrade_armor");
        } else {
            return false;
        }
        if (d.getBoolean("mech")) {
            applyModifiers(p, d);
        }
        ModNetworking.sendSync(p, d);
        return true;
    }

    private static void upgradeFx(ServerPlayerEntity p, ServerWorld w, SoundEvent sound, net.minecraft.particle.ParticleEffect fx) {
        w.playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundCategory.PLAYERS, 1.0F, 1.1F);
        w.spawnParticles(fx, p.getX(), p.getY() + 1.1, p.getZ(), 24, 0.5, 0.6, 0.5, 0.06);
        w.spawnParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1.0, p.getZ(), 16, 0.5, 0.5, 0.5, 0.05);
    }

    // ------------------------------------------------------------------ 维修

    public static boolean tryRepair(ServerPlayerEntity p, ItemStack stack) {
        float add;
        if (stack.isOf(Items.COPPER_INGOT)) {
            add = MechBalance.REPAIR_COPPER;
        } else if (stack.isOf(ModItems.BRASS_INGOT)) {
            add = MechBalance.REPAIR_BRASS;
        } else {
            return false;
        }
        NbtCompound d = MechData.get(p);
        boolean mech = d.getBoolean("mech");
        if (!mech && !p.isSneaking()) {
            return false; // 不在机甲里时必须潜行 + 右键才维修，避免误吃铜锭
        }
        float dur = d.getFloat("durability");
        float maxDur = maxDurability(d);
        if (dur >= maxDur) {
            if (mech) {
                msg(p, "msg.brassheart.repair_full");
            }
            return false;
        }
        if (!p.isCreative()) {
            stack.decrement(1);
        }
        float newDur = Math.min(maxDur, dur + add);
        d.putFloat("durability", newDur);
        ServerWorld w = p.getServerWorld();
        w.playSound(null, p.getX(), p.getY(), p.getZ(),
                SoundEvents.ENTITY_IRON_GOLEM_REPAIR, SoundCategory.PLAYERS, 0.7F, 1.2F);
        w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.2, p.getZ(), 10, 0.4, 0.5, 0.4, 0.05);
        msg(p, "msg.brassheart.repair", (int) newDur, (int) maxDur);
        ModNetworking.sendSync(p, d);
        return true;
    }

    // ------------------------------------------------------------------ 网络动作分发

    public static void handleAction(ServerPlayerEntity p, byte action) {
        switch (action) {
            case ModNetworking.ACT_ANCHOR -> toggleAnchor(p);
            case ModNetworking.ACT_VENT -> startVent(p);
            case ModNetworking.ACT_EJECT -> {
                NbtCompound d = MechData.get(p);
                if (d.getBoolean("mech")) {
                    exitMech(p, d, false);
                }
            }
            case ModNetworking.ACT_SHOOT -> shootShotgun(p);
            case ModNetworking.ACT_CHARGE_START -> startCharge(p);
            case ModNetworking.ACT_CHARGE_STOP -> releaseCharge(p);
            case ModNetworking.ACT_SHIELD -> toggleShield(p);
            case ModNetworking.ACT_PUNCH -> doPunch(p);
            case ModNetworking.ACT_SECONDARY_SWITCH -> SecondaryManager.switchWeapon(p);
            case ModNetworking.ACT_SECONDARY_FIRE -> SecondaryManager.fire(p);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ 属性 / 效果 / 工具方法

    private static void applyModifiers(ServerPlayerEntity p, NbtCompound d) {
        boolean mech = d.getBoolean("mech");
        boolean anchored = mech && d.getBoolean("anchored");

        EntityAttributeInstance speed = p.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(SPEED_ID);
            if (mech) {
                speed.addPersistentModifier(new EntityAttributeModifier(SPEED_ID, "brassheart.mech.speed",
                        anchored ? -1.0 : MechBalance.MECH_SPEED_MULT, EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
        EntityAttributeInstance armor = p.getAttributeInstance(EntityAttributes.GENERIC_ARMOR);
        if (armor != null) {
            armor.removeModifier(ARMOR_ID);
            if (mech) {
                double armorValue = MechBalance.MECH_ARMOR + (d.getBoolean("up_armor") ? MechBalance.UPGRADE_ARMOR_BONUS : 0.0);
                armor.addPersistentModifier(new EntityAttributeModifier(ARMOR_ID, "brassheart.mech.armor",
                        armorValue, EntityAttributeModifier.Operation.ADDITION));
            }
        }
        EntityAttributeInstance kb = p.getAttributeInstance(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.removeModifier(KB_ID);
            if (anchored) {
                kb.addPersistentModifier(new EntityAttributeModifier(KB_ID, "brassheart.mech.kb",
                        MechBalance.MECH_KNOCKBACK_RESIST, EntityAttributeModifier.Operation.ADDITION));
            }
        }
    }

    private static void clearModifiers(ServerPlayerEntity p) {
        EntityAttributeInstance speed = p.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(SPEED_ID);
        }
        EntityAttributeInstance armor = p.getAttributeInstance(EntityAttributes.GENERIC_ARMOR);
        if (armor != null) {
            armor.removeModifier(ARMOR_ID);
        }
        EntityAttributeInstance kb = p.getAttributeInstance(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.removeModifier(KB_ID);
        }
    }

    private static void refreshEffects(ServerPlayerEntity p, NbtCompound d) {
        boolean anchored = d.getBoolean("anchored");
        StatusEffectInstance mechFx = p.getStatusEffect(ModEffects.MECH_MODE);
        if (mechFx == null || mechFx.getDuration() < 100) {
            p.addStatusEffect(new StatusEffectInstance(ModEffects.MECH_MODE, 600, 0, true, false, true));
        }
        if (anchored) {
            StatusEffectInstance anc = p.getStatusEffect(ModEffects.ANCHORED);
            if (anc == null || anc.getDuration() < 100) {
                p.addStatusEffect(new StatusEffectInstance(ModEffects.ANCHORED, 600, 0, true, false, true));
            }
        } else {
            p.removeStatusEffect(ModEffects.ANCHORED);
        }
    }

    private static void removeEffects(ServerPlayerEntity p) {
        p.removeStatusEffect(ModEffects.MECH_MODE);
        p.removeStatusEffect(ModEffects.ANCHORED);
    }

    private static void msg(ServerPlayerEntity p, String key, Object... args) {
        p.sendMessage(Text.translatable(key, args), true);
    }

    /** 在给定方向附近做锥形随机偏移（模拟霰弹散布） */
    private static Vec3d spread(Vec3d dir, double degrees, ServerWorld w) {
        double rad = Math.toRadians(degrees);
        double a = (w.getRandom().nextDouble() - 0.5) * 2 * rad;
        double b = (w.getRandom().nextDouble() - 0.5) * 2 * rad;
        Vec3d right = new Vec3d(-dir.z, 0, dir.x);
        if (right.lengthSquared() < 1e-6) {
            right = new Vec3d(1, 0, 0);
        }
        right = right.normalize();
        Vec3d up = right.crossProduct(dir).normalize();
        return dir.add(right.multiply(Math.tan(a))).add(up.multiply(Math.tan(b))).normalize();
    }

    /** 射线命中：先打到方块就截止；命中生物则造成伤害并出粒子 */
    private static void hitscan(ServerWorld w, ServerPlayerEntity p, Vec3d eye, Vec3d dir, double range, float damage, double trailStep) {
        Vec3d end = eye.add(dir.multiply(range));
        BlockHitResult bhr = w.raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
        Vec3d stop = (bhr != null && bhr.getType() == HitResult.Type.BLOCK) ? bhr.getPos() : end;

        Box box = p.getBoundingBox().stretch(dir.multiply(range)).expand(1.0);
        EntityHitResult ehr = ProjectileUtil.getEntityCollision(w, p, eye, stop, box,
                e -> e instanceof LivingEntity && e.isAlive() && e != p && !e.isSpectator()
                        && !(e instanceof TameableEntity t && t.isTamed())
                        && !(e instanceof PlayerEntity other && (other.isCreative() || other.isSpectator())));
        if (ehr != null && ehr.getEntity() instanceof LivingEntity le) {
            le.damage(p.getDamageSources().playerAttack(p), damage);
            Vec3d hp = ehr.getPos();
            w.spawnParticles(ParticleTypes.CRIT, hp.x, hp.y, hp.z, 10, 0.2, 0.2, 0.2, 0.2);
            w.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, hp.x, hp.y, hp.z, 3, 0.1, 0.1, 0.1, 0.1);
            w.spawnParticles(ParticleTypes.EXPLOSION, hp.x, hp.y, hp.z, 1, 0.0, 0.0, 0.0, 0.0);
            return;
        }
        if (bhr != null && bhr.getType() == HitResult.Type.BLOCK) {
            w.spawnParticles(ParticleTypes.POOF, stop.x, stop.y, stop.z, 4, 0.1, 0.1, 0.1, 0.02);
        } else {
            w.spawnParticles(ParticleTypes.CLOUD, stop.x, stop.y, stop.z, 1, 0.05, 0.05, 0.05, 0.01);
        }
    }
}