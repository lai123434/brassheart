package com.brassheart.mech;

import com.brassheart.registry.ModItems;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * v0.8 副武器系统（需第三升级线「高压冷凝器」+ 锚定形态）：
 *   0 追踪火箭（Homing Rocket）—— 自动锁定 36 格内最近的敌对生物，转向追踪、近炸引信、范围爆炸 + 点燃；
 *   1 电磁网（Electro Net）—— 向准星落点抛出一张 4.5 格半径的电网，持续 5 秒：每 0.5 秒放电（伤害 3 + 缓慢 III + 发光）。
 * 火箭与电网场都是服务器端的轻量模拟体（每 tick 推进 + 粒子），不走实体注册，避免存档兼容问题。
 */
public final class SecondaryManager {
    private SecondaryManager() {
    }

    /** 副武器编号（存玩家 NBT "secondary"） */
    public static final int ROCKET = 0;
    public static final int NET = 1;

    private static final class Rocket {
        final ServerWorld world;
        final UUID ownerId;
        Vec3d pos;
        Vec3d vel;
        UUID targetId;
        int age;

        Rocket(ServerWorld world, UUID ownerId, Vec3d pos, Vec3d vel, UUID targetId) {
            this.world = world;
            this.ownerId = ownerId;
            this.pos = pos;
            this.vel = vel;
            this.targetId = targetId;
        }
    }

    private static final class NetField {
        final ServerWorld world;
        final UUID ownerId;
        final Vec3d center;
        int age;

        NetField(ServerWorld world, UUID ownerId, Vec3d center) {
            this.world = world;
            this.ownerId = ownerId;
            this.center = center;
        }
    }

    private static final List<Rocket> ROCKETS = new ArrayList<>();
    private static final List<NetField> FIELDS = new ArrayList<>();

    /** 服务器停止 / 换存档时清空所有仍在飞行的副武器 */
    public static void clearAll() {
        ROCKETS.clear();
        FIELDS.clear();
    }

    public static void tick(MinecraftServer server) {
        tickRockets();
        tickFields();
    }

    // ------------------------------------------------------------------ 切换 / 发射入口

    /** X 键：追踪火箭 ↔ 电磁网（机动形态也能预先切换） */
    public static void switchWeapon(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        if (!d.getBoolean("mech")) {
            return;
        }
        if (!d.getBoolean("up_condenser")) {
            msg(p, "msg.brassheart.secondary_locked");
            return;
        }
        int next = d.getInt("secondary") == NET ? ROCKET : NET;
        d.putInt("secondary", next);
        p.getServerWorld().playSound(null, p.getX(), p.getY() + 1.0, p.getZ(),
                SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.PLAYERS, 0.8F, next == NET ? 1.5F : 1.1F);
        msg(p, "msg.brassheart.secondary_switched", Text.translatable(next == NET ? "hud.brassheart.sec.net" : "hud.brassheart.sec.rocket"));
        ModNetworking.sendSync(p, d);
    }

    /** C 键：发射当前副武器 */
    public static void fire(ServerPlayerEntity p) {
        NbtCompound d = MechData.get(p);
        if (!d.getBoolean("mech")) {
            return;
        }
        if (!d.getBoolean("up_condenser")) {
            msg(p, "msg.brassheart.secondary_locked");
            return;
        }
        if (!MechManager.weaponsReady(p, d)) {
            return; // 会提示：未锚定 / 过热 / 泄压中 / 护盾展开中
        }
        if (d.getInt("secondary") == NET) {
            fireNet(p, d);
        } else {
            fireRocket(p, d);
        }
    }

    // ------------------------------------------------------------------ 追踪火箭

    private static void fireRocket(ServerPlayerEntity p, NbtCompound d) {
        if (d.getInt("rocket_cd") > 0) {
            msg(p, "msg.brassheart.sec_cd", (int) Math.ceil(d.getInt("rocket_cd") / 20.0));
            return;
        }
        if (d.getFloat("pressure") < MechBalance.ROCKET_COST) {
            msg(p, "msg.brassheart.no_pressure");
            p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(),
                    SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.PLAYERS, 0.5F, 1.8F);
            return;
        }
        ServerWorld w = p.getServerWorld();
        d.putFloat("pressure", d.getFloat("pressure") - MechBalance.ROCKET_COST);
        d.putInt("rocket_cd", MechBalance.ROCKET_COOLDOWN);
        MechManager.addHeatPublic(p, d, MechBalance.ROCKET_HEAT);

        Vec3d eye = p.getEyePos();
        Vec3d look = p.getRotationVec(1.0F);
        Vec3d start = eye.add(look.multiply(1.4)).add(0, -0.15, 0);
        LivingEntity target = findNearestMonster(w, start, MechBalance.ROCKET_TARGET_RANGE, 0.0);
        ROCKETS.add(new Rocket(w, p.getUuid(), start, look.multiply(MechBalance.ROCKET_SPEED),
                target != null ? target.getUuid() : null));

        // 发射特效：尾焰 + 蒸汽 + 电火花，音效三段叠加
        w.spawnParticles(ParticleTypes.FLAME, start.x, start.y, start.z, 10, 0.12, 0.12, 0.12, 0.08);
        w.spawnParticles(ParticleTypes.CLOUD, start.x, start.y, start.z, 14, 0.2, 0.15, 0.2, 0.1);
        w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, start.x, start.y, start.z, 8, 0.15, 0.15, 0.15, 0.05);
        w.playSound(null, p.getX(), p.getY() + 1.2, p.getZ(),
                SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, SoundCategory.PLAYERS, 1.0F, 0.9F);
        w.playSound(null, p.getX(), p.getY() + 1.2, p.getZ(),
                SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 0.8F, 0.7F);
        if (target != null) {
            msg(p, "msg.brassheart.rocket_locked", target.getDisplayName().getString());
        } else {
            msg(p, "msg.brassheart.rocket_fire");
        }
        ModNetworking.sendSync(p, d);
    }

    private static void tickRockets() {
        Iterator<Rocket> it = ROCKETS.iterator();
        while (it.hasNext()) {
            Rocket r = it.next();
            ServerWorld w = r.world;
            if (w == null || w.getServer() == null) {
                it.remove();
                continue;
            }
            r.age++;
            if (r.age > MechBalance.ROCKET_MAX_TICKS) {
                explodeAt(w, r.ownerId, r.pos);
                it.remove();
                continue;
            }
            // 维持/重新索敌
            LivingEntity target = null;
            if (r.targetId != null) {
                var e = w.getEntity(r.targetId);
                if (e instanceof LivingEntity le && le.isAlive() && le instanceof Monster) {
                    target = le;
                } else {
                    r.targetId = null;
                }
            }
            if (target == null) {
                target = findNearestMonster(w, r.pos, 20.0, 0.0);
                if (target != null) {
                    r.targetId = target.getUuid();
                }
            }
            Vec3d dir = r.vel.normalize();
            if (target != null) {
                Vec3d aim = target.getPos().add(0, target.getHeight() * 0.55, 0).subtract(r.pos);
                if (aim.lengthSquared() > 1e-4) {
                    Vec3d want = aim.normalize();
                    double dot = Math.max(-1.0, Math.min(1.0, dir.dotProduct(want)));
                    double ang = Math.acos(dot);
                    if (ang > 1e-3) {
                        double t = Math.min(1.0, MechBalance.ROCKET_TURN_RATE / ang);
                        if (t >= 1.0) {
                            dir = want;
                        } else {
                            double s = Math.sin(ang);
                            dir = dir.multiply(Math.sin((1 - t) * ang) / s).add(want.multiply(Math.sin(t * ang) / s)).normalize();
                        }
                    }
                }
            }
            r.vel = dir.multiply(MechBalance.ROCKET_SPEED);
            Vec3d next = r.pos.add(r.vel);
            double hr = MechBalance.ROCKET_HIT_RADIUS;
            Box hitBox = new Box(next.x - hr, next.y - hr, next.z - hr, next.x + hr, next.y + hr, next.z + hr);
            List<LivingEntity> near = w.getEntitiesByClass(LivingEntity.class, hitBox,
                    e -> e instanceof Monster && e.isAlive());
            BlockPos bp = BlockPos.ofFloored(next);
            boolean hitBlock = !w.getBlockState(bp).getCollisionShape(w, bp).isEmpty();
            if (!near.isEmpty() || hitBlock) {
                explodeAt(w, r.ownerId, near.isEmpty() ? next : near.get(0).getPos().add(0, near.get(0).getHeight() * 0.5, 0));
                it.remove();
                continue;
            }
            r.pos = next;
            // 尾迹：蒸汽 + 火舌 + 电火花
            w.spawnParticles(ParticleTypes.SMOKE, r.pos.x, r.pos.y, r.pos.z, 1, 0.02, 0.02, 0.02, 0.01);
            w.spawnParticles(ParticleTypes.FLAME, r.pos.x, r.pos.y, r.pos.z, 1, 0.03, 0.03, 0.03, 0.005);
            if (r.age % 2 == 0) {
                w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, r.pos.x, r.pos.y, r.pos.z, 1, 0.03, 0.03, 0.03, 0.01);
            }
        }
    }

    private static void explodeAt(ServerWorld w, UUID ownerId, Vec3d pos) {
        ServerPlayerEntity owner = w.getServer() != null ? w.getServer().getPlayerManager().getPlayer(ownerId) : null;
        double R = MechBalance.ROCKET_BLAST_RADIUS;
        Box box = new Box(pos.x - R, pos.y - R, pos.z - R, pos.x + R, pos.y + R, pos.z + R);
        for (LivingEntity le : w.getEntitiesByClass(LivingEntity.class, box, e -> e instanceof Monster && e.isAlive())) {
            double dist = le.getPos().add(0, le.getHeight() * 0.5, 0).distanceTo(pos);
            if (dist > R) {
                continue;
            }
            float dmg = (float) (MechBalance.ROCKET_DAMAGE * (1.0 - 0.6 * dist / R));
            le.damage(owner != null ? owner.getDamageSources().playerAttack(owner) : w.getDamageSources().magic(), dmg);
            Vec3d away = le.getPos().subtract(pos);
            Vec3d h = new Vec3d(away.x, 0, away.z);
            if (h.lengthSquared() < 1e-4) {
                h = new Vec3d(1, 0, 0);
            }
            h = h.normalize();
            double kb = MechBalance.ROCKET_KNOCKBACK * (1.0 - 0.45 * dist / R);
            Vec3d v = le.getVelocity();
            le.setVelocity(v.x * 0.25 + h.x * kb, 0.38, v.z * 0.25 + h.z * kb);
            le.velocityModified = true;
            le.setOnFireFor(MechBalance.ROCKET_FIRE_SECONDS);
            w.spawnParticles(ParticleTypes.FLAME, le.getX(), le.getY() + 1.0, le.getZ(), 8, 0.3, 0.3, 0.3, 0.04);
        }
        w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        w.spawnParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, 2, 0.6, 0.6, 0.6, 0.0);
        w.spawnParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 36, 1.0, 1.0, 1.0, 0.05);
        w.spawnParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y, pos.z, 22, 1.2, 1.0, 1.2, 0.04);
        w.spawnParticles(ParticleTypes.CLOUD, pos.x, pos.y, pos.z, 26, 1.5, 0.9, 1.5, 0.12);
        w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 16, 1.3, 1.0, 1.3, 0.12);
        w.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1.5F, 1.15F);
        w.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 1.0F, 0.7F);
    }

    // ------------------------------------------------------------------ 电磁网

    private static void fireNet(ServerPlayerEntity p, NbtCompound d) {
        if (d.getInt("net_cd") > 0) {
            msg(p, "msg.brassheart.sec_cd", (int) Math.ceil(d.getInt("net_cd") / 20.0));
            return;
        }
        if (d.getFloat("pressure") < MechBalance.NET_COST) {
            msg(p, "msg.brassheart.no_pressure");
            p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(),
                    SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.PLAYERS, 0.5F, 1.8F);
            return;
        }
        ServerWorld w = p.getServerWorld();
        Vec3d eye = p.getEyePos();
        Vec3d look = p.getRotationVec(1.0F);
        Vec3d end = eye.add(look.multiply(MechBalance.NET_RANGE));
        BlockHitResult bhr = w.raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, p));
        Vec3d center = (bhr != null && bhr.getType() == HitResult.Type.BLOCK) ? bhr.getPos() : end;
        // 尽量落到地面：向下找 8 格内的第一个实心方块顶面
        BlockPos mp = BlockPos.ofFloored(center);
        for (int i = 0; i < 9; i++) {
            BlockPos q = mp.down(i);
            if (!w.getBlockState(q).getCollisionShape(w, q).isEmpty()) {
                center = new Vec3d(center.x, q.getY() + 1.02, center.z);
                break;
            }
        }

        d.putFloat("pressure", d.getFloat("pressure") - MechBalance.NET_COST);
        d.putInt("net_cd", MechBalance.NET_COOLDOWN);
        MechManager.addHeatPublic(p, d, MechBalance.NET_HEAT);
        FIELDS.add(new NetField(w, p.getUuid(), center));

        // 抛射轨迹：一串电火花
        double len = Math.max(1.5, eye.distanceTo(center));
        Vec3d dir = center.subtract(eye).normalize();
        for (double t = 1.5; t < len; t += 0.6) {
            Vec3d pt = eye.add(dir.multiply(t));
            w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y, pt.z, 1, 0.06, 0.06, 0.06, 0.02);
        }
        // 落地瞬间的展开环
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI * 2 / 48.0;
            w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, center.x + Math.cos(a) * MechBalance.NET_RADIUS, center.y + 0.12,
                    center.z + Math.sin(a) * MechBalance.NET_RADIUS, 1, 0.0, 0.02, 0.0, 0.03);
        }
        w.playSound(null, center.x, center.y, center.z, SoundEvents.BLOCK_CONDUIT_ACTIVATE, SoundCategory.PLAYERS, 1.0F, 1.5F);
        w.playSound(null, center.x, center.y, center.z, SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 0.8F, 1.2F);
        msg(p, "msg.brassheart.net_fire", (int) MechBalance.NET_DURATION / 20);
        ModNetworking.sendSync(p, d);
    }

    private static void tickFields() {
        Iterator<NetField> it = FIELDS.iterator();
        while (it.hasNext()) {
            NetField f = it.next();
            ServerWorld w = f.world;
            if (w == null || w.getServer() == null) {
                it.remove();
                continue;
            }
            f.age++;
            double R = MechBalance.NET_RADIUS;
            // 外环：三颗电火花沿环旋转
            double ang = f.age * 0.38;
            for (int k = 0; k < 3; k++) {
                double a = ang + k * Math.PI * 2 / 3.0;
                w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, f.center.x + Math.cos(a) * R, f.center.y + 0.15,
                        f.center.z + Math.sin(a) * R, 1, 0.04, 0.04, 0.04, 0.02);
            }
            // 内部：随机跳动的电弧
            if (f.age % 4 == 0) {
                for (int k = 0; k < 4; k++) {
                    double a2 = f.age * 0.9 + k * 1.7;
                    double rr = R * (0.25 + 0.55 * (((f.age * 7 + k * 13) % 10) / 10.0));
                    w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, f.center.x + Math.cos(a2) * rr,
                            f.center.y + 0.35 + ((f.age + k * 5) % 7) * 0.12,
                            f.center.z + Math.sin(a2) * rr, 1, 0.08, 0.08, 0.08, 0.04);
                }
            }
            if (f.age % MechBalance.NET_INTERVAL == 0) {
                ServerPlayerEntity owner = w.getServer().getPlayerManager().getPlayer(f.ownerId);
                Box box = new Box(f.center.x - R, f.center.y - 3.0, f.center.z - R,
                        f.center.x + R, f.center.y + 3.0, f.center.z + R);
                for (LivingEntity le : w.getEntitiesByClass(LivingEntity.class, box,
                        e -> e instanceof Monster && e.isAlive() && !(e instanceof TameableEntity t && t.isTamed()))) {
                    double hd = Math.hypot(le.getX() - f.center.x, le.getZ() - f.center.z);
                    if (hd > R) {
                        continue;
                    }
                    le.damage(owner != null ? owner.getDamageSources().playerAttack(owner) : w.getDamageSources().magic(), MechBalance.NET_DAMAGE);
                    le.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, MechBalance.NET_SLOW_TICKS, 2));
                    le.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, MechBalance.NET_GLOW_TICKS, 0));
                    w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, le.getX(), le.getY() + 1.0, le.getZ(), 14, 0.35, 0.5, 0.35, 0.12);
                    w.spawnParticles(ParticleTypes.END_ROD, le.getX(), le.getY() + 1.6, le.getZ(), 2, 0.1, 0.3, 0.1, 0.02);
                }
                w.playSound(null, f.center.x, f.center.y, f.center.z, SoundEvents.BLOCK_CONDUIT_AMBIENT, SoundCategory.PLAYERS, 0.7F, 1.6F);
            }
            if (f.age >= MechBalance.NET_DURATION) {
                for (int i = 0; i < 20; i++) {
                    double a = i * Math.PI * 2 / 20.0;
                    w.spawnParticles(ParticleTypes.CLOUD, f.center.x + Math.cos(a) * R, f.center.y + 0.2,
                            f.center.z + Math.sin(a) * R, 1, 0.1, 0.1, 0.1, 0.04);
                }
                w.playSound(null, f.center.x, f.center.y, f.center.z, SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 0.8F, 1.4F);
                it.remove();
            }
        }
    }

    // ------------------------------------------------------------------ 工具

    /** 找 pos 周围 range 格内最近的敌对生物（Monster，排除已驯服宠物与创造/旁观玩家外的干扰） */
    private static LivingEntity findNearestMonster(ServerWorld w, Vec3d pos, double range, double minDist) {
        Box box = new Box(pos.x - range, pos.y - range, pos.z - range, pos.x + range, pos.y + range, pos.z + range);
        LivingEntity best = null;
        double bestSq = Double.MAX_VALUE;
        for (LivingEntity le : w.getEntitiesByClass(LivingEntity.class, box,
                e -> e instanceof Monster && e.isAlive() && !e.isSpectator()
                        && !(e instanceof TameableEntity t && t.isTamed()))) {
            double d2 = le.squaredDistanceTo(pos);
            if (d2 <= range * range && d2 >= minDist * minDist && d2 < bestSq) {
                bestSq = d2;
                best = le;
            }
        }
        return best;
    }

    private static void msg(ServerPlayerEntity p, String key, Object... args) {
        p.sendMessage(Text.translatable(key, args), true);
    }
}