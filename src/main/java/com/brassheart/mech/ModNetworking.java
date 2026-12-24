package com.brassheart.mech;

import com.brassheart.BrassheartMod;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * 网络通道：
 *  C2S "action"：1 锚定切换 / 2 泄压 / 3 下机甲 / 4 霰弹炮 / 5 脉冲蓄力开始 / 6 脉冲蓄力释放
 *                / 7 蒸汽护盾开关 / 8 液压拳
 *                / 9 副武器切换（v0.8 追踪火箭 ↔ 电磁网）/ 10 副武器发射
 *  S2C "sync"：机甲状态快照（HUD 用）
 *    v0.2 起追加：shield 护盾展开中、flags 升级位（bit0 蓝宝石导管 / bit1 加厚黄铜装甲）
 *    v0.8 追加：flags bit2 高压冷凝器；末尾追加 int secondary（0 火箭 / 1 电磁网）、float secondaryCd（当前副武器冷却 0..1）
 */
public final class ModNetworking {
    private ModNetworking() {
    }

    public static final Identifier CH_ACTION = new Identifier(BrassheartMod.MOD_ID, "action");
    public static final Identifier CH_SYNC = new Identifier(BrassheartMod.MOD_ID, "sync");

    public static final byte ACT_ANCHOR = 1;
    public static final byte ACT_VENT = 2;
    public static final byte ACT_EJECT = 3;
    public static final byte ACT_SHOOT = 4;
    public static final byte ACT_CHARGE_START = 5;
    public static final byte ACT_CHARGE_STOP = 6;
    public static final byte ACT_SHIELD = 7;
    public static final byte ACT_PUNCH = 8;
    public static final byte ACT_SECONDARY_SWITCH = 9;
    public static final byte ACT_SECONDARY_FIRE = 10;

    public static final int FLAG_SAPPHIRE = 1;
    public static final int FLAG_ARMOR = 2;
    public static final int FLAG_CONDENSER = 4;

    public static int flagsOf(NbtCompound d) {
        int f = 0;
        if (d.getBoolean("up_sapphire")) {
            f |= FLAG_SAPPHIRE;
        }
        if (d.getBoolean("up_armor")) {
            f |= FLAG_ARMOR;
        }
        if (d.getBoolean("up_condenser")) {
            f |= FLAG_CONDENSER;
        }
        return f;
    }

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(CH_ACTION, (server, player, handler, buf, responseSender) -> {
            byte action = buf.readByte();
            server.execute(() -> MechManager.handleAction(player, action));
        });
    }

    public static void sendSync(ServerPlayerEntity player, NbtCompound d) {
        if (!ServerPlayNetworking.canSend(player, CH_SYNC)) {
            return;
        }
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(d.getBoolean("mech"));
        buf.writeBoolean(d.getBoolean("anchored"));
        buf.writeBoolean(d.getBoolean("overheated"));
        buf.writeBoolean(d.getInt("vent") > 0);
        buf.writeBoolean(d.getBoolean("shield"));
        buf.writeInt(flagsOf(d));
        buf.writeFloat(d.getFloat("pressure"));
        buf.writeFloat(d.getFloat("heat"));
        buf.writeFloat(d.getFloat("durability"));
        int charging = d.getInt("charging");
        buf.writeFloat(charging < 0 ? -1f : Math.min(1f, charging / (float) MechBalance.PULSE_CHARGE_TICKS));
        buf.writeFloat(d.getInt("pulse_cd") / (float) MechBalance.PULSE_COOLDOWN);
        // v0.3：护盾已用时间比例（0..1），HUD 护盾条按真实剩余时间收缩
        buf.writeFloat(Math.max(0f, Math.min(1f, d.getInt("shield_ticks") / (float) MechBalance.SHIELD_MAX_TICKS)));
        // v0.8：副武器（0 追踪火箭 / 1 电磁网）与当前副武器冷却比例 0..1
        int sec = d.getInt("secondary");
        buf.writeInt(sec);
        int cd = sec == 1 ? d.getInt("net_cd") : d.getInt("rocket_cd");
        int cdMax = sec == 1 ? MechBalance.NET_COOLDOWN : MechBalance.ROCKET_COOLDOWN;
        buf.writeFloat(Math.max(0f, Math.min(1f, cd / (float) cdMax)));
        ServerPlayNetworking.send(player, CH_SYNC, buf);
    }
}