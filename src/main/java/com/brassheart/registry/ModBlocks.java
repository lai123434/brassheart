package com.brassheart.registry;

import com.brassheart.BrassheartMod;
import com.brassheart.station.StationKind;
import com.brassheart.station.SupplyStationBlock;
import com.brassheart.station.SupplyStationBlockEntity;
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

    /** v0.7 储气罐：储 400 气压，6 格内的机甲自动抽气（燃料右键充气） */
    public static final SupplyStationBlock PRESSURE_TANK = registerStation("pressure_tank", StationKind.PRESSURE_TANK,
            AbstractBlock.Settings.create().mapColor(MapColor.ORANGE).requiresTool().strength(3.5F, 6.0F).sounds(BlockSoundGroup.METAL));

    /** v0.7 添煤器：投煤 600 燃料，自动灌给 5 格内的储气罐；没有罐子就直接给 6 格内的机甲供压 */
    public static final SupplyStationBlock COAL_FEEDER = registerStation("coal_feeder", StationKind.COAL_FEEDER,
            AbstractBlock.Settings.create().mapColor(MapColor.ORANGE).requiresTool().strength(3.5F, 6.0F).sounds(BlockSoundGroup.METAL));

    /** v0.7 维修工位：投入铜锭(+10)/黄铜锭(+15) 维修点（上限 200），每 0.5 秒给 6 格内的机甲 +1 耐久 */
    public static final SupplyStationBlock REPAIR_STATION = registerStation("repair_station", StationKind.REPAIR_STATION,
            AbstractBlock.Settings.create().mapColor(MapColor.ORANGE).requiresTool().strength(3.0F, 6.0F).sounds(BlockSoundGroup.METAL));

    /** 后勤三件套共用的方块实体类型 */
    public static final BlockEntityType<SupplyStationBlockEntity> STATION_ENTITY = Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            new Identifier(BrassheartMod.MOD_ID, "supply_station"),
            BlockEntityType.Builder.create(SupplyStationBlockEntity::new, PRESSURE_TANK, COAL_FEEDER, REPAIR_STATION).build(null));

    private static SupplyStationBlock registerStation(String name, StationKind kind, AbstractBlock.Settings settings) {
        return registerWithItem(name, new SupplyStationBlock(settings, kind));
    }

    private static <B extends Block> B registerWithItem(String name, B block) {
        Identifier id = new Identifier(BrassheartMod.MOD_ID, name);
        Registry.register(Registries.BLOCK, id, block);
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        return block;
    }

    /** 触发类加载 */
    public static void register() {
    }
}