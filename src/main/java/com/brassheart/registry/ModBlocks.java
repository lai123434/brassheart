package com.brassheart.registry;

import com.brassheart.BrassheartMod;
import com.brassheart.trap.SteamMineBlock;
import com.brassheart.trap.SteamMineBlockEntity;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

/**
 * 《铜芯》—— 方块 / 方块实体注册。
 */
public final class ModBlocks {
    private ModBlocks() {
    }

    /** 黄铜块（储存方块，9 黄铜锭合成） */
    public static final Block BRASS_BLOCK = registerWithItem("brass_block",
            new Block(AbstractBlock.Settings.create()
                    .mapColor(MapColor.ORANGE)
                    .requiresTool()
                    .strength(4.0F, 6.0F)
                    .sounds(BlockSoundGroup.METAL)));

    /** v0.3 蒸汽雷：放地上 1 秒引信，敌对生物靠近 2.2 格引爆（4 格 9 伤 + 击退；烟里 5.5 格 13 伤） */
    public static final Block STEAM_MINE = registerWithItem("steam_mine",
            new SteamMineBlock(AbstractBlock.Settings.create()
                    .mapColor(MapColor.ORANGE)
                    .strength(1.5F, 3.0F)
                    .sounds(BlockSoundGroup.METAL)
                    .luminance(state -> 4)));

    /** 蒸汽雷的方块实体类型（引信 / 武装状态） */
    public static final BlockEntityType<SteamMineBlockEntity> STEAM_MINE_ENTITY = Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            new Identifier(BrassheartMod.MOD_ID, "steam_mine"),
            BlockEntityType.Builder.create(SteamMineBlockEntity::new, STEAM_MINE).build(null));

    private static Block registerWithItem(String name, Block block) {
        Identifier id = new Identifier(BrassheartMod.MOD_ID, name);
        Registry.register(Registries.BLOCK, id, block);
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        return block;
    }

    /** 触发类加载 */
    public static void register() {
    }
}