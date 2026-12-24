package com.brassheart;

import com.brassheart.mech.MechData;
import com.brassheart.mech.MechManager;
import com.brassheart.mech.ModNetworking;
import com.brassheart.registry.ModBlocks;
import com.brassheart.registry.ModEntities;
import com.brassheart.registry.ModEffects;
import com.brassheart.registry.ModItemGroups;
import com.brassheart.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.util.TypedActionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 《铜芯》Brassheart —— 模组主入口。
 * v0.1 可玩闭环：机甲核心、变形、锚定、霰弹炮、脉冲炮、泄压、过热、耐久、燃料、HUD。
 */
public class BrassheartMod implements ModInitializer {
    public static final String MOD_ID = "brassheart";
    public static final Logger LOGGER = LoggerFactory.getLogger("Brassheart");

    @Override
    public void onInitialize() {
        ModBlocks.register();
        ModEntities.register();
        ModItems.register();
        ModEffects.register();
        ModItemGroups.register();
        MechData.register();
        ModNetworking.registerServer();

        // 伤害拦截：机甲形态下玩家不掉血，改扣机甲耐久；背后受击 ×1.5
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(MechManager::onAllowDamage);

        // 主循环：气压/过热/燃料/冷却/同步 + 烟雾区 NBT 倒计时（v0.3）
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            MechManager.tickServer(server);
            com.brassheart.trap.SmokeCloudState.tickAll(server);
        });

        // 右键：维修（机甲内或潜行时用铜锭/黄铜锭）；机甲核心走物品自身 use
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (world.isClient || !(player instanceof net.minecraft.server.network.ServerPlayerEntity sp)) {
                return TypedActionResult.pass(player.getStackInHand(hand));
            }
            if (MechManager.tryRepair(sp, player.getStackInHand(hand))) {
                return TypedActionResult.success(player.getStackInHand(hand));
            }
            return TypedActionResult.pass(player.getStackInHand(hand));
        });

        // 重生后重置机甲状态
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> MechManager.onRespawn(newPlayer));

        // 进出世界：进服恢复/清理，退服自动收锚
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> MechManager.onJoin(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> MechManager.onDisconnect(handler.player));

        LOGGER.info("《铜芯》Brassheart 已加载：锅炉点火，锚钉待命。");
    }
}