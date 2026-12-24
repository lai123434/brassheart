package com.brassheart.entity;

import com.brassheart.registry.ModItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.ProjectileAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * 发条机兵（clockwork_soldier）—— 《铜芯》的机械怪家族。
 *
 * v0.7：基础型「发条机兵」—— 发条驱动、锅炉背在身后、右臂蒸汽锤；天黑后主世界自然生成（1–2 只一组）。
 * v0.8：同一实体用 NBT/同步的 Variant 区分三个兵种（贴图 / 体型 / 属性 / AI / 掉落各不相同）：
 *   0 发条机兵（默认）：28 HP / 攻 5 / 甲 4 / 速 0.25 —— 近战蒸汽锤；
 *   1 发条弩炮机兵：22 HP / 攻 4 / 甲 2 / 速 0.24 —— 保持距离用蒸汽弩射箭（每 2.25 s 一发，4 伤害），掉蓝宝石碎片；
 *   2 发条队长（精英）：60 HP / 攻 8 / 甲 8 / 速 0.27 / 击退抗性 0.5 / 模型 ×1.3 —— 必掉 1 锅炉核心 + 2–4 铜齿轮，60% 掉 1 蓝宝石。
 * 自然生成时 25% 弩炮、10% 队长；刷怪蛋与 /summon 默认基础型，/summon ... {Variant:1/2} 可指定。
 */
public class ClockworkSoldierEntity extends HostileEntity implements RangedAttackMob {
    public static final int VARIANT_SOLDIER = 0;
    public static final int VARIANT_BALLISTA = 1;
    public static final int VARIANT_CAPTAIN = 2;

    private static final TrackedData<Integer> VARIANT = DataTracker.registerData(ClockworkSoldierEntity.class, TrackedDataHandlerRegistry.INTEGER);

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
    protected void initDataTracker() {
        super.initDataTracker();
        this.dataTracker.startTracking(VARIANT, VARIANT_SOLDIER);
    }

    // ------------------------------------------------------------------ 兵种（Variant）

    public int getVariant() {
        return this.dataTracker.get(VARIANT);
    }

    /** 设置兵种并立即套用对应属性（血量回满）。 */
    public void setVariant(int variant) {
        this.dataTracker.set(VARIANT, Math.max(VARIANT_SOLDIER, Math.min(VARIANT_CAPTAIN, variant)));
        applyVariantStats(true);
    }

    private void applyVariantStats(boolean heal) {
        int v = getVariant();
        double hp = v == VARIANT_CAPTAIN ? 60.0 : (v == VARIANT_BALLISTA ? 22.0 : 28.0);
        double speed = v == VARIANT_CAPTAIN ? 0.27 : (v == VARIANT_BALLISTA ? 0.24 : 0.25);
        double attack = v == VARIANT_CAPTAIN ? 8.0 : (v == VARIANT_BALLISTA ? 4.0 : 5.0);
        double armor = v == VARIANT_CAPTAIN ? 8.0 : (v == VARIANT_BALLISTA ? 2.0 : 4.0);
        double follow = (v == VARIANT_BALLISTA || v == VARIANT_CAPTAIN) ? 32.0 : 28.0;
        double kb = v == VARIANT_CAPTAIN ? 0.5 : 0.0;
        setAttr(EntityAttributes.GENERIC_MAX_HEALTH, hp);
        setAttr(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed);
        setAttr(EntityAttributes.GENERIC_ATTACK_DAMAGE, attack);
        setAttr(EntityAttributes.GENERIC_ARMOR, armor);
        setAttr(EntityAttributes.GENERIC_FOLLOW_RANGE, follow);
        setAttr(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, kb);
        this.experiencePoints = v == VARIANT_CAPTAIN ? 20 : (v == VARIANT_BALLISTA ? 10 : 8);
        if (heal) {
            this.setHealth((float) hp);
        }
    }

    private void setAttr(EntityAttribute attribute, double value) {
        EntityAttributeInstance inst = this.getAttributeInstance(attribute);
        if (inst != null) {
            inst.setBaseValue(value);
        }
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Variant", getVariant());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        // 先恢复兵种属性，再让父类读 Health —— 否则 60 血的队长会被旧的 28 上限截断
        if (nbt.contains("Variant", 3)) {
            this.dataTracker.set(VARIANT, Math.max(VARIANT_SOLDIER, Math.min(VARIANT_CAPTAIN, nbt.getInt("Variant"))));
            applyVariantStats(false);
        }
        super.readCustomDataFromNbt(nbt);
        if (!nbt.contains("Health", 5)) {
            this.setHealth(this.getMaxHealth());
        }
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason,
                                 @Nullable EntityData entityData, @Nullable NbtCompound entityNbt) {
        EntityData data = super.initialize(world, difficulty, spawnReason, entityData, entityNbt);
        // 自然生成：25% 弩炮、10% 队长（刷怪蛋 / 指令召唤默认基础型，可用 NBT Variant 指定）
        if ((spawnReason == SpawnReason.NATURAL || spawnReason == SpawnReason.CHUNK_GENERATION)
                && (entityNbt == null || !entityNbt.contains("Variant", 3))) {
            int roll = this.random.nextInt(100);
            if (roll < 10) {
                setVariant(VARIANT_CAPTAIN);
            } else if (roll < 35) {
                setVariant(VARIANT_BALLISTA);
            }
        }
        return data;
    }

    @Override
    public Text getName() {
        if (!this.hasCustomName()) {
            int v = getVariant();
            if (v == VARIANT_BALLISTA) {
                return Text.translatable("entity.brassheart.clockwork_soldier.ballista");
            }
            if (v == VARIANT_CAPTAIN) {
                return Text.translatable("entity.brassheart.clockwork_soldier.captain");
            }
        }
        return super.getName();
    }

    // ------------------------------------------------------------------ AI

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new SoldierMeleeGoal());
        this.goalSelector.add(3, new BallistaShootGoal());
        this.goalSelector.add(7, new WanderAroundFarGoal(this, 0.85));
        this.goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(8, new LookAroundGoal(this));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    /** 近战（基础型 / 队长）；弩炮机兵不参与近身抡锤，改为保持距离射箭 */
    private class SoldierMeleeGoal extends MeleeAttackGoal {
        SoldierMeleeGoal() {
            super(ClockworkSoldierEntity.this, 1.0, false);
        }

        @Override
        public boolean canStart() {
            return getVariant() != VARIANT_BALLISTA && super.canStart();
        }

        @Override
        public boolean shouldContinue() {
            return getVariant() != VARIANT_BALLISTA && super.shouldContinue();
        }
    }

    /** 远程（仅弩炮机兵）：原版 ProjectileAttackGoal 负责走位 + 每 45 tick 调一次 attack() */
    private class BallistaShootGoal extends ProjectileAttackGoal {
        BallistaShootGoal() {
            super(ClockworkSoldierEntity.this, 1.0, 45, 20.0F);
        }

        @Override
        public boolean canStart() {
            return getVariant() == VARIANT_BALLISTA && super.canStart();
        }

        @Override
        public boolean shouldContinue() {
            return getVariant() == VARIANT_BALLISTA && super.shouldContinue();
        }
    }

    /** RangedAttackMob：射出一支带蒸汽尾迹的弩箭（4 伤害，必暴击） */
    @Override
    public void attack(net.minecraft.entity.LivingEntity target, float pullProgress) {
        if (!(this.getWorld() instanceof ServerWorld sw)) {
            return;
        }
        ArrowEntity arrow = new ArrowEntity(sw, this);
        double dx = target.getX() - this.getX();
        double dy = target.getBodyY(0.5) - arrow.getY();
        double dz = target.getZ() - this.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        arrow.setDamage(4.0);
        arrow.setCritical(true);
        arrow.setVelocity(dx, dy + horiz * 0.012, dz, 1.6F, 2.5F);
        sw.spawnEntity(arrow);
        sw.playSound(null, this.getX(), this.getY() + 1.2, this.getZ(),
                SoundEvents.ITEM_CROSSBOW_SHOOT, SoundCategory.HOSTILE, 0.95F, 0.85F);
        Vec3d look = this.getRotationVec(1.0F);
        sw.spawnParticles(ParticleTypes.CLOUD, this.getX() + look.x * 0.9, this.getY() + 1.3, this.getZ() + look.z * 0.9,
                6, 0.12, 0.12, 0.12, 0.04);
        sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, this.getX() + look.x * 0.9, this.getY() + 1.3, this.getZ() + look.z * 0.9,
                3, 0.08, 0.08, 0.08, 0.02);
    }

    // ------------------------------------------------------------------ 声音 / 外观 / 掉落

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return getVariant() == VARIANT_CAPTAIN ? SoundEvents.ENTITY_IRON_GOLEM_DAMAGE : SoundEvents.ENTITY_IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.block.BlockState state) {
        this.playSound(SoundEvents.BLOCK_METAL_STEP, 0.28F, 0.8F + this.random.nextFloat() * 0.2F);
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        int v = getVariant();
        if (v == VARIANT_CAPTAIN) {
            // 队长：额外必掉 2–4 铜齿轮 + 1 锅炉核心，60% 掉 1 颗蓝宝石
            this.dropStack(new ItemStack(ModItems.GEAR, 2 + this.random.nextInt(3)));
            this.dropStack(new ItemStack(ModItems.BOILER_CORE, 1));
            if (this.random.nextFloat() < 0.6F) {
                this.dropStack(new ItemStack(ModItems.SAPPHIRE, 1));
            }
        } else if (v == VARIANT_BALLISTA) {
            // 弩炮机兵：额外掉 1–2 蓝宝石碎片（它的火控镜片）
            this.dropStack(new ItemStack(ModItems.SAPPHIRE_SHARD, 1 + this.random.nextInt(2)));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld() instanceof ServerWorld sw && this.age % 14 == 0) {
            float sc = renderScale();
            // 背后烟囱冒烟 + 锅炉火星
            Vec3d back = this.getRotationVec(1.0F).multiply(-0.32 * sc, 0.0, -0.32 * sc);
            sw.spawnParticles(ParticleTypes.SMOKE, this.getX() + back.x, this.getY() + 1.62 * sc, this.getZ() + back.z,
                    1, 0.04, 0.04, 0.04, 0.012);
            if (this.random.nextInt(3) == 0) {
                sw.spawnParticles(ParticleTypes.FLAME, this.getX() + back.x, this.getY() + 1.18 * sc, this.getZ() + back.z,
                        1, 0.05, 0.05, 0.05, 0.004);
            }
        }
    }

    /** 渲染缩放（Renderer 的 scale() 也读这里，粒子高度保持一致） */
    public float renderScale() {
        int v = getVariant();
        return v == VARIANT_CAPTAIN ? 1.3F : (v == VARIANT_BALLISTA ? 0.94F : 1.0F);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        boolean hit = super.damage(source, amount);
        if (hit && this.getWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.1, this.getZ(),
                    10, 0.32, 0.42, 0.32, 0.06);
            sw.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                    SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 0.45F, 1.5F);
        }
        return hit;
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean ok = super.tryAttack(target);
        if (ok && this.getWorld() instanceof ServerWorld sw) {
            // 蒸汽锤砸下：命中点喷一团蒸汽（队长额外带一圈冲击波火花）
            sw.spawnParticles(ParticleTypes.CLOUD, target.getX(), target.getY() + 1.0, target.getZ(),
                    getVariant() == VARIANT_CAPTAIN ? 16 : 8, 0.25, 0.25, 0.25, 0.05);
            if (getVariant() == VARIANT_CAPTAIN) {
                sw.spawnParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + 1.0, target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                sw.playSound(null, target.getX(), target.getY() + 1.0, target.getZ(),
                        SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.HOSTILE, 0.45F, 1.5F);
            }
            sw.playSound(null, target.getX(), target.getY() + 1.0, target.getZ(),
                    SoundEvents.ENTITY_IRON_GOLEM_ATTACK, SoundCategory.HOSTILE, 0.7F, 0.8F);
        }
        return ok;
    }
}