package com.brassheart.trap;

import com.brassheart.mech.MechBalance;
import com.brassheart.registry.ModBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * 蒸汽雷实体：记录引信进度（未武装 → 武装），武装后每 tick 扫描附近 Monster，靠近即引爆。
 */
public class SteamMineBlockEntity extends BlockEntity {
    private int armTicks = 0;
    private boolean armed = false;

    public SteamMineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.STEAM_MINE_ENTITY, pos, state);
    }

    @Override
    protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putInt("ArmTicks", armTicks);
        nbt.putBoolean("Armed", armed);
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        armTicks = nbt.getInt("ArmTicks");
        armed = nbt.getBoolean("Armed");
    }

    /** 由 SteamMineBlock 的 ticker 每 tick 调用（仅服务端） */
    public void serverTick(ServerWorld w, BlockPos pos) {
        Vec3d center = Vec3d.ofCenter(pos);
        if (!armed) {
            armTicks++;
            if (armTicks % 5 == 0) {
                w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 0.55, center.z,
                        2, 0.15, 0.03, 0.15, 0.0);
            }
            if (armTicks >= MechBalance.MINE_ARM_TICKS) {
                armed = true;
                markDirty();
                w.playSound(null, center.x, center.y, center.z,
                        SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.8F, 1.5F);
                w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 0.55, center.z,
                        8, 0.22, 0.05, 0.22, 0.02);
            }
            return;
        }
        // 待机：每 10 tick 闪一下火花，提示“已武装”
        if (w.getTime() % 10 == 0) {
            w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 0.56, center.z,
                    1, 0.16, 0.0, 0.16, 0.0);
        }
        // 触发扫描：附近有敌对生物贴近就引爆
        Box box = new Box(pos).expand(MechBalance.MINE_TRIGGER_RADIUS, 1.5, MechBalance.MINE_TRIGGER_RADIUS);
        List<LivingEntity> near = w.getEntitiesByClass(LivingEntity.class, box,
                e -> e instanceof Monster && e.isAlive());
        for (LivingEntity le : near) {
            if (le.getPos().distanceTo(center) <= MechBalance.MINE_TRIGGER_RADIUS) {
                detonate(w, pos, center);
                return;
            }
        }
    }

    private void detonate(ServerWorld w, BlockPos pos, Vec3d center) {
        boolean boosted = SmokeCloudState.isInSmoke(w, center);
        double radius = MechBalance.MINE_BLAST_RADIUS + (boosted ? MechBalance.MINE_SMOKE_RADIUS_BONUS : 0.0);
        float damage = MechBalance.MINE_DAMAGE + (boosted ? MechBalance.MINE_SMOKE_DAMAGE_BONUS : 0.0f);

        Box box = new Box(pos).expand(radius, radius + 1.0, radius);
        for (LivingEntity le : w.getEntitiesByClass(LivingEntity.class, box,
                e -> e.isAlive() && !(e instanceof PlayerEntity)
                        && !(e instanceof TameableEntity t && t.isTamed()))) {
            double d = le.getPos().distanceTo(center);
            if (d > radius) {
                continue;
            }
            float dmg = damage * (float) (1.0 - 0.35 * (d / radius));
            // v0.3.1：伤害源不再把受害者自己当“直接实体”，死亡消息变成干净的「被炸死」
            le.damage(w.getDamageSources().explosion(null, null), dmg);
            if (le.isAlive()) {
                Vec3d dir = le.getPos().subtract(center);
                Vec3d h = new Vec3d(dir.x, 0, dir.z);
                if (h.lengthSquared() < 1e-4) {
                    h = new Vec3d(1, 0, 0);
                }
                h = h.normalize();
                double k = MechBalance.MINE_KNOCKBACK * (1.0 - 0.4 * (d / radius));
                Vec3d v = le.getVelocity();
                le.setVelocity(v.x * 0.3 + h.x * k, 0.42, v.z * 0.3 + h.z * k);
                le.velocityModified = true;
            }
            w.spawnParticles(ParticleTypes.CLOUD, le.getX(), le.getY() + 0.8, le.getZ(),
                    6, 0.3, 0.3, 0.3, 0.05);
        }
        // 爆炸表现：蒸汽 + 浓烟 + 火花
        w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
        w.spawnParticles(ParticleTypes.CLOUD, center.x, center.y, center.z, 44, radius * 0.32, 0.35, radius * 0.32, 0.12);
        w.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, center.x, center.y + 0.2, center.z, 26, radius * 0.28, 0.35, radius * 0.28, 0.04);
        w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 0.3, center.z, 18, 0.8, 0.5, 0.8, 0.12);
        w.playSound(null, center.x, center.y, center.z,
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 1.5F, boosted ? 0.8F : 1.0F);
        w.playSound(null, center.x, center.y, center.z,
                SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.BLOCKS, 1.1F, 1.2F);
        // 雷体消耗掉
        w.removeBlock(pos, false);
    }
}