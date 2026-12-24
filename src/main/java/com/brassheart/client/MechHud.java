package com.brassheart.client;

import com.brassheart.mech.MechBalance;
import com.brassheart.registry.ModEffects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;

/**
 * 机甲 HUD：左上角三条资源条（气压 / 温度 / 耐久）+ 状态行 + 升级标记 + 蓄力条。
 * v0.2：数值上限跟着升级走（气压 100/125、耐久 100/125）、护盾状态、升级标签。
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
        int h = hasUp ? 84 : 72;

        ctx.fill(x - 4, y - 4, x + w + 4, y + h + 4, COL_BG);
        ctx.fill(x - 4, y - 4, x + w + 4, y - 3, COL_BORDER);
        ctx.fill(x - 4, y + h + 3, x + w + 4, y + h + 4, COL_BORDER);
        ctx.fill(x - 4, y - 3, x - 3, y + h + 3, COL_BORDER);
        ctx.fill(x + w + 3, y - 3, x + w + 4, y + h + 3, COL_BORDER);

        bar(ctx, tr, x, y, w, "hud.brassheart.pressure", ClientMech.pressure, ClientMech.maxPressure(), COL_PRESSURE);
        bar(ctx, tr, x, y + 15, w, "hud.brassheart.heat", ClientMech.heat, MechBalance.MAX_HEAT, heatColor(ClientMech.heat / MechBalance.MAX_HEAT));
        bar(ctx, tr, x, y + 30, w, "hud.brassheart.durability", ClientMech.durability, ClientMech.maxDurability(), COL_DURABILITY);

        // 状态行
        int sy = y + 46;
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

        // 升级标记
        if (hasUp) {
            int ux = x;
            int uy = y + 58;
            if (ClientMech.hasSapphire()) {
                ctx.drawTextWithShadow(tr, Text.translatable("hud.brassheart.up_sapphire"), ux, uy, 0xFF6FC8FF);
                ux += tr.getWidth(Text.translatable("hud.brassheart.up_sapphire")) + 8;
            }
            if (ClientMech.hasArmor()) {
                ctx.drawTextWithShadow(tr, Text.translatable("hud.brassheart.up_armor"), ux, uy, 0xFFE0B060);
            }
        }

        // 蓄力条 / 脉冲炮冷却
        int bx = x + 34;
        int bw = w - 34 - 4;
        int by = y + h - 8;
        if (ClientMech.charge >= 0f) {
            ctx.fill(bx, by, bx + bw, by + 4, COL_BAR_BG);
            int fw = Math.round(bw * Math.min(1f, ClientMech.charge));
            ctx.fill(bx, by, bx + fw, by + 4, ClientMech.charge >= 1f ? 0xFFFFFFFF : 0xFF5CE1FF);
        } else if (ClientMech.pulseCd > 0f) {
            ctx.fill(bx, by, bx + bw, by + 4, COL_BAR_BG);
            int fw = Math.round(bw * (1f - Math.min(1f, ClientMech.pulseCd)));
            ctx.fill(bx, by, bx + fw, by + 4, 0xFF8A6B3C);
        } else if (ClientMech.shield) {
            // v0.3 护盾剩余时间条：按 shieldFrac（已用比例）真实收缩，12 秒走完
            ctx.fill(bx, by, bx + bw, by + 4, COL_BAR_BG);
            int fw = Math.round(bw * Math.max(0f, 1f - Math.min(1f, ClientMech.shieldFrac)));
            if (fw > 0) {
                ctx.fill(bx, by, bx + fw, by + 4, 0xFF5CE1FF);
            }
        }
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