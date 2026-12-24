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
 * v0.2：第一人称不画自己的外甲；锚定姿态（双腿外展、双臂微张、整体下压）。
 * v0.4：97 cuboid 新模型 + 1024² 贴图 + 加色发光层（眼罩/核心宝石/炉栅/压力表/余烬/指示灯）。
 * v0.5：升级外观可见化 —— 逐部件渲染，按 ClientMech 的升级标记条件绘制：
 *       · 加厚黄铜装甲（up_armor）  → upArmor* 部件：护颈肩圈、胸甲外板、肩甲外板/外翼、护臂外甲、腿甲、裙甲
 *       · 蓝宝石导管（up_sapphire）→ upSapphire* 部件：背部两根发光导管、锅炉顶蓝晶、上臂/大腿导管、指节晶石
 * v0.8：第三升级「高压冷凝器」—— upCondenserBoiler 部件：锅炉背后散热栅 + 冰绿豆发光冷凝槽 + 两侧冷凝回流管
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
        // v0.5 升级部件跟着对应肢体动
        this.model.upArmorBody.copyTransform(base.body);
        this.model.upArmorRightArm.copyTransform(base.rightArm);
        this.model.upArmorLeftArm.copyTransform(base.leftArm);
        this.model.upArmorRightLeg.copyTransform(base.rightLeg);
        this.model.upArmorLeftLeg.copyTransform(base.leftLeg);
        this.model.upSapphireBoiler.copyTransform(base.body);
        this.model.upSapphireRightArm.copyTransform(base.rightArm);
        this.model.upSapphireLeftArm.copyTransform(base.leftArm);
        this.model.upSapphireRightLeg.copyTransform(base.rightLeg);
        this.model.upSapphireLeftLeg.copyTransform(base.leftLeg);
        this.model.upCondenserBoiler.copyTransform(base.body);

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

        // 自己的升级状态从客户端快照读；其他玩家（多人服）只画初代本体
        boolean self = mc != null && entity == mc.player;
        boolean armor = self && ClientMech.hasArmor();
        boolean sapphire = self && ClientMech.hasSapphire();
        boolean condenser = self && ClientMech.hasCondenser();

        matrices.push();
        matrices.translate(0.0D, yShift, 0.0D);
        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        this.renderParts(matrices, vc, light, armor, sapphire, condenser);
        // v0.4 发光层：加色混合（EYES 管线），只画 mech_glow.png 里 alpha>0 的像素
        VertexConsumer vg = vertexConsumers.getBuffer(RenderLayer.getEyes(GLOW));
        this.renderParts(matrices, vg, light, armor, sapphire, condenser);
        matrices.pop();
    }

    /** v0.5：逐部件渲染（初代本体 7 件 + 按升级状态追加的 10 件） */
    private void renderParts(MatrixStack matrices, VertexConsumer vc, int light, boolean armor, boolean sapphire, boolean condenser) {
        final int overlay = OverlayTexture.DEFAULT_UV;
        this.model.head.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
        this.model.body.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
        this.model.boiler.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
        this.model.rightArm.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
        this.model.leftArm.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
        this.model.rightLeg.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
        this.model.leftLeg.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
        if (armor) {
            this.model.upArmorBody.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
            this.model.upArmorRightArm.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
            this.model.upArmorLeftArm.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
            this.model.upArmorRightLeg.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
            this.model.upArmorLeftLeg.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
        }
        if (sapphire) {
            this.model.upSapphireBoiler.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
            this.model.upSapphireRightArm.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
            this.model.upSapphireLeftArm.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
            this.model.upSapphireRightLeg.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
            this.model.upSapphireLeftLeg.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
        }
        if (condenser) {
            this.model.upCondenserBoiler.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
        }
    }
}