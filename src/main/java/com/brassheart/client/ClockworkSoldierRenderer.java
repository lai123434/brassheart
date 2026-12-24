package com.brassheart.client;

import com.brassheart.entity.ClockworkSoldierEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/**
 * 发条机兵渲染器（v0.7）：128×128 贴图 + ClockworkSoldierModel。
 * v0.8：按 Variant 换贴图并缩放 —— 基础型（铜）/ 弩炮机兵（青蓝青铜 ×0.94）/ 发条队长（赤铜 ×1.3）。
 */
public class ClockworkSoldierRenderer extends MobEntityRenderer<ClockworkSoldierEntity, ClockworkSoldierModel> {
    private static final Identifier TEXTURE = new Identifier("brassheart", "textures/entity/clockwork_soldier.png");
    private static final Identifier TEXTURE_BALLISTA = new Identifier("brassheart", "textures/entity/clockwork_ballista.png");
    private static final Identifier TEXTURE_CAPTAIN = new Identifier("brassheart", "textures/entity/clockwork_captain.png");

    public ClockworkSoldierRenderer(EntityRendererFactory.Context context) {
        super(context, new ClockworkSoldierModel(ClockworkSoldierModel.getTexturedModelData().createModel()), 0.45F);
    }

    @Override
    public Identifier getTexture(ClockworkSoldierEntity entity) {
        int v = entity.getVariant();
        if (v == ClockworkSoldierEntity.VARIANT_BALLISTA) {
            return TEXTURE_BALLISTA;
        }
        if (v == ClockworkSoldierEntity.VARIANT_CAPTAIN) {
            return TEXTURE_CAPTAIN;
        }
        return TEXTURE;
    }

    @Override
    protected void scale(ClockworkSoldierEntity entity, MatrixStack matrices, float amount) {
        float s = entity.renderScale();
        matrices.scale(s, s, s);
    }
}
