package com.brassheart.client;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;

/**
 * 蒸汽朋克机甲外甲模型 v0.4（由 tools/gen_mech_model.py 自动生成，请勿手改）。
 * 97 个 cuboid + 1024×1024 贴图图集（密度 4 texel/单位），发光细节见 mech_glow.png。
 * 骨架枢轴与玩家原生模型一致，直接复制玩家模型的摆动角度。
 */
public class MechModel extends EntityModel<AbstractClientPlayerEntity> {
    public final ModelPart head;
    public final ModelPart body;
    public final ModelPart boiler;
    public final ModelPart rightArm;
    public final ModelPart leftArm;
    public final ModelPart rightLeg;
    public final ModelPart leftLeg;

    public MechModel(ModelPart root) {
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.boiler = root.getChild("boiler");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        root.addChild("head", ModelPartBuilder.create()
                        .uv(43, 2).cuboid(-4.5F, -8.5F, -4.5F, 9F, 8.25F, 9F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 45).cuboid(-3.75F, -9.75F, -3.75F, 7.5F, 1.25F, 7.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(120, 65).cuboid(-0.75F, -10.5F, -2.5F, 1.5F, 0.75F, 5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(144, 73).cuboid(-5F, -7F, -5.25F, 10F, 1.25F, 1.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(127, 73).cuboid(-4.5F, -5.75F, -5.25F, 1F, 2.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(132, 73).cuboid(3.5F, -5.75F, -5.25F, 1F, 2.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(168, 73).cuboid(-3.5F, -5.5F, -5F, 7F, 1.75F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(84, 73).cuboid(-2.75F, -4F, -5F, 5.5F, 3F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(151, 56).cuboid(-4.75F, -4.25F, -3.25F, 0.5F, 4F, 3F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(160, 56).cuboid(4.25F, -4.25F, -3.25F, 0.5F, 4F, 3F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(229, 65).cuboid(-5F, -7.25F, -1.25F, 0.5F, 3.25F, 1.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(234, 65).cuboid(4.5F, -7.25F, -1.25F, 0.5F, 3.25F, 1.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(70, 73).cuboid(-5.25F, -4.75F, -1F, 0.5F, 2F, 2F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(77, 73).cuboid(4.75F, -4.75F, -1F, 0.5F, 2F, 2F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(98, 65).cuboid(-2.5F, -0.5F, -2.5F, 5F, 1F, 5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(221, 56).cuboid(-3.5F, -8.25F, 4.25F, 7F, 6.25F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(0F, 0F, 0F));

        root.addChild("body", ModelPartBuilder.create()
                        .uv(2, 2).cuboid(-6F, -0.5F, -3.75F, 12F, 10.5F, 7.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 34).cuboid(-6.5F, -1.25F, -4.25F, 13F, 0.75F, 8.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(47, 34).cuboid(-6.5F, 9F, -4.25F, 13F, 0.75F, 8.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(97, 45).cuboid(-5.5F, 0.25F, -5F, 11F, 6.5F, 1.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(163, 65).cuboid(-5F, 1.25F, -5.25F, 1.5F, 4.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(169, 65).cuboid(3.5F, 1.25F, -5.25F, 1.5F, 4.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(135, 65).cuboid(-3F, 1.25F, -5.5F, 6F, 4.5F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(98, 73).cuboid(-1.5F, 2F, -6F, 3F, 3F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(34, 45).cuboid(-4.75F, 10F, -3F, 9.5F, 2.5F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(178, 22).cuboid(-5.5F, 11.25F, -3.75F, 11F, 2F, 7.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(42, 79).cuboid(-2F, 11.5F, -4.25F, 4F, 1.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(67, 45).cuboid(-7.25F, 11.5F, -2.5F, 1.5F, 3F, 5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(82, 45).cuboid(5.75F, 11.5F, -2.5F, 1.5F, 3F, 5F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(0F, 0F, 0F));

        root.addChild("boiler", ModelPartBuilder.create()
                        .uv(81, 2).cuboid(-5.25F, 0F, 3.5F, 10.5F, 11.5F, 5.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 73).cuboid(-4F, -0.75F, 4.25F, 8F, 0.75F, 3.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(203, 45).cuboid(-5.5F, 1.5F, 3.25F, 11F, 1.5F, 5.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(167, 45).cuboid(-5.5F, 5F, 3F, 11F, 1.25F, 6.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 56).cuboid(-5.5F, 9F, 3.25F, 11F, 1.5F, 5.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(150, 65).cuboid(-2.5F, 3F, 8.75F, 5F, 4.75F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(27, 73).cuboid(-2F, 3.5F, 9F, 4F, 3.75F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(137, 73).cuboid(-4.75F, 5.5F, 8.75F, 2.25F, 2.25F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(12, 79).cuboid(-4.5F, 5.75F, 9F, 1.75F, 1.75F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(107, 73).cuboid(2.75F, -1.25F, 6.25F, 1.5F, 1.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(103, 79).cuboid(3.25F, -1.75F, 6.75F, 0.5F, 0.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(85, 56).cuboid(-1.5F, -4F, 5.75F, 3F, 4.25F, 3F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(175, 65).cuboid(-2F, -4.5F, 5.25F, 4F, 0.75F, 4F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 79).cuboid(-1F, -4.75F, 6.25F, 2F, 0.5F, 2F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(169, 56).cuboid(-6.25F, 2.5F, 4F, 0.75F, 5.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(115, 73).cuboid(-6.25F, 2.5F, 2.75F, 0.75F, 1.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(175, 56).cuboid(5.5F, 2.5F, 4F, 0.75F, 5.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(121, 73).cuboid(5.5F, 2.5F, 2.75F, 0.75F, 1.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(0F, 0F, 0F));

        root.addChild("right_arm", ModelPartBuilder.create()
                        .uv(123, 45).cuboid(-3.5F, -1F, -2.5F, 5F, 2.75F, 5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(114, 2).cuboid(-5.25F, -5F, -4.25F, 8.5F, 4.5F, 8.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(54, 22).cuboid(-5.5F, -1.25F, -4.5F, 9F, 1F, 9F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(150, 34).cuboid(-2F, -6F, -4F, 2F, 1F, 8F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(69, 79).cuboid(-3.25F, -5.25F, -5F, 1.25F, 1.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(75, 79).cuboid(-3.25F, -5.25F, 4.25F, 1.25F, 1.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(194, 34).cuboid(-3.25F, 0.5F, -2.25F, 4.5F, 4.5F, 4.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(37, 56).cuboid(-3.75F, 4.25F, -2.75F, 5.5F, 1.75F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(130, 22).cuboid(-3.75F, 5.75F, -2.75F, 5.5F, 4.25F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 65).cuboid(-3.75F, 5.75F, -2.75F, 5.5F, 1F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(193, 65).cuboid(-4.25F, 6.75F, -0.75F, 0.5F, 3F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(181, 56).cuboid(-3.25F, 9.75F, -2.25F, 4.5F, 2.25F, 4.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(18, 79).cuboid(-3.25F, 10F, -2.75F, 4.5F, 1.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(-5F, 2F, 0F));

        root.addChild("left_arm", ModelPartBuilder.create()
                        .uv(145, 45).cuboid(-1.5F, -1F, -2.5F, 5F, 2.75F, 5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(150, 2).cuboid(-3.25F, -5F, -4.25F, 8.5F, 4.5F, 8.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(92, 22).cuboid(-3.5F, -1.25F, -4.5F, 9F, 1F, 9F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(172, 34).cuboid(0F, -6F, -4F, 2F, 1F, 8F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(81, 79).cuboid(2F, -5.25F, -5F, 1.25F, 1.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(87, 79).cuboid(2F, -5.25F, 4.25F, 1.25F, 1.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(214, 34).cuboid(-1.25F, 0.5F, -2.25F, 4.5F, 4.5F, 4.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(61, 56).cuboid(-1.75F, 4.25F, -2.75F, 5.5F, 1.75F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(154, 22).cuboid(-1.75F, 5.75F, -2.75F, 5.5F, 4.25F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(26, 65).cuboid(-1.75F, 5.75F, -2.75F, 5.5F, 1F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(199, 65).cuboid(3.75F, 6.75F, -0.75F, 0.5F, 3F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(201, 56).cuboid(-1.25F, 9.75F, -2.25F, 4.5F, 2.25F, 4.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(30, 79).cuboid(-1.25F, 10F, -2.75F, 4.5F, 1.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(5F, 2F, 0F));

        root.addChild("right_leg", ModelPartBuilder.create()
                        .uv(186, 2).cuboid(-2.75F, 0F, -2.75F, 5.5F, 5.5F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(99, 56).cuboid(-3F, 0F, -3F, 6F, 1F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(38, 73).cuboid(-2.75F, 4.25F, -3.5F, 5.5F, 2.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(53, 79).cuboid(-1.25F, 4.75F, -4F, 2.5F, 1.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 22).cuboid(-3F, 5.25F, -3F, 6F, 4.5F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(205, 65).cuboid(-0.75F, 5.5F, -3.5F, 1.5F, 4F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(211, 65).cuboid(-3.5F, 5.75F, -0.75F, 0.5F, 3F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(93, 79).cuboid(-2.25F, 6F, -3.25F, 1F, 1F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(50, 65).cuboid(-2.75F, 9.5F, -2.75F, 5.5F, 1F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(92, 34).cuboid(-3.25F, 10.25F, -3.25F, 6.5F, 2F, 7.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(185, 73).cuboid(-3.25F, 10.5F, -4.25F, 6.5F, 1.5F, 1F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(202, 73).cuboid(-3.25F, 10.5F, 3.75F, 6.5F, 1.5F, 1F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(-1.9F, 12F, 0F));

        root.addChild("left_leg", ModelPartBuilder.create()
                        .uv(210, 2).cuboid(-2.75F, 0F, -2.75F, 5.5F, 5.5F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(125, 56).cuboid(-3F, 0F, -3F, 6F, 1F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(54, 73).cuboid(-2.75F, 4.25F, -3.5F, 5.5F, 2.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(61, 79).cuboid(-1.25F, 4.75F, -4F, 2.5F, 1.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(28, 22).cuboid(-3F, 5.25F, -3F, 6F, 4.5F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(217, 65).cuboid(-0.75F, 5.5F, -3.5F, 1.5F, 4F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(223, 65).cuboid(3F, 5.75F, -0.75F, 0.5F, 3F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(98, 79).cuboid(1.25F, 6F, -3.25F, 1F, 1F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(74, 65).cuboid(-2.75F, 9.5F, -2.75F, 5.5F, 1F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(121, 34).cuboid(-3.25F, 10.25F, -3.25F, 6.5F, 2F, 7.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(219, 73).cuboid(-3.25F, 10.5F, -4.25F, 6.5F, 1.5F, 1F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(236, 73).cuboid(-3.25F, 10.5F, 3.75F, 6.5F, 1.5F, 1F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(1.9F, 12F, 0F));

        return TexturedModelData.of(data, 1024, 1024);
    }

    @Override
    public void setAngles(AbstractClientPlayerEntity entity, float limbAngle, float limbDistance,
                          float animationProgress, float headYaw, float headPitch) {
        // 角度由 MechFeatureRenderer 从玩家模型复制
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay,
                       float red, float green, float blue, float alpha) {
        this.head.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.body.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.boiler.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.rightArm.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.leftArm.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.rightLeg.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.leftLeg.render(matrices, vertices, light, overlay, red, green, blue, alpha);
    }
}
