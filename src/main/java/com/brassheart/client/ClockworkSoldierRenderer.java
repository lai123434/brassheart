package com.brassheart.client;

import com.brassheart.entity.ClockworkSoldierEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

/**
 * v0.7 发条机兵渲染器：128×128 贴图 + ClockworkSoldierModel。
 */
public class ClockworkSoldierRenderer extends MobEntityRenderer<ClockworkSoldierEntity, ClockworkSoldierModel> {
    private static final Identifier TEXTURE = new Identifier("brassheart", "textures/entity/clockwork_soldier.png");

    public ClockworkSoldierRenderer(EntityRendererFactory.Context context) {
        super(context, new ClockworkSoldierModel(ClockworkSoldierModel.getTexturedModelData().createModel()), 0.45F);
    }

    @Override
    public Identifier getTexture(ClockworkSoldierEntity entity) {
        return TEXTURE;
    }
}