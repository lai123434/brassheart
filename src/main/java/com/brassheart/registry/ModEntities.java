package com.brassheart.registry;

import com.brassheart.BrassheartMod;
import com.brassheart.entity.ClockworkSoldierEntity;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;

/**
 * v0.7 实体注册：发条机兵 + 属性 + 自然生成（主世界怪物群，权重 10，1–2 只一组，夜间/黑暗处）。
 */
public final class ModEntities {
    private ModEntities() {
    }

    public static final EntityType<ClockworkSoldierEntity> CLOCKWORK_SOLDIER = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(BrassheartMod.MOD_ID, "clockwork_soldier"),
            EntityType.Builder.create(ClockworkSoldierEntity::new, SpawnGroup.MONSTER)
                    .setDimensions(0.8F, 1.95F)
                    .maxTrackingRange(64)
                    .build("clockwork_soldier"));

    public static void register() {
        FabricDefaultAttributeRegistry.register(CLOCKWORK_SOLDIER, ClockworkSoldierEntity.createAttributes());
        SpawnRestriction.register(CLOCKWORK_SOLDIER, SpawnRestriction.Location.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, CLOCKWORK_SOLDIER, 10, 1, 2);
        BrassheartMod.LOGGER.info("发条机兵已注册：主世界夜晚自然生成。");
    }
}