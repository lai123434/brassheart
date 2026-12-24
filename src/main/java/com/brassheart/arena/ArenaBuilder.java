package com.brassheart.arena;

import net.minecraft.block.BlockState;
import com.brassheart.registry.ModBlocks;
import net.minecraft.block.Blocks;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/**
 * 《铜芯》v0.5 黄铜决斗场生成器（由「黄铜决斗场蓝图」右键触发）。
 *
 * 以玩家脚下方块为中心生成 33×33 的机甲决斗场：
 *  - 场地：抛光黑石地面 + 黄铜外圈 + 凿纹黑石内圈 + 中央 5×5 黄铜纹章
 *  - 围墙：3 格高（外侧黄铜 / 中间凿纹黑石 / 顶部黄铜），四面正中各留 3 格宽大门
 *  - 灯塔：四角 9 格高灯柱（海晶灯）+ 每扇门两侧 6 格高灯柱
 *  - 地基：地板下方 3 层石砖，顺手把不平的地面垫平
 *  - 清场：场地上方 12 格全部清成空气，树木/地形不会挡住炮线
 */
public final class ArenaBuilder {
    private ArenaBuilder() {
    }

    public static final int RADIUS = 16;          // 33×33
    public static final int CLEAR_HEIGHT = 12;    // 清空高度
    public static final int WALL_HEIGHT = 3;

    public static boolean build(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        BlockPos c = p.getBlockPos();
        int y0 = c.getY();                       // 玩家站立格；地板铺在 y0-1，玩家仍站在地板上
        int topY = w.getTopY();

        if (y0 + CLEAR_HEIGHT + 10 > topY) {
            p.sendMessage(Text.translatable("msg.brassheart.arena_too_high"), false);
            return false;
        }
        if (y0 - 5 <= w.getBottomY()) {
            p.sendMessage(Text.translatable("msg.brassheart.arena_too_low"), false);
            return false;
        }

        BlockState brass = ModBlocks.BRASS_BLOCK.getDefaultState();
        BlockState dark = Blocks.POLISHED_BLACKSTONE.getDefaultState();
        BlockState brick = Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState();
        BlockState chisel = Blocks.CHISELED_POLISHED_BLACKSTONE.getDefaultState();
        BlockState lamp = Blocks.SEA_LANTERN.getDefaultState();
        BlockState foundation = Blocks.STONE_BRICKS.getDefaultState();
        BlockState air = Blocks.AIR.getDefaultState();

        int R = RADIUS;
        long t0 = System.nanoTime();

        for (int dx = -R; dx <= R; dx++) {
            for (int dz = -R; dz <= R; dz++) {
                int x = c.getX() + dx;
                int z = c.getZ() + dz;
                int cheb = Math.max(Math.abs(dx), Math.abs(dz));
                boolean gate = (Math.abs(dx) <= 1 && Math.abs(dz) == R) || (Math.abs(dz) <= 1 && Math.abs(dx) == R);
                boolean cornerPillar = Math.abs(dx) == R && Math.abs(dz) == R;
                boolean gatePillar = (Math.abs(dx) == 2 && Math.abs(dz) == R) || (Math.abs(dz) == 2 && Math.abs(dx) == R);

                // 1) 地基（地板下 3 层）
                for (int k = 1; k <= 3; k++) {
                    w.setBlockState(new BlockPos(x, y0 - k, z), foundation, 2);
                }

                // 2) 地板（y0-1）
                BlockState floor;
                if (cheb == R) {
                    floor = gate ? chisel : brass;
                } else if (cheb == R - 1) {
                    floor = chisel;
                } else if (cheb <= 2) {
                    floor = (dx == 0 && dz == 0) ? lamp : (cheb == 2 ? brass : brick);
                } else if ((Math.abs(dx) == 8 && dz == 0) || (Math.abs(dz) == 8 && dx == 0)) {
                    floor = lamp;                                     // 中圈四向灯位
                } else if (cheb == 8) {
                    floor = brick;                                    // 中圈环线
                } else if (Math.abs(dx) == 8 && Math.abs(dz) == 8) {
                    floor = chisel;
                } else if ((dx == 0 || dz == 0) && cheb <= 6 && cheb % 2 == 0) {
                    floor = brass;                                    // 中央黄铜十字
                } else if (Math.abs(dx) == Math.abs(dz) && cheb <= 6 && cheb % 2 == 0) {
                    floor = brick;
                } else {
                    floor = dark;
                }
                w.setBlockState(new BlockPos(x, y0 - 1, z), floor, 2);

                // 3) 清空上方 12 格
                for (int dy = 0; dy < CLEAR_HEIGHT; dy++) {
                    BlockPos bp = new BlockPos(x, y0 + dy, z);
                    if (!w.getBlockState(bp).isAir()) {
                        w.setBlockState(bp, air, 2);
                    }
                }

                // 4) 围墙 + 灯塔
                if (cheb == R) {
                    if (cornerPillar) {
                        for (int dy = 0; dy <= 6; dy++) {
                            w.setBlockState(new BlockPos(x, y0 + dy, z), brass, 2);
                        }
                        w.setBlockState(new BlockPos(x, y0 + 7, z), chisel, 2);
                        w.setBlockState(new BlockPos(x, y0 + 8, z), lamp, 2);
                    } else if (gatePillar) {
                        for (int dy = 0; dy <= 4; dy++) {
                            w.setBlockState(new BlockPos(x, y0 + dy, z), brass, 2);
                        }
                        w.setBlockState(new BlockPos(x, y0 + 5, z), lamp, 2);
                    } else if (!gate) {
                        w.setBlockState(new BlockPos(x, y0, z), brass, 2);
                        w.setBlockState(new BlockPos(x, y0 + 1, z), chisel, 2);
                        w.setBlockState(new BlockPos(x, y0 + 2, z), brass, 2);
                    }
                }
            }
        }

        // 特效 + 提示
        double cx = c.getX() + 0.5;
        double cz = c.getZ() + 0.5;
        w.spawnParticles(ParticleTypes.CLOUD, cx, y0 + 1.0, cz, 60, 6.0, 0.8, 6.0, 0.12);
        w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, cx, y0 + 1.5, cz, 40, 4.0, 0.6, 4.0, 0.2);
        w.playSound(null, cx, y0 + 1.0, cz, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 1.2F, 0.9F);
        w.playSound(null, cx, y0 + 1.0, cz, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.9F, 0.7F);
        p.sendMessage(Text.translatable("msg.brassheart.arena_built"), false);
        long ms = (System.nanoTime() - t0) / 1_000_000L;
        com.brassheart.BrassheartMod.LOGGER.info("{} 在 ({}, {}, {}) 生成了 33×33 决斗场（{} ms）",
                p.getName().getString(), c.getX(), y0, c.getZ(), ms);
        return true;
    }
}