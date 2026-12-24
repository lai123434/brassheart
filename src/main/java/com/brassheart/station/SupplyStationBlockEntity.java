package com.brassheart.station;

import com.brassheart.mech.MechBalance;
import com.brassheart.mech.MechData;
import com.brassheart.mech.MechManager;
import com.brassheart.mech.ModNetworking;
import com.brassheart.registry.ModBlocks;
import com.brassheart.registry.ModItems;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * v0.7 后勤站方块实体：储气罐 / 添煤器 / 维修工位的共用实现（kind 由所属方块决定）。
 *
 * 结算节奏（每 5 tick 一次，减少实体扫描）：
 *   储气罐  → 6 格内最近的机甲：每 5 tick 转移 2.0 气压（= 锅炉 0.4/tick 的燃烧速度）
 *   添煤器  → 先灌 5 格内最近的储气罐；没有罐子（或满了）就直接喂 6 格内的机甲
 *   维修工位 → 每 10 tick 消耗 1 维修点，给 6 格内最近的受损机甲 +1 耐久（人不在机甲里也能修待机机体）
 */
public class SupplyStationBlockEntity extends BlockEntity {
    public static final int FEED_INTERVAL = 5;
    public static final int REPAIR_INTERVAL = 10;
    public static final float FEED_PER_INTERVAL = MechBalance.FUEL_BURN_RATE * FEED_INTERVAL; // 2.0

    private final StationKind kind;
    private float amount;

    public SupplyStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.STATION_ENTITY, pos, state);
        this.kind = state.getBlock() instanceof SupplyStationBlock b ? b.kind() : StationKind.PRESSURE_TANK;
    }

    public StationKind kind() {
        return kind;
    }

    public float amount() {
        return amount;
    }

    public int amountInt() {
        return (int) Math.floor(amount + 1e-4f);
    }

    public int comparatorOutput() {
        return Math.max(0, Math.min(15, (int) Math.floor(15f * amount / kind.capacity)));
    }

    // ------------------------------------------------------------------ 存档

    @Override
    protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putString("Kind", kind.id);
        nbt.putFloat("Amount", amount);
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        amount = Math.max(0f, Math.min(kind.capacity, nbt.getFloat("Amount")));
    }

    // ------------------------------------------------------------------ 右键交互

    public static int fuelValue(ItemStack s) {
        if (s.isOf(Items.COAL)) {
            return (int) MechBalance.FUEL_COAL;
        }
        if (s.isOf(Items.CHARCOAL)) {
            return (int) MechBalance.FUEL_CHARCOAL;
        }
        if (s.isOf(ModItems.DARK_COPPER_FUEL)) {
            return (int) MechBalance.FUEL_DARK_COPPER;
        }
        return 0;
    }

    public void onUse(ServerPlayerEntity p, ItemStack stack) {
        int cap = kind.capacity;
        if (kind == StationKind.REPAIR_STATION) {
            int add = stack.isOf(Items.COPPER_INGOT) ? MechBalance.REPAIR_POINT_COPPER
                    : stack.isOf(ModItems.BRASS_INGOT) ? MechBalance.REPAIR_POINT_BRASS : 0;
            if (add > 0) {
                if (amountInt() >= cap) {
                    actionBar(p, "msg.brassheart.repair_full", amountInt(), cap);
                    return;
                }
                amount = Math.min(cap, amountInt() + add);
                if (!p.isCreative()) {
                    stack.decrement(1);
                }
                actionBar(p, "msg.brassheart.repair_added", add, amountInt(), cap);
                chime(SoundEvents.BLOCK_ANVIL_PLACE, 0.7f, 1.3f);
                markDirty();
            } else {
                actionBar(p, "msg.brassheart.repair_status", amountInt(), cap);
                chime(SoundEvents.BLOCK_METAL_HIT, 0.4f, 1.0f);
            }
            return;
        }
        boolean tank = kind == StationKind.PRESSURE_TANK;
        int fuel = fuelValue(stack);
        if (fuel > 0) {
            if (amountInt() >= cap) {
                actionBar(p, tank ? "msg.brassheart.tank_full" : "msg.brassheart.feeder_full", amountInt(), cap);
                return;
            }
            MutableText itemName = stack.getName().copy();
            int add = Math.min(fuel, cap - amountInt());
            amount = Math.min(cap, amountInt() + add);
            if (!p.isCreative()) {
                stack.decrement(1);
            }
            actionBar(p, tank ? "msg.brassheart.tank_added" : "msg.brassheart.feeder_added", itemName, add, amountInt(), cap);
            chime(tank ? SoundEvents.BLOCK_ANVIL_PLACE : SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, 0.75f, tank ? 1.5f : 1.1f);
            markDirty();
        } else {
            actionBar(p, tank ? "msg.brassheart.tank_status" : "msg.brassheart.feeder_status", amountInt(), cap);
            chime(SoundEvents.BLOCK_METAL_HIT, 0.4f, 1.0f);
        }
    }

    private void actionBar(ServerPlayerEntity p, String key, Object... args) {
        p.sendMessage(Text.translatable(key, args), true);
    }

    private void chime(SoundEvent sound, float volume, float pitch) {
        if (this.world instanceof ServerWorld sw) {
            sw.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundCategory.BLOCKS, volume, pitch);
        }
    }

    // ------------------------------------------------------------------ 服务器 tick

    public void serverTick(World world, BlockPos pos) {
        if (!(world instanceof ServerWorld sw)) {
            return;
        }
        long time = sw.getTime();
        if (kind == StationKind.REPAIR_STATION) {
            if (time % REPAIR_INTERVAL == 0 && amount >= 1f) {
                tickRepair(sw, pos);
            }
        } else if (time % FEED_INTERVAL == 0) {
            if (kind == StationKind.PRESSURE_TANK) {
                tickTank(sw, pos);
            } else {
                tickFeeder(sw, pos);
            }
        }
    }

    private void tickTank(ServerWorld sw, BlockPos pos) {
        if (amount <= 0f) {
            return;
        }
        ServerPlayerEntity p = findMech(sw, pos, true);
        if (p == null) {
            return;
        }
        NbtCompound d = MechData.get(p);
        float need = MechManager.maxPressure(d) - d.getFloat("pressure");
        if (need <= 0.01f) {
            return;
        }
        float give = Math.min(FEED_PER_INTERVAL, Math.min(amount, need));
        if (give <= 0f) {
            return;
        }
        amount -= give;
        d.putFloat("pressure", d.getFloat("pressure") + give);
        ModNetworking.sendSync(p, d);
        markDirty();
        if (sw.getTime() % 20 == 0) {
            sw.spawnParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.08, pos.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.02);
        }
    }

    private void tickFeeder(ServerWorld sw, BlockPos pos) {
        if (amount <= 0f) {
            return;
        }
        // ① 优先灌给 5 格内的储气罐
        SupplyStationBlockEntity tank = findTank(sw, pos);
        if (tank != null) {
            float room = tank.kind.capacity - tank.amount;
            float give = Math.min(FEED_PER_INTERVAL, Math.min(amount, room));
            if (give > 0f) {
                amount -= give;
                tank.amount += give;
                tank.markDirty();
                markDirty();
                if (sw.getTime() % 20 == 0) {
                    sw.spawnParticles(ParticleTypes.CLOUD, tank.pos.getX() + 0.5, tank.pos.getY() + 1.08, tank.pos.getZ() + 0.5, 1, 0.15, 0.1, 0.15, 0.02);
                }
                return;
            }
        }
        // ② 没有储气罐（或已灌满）→ 直接给 6 格内的机甲锅炉供压
        ServerPlayerEntity p = findMech(sw, pos, true);
        if (p == null) {
            return;
        }
        NbtCompound d = MechData.get(p);
        float need = MechManager.maxPressure(d) - d.getFloat("pressure");
        if (need <= 0.01f) {
            return;
        }
        float give = Math.min(FEED_PER_INTERVAL, Math.min(amount, need));
        if (give <= 0f) {
            return;
        }
        amount -= give;
        d.putFloat("pressure", d.getFloat("pressure") + give);
        ModNetworking.sendSync(p, d);
        markDirty();
        if (sw.getTime() % 20 == 0) {
            sw.spawnParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.08, pos.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.02);
        }
    }

    private void tickRepair(ServerWorld sw, BlockPos pos) {
        if (amount < 1f) {
            return;
        }
        ServerPlayerEntity p = findRepairTarget(sw, pos);
        if (p == null) {
            return;
        }
        NbtCompound d = MechData.get(p);
        float dur = d.getFloat("durability");
        float max = MechManager.maxDurability(d);
        if (dur >= max) {
            return;
        }
        d.putFloat("durability", Math.min(max, dur + 1f));
        amount -= 1f;
        ModNetworking.sendSync(p, d);
        markDirty();
        sw.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 3, 0.3, 0.25, 0.3, 0.05);
        if (sw.getTime() % 40 == 0) {
            sw.playSound(null, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                    SoundEvents.ENTITY_IRON_GOLEM_REPAIR, SoundCategory.BLOCKS, 0.35f, 1.35f);
        }
    }

    // ------------------------------------------------------------------ 目标查找

    /** 6 格内最近的有效机甲（在机甲形态、耐久 > 0）；needMorePressure=true 时还要求气压未满 */
    private ServerPlayerEntity findMech(ServerWorld sw, BlockPos pos, boolean needMorePressure) {
        ServerPlayerEntity best = null;
        double bestD = Double.MAX_VALUE;
        double range = MechBalance.STATION_RANGE;
        for (ServerPlayerEntity p : sw.getPlayers()) {
            double d2 = p.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            if (d2 > range * range || d2 >= bestD) {
                continue;
            }
            NbtCompound d = MechData.get(p);
            if (!d.getBoolean("mech") || d.getFloat("durability") <= 0f) {
                continue;
            }
            if (needMorePressure && d.getFloat("pressure") >= MechManager.maxPressure(d) - 0.01f) {
                continue;
            }
            best = p;
            bestD = d2;
        }
        return best;
    }

    /** 6 格内最近的可维修目标：无论是否在机甲里，只要机体耐久未满（含 0 耐久的待修机体） */
    private ServerPlayerEntity findRepairTarget(ServerWorld sw, BlockPos pos) {
        ServerPlayerEntity best = null;
        double bestD = Double.MAX_VALUE;
        double range = MechBalance.STATION_RANGE;
        for (ServerPlayerEntity p : sw.getPlayers()) {
            double d2 = p.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            if (d2 > range * range || d2 >= bestD) {
                continue;
            }
            NbtCompound d = MechData.get(p);
            if (d.getFloat("durability") >= MechManager.maxDurability(d) - 0.01f) {
                continue;
            }
            best = p;
            bestD = d2;
        }
        return best;
    }

    /** 5 格内最近的、还没满的储气罐 */
    private SupplyStationBlockEntity findTank(ServerWorld sw, BlockPos pos) {
        SupplyStationBlockEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos bp : BlockPos.iterate(pos.add(-4, -2, -4), pos.add(4, 2, 4))) {
            if (!(sw.getBlockEntity(bp) instanceof SupplyStationBlockEntity be)) {
                continue;
            }
            if (be.kind != StationKind.PRESSURE_TANK || be.amount >= be.kind.capacity) {
                continue;
            }
            double d = bp.getSquaredDistance(pos);
            if (d < bestD) {
                bestD = d;
                best = be;
            }
        }
        return best;
    }
}