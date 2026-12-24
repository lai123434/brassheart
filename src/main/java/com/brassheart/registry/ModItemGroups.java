package com.brassheart.registry;

import com.brassheart.BrassheartMod;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * 《铜芯》独立创造模式物品栏。
 */
public final class ModItemGroups {
    private ModItemGroups() {
    }

    public static final RegistryKey<ItemGroup> BRASSHEART_GROUP = RegistryKey.of(
            RegistryKeys.ITEM_GROUP, new Identifier(BrassheartMod.MOD_ID, "brassheart"));

    public static void register() {
        Registry.register(Registries.ITEM_GROUP, BRASSHEART_GROUP, FabricItemGroup.builder()
                .icon(() -> new ItemStack(ModItems.MECH_CORE))
                .displayName(Text.translatable("itemGroup.brassheart"))
                .entries((context, entries) -> {
                    entries.add(ModItems.MECH_CORE);
                    entries.add(ModItems.SAPPHIRE_CONDUIT);
                    entries.add(ModItems.BRASS_PLATING);
                    entries.add(ModItems.CONDENSER);
                    entries.add(ModItems.BRASS_INGOT);
                    entries.add(ModItems.GEAR);
                    entries.add(ModItems.SAPPHIRE);
                    entries.add(ModItems.DARK_COPPER_FUEL);
                    entries.add(ModBlocks.BRASS_BLOCK);
                    entries.add(ModBlocks.STEAM_MINE);
                    entries.add(ModItems.SMOKE_BOMB);
                    entries.add(ModItems.ARENA_BLUEPRINT);
                    entries.add(ModItems.BOILER_CORE);
                    entries.add(ModItems.SAPPHIRE_SHARD);
                    entries.add(ModBlocks.PRESSURE_TANK);
                    entries.add(ModBlocks.COAL_FEEDER);
                    entries.add(ModBlocks.REPAIR_STATION);
                    entries.add(ModItems.CLOCKWORK_SOLDIER_SPAWN_EGG);
                })
                .build());
    }
}