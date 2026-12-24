package com.brassheart.trap;

import com.brassheart.mech.MechBalance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/**
 * v0.3 烟雾弹：右键在视线落点（最远 12 格）放一团持续 8 秒的烟（NBT 计时，见 SmokeCloudState）。
 * 烟里的敌对生物周期失明 + 缓慢 II；蒸汽雷在烟里引爆会增伤增范围。
 */
public class SmokeBombItem extends Item {
    public static final double RANGE = 12.0;

    public SmokeBombItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world instanceof ServerWorld sw) {
            Vec3d eye = user.getEyePos();
            Vec3d dir = user.getRotationVec(1.0F);
            Vec3d end = eye.add(dir.multiply(RANGE));
            BlockHitResult hit = sw.raycast(new RaycastContext(eye, end,
                    RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, user));
            Vec3d center;
            if (hit.getType() == HitResult.Type.MISS) {
                center = end;
            } else {
                center = hit.getPos().add(Vec3d.of(hit.getSide().getVector()).multiply(0.35));
            }
            SmokeCloudState.get(sw).add(center, MechBalance.SMOKE_DURATION);
            sw.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, center.x, center.y, center.z,
                    36, 1.1, 0.7, 1.1, 0.03);
            sw.spawnParticles(ParticleTypes.CLOUD, center.x, center.y, center.z,
                    24, 1.0, 0.5, 1.0, 0.06);
            sw.playSound(null, center.x, center.y, center.z,
                    SoundEvents.ENTITY_SPLASH_POTION_BREAK, SoundCategory.PLAYERS, 1.0F, 0.55F);
            sw.playSound(null, center.x, center.y, center.z,
                    SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0F, 0.8F);
            if (user instanceof ServerPlayerEntity sp) {
                sp.sendMessage(Text.translatable("msg.brassheart.smoke_deployed"), true);
            }
            if (!user.isCreative()) {
                stack.decrement(1);
            }
            user.getItemCooldownManager().set(this, 10);
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}