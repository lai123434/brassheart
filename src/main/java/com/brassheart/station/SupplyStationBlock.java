package com.brassheart.station;

import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * v0.7 后勤站方块（储气罐 / 添煤器 / 维修工位共用）：
 *  - 右键投料/查看存量（actionbar 提示），比较器可读存量；
 *  - 服务器每 tick 由 {@link SupplyStationBlockEntity#serverTick} 负责补给/维修结算。
 */
public class SupplyStationBlock extends Block implements BlockEntityProvider {
    private final StationKind kind;

    public SupplyStationBlock(Settings settings, StationKind kind) {
        super(settings);
        this.kind = kind;
    }

    public StationKind kind() {
        return kind;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new SupplyStationBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient) {
            return null;
        }
        return (w, pos, st, be) -> {
            if (be instanceof SupplyStationBlockEntity station) {
                station.serverTick(w, pos);
            }
        };
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!world.isClient && world.getBlockEntity(pos) instanceof SupplyStationBlockEntity be
                && player instanceof ServerPlayerEntity sp) {
            be.onUse(sp, player.getStackInHand(hand));
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    public boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    @Override
    public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof SupplyStationBlockEntity be) {
            return be.comparatorOutput();
        }
        return 0;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable BlockView world, List<Text> tooltip, TooltipContext options) {
        tooltip.add(Text.translatable(kind.tooltipKey(1)).formatted(Formatting.GRAY));
        tooltip.add(Text.translatable(kind.tooltipKey(2)).formatted(Formatting.GOLD));
        tooltip.add(Text.translatable(kind.tooltipKey(3)).formatted(Formatting.DARK_GRAY));
    }
}