package com.brassheart.trap;

import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * v0.3 蒸汽雷方块：放地上 → 1 秒引信 → 待机（雷体闪火花）→ 敌对生物靠近 2.2 格引爆。
 * 不伤玩家与驯服宠物；若雷体在「烟雾弹」的烟里，联动增伤增范围。
 */
public class SteamMineBlock extends Block implements BlockEntityProvider {
    public SteamMineBlock(Settings settings) {
        super(settings);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new SteamMineBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient) {
            return null;
        }
        return (w, pos, st, be) -> {
            if (be instanceof SteamMineBlockEntity mine && w instanceof net.minecraft.server.world.ServerWorld sw) {
                mine.serverTick(sw, pos);
            }
        };
    }
}