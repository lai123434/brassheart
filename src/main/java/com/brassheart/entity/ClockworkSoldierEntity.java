package com.brassheart.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * v0.7 发条机兵（clockwork_soldier）—— 《铜芯》第一种机械怪。
 *
 * 发条驱动、铜壳锅炉背在身后、右臂是一柄蒸汽锤。
 * 天黑后在主世界自然生成（1–2 只一组），见人就抡锤；被打会溅出电火花，走路时烟囱冒烟。
 * 掉落（loot_tables/entities/clockwork_soldier.json）：铜齿轮、锅炉核心、蓝宝石碎片 —— 让“打怪”第一次有产出。
 */
public class ClockworkSoldierEntity extends HostileEntity {
    public ClockworkSoldierEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 8;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 28.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0)
                .add(EntityAttributes.GENERIC_ARMOR, 4.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.add(7, new WanderAroundFarGoal(this, 0.85));
        this.goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(8, new LookAroundGoal(this));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState state) {
        this.playSound(SoundEvents.BLOCK_METAL_STEP, 0.28F, 0.8F + this.random.nextFloat() * 0.2F);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld() instanceof ServerWorld sw && this.age % 14 == 0) {
            // 背后烟囱冒烟 + 锅炉火星
            Vec3d back = this.getRotationVec(1.0F).multiply(-0.32, 0.0, -0.32);
            sw.spawnParticles(ParticleTypes.SMOKE, this.getX() + back.x, this.getY() + 1.62, this.getZ() + back.z,
                    1, 0.04, 0.04, 0.04, 0.012);
            if (this.random.nextInt(3) == 0) {
                sw.spawnParticles(ParticleTypes.FLAME, this.getX() + back.x, this.getY() + 1.18, this.getZ() + back.z,
                        1, 0.05, 0.05, 0.05, 0.004);
            }
        }
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        boolean hit = super.damage(source, amount);
        if (hit && this.getWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.1, this.getZ(),
                    10, 0.32, 0.42, 0.32, 0.06);
            sw.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                    SoundEvents.BLOCK_ANVIL_LAND, net.minecraft.sound.SoundCategory.HOSTILE, 0.45F, 1.5F);
        }
        return hit;
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean ok = super.tryAttack(target);
        if (ok && this.getWorld() instanceof ServerWorld sw) {
            // 蒸汽锤砸下：命中点喷一团蒸汽
            sw.spawnParticles(ParticleTypes.CLOUD, target.getX(), target.getY() + 1.0, target.getZ(),
                    8, 0.25, 0.25, 0.25, 0.05);
            sw.playSound(null, target.getX(), target.getY() + 1.0, target.getZ(),
                    SoundEvents.ENTITY_IRON_GOLEM_ATTACK, net.minecraft.sound.SoundCategory.HOSTILE, 0.7F, 0.8F);
        }
        return ok;
    }
}