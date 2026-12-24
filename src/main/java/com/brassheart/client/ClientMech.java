package com.brassheart.client;

import com.brassheart.mech.MechBalance;
import com.brassheart.mech.ModNetworking;

/**
 * 客户端机甲状态快照（由 S2C "sync" 包刷新），HUD 与输入共用。
 * v0.2：新增 shield（护盾展开中）与 flags（升级位）。
 */
public final class ClientMech {
    private ClientMech() {
    }

    public static boolean mech = false;
    public static boolean anchored = false;
    public static boolean overheated = false;
    public static boolean venting = false;
    public static boolean shield = false;
    public static int flags = 0;
    public static float pressure = 0f;
    public static float heat = 0f;
    public static float durability = 0f;
    public static float charge = -1f;   // -1 未蓄力；0..1 蓄力进度
    public static float pulseCd = 0f;   // 0..1 剩余冷却比例
    public static float shieldFrac = 0f; // v0.3：护盾已用时间比例（0..1），护盾条按真实剩余收缩
    public static int secondary = 0;     // v0.8：当前副武器（0 追踪火箭 / 1 电磁网）
    public static float secondaryCd = 0f; // v0.8：当前副武器剩余冷却比例 0..1

    public static boolean hasSapphire() {
        return (flags & ModNetworking.FLAG_SAPPHIRE) != 0;
    }

    public static boolean hasArmor() {
        return (flags & ModNetworking.FLAG_ARMOR) != 0;
    }

    public static boolean hasCondenser() {
        return (flags & ModNetworking.FLAG_CONDENSER) != 0;
    }

    public static boolean hasNet() {
        return secondary == 1;
    }

    public static float maxPressure() {
        return MechBalance.MAX_PRESSURE + (hasSapphire() ? MechBalance.UPGRADE_PRESSURE_BONUS : 0f);
    }

    public static float maxDurability() {
        return MechBalance.MAX_DURABILITY + (hasArmor() ? MechBalance.UPGRADE_DURABILITY_BONUS : 0f);
    }

    public static void reset() {
        mech = false;
        anchored = false;
        overheated = false;
        venting = false;
        shield = false;
        flags = 0;
        pressure = 0f;
        heat = 0f;
        durability = 0f;
        charge = -1f;
        pulseCd = 0f;
        shieldFrac = 0f;
        secondary = 0;
        secondaryCd = 0f;
    }
}