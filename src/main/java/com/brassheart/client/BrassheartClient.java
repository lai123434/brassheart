package com.brassheart.client;

import com.brassheart.mech.ModNetworking;
import com.brassheart.registry.ModEffects;
import com.brassheart.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EntityType;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

/**
 * 客户端入口：按键绑定、点击拦截、HUD、机甲渲染层、状态同步接收。
 */
public class BrassheartClient implements ClientModInitializer {
    public static final KeyBinding KEY_ANCHOR = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.brassheart.anchor", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.brassheart"));
    public static final KeyBinding KEY_PULSE = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.brassheart.pulse", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.brassheart"));
    public static final KeyBinding KEY_VENT = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.brassheart.vent", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Z, "category.brassheart"));
    public static final KeyBinding KEY_EJECT = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.brassheart.eject", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.brassheart"));
    /** v0.2 蒸汽护盾开关（默认 B：C/X 被原版“保存/读取快捷栏”占用，v0.2.1 起改用空闲键） */
    public static final KeyBinding KEY_SHIELD = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.brassheart.shield", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.brassheart"));
    /** v0.8 副武器切换（追踪火箭 ↔ 电磁网，默认 X） */
    public static final KeyBinding KEY_SECONDARY_SWITCH = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.brassheart.secondary_switch", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, "category.brassheart"));
    /** v0.8 副武器发射（默认 C，需锚定 + 高压冷凝器） */
    public static final KeyBinding KEY_SECONDARY_FIRE = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.brassheart.secondary_fire", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "category.brassheart"));

    private static boolean pulseHeld = false;
    /** v0.2.1：边沿检测状态（锚定/泄压/下机甲/护盾）。1.20.1 的 KeyBinding.onKeyPressed 对冲突键只会把事件交给字典里“赢”的那个绑定，
     *  所以不能只信 wasPressed()——这里直接用 isPressed()（每 tick 由原版按真实键盘状态刷新）自己做上升沿检测，冲突也能触发。 */
    private static final boolean[] keyDown = new boolean[6];

    @Override
    public void onInitializeClient() {
        // S2C 状态快照
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.CH_SYNC, (client, handler, buf, responseSender) -> {
            boolean mech = buf.readBoolean();
            boolean anchored = buf.readBoolean();
            boolean overheated = buf.readBoolean();
            boolean venting = buf.readBoolean();
            boolean shield = buf.readBoolean();
            int flags = buf.readInt();
            float pressure = buf.readFloat();
            float heat = buf.readFloat();
            float durability = buf.readFloat();
            float charge = buf.readFloat();
            float pulseCd = buf.readFloat();
            float shieldFrac = buf.readFloat();
            int secondary = buf.readInt();
            float secondaryCd = buf.readFloat();
            client.execute(() -> {
                ClientMech.mech = mech;
                ClientMech.anchored = anchored;
                ClientMech.overheated = overheated;
                ClientMech.venting = venting;
                ClientMech.shield = shield;
                ClientMech.flags = flags;
                ClientMech.pressure = pressure;
                ClientMech.heat = heat;
                ClientMech.durability = durability;
                ClientMech.charge = charge;
                ClientMech.pulseCd = pulseCd;
                ClientMech.shieldFrac = shieldFrac;
                ClientMech.secondary = secondary;
                ClientMech.secondaryCd = secondaryCd;
            });
        });

        ClientTickEvents.END_CLIENT_TICK.register(BrassheartClient::onTick);

        // 锚定后左键 = 蒸汽霰弹炮（拦截方块破坏与实体攻击）
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClient && player.hasStatusEffect(ModEffects.MECH_MODE) && ClientMech.anchored) {
                sendAction(ModNetworking.ACT_SHOOT);
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient && player.hasStatusEffect(ModEffects.MECH_MODE)) {
                // 锚定：左键 = 蒸汽霰弹炮；机动：左键 = 液压拳（v0.2）
                sendAction(ClientMech.anchored ? ModNetworking.ACT_SHOOT : ModNetworking.ACT_PUNCH);
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });

        HudRenderCallback.EVENT.register(MechHud::render);

        // v0.7 发条机兵渲染器
        EntityRendererRegistry.register(ModEntities.CLOCKWORK_SOLDIER, ClockworkSoldierRenderer::new);

        // 机甲渲染层：玩家模型外面套一层暗铜机甲
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (entityType == EntityType.PLAYER && entityRenderer instanceof PlayerEntityRenderer per) {
                registrationHelper.register(new MechFeatureRenderer(per));
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientMech.reset());
    }

    public static void sendAction(byte action) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(action);
        ClientPlayNetworking.send(ModNetworking.CH_ACTION, buf);
    }

    /** 上升沿 or 原版排队事件，二者任一为真即视为“按下了一次” */
    private static boolean pressed(MinecraftClient client, KeyBinding kb, int idx) {
        boolean down = client.currentScreen == null && kb.isPressed();
        boolean edge = down && !keyDown[idx];
        keyDown[idx] = down;
        boolean queued = false;
        while (kb.wasPressed()) {
            queued = true;
        }
        return edge || queued;
    }

    private static void resetKeys() {
        pulseHeld = false;
        for (int i = 0; i < keyDown.length; i++) {
            keyDown[i] = false;
        }
    }

    private static void onTick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.interactionManager == null) {
            resetKeys();
            return;
        }
        if (!player.hasStatusEffect(ModEffects.MECH_MODE)) {
            resetKeys();
            return;
        }
        if (pressed(client, KEY_ANCHOR, 0)) {
            sendAction(ModNetworking.ACT_ANCHOR);
        }
        if (pressed(client, KEY_VENT, 1)) {
            sendAction(ModNetworking.ACT_VENT);
        }
        if (pressed(client, KEY_EJECT, 2)) {
            sendAction(ModNetworking.ACT_EJECT);
        }
        if (pressed(client, KEY_SHIELD, 3)) {
            sendAction(ModNetworking.ACT_SHIELD);
        }
        if (pressed(client, KEY_SECONDARY_SWITCH, 4)) {
            sendAction(ModNetworking.ACT_SECONDARY_SWITCH);
        }
        if (pressed(client, KEY_SECONDARY_FIRE, 5)) {
            sendAction(ModNetworking.ACT_SECONDARY_FIRE);
        }
        boolean held = KEY_PULSE.isPressed() && client.currentScreen == null;
        if (held && !pulseHeld) {
            sendAction(ModNetworking.ACT_CHARGE_START);
        } else if (!held && pulseHeld) {
            sendAction(ModNetworking.ACT_CHARGE_STOP);
        }
        pulseHeld = held;

        if (!ClientMech.anchored && client.currentScreen == null) {
            tryStepUp(player);
        }
    }

    /** 机甲机动形态的“爬 1 格台阶”辅助：面前是 1 格高的坎就自动抬一脚（避免把玩家做成跳不起来） */
    private static void tryStepUp(ClientPlayerEntity player) {
        if (!player.isOnGround() || !player.horizontalCollision) {
            return;
        }
        World w = player.getWorld();
        Vec3d look = player.getRotationVec(1.0F);
        Vec3d h = new Vec3d(look.x, 0, look.z);
        if (h.lengthSquared() < 1e-4) {
            return;
        }
        h = h.normalize();
        BlockPos front = BlockPos.ofFloored(player.getX() + h.x * 0.8, player.getY() + 0.05, player.getZ() + h.z * 0.8);
        boolean solid = !w.getBlockState(front).getCollisionShape(w, front).isEmpty();
        boolean air1 = w.getBlockState(front.up()).getCollisionShape(w, front.up()).isEmpty();
        boolean air2 = w.getBlockState(front.up(2)).getCollisionShape(w, front.up(2)).isEmpty();
        if (solid && air1 && air2) {
            Vec3d v = player.getVelocity();
            player.setVelocity(v.x, 0.42, v.z);
        }
    }
}