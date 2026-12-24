package com.brassheart.registry;

import com.brassheart.BrassheartMod;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/**
 * 状态效果：同时充当「机甲形态 / 锚定形态」的客户端同步标记（自带 HUD 图标与粒子）。
 */
public final class ModEffects {
    private ModEffects() {
    }

    /** 机甲形态：存在即表示玩家正驾驶机甲 */
    public static final StatusEffect MECH_MODE = register("mech_mode", new SimpleEffect(StatusEffectCategory.BENEFICIAL, 0x35D6D6));

    /** 锚定形态：存在即表示已下锚（炮台形态） */
    public static final StatusEffect ANCHORED = register("anchored", new SimpleEffect(StatusEffectCategory.BENEFICIAL, 0xC08A4E));

    private static StatusEffect register(String name, StatusEffect effect) {
        return Registry.register(Registries.STATUS_EFFECT, new Identifier(BrassheartMod.MOD_ID, name), effect);
    }

    public static void register() {
    }

    /** StatusEffect 构造器是 protected，用一个空子类暴露出来 */
    private static final class SimpleEffect extends StatusEffect {
        SimpleEffect(StatusEffectCategory category, int color) {
            super(category, color);
        }
    }
}