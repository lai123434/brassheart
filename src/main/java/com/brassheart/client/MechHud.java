package com.brassheart.client;

import com.brassheart.mech.MechBalance;
import com.brassheart.registry.ModEffects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;

/**
 * 机甲 HUD：左上角面板
 *  v0.2：三条资源条（气压 / 温度 / 耐久）+ 状态行 + 升级标记 + 蓄力条。
 *  v0.5：顶部加「机甲型号」标题行（初代 / 蓝宝石型 / 重装型 / 完全体）+ 右上角「G 下机甲」提示；
 *        底部进度条加文字标签（蓄力 / 脉冲冷却 / 护盾）。
 *  v0.8：第三升级「高压冷凝器」徽标 + 型号后缀「· 冷凝型」；面板加一行副武器（追踪火箭 / 电磁网）
 *        + 副武器冷却条；升级徽标最多三枚并排。
 */
public final class MechHud {
    private MechHud() {
    }

    private static final int COL_BG = 0xAA0E131B;
    private static final int COL_BORDER = 0xFFC08A4E;
    private static final int COL_TEXT = 0xFFE8DCC0;
    private static final int COL_BAR_BG = 0xFF241F18;
    private static final int COL_PRESSURE = 0xFF35D6D6;
    private static final int COL_DURABILITY = 0xFFC08A4E;
    private static final int COL_TITLE = 0xFFFFD27A;
    private static final int COL_HINT = 0xFF9A9488;

    public static void render(DrawContext ctx, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.options.hudHidden) {
            return;
        }
        if (!player.hasStatusEffect(ModEffects.MECH_MODE)) {
            return;
        }
        TextRenderer tr = mc.textRenderer;
        int x = 8;
        int y = 8;
        int w = 166;
        boolean hasUp = ClientMech.flags != 0;
        boolean hasCond = ClientMech.hasCondenser();
        int h = hasUp ? (hasCond ? 102 : 90) : 78;

        ctx.fill(x - 4, y - 4, x + w + 4, y + h + 4, COL_BG);
        ctx.fill(x - 4, y - 4, x + w + 4, y - 3, COL_BORDER);
        ctx.fill(x - 4, y + h + 3, x + w + 4, y + h + 4, COL_BORDER);
        ctx.fill(x - 4, y - 3, x - 3, y + h + 3, COL_BORDER);
        ctx.fill(x + w + 3, y - 3, x + w + 4, y + h + 3, COL_BORDER);

        // v0.5 标题行：机甲型号 + 退出提示（v0.8：装了高压冷凝器追加「· 冷凝型」后缀）
        Text modelText = Text.translatable(modelKey());
        if (hasCond) {
            modelText = modelText.copy().append(Text.translatable("hud.brassheart.model.condenser_suffix"));
        }
        ctx.drawTextWithShadow(tr, modelText, x, y, COL_TITLE);
        Text hint = Text.translatable("hud.brassheart.exit_hint");
        ctx.drawTextWithShadow(tr, hint, x + w - tr.getWidth(hint), y, COL_HINT);

        int by0 = y + 12;
        bar(ctx, tr, x, by0, w, "hud.brassheart.pressure", ClientMech.pressure, ClientMech.maxPressure(), COL_PRESSURE);
        bar(ctx, tr, x, by0 + 15, w, "hud.brassheart.heat", ClientMech.heat, MechBalance.MAX_HEAT, heatColor(ClientMech.heat / MechBalance.MAX_HEAT));
        bar(ctx, tr, x, by0 + 30, w, "hud.brassheart.durability", ClientMech.durability, ClientMech.maxDurability(), COL_DURABILITY);

        // 状态行
        int sy = y + 58;
        if (ClientMech.overheated) {
            ctx.drawTextWithShadow(tr, Text.translatable("hud.brassheart.overheated"), x, sy, 0xFFFF4A3A);
        } else if (ClientMech.venting) {
            ctx.drawTextWithShadow(tr, Text.translatable("hud.brassheart.venting"), x, sy, 0xFF7FD8FF);
        } else if (ClientMech.shield) {
            int sec = Math.max(0, Math.round((1f - ClientMech.shieldFrac) * (MechBalance.SHIELD_MAX_TICKS / 20f)));
            ctx.drawTextWithShadow(tr, Text.translatable("hud.brassheart.shield").append(" " + sec + "s"), x, sy, 0xFF9FE7FF);
        } else if (ClientMech.anchored) {
            ctx.drawTextWithShadow(tr, Text.translatable("hud.brassheart.anchored"), x, sy, 0xFF8FE8E0);
        } else {
            ctx.drawTextWithShadow(tr, Text.translatable("hud.brassheart.mobile"), x, sy, 0xFFC8B894);
        }

        // 升级标记（没有升级时提示怎么升）
        int uy = y + 70;
        if (hasUp) {
            int ux = x;
            if (ClientMech.hasSapphire()) {
                ctx.drawTextWithShadow(tr, Text.translatable("hud.brassheart.up_sapphire"), ux, uy, 0xFF6FC8FF);
                ux += tr.getWidth(Text.translatable("hud.brassheart.up_sapphire")) + 8;
            }
            if (ClientMech.hasArmor()) {
                Text armorText = Text.translatable("hud.brassheart.up_armor");
                ctx.drawTextWithShadow(tr, armorText, ux, uy, 0xFFE0B060);
                ux += tr.getWidth(armorText) + 6;
            }
            if (ClientMech.hasCondenser()) {
                ctx.drawTextWithShadow(tr, Text.translatable("hud.brassheart.up_condenser"), ux, uy, 0xFF7FE8C8);
            }
        } else {
            ctx.drawTextWithShadow(tr, Text.translatable("hud.brassheart.no_upgrade"), x, uy, 0xFF7E7868);
        }

        // v0.8 副武器行：左「副武器 追踪火箭 / 电磁网」+ 右「C 发射 · X 切换」
        if (hasCond) {
            int sy2 = y + 82;
            int secColor = ClientMech.hasNet() ? 0xFF7FE8FF : 0xFFFFA45A;
            ctx.drawTextWithShadow(tr, Text.translatable(ClientMech.hasNet() ? "hud.brassheart.sec.net" : "hud.brassheart.sec.rocket"), x, sy2, secColor);
            Text secHint = Text.translatable("hud.brassheart.secondary_hint");
            ctx.drawTextWithShadow(tr, secHint, x + w - tr.getWidth(secHint), sy2, COL_HINT);
        }

        // 蓄力条 / 脉冲炮冷却 / 护盾条（v0.5 加左侧文字标签）
        int bx = x + 34;
        int bw = w - 34 - 4;
        int by = y + h - 9;
        String labelKey = null;
        int color = 0;
        float frac = 0f;
        float raw = 0f;
        if (ClientMech.charge >= 0f) {
            labelKey = "hud.brassheart.bar_charge";
            color = ClientMech.charge >= 1f ? 0xFFFFFFFF : 0xFF5CE1FF;
            frac = Math.min(1f, ClientMech.charge);
            raw = frac;
        } else if (ClientMech.pulseCd > 0f) {
            labelKey = "hud.brassheart.bar_pulse_cd";
            color = 0xFF8A6B3C;
            frac = 1f - Math.min(1f, ClientMech.pulseCd);
            raw = frac;
        } else if (ClientMech.shield) {
            labelKey = "hud.brassheart.bar_shield";
            color = 0xFF5CE1FF;
            frac = Math.max(0f, 1f - Math.min(1f, ClientMech.shieldFrac));
            raw = frac;
        } else if (ClientMech.secondaryCd > 0f) {
            labelKey = "hud.brassheart.bar_secondary_cd";
            color = ClientMech.hasNet() ? 0xFF7FE8FF : 0xFFFFA45A;
            frac = 1f - Math.min(1f, ClientMech.secondaryCd);
            raw = frac;
        }
        if (labelKey != null) {
            ctx.drawTextWithShadow(tr, Text.translatable(labelKey), x, by - 1, COL_TEXT);
            ctx.fill(bx, by, bx + bw, by + 4, COL_BAR_BG);
            int fw = Math.round(bw * Math.max(0f, Math.min(1f, raw)));
            if (fw > 0) {
                ctx.fill(bx, by, bx + fw, by + 4, color);
            }
        }
    }

    /** v0.5：根据两种升级的状态返回当前机甲型号名 */
    private static String modelKey() {
        boolean s = ClientMech.hasSapphire();
        boolean a = ClientMech.hasArmor();
        if (s && a) {
            return "hud.brassheart.model.full";
        }
        if (s) {
            return "hud.brassheart.model.sapphire";
        }
        if (a) {
            return "hud.brassheart.model.armor";
        }
        return "hud.brassheart.model.base";
    }

    private static void bar(DrawContext ctx, TextRenderer tr, int x, int y, int w, String labelKey, float value, float max, int color) {
        ctx.drawTextWithShadow(tr, Text.translatable(labelKey), x, y, COL_TEXT);
        int bx = x + 34;
        int bw = w - 34 - 48;
        ctx.fill(bx - 1, y, bx + bw + 1, y + 9, COL_BAR_BG);
        float ratio = Math.max(0f, Math.min(1f, value / max));
        int fw = Math.round(bw * ratio);
        if (fw > 0) {
            ctx.fill(bx, y + 1, bx + fw, y + 8, color);
        }
        ctx.drawTextWithShadow(tr, Math.round(value) + "/" + Math.round(max), bx + bw + 5, y, COL_TEXT);
    }

    private static int heatColor(float ratio) {
        float r = Math.max(0f, Math.min(1f, ratio));
        int r0 = 0x6F, g0 = 0xCF, b0 = 0x5A;
        int r1 = 0xFF, g1 = 0x3B, b1 = 0x2F;
        int rr = Math.round(r0 + (r1 - r0) * r);
        int gg = Math.round(g0 + (g1 - g0) * r);
        int bb = Math.round(b0 + (b1 - b0) * r);
        return 0xFF000000 | (rr << 16) | (gg << 8) | bb;
    }
}