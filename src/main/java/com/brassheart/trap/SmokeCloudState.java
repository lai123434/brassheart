package com.brassheart.trap;

import com.brassheart.mech.MechBalance;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * v0.3 烟雾区（NBT 计时）：「烟雾弹」生成的烟雾云会写进世界存档的 PersistentState，
 * 每团烟自带剩余 tick 倒计时，退出重进/重启服务器后照常继续（不依赖实体）。
 *
 * 效果：范围内敌对生物（Monster）周期获得失明 + 缓慢 II；
 * 联动：蒸汽雷（SteamMineBlockEntity）在烟雾里引爆时爆炸范围 +1.5 格、伤害 +4。
 */
public class SmokeCloudState extends PersistentState {
    public static final String KEY = "brassheart_smoke_clouds";

    /** 一团烟：位置 + 已存活 tick + 总时长 tick */
    public static final class Cloud {
        public double x, y, z;
        public int age;
        public int duration;

        public Cloud(double x, double y, double z, int duration) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.duration = duration;
        }

        public int left() {
            return Math.max(0, duration - age);
        }
    }

    private final List<Cloud> clouds = new ArrayList<>();

    public SmokeCloudState() {
    }

    public static SmokeCloudState get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(SmokeCloudState::fromNbt, SmokeCloudState::new, KEY);
    }

    private static SmokeCloudState fromNbt(NbtCompound nbt) {
        SmokeCloudState state = new SmokeCloudState();
        NbtList list = nbt.getList("Clouds", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound c = list.getCompound(i);
            Cloud cloud = new Cloud(c.getDouble("X"), c.getDouble("Y"), c.getDouble("Z"), c.getInt("Duration"));
            cloud.age = c.getInt("Age");
            state.clouds.add(cloud);
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (Cloud c : clouds) {
            NbtCompound t = new NbtCompound();
            t.putDouble("X", c.x);
            t.putDouble("Y", c.y);
            t.putDouble("Z", c.z);
            t.putInt("Age", c.age);
            t.putInt("Duration", c.duration);
            list.add(t);
        }
        nbt.put("Clouds", list);
        return nbt;
    }

    public void add(Vec3d pos, int durationTicks) {
        clouds.add(new Cloud(pos.x, pos.y, pos.z, durationTicks));
        markDirty();
        com.brassheart.BrassheartMod.LOGGER.info("[smoke] cloud added at ({}, {}, {}) duration={}t, active={}",
                String.format("%.2f", pos.x), String.format("%.2f", pos.y), String.format("%.2f", pos.z),
                durationTicks, clouds.size());
    }

    /** 给定坐标是否落在任意一团烟内（蒸汽雷联动判定用） */
    public boolean covers(Vec3d pos) {
        double r2 = MechBalance.SMOKE_RADIUS * MechBalance.SMOKE_RADIUS;
        for (Cloud c : clouds) {
            double dx = pos.x - c.x;
            double dy = pos.y - c.y;
            double dz = pos.z - c.z;
            if (dx * dx + dy * dy + dz * dz <= r2) {
                return true;
            }
        }
        return false;
    }

    public int count() {
        return clouds.size();
    }

    public static boolean isInSmoke(ServerWorld world, Vec3d pos) {
        SmokeCloudState state = world.getPersistentStateManager().get(SmokeCloudState::fromNbt, KEY);
        return state != null && state.covers(pos);
    }

    /** 每 tick 由 BrassheartMod 的 END_SERVER_TICK 调用：所有维度一起推进 */
    public static void tickAll(MinecraftServer server) {
        for (ServerWorld world : server.getWorlds()) {
            SmokeCloudState state = world.getPersistentStateManager().get(SmokeCloudState::fromNbt, KEY);
            if (state != null && !state.clouds.isEmpty()) {
                state.tick(world);
            }
        }
    }

    private void tick(ServerWorld w) {
        boolean changed = false;
        Iterator<Cloud> it = clouds.iterator();
        while (it.hasNext()) {
            Cloud c = it.next();
            Vec3d center = new Vec3d(c.x, c.y, c.z);
            // 粒子：每一 tick 在烟团内随机撒烟（服务端生成，自动广播给附近玩家）
            // v0.3.2：主体用 CAMPFIRE_COSY_SMOKE（big_smoke 大贴图，白灰浓烟团、寿命 80~130 tick、每 tick 上浮 0.07）
            // 6 团/tick 从云底 0~1.4 格处冒出并持续上浮 → 8 秒内堆成一根 4.5 格半径、四五格高的浓烟柱；
            // 另加 2 团 CLOUD（generic 小烟团，寿命 ~9 tick）贴地补层次。
            // 不用 LARGE_SMOKE（generic 灰片又小又稀，看着像黑十字）。
            int puffs = 8;
            for (int i = 0; i < puffs; i++) {
                double a = w.random.nextDouble() * Math.PI * 2;
                double rr = Math.sqrt(w.random.nextDouble()) * MechBalance.SMOKE_RADIUS * 0.95;
                double px = c.x + Math.cos(a) * rr;
                double pz = c.z + Math.sin(a) * rr;
                if (i < 6) {
                    double py = c.y + w.random.nextDouble() * 1.4;
                    w.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, py, pz, 1, 0.3, 0.12, 0.3, 0.008);
                } else {
                    double py = c.y + w.random.nextDouble() * 2.2;
                    w.spawnParticles(ParticleTypes.CLOUD, px, py, pz, 1, 0.3, 0.2, 0.3, 0.006);
                }
            }
            if (c.age % MechBalance.SMOKE_EFFECT_INTERVAL == 0) {
                Box box = new Box(c.x - MechBalance.SMOKE_RADIUS, c.y - MechBalance.SMOKE_RADIUS, c.z - MechBalance.SMOKE_RADIUS,
                        c.x + MechBalance.SMOKE_RADIUS, c.y + MechBalance.SMOKE_RADIUS, c.z + MechBalance.SMOKE_RADIUS);
                for (LivingEntity le : w.getEntitiesByClass(LivingEntity.class, box, e -> e instanceof Monster && e.isAlive())) {
                    if (le.getPos().distanceTo(center) > MechBalance.SMOKE_RADIUS) {
                        continue;
                    }
                    le.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, MechBalance.SMOKE_BLIND_TICKS, 0, true, false, true));
                    le.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, MechBalance.SMOKE_SLOW_TICKS, 1, true, false, true));
                }
            }
            c.age++;
            changed = true;
            if (c.age >= c.duration) {
                it.remove();
                com.brassheart.BrassheartMod.LOGGER.info("[smoke] cloud expired at ({}, {}, {}) after {}t, active={}",
                        String.format("%.2f", c.x), String.format("%.2f", c.y), String.format("%.2f", c.z),
                        c.age, clouds.size());
            }
        }
        if (changed) {
            markDirty();
        }
    }
}