package com.brassheart.client;

import com.brassheart.registry.ModEffects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/**
 * 玩家模型外层的机甲渲染层：只有存在 MECH_MODE 效果（服务器同步）时才绘制。
 * v0.2：
 *  - 第一人称时不再绘制自己的外甲（v0.1 胸口宝石挡住右下 1/4 屏）
 *  - 锚定（ANCHORED 效果）时切换为“下锚炮台”姿态：双腿外展、双臂微张、整体下压
 * v0.4：
 *  - 新模型（97 cuboid）+ 1024×1024 高密度贴图
 *  - 第二遍用 RenderLayer.getEyes(GLOW) 画加色发光层（眼罩 / 核心宝石 / 炉栅 / 压力表 / 烟囱余烬 / 指示灯），
 *    不受场景亮度影响，夜里也能看到青色眼睛和炉火
 */
public class MechFeatureRenderer extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    public static final Identifier TEXTURE = new Identifier("brassheart", "textures/entity/mech.png");
    public static final Identifier GLOW = new Identifier("brassheart", "textures/entity/mech_glow.png");

    private final MechModel model;

    public MechFeatureRenderer(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
        this.model = new MechModel(MechModel.getTexturedModelData().createModel());
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, AbstractClientPlayerEntity entity,
                       float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
        if (!entity.hasStatusEffect(ModEffects.MECH_MODE)) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && entity == mc.player && mc.options.getPerspective() == Perspective.FIRST_PERSON) {
            return; // 第一人称不画自己的外甲，避免遮挡视野
        }
        PlayerEntityModel<AbstractClientPlayerEntity> base = this.getContextModel();
        this.model.head.copyTransform(base.head);
        this.model.body.copyTransform(base.body);
        this.model.boiler.copyTransform(base.body);
        this.model.rightArm.copyTransform(base.rightArm);
        this.model.leftArm.copyTransform(base.leftArm);
        this.model.rightLeg.copyTransform(base.rightLeg);
        this.model.leftLeg.copyTransform(base.leftLeg);

        boolean anchored = entity.hasStatusEffect(ModEffects.ANCHORED);
        float yShift = 0f;
        if (anchored) {
            // 下锚炮台姿态：双腿外展成“八”字、双臂微张、整体下压一截
            this.model.leftLeg.roll -= 0.34F;
            this.model.rightLeg.roll += 0.34F;
            this.model.leftLeg.pitch -= 0.10F;
            this.model.rightLeg.pitch -= 0.10F;
            this.model.leftArm.roll -= 0.16F;
            this.model.rightArm.roll += 0.16F;
            this.model.leftArm.pitch -= 0.10F;
            this.model.rightArm.pitch -= 0.10F;
            yShift = -0.10F;
        }
        matrices.push();
        matrices.translate(0.0D, yShift, 0.0D);
        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        this.model.render(matrices, vc, light, OverlayTexture.DEFAULT_UV, 1.0F, 1.0F, 1.0F, 1.0F);
        // v0.4 发光层：加色混合（EYES 管线），只画 mech_glow.png 里 alpha>0 的像素
        VertexConsumer vg = vertexConsumers.getBuffer(RenderLayer.getEyes(GLOW));
        this.model.render(matrices, vg, light, OverlayTexture.DEFAULT_UV, 1.0F, 1.0F, 1.0F, 1.0F);
        matrices.pop();
    }
}