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
 * 蒸汽朋克机甲外甲模型 v0.5（由 tools/gen_mech_model.py 自动生成，请勿手改）。
 * 153 个 cuboid + 1024×1024 贴图图集（密度 4 texel/单位），发光细节见 mech_glow.png。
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
    public final ModelPart upArmorBody;
    public final ModelPart upArmorRightArm;
    public final ModelPart upArmorLeftArm;
    public final ModelPart upArmorRightLeg;
    public final ModelPart upArmorLeftLeg;
    public final ModelPart upSapphireBoiler;
    public final ModelPart upSapphireRightArm;
    public final ModelPart upSapphireLeftArm;
    public final ModelPart upSapphireRightLeg;
    public final ModelPart upSapphireLeftLeg;

    public MechModel(ModelPart root) {
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.boiler = root.getChild("boiler");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.upArmorBody = root.getChild("up_armor_body");
        this.upArmorRightArm = root.getChild("up_armor_right_arm");
        this.upArmorLeftArm = root.getChild("up_armor_left_arm");
        this.upArmorRightLeg = root.getChild("up_armor_right_leg");
        this.upArmorLeftLeg = root.getChild("up_armor_left_leg");
        this.upSapphireBoiler = root.getChild("up_sapphire_boiler");
        this.upSapphireRightArm = root.getChild("up_sapphire_right_arm");
        this.upSapphireLeftArm = root.getChild("up_sapphire_left_arm");
        this.upSapphireRightLeg = root.getChild("up_sapphire_right_leg");
        this.upSapphireLeftLeg = root.getChild("up_sapphire_left_leg");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        root.addChild("head", ModelPartBuilder.create()
                        .uv(43, 2).cuboid(-4.5F, -8.5F, -4.5F, 9F, 8.25F, 9F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(86, 61).cuboid(-3.75F, -9.75F, -3.75F, 7.5F, 1.25F, 7.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(219, 82).cuboid(-0.75F, -10.5F, -2.5F, 1.5F, 0.75F, 5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(158, 98).cuboid(-5F, -7F, -5.25F, 10F, 1.25F, 1.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(127, 98).cuboid(-4.5F, -5.75F, -5.25F, 1F, 2.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(132, 98).cuboid(3.5F, -5.75F, -5.25F, 1F, 2.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(182, 98).cuboid(-3.5F, -5.5F, -5F, 7F, 1.75F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(234, 91).cuboid(-2.75F, -4F, -5F, 5.5F, 3F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(68, 82).cuboid(-4.75F, -4.25F, -3.25F, 0.5F, 4F, 3F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(77, 82).cuboid(4.25F, -4.25F, -3.25F, 0.5F, 4F, 3F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(122, 91).cuboid(-5F, -7.25F, -1.25F, 0.5F, 3.25F, 1.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(127, 91).cuboid(4.5F, -7.25F, -1.25F, 0.5F, 3.25F, 1.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(200, 91).cuboid(-5.25F, -4.75F, -1F, 0.5F, 2F, 2F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(207, 91).cuboid(4.75F, -4.75F, -1F, 0.5F, 2F, 2F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(163, 82).cuboid(-2.5F, -0.5F, -2.5F, 5F, 1F, 5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(98, 82).cuboid(-3.5F, -8.25F, 4.25F, 7F, 6.25F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(61, 103).cuboid(-0.5F, -11.75F, 0.25F, 1F, 1.5F, 1F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(45, 98).cuboid(0.5F, -11F, 0F, 0.75F, 0.75F, 2.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(42, 91).cuboid(-5.25F, -6.25F, 3F, 0.5F, 3.25F, 2F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(49, 91).cuboid(4.75F, -6.25F, 3F, 0.5F, 3.25F, 2F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(0F, 0F, 0F));

        root.addChild("body", ModelPartBuilder.create()
                        .uv(2, 2).cuboid(-6F, -0.5F, -3.75F, 12F, 10.5F, 7.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(90, 49).cuboid(-6.5F, -1.25F, -4.25F, 13F, 0.75F, 8.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(135, 49).cuboid(-6.5F, 9F, -4.25F, 13F, 0.75F, 8.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(195, 61).cuboid(-5.5F, 0.25F, -5F, 11F, 6.5F, 1.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(56, 91).cuboid(-5F, 1.25F, -5.25F, 1.5F, 4.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(62, 91).cuboid(3.5F, 1.25F, -5.25F, 1.5F, 4.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(14, 91).cuboid(-3F, 1.25F, -5.5F, 6F, 4.5F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(54, 98).cuboid(-1.5F, 2F, -6F, 3F, 3F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(118, 61).cuboid(-4.75F, 10F, -3F, 9.5F, 2.5F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(19, 49).cuboid(-5.5F, 11.25F, -3.75F, 11F, 2F, 7.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(164, 103).cuboid(-2F, 11.5F, -4.25F, 4F, 1.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(151, 61).cuboid(-7.25F, 11.5F, -2.5F, 1.5F, 3F, 5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(166, 61).cuboid(5.75F, 11.5F, -2.5F, 1.5F, 3F, 5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(156, 103).cuboid(-2.5F, 9.75F, -3.5F, 0.75F, 1.75F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(160, 103).cuboid(1.75F, 9.75F, -3.5F, 0.75F, 1.75F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(239, 103).cuboid(-1.75F, 10F, -3.75F, 3.5F, 1.25F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(0F, 0F, 0F));

        root.addChild("boiler", ModelPartBuilder.create()
                        .uv(81, 2).cuboid(-5.25F, 0F, 3.5F, 10.5F, 11.5F, 5.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(132, 91).cuboid(-4F, -0.75F, 4.25F, 8F, 0.75F, 3.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(186, 72).cuboid(-5.5F, 1.5F, 3.25F, 11F, 1.5F, 5.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(72, 72).cuboid(-5.5F, 5F, 3F, 11F, 1.25F, 6.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(221, 72).cuboid(-5.5F, 9F, 3.25F, 11F, 1.5F, 5.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(29, 91).cuboid(-2.5F, 3F, 8.75F, 5F, 4.75F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(157, 91).cuboid(-2F, 3.5F, 9F, 4F, 3.75F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(137, 98).cuboid(-4.75F, 5.5F, 8.75F, 2.25F, 2.25F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(150, 103).cuboid(-4.5F, 5.75F, 9F, 1.75F, 1.75F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(107, 98).cuboid(2.75F, -1.25F, 6.25F, 1.5F, 1.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(7, 107).cuboid(3.25F, -1.75F, 6.75F, 0.5F, 0.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 82).cuboid(-1.5F, -4F, 5.75F, 3F, 4.25F, 3F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(68, 91).cuboid(-2F, -4.5F, 5.25F, 4F, 0.75F, 4F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(19, 103).cuboid(-1F, -4.75F, 6.25F, 2F, 0.5F, 2F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(86, 82).cuboid(-6.25F, 2.5F, 4F, 0.75F, 5.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(115, 98).cuboid(-6.25F, 2.5F, 2.75F, 0.75F, 1.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(92, 82).cuboid(5.5F, 2.5F, 4F, 0.75F, 5.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(121, 98).cuboid(5.5F, 2.5F, 2.75F, 0.75F, 1.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(144, 98).cuboid(-5.25F, 3.75F, 8.5F, 2F, 2F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(151, 98).cuboid(3.25F, 6.25F, 8.5F, 2F, 2F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(0F, 0F, 0F));

        root.addChild("right_arm", ModelPartBuilder.create()
                        .uv(28, 72).cuboid(-3.5F, -1F, -2.5F, 5F, 2.75F, 5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(158, 2).cuboid(-5.25F, -5F, -4.25F, 8.5F, 4.5F, 8.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(152, 37).cuboid(-5.5F, -1.25F, -4.5F, 9F, 1F, 9F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 61).cuboid(-2F, -6F, -4F, 2F, 1F, 8F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(191, 103).cuboid(-3.25F, -5.25F, -5F, 1.25F, 1.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(197, 103).cuboid(-3.25F, -5.25F, 4.25F, 1.25F, 1.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(46, 61).cuboid(-3.25F, 0.5F, -2.25F, 4.5F, 4.5F, 4.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(221, 61).cuboid(-4F, 4F, -3F, 6F, 1.75F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(70, 22).cuboid(-4.25F, 5.75F, -3.25F, 6.5F, 4.75F, 6.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(108, 72).cuboid(-4.25F, 5.75F, -3.25F, 6.5F, 1F, 6.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(86, 91).cuboid(-4.75F, 6.75F, -0.75F, 0.5F, 3.25F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(92, 37).cuboid(-4.5F, 10.25F, -3.5F, 7F, 3.25F, 7F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(75, 98).cuboid(-4.25F, 10.75F, -4F, 6.5F, 2.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(234, 82).cuboid(2.5F, 10.5F, -1.5F, 1.25F, 2.5F, 3F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(214, 91).cuboid(-3.75F, 6.25F, -3.75F, 1.25F, 3.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(219, 91).cuboid(-0.5F, 6.25F, -3.75F, 1.25F, 3.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(215, 103).cuboid(-3.25F, -2.5F, -4.75F, 4.5F, 1F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(-5F, 2F, 0F));

        root.addChild("left_arm", ModelPartBuilder.create()
                        .uv(50, 72).cuboid(-1.5F, -1F, -2.5F, 5F, 2.75F, 5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(194, 2).cuboid(-3.25F, -5F, -4.25F, 8.5F, 4.5F, 8.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(190, 37).cuboid(-3.5F, -1.25F, -4.5F, 9F, 1F, 9F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(24, 61).cuboid(0F, -6F, -4F, 2F, 1F, 8F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(203, 103).cuboid(2F, -5.25F, -5F, 1.25F, 1.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(209, 103).cuboid(2F, -5.25F, 4.25F, 1.25F, 1.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(66, 61).cuboid(-1.25F, 0.5F, -2.25F, 4.5F, 4.5F, 4.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 72).cuboid(-2F, 4F, -3F, 6F, 1.75F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(98, 22).cuboid(-2.25F, 5.75F, -3.25F, 6.5F, 4.75F, 6.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(136, 72).cuboid(-2.25F, 5.75F, -3.25F, 6.5F, 1F, 6.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(92, 91).cuboid(4.25F, 6.75F, -0.75F, 0.5F, 3.25F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(122, 37).cuboid(-2.5F, 10.25F, -3.5F, 7F, 3.25F, 7F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(91, 98).cuboid(-2.25F, 10.75F, -4F, 6.5F, 2.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(244, 82).cuboid(-3.75F, 10.5F, -1.5F, 1.25F, 2.5F, 3F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(224, 91).cuboid(2.5F, 6.25F, -3.75F, 1.25F, 3.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(229, 91).cuboid(-0.75F, 6.25F, -3.75F, 1.25F, 3.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(227, 103).cuboid(-1.25F, -2.5F, -4.75F, 4.5F, 1F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(5F, 2F, 0F));

        root.addChild("right_leg", ModelPartBuilder.create()
                        .uv(126, 22).cuboid(-2.75F, 0F, -2.75F, 5.5F, 5.5F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(16, 82).cuboid(-3F, 0F, -3F, 6F, 1F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(168, 91).cuboid(-2.75F, 4.25F, -3.5F, 5.5F, 2.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(175, 103).cuboid(-1.25F, 4.75F, -4F, 2.5F, 1.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(224, 22).cuboid(-3F, 5.25F, -3F, 6F, 4.5F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(98, 91).cuboid(-0.75F, 5.5F, -3.5F, 1.5F, 4F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(104, 91).cuboid(-3.5F, 5.75F, -0.75F, 0.5F, 3F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(249, 103).cuboid(-2.25F, 6F, -3.25F, 1F, 1F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(115, 82).cuboid(-2.75F, 9.5F, -2.75F, 5.5F, 1F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(180, 49).cuboid(-3.25F, 10.25F, -3.25F, 6.5F, 2F, 7.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(199, 98).cuboid(-3.25F, 10.5F, -4.25F, 6.5F, 1.5F, 1F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(216, 98).cuboid(-3.25F, 10.5F, 3.75F, 6.5F, 1.5F, 1F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(-1.9F, 12F, 0F));

        root.addChild("left_leg", ModelPartBuilder.create()
                        .uv(150, 22).cuboid(-2.75F, 0F, -2.75F, 5.5F, 5.5F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(42, 82).cuboid(-3F, 0F, -3F, 6F, 1F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(184, 91).cuboid(-2.75F, 4.25F, -3.5F, 5.5F, 2.5F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(183, 103).cuboid(-1.25F, 4.75F, -4F, 2.5F, 1.5F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 37).cuboid(-3F, 5.25F, -3F, 6F, 4.5F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(110, 91).cuboid(-0.75F, 5.5F, -3.5F, 1.5F, 4F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(116, 91).cuboid(3F, 5.75F, -0.75F, 0.5F, 3F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 107).cuboid(1.25F, 6F, -3.25F, 1F, 1F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(139, 82).cuboid(-2.75F, 9.5F, -2.75F, 5.5F, 1F, 5.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(209, 49).cuboid(-3.25F, 10.25F, -3.25F, 6.5F, 2F, 7.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(233, 98).cuboid(-3.25F, 10.5F, -4.25F, 6.5F, 1.5F, 1F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 103).cuboid(-3.25F, 10.5F, 3.75F, 6.5F, 1.5F, 1F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(1.9F, 12F, 0F));

        root.addChild("up_armor_body", ModelPartBuilder.create()
                        .uv(185, 82).cuboid(-6.25F, 0.25F, -5.5F, 2.75F, 5.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(194, 82).cuboid(3.5F, 0.25F, -5.5F, 2.75F, 5.25F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(174, 22).cuboid(-7.25F, -1.5F, -4.75F, 14.5F, 1F, 9.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(228, 37).cuboid(-8.25F, 11.25F, -3F, 1.5F, 4F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 49).cuboid(6.75F, 11.25F, -3F, 1.5F, 4F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(32, 98).cuboid(-2.5F, 13F, -4.25F, 5F, 2.75F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(0F, 0F, 0F));

        root.addChild("up_armor_right_arm", ModelPartBuilder.create()
                        .uv(114, 2).cuboid(-6.25F, -5.25F, -4.5F, 1.25F, 5.25F, 9F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(164, 72).cuboid(-6.75F, -4.25F, -2F, 0.75F, 3.5F, 4F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 22).cuboid(-5F, 5.75F, -4F, 8F, 4.75F, 8F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(203, 82).cuboid(-5.5F, 6.5F, -1.25F, 0.75F, 3.5F, 2.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(67, 103).cuboid(-4F, 10.5F, 3.25F, 6F, 1.5F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(-5F, 2F, 0F));

        root.addChild("up_armor_left_arm", ModelPartBuilder.create()
                        .uv(136, 2).cuboid(5F, -5.25F, -4.5F, 1.25F, 5.25F, 9F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(175, 72).cuboid(6F, -4.25F, -2F, 0.75F, 3.5F, 4F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(36, 22).cuboid(-3F, 5.75F, -4F, 8F, 4.75F, 8F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(211, 82).cuboid(4.75F, 6.5F, -1.25F, 0.75F, 3.5F, 2.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(82, 103).cuboid(-2F, 10.5F, 3.25F, 6F, 1.5F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(5F, 2F, 0F));

        root.addChild("up_armor_right_leg", ModelPartBuilder.create()
                        .uv(58, 49).cuboid(-3.75F, 0.75F, -3F, 1.25F, 3.5F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(28, 37).cuboid(-3.75F, 5.25F, -3F, 1F, 4.5F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(44, 37).cuboid(2.75F, 5.25F, -3F, 1F, 4.5F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(2, 98).cuboid(-2.75F, 4.25F, -4.25F, 5.5F, 2.5F, 1F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(97, 103).cuboid(-2.75F, 10.5F, -4.75F, 5.5F, 1.5F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(-1.9F, 12F, 0F));

        root.addChild("up_armor_left_leg", ModelPartBuilder.create()
                        .uv(74, 49).cuboid(2.5F, 0.75F, -3F, 1.25F, 3.5F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(60, 37).cuboid(2.75F, 5.25F, -3F, 1F, 4.5F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(76, 37).cuboid(-3.75F, 5.25F, -3F, 1F, 4.5F, 6F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(17, 98).cuboid(-2.75F, 4.25F, -4.25F, 5.5F, 2.5F, 1F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(111, 103).cuboid(-2.75F, 10.5F, -4.75F, 5.5F, 1.5F, 0.75F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(1.9F, 12F, 0F));

        root.addChild("up_sapphire_boiler", ModelPartBuilder.create()
                        .uv(181, 61).cuboid(-4.75F, 2F, 8.75F, 1.25F, 6.75F, 1.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(188, 61).cuboid(3.5F, 2F, 8.75F, 1.25F, 6.75F, 1.25F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(29, 103).cuboid(-4.75F, 8.75F, 8.5F, 1.25F, 0.75F, 1.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(37, 103).cuboid(3.5F, 8.75F, 8.5F, 1.25F, 0.75F, 1.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(45, 103).cuboid(-4.75F, 1.25F, 8.5F, 1.25F, 0.75F, 1.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(53, 103).cuboid(3.5F, 1.25F, 8.5F, 1.25F, 0.75F, 1.75F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(125, 103).cuboid(-1.25F, -1.75F, 4.25F, 2.5F, 1F, 1.25F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(0F, 0F, 0F));

        root.addChild("up_sapphire_right_arm", ModelPartBuilder.create()
                        .uv(2, 91).cuboid(-4F, 0.75F, -0.75F, 0.75F, 4F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(134, 103).cuboid(-2.25F, 11F, -4.25F, 2.5F, 1.75F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(-5F, 2F, 0F));

        root.addChild("up_sapphire_left_arm", ModelPartBuilder.create()
                        .uv(8, 91).cuboid(3.25F, 0.75F, -0.75F, 0.75F, 4F, 1.5F, new Dilation(0.0F), 0.25F, 0.25F)
                        .uv(142, 103).cuboid(-0.25F, 11F, -4.25F, 2.5F, 1.75F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(5F, 2F, 0F));

        root.addChild("up_sapphire_right_leg", ModelPartBuilder.create()
                        .uv(63, 98).cuboid(-0.75F, 1.25F, -3.25F, 1.5F, 2.75F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
                , ModelTransform.pivot(-1.9F, 12F, 0F));

        root.addChild("up_sapphire_left_leg", ModelPartBuilder.create()
                        .uv(69, 98).cuboid(-0.75F, 1.25F, -3.25F, 1.5F, 2.75F, 0.5F, new Dilation(0.0F), 0.25F, 0.25F)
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
        // 只画初代本体；升级部件（upArmor*/upSapphire*）由 MechFeatureRenderer 按升级状态逐件调用 render
        this.head.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.body.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.boiler.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.rightArm.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.leftArm.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.rightLeg.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.leftLeg.render(matrices, vertices, light, overlay, red, green, blue, alpha);
    }
}
