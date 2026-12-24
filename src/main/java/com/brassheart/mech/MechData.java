package com.brassheart.mech;

import com.brassheart.BrassheartMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * 机甲持久化数据：挂在玩家实体上的 NBT（fabric-data-attachment-api-v1），
 * 随玩家存档保存，退出重进不丢耐久/气压。
 *
 * 字段：mech 是否驾驶中 / anchored 是否锚定 / pressure 气压 / heat 温度 /
 * durability 耐久 / fuel 燃料余量 / charging 蓄力 tick（-1 未蓄力）/ shot_cd /
 * pulse_cd / vent 泄压剩余 tick / overheated 过热闩锁 / ax,ay,az 锚点坐标。
 */
public final class MechData {
    private MechData() {
    }

    public static final String NBT_INIT = "init";

    public static final AttachmentType<NbtCompound> TYPE = AttachmentRegistry.<NbtCompound>builder()
            .initializer(NbtCompound::new)
            .persistent(NbtCompound.CODEC)
            .copyOnDeath()
            .buildAndRegister(new Identifier(BrassheartMod.MOD_ID, "mech"));

    public static void register() {
        // 触发类加载，保证 AttachmentType 在玩家数据读写前已注册
    }

    public static NbtCompound get(ServerPlayerEntity player) {
        NbtCompound nbt = ((AttachmentTarget) player).getAttachedOrCreate(TYPE);
        if (!nbt.getBoolean(NBT_INIT)) {
            nbt.putBoolean(NBT_INIT, true);
            nbt.putBoolean("mech", false);
            nbt.putBoolean("anchored", false);
            nbt.putFloat("pressure", MechBalance.START_PRESSURE);
            nbt.putFloat("heat", 0f);
            nbt.putFloat("durability", MechBalance.MAX_DURABILITY);
            nbt.putFloat("fuel", 0f);
            nbt.putInt("charging", -1);
            nbt.putInt("shot_cd", 0);
            nbt.putInt("pulse_cd", 0);
            nbt.putInt("vent", 0);
            nbt.putBoolean("overheated", false);
            nbt.putDouble("ax", 0.0);
            nbt.putDouble("ay", 0.0);
            nbt.putDouble("az", 0.0);
        }
        return nbt;
    }
}