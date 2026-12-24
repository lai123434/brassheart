package com.brassheart.client;

import com.brassheart.entity.ClockworkSoldierEntity;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

/**
 * 发条机兵（v0.7）模型：由 tools/gen_mob_clockwork.py 与 clockwork_soldier.png 同源生成，请勿手改。
 * 128×128 贴图 / 1 像素 = 1/16 格；6 个部件：头、躯干（含背部锅炉+发条钥匙）、蒸汽锤右臂、左臂、双腿。
 */
public class ClockworkSoldierModel extends EntityModel<ClockworkSoldierEntity> {
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart right_arm;
    private final ModelPart left_arm;
    private final ModelPart right_leg;
    private final ModelPart left_leg;

    public ClockworkSoldierModel(ModelPart root) {
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.right_arm = root.getChild("right_arm");
        this.left_arm = root.getChild("left_arm");
        this.right_leg = root.getChild("right_leg");
        this.left_leg = root.getChild("left_leg");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        root.addChild("head", ModelPartBuilder.create()
                .uv(32, 0).cuboid(-3.5F, -7F, -3.5F, 7F, 7F, 7F)
                .uv(0, 46).cuboid(-3F, -6F, -4F, 6F, 3F, 1F)
                .uv(34, 50).cuboid(-2.5F, -5.25F, -4.25F, 2F, 1F, 1F)
                .uv(40, 50).cuboid(0.5F, -5.25F, -4.25F, 2F, 1F, 1F)
                .uv(88, 46).cuboid(-3.5F, -6.5F, -4.25F, 7F, 1F, 1F)
                .uv(42, 46).cuboid(-3F, -3F, -3.75F, 6F, 2F, 1F)
                .uv(48, 41).cuboid(-2F, -8F, -2F, 4F, 1F, 4F)
                .uv(56, 46).cuboid(-1F, -8.75F, -1F, 2F, 1F, 2F)
                .uv(100, 35).cuboid(-4.25F, -5.25F, -1.5F, 1F, 3F, 3F)
                .uv(108, 35).cuboid(3.25F, -5.25F, -1.5F, 1F, 3F, 3F)
                .uv(72, 46).cuboid(-4F, -7F, 1F, 1F, 1F, 2F)
                .uv(78, 46).cuboid(3F, -7F, 1F, 1F, 1F, 2F)
                , ModelTransform.pivot(0F, 0F, 0F));

        root.addChild("body", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-5F, -11F, -3F, 10F, 11F, 6F)
                .uv(66, 26).cuboid(-4F, -10F, -3.5F, 8F, 6F, 1F)
                .uv(26, 46).cuboid(-1.5F, -8.25F, -4F, 3F, 3F, 1F)
                .uv(14, 50).cuboid(-2F, -8.75F, -4F, 4F, 1F, 1F)
                .uv(24, 50).cuboid(-2F, -4.75F, -4F, 4F, 1F, 1F)
                .uv(82, 0).cuboid(-5.25F, -2F, -3.25F, 10F, 2F, 7F)
                .uv(64, 46).cuboid(-1.5F, -2.25F, -3.5F, 3F, 2F, 1F)
                .uv(60, 17).cuboid(-7.5F, -11.5F, -3F, 2F, 3F, 6F)
                .uv(76, 17).cuboid(5.5F, -11.5F, -3F, 2F, 3F, 6F)
                .uv(60, 0).cuboid(-4F, -10F, 3F, 8F, 8F, 3F)
                .uv(0, 41).cuboid(-4F, -7.5F, 2.75F, 8F, 1F, 4F)
                .uv(24, 41).cuboid(-4F, -4.5F, 2.75F, 8F, 1F, 4F)
                .uv(14, 46).cuboid(-2.5F, -6.5F, 6F, 5F, 3F, 1F)
                .uv(84, 26).cuboid(-1.5F, -14F, 3.5F, 3F, 4F, 3F)
                .uv(64, 41).cuboid(-2F, -15F, 3F, 4F, 1F, 4F)
                .uv(34, 46).cuboid(-1F, -4F, 6F, 2F, 2F, 2F)
                .uv(104, 46).cuboid(-3F, -5.5F, 8F, 6F, 1F, 1F)
                .uv(0, 50).cuboid(-3F, -2.5F, 8F, 6F, 1F, 1F)
                , ModelTransform.pivot(0F, 12F, 0F));

        root.addChild("right_arm", ModelPartBuilder.create()
                .uv(0, 17).cuboid(-3F, -2F, -3F, 4F, 3F, 6F)
                .uv(92, 17).cuboid(-2F, 1F, -2F, 4F, 5F, 4F)
                .uv(46, 26).cuboid(-3F, 6F, -2F, 5F, 2F, 5F)
                .uv(20, 17).cuboid(-3F, 8F, -3F, 5F, 4F, 5F)
                .uv(112, 41).cuboid(-2F, 12F, -2F, 3F, 1F, 4F)
                .uv(84, 46).cuboid(-1F, 9F, -3.5F, 1F, 2F, 1F)
                , ModelTransform.pivot(-6.5F, 1F, 0F));

        root.addChild("left_arm", ModelPartBuilder.create()
                .uv(40, 17).cuboid(-1F, -2F, -3F, 4F, 3F, 6F)
                .uv(108, 17).cuboid(-2F, 1F, -2F, 4F, 5F, 4F)
                .uv(36, 35).cuboid(-2F, 6F, -2F, 4F, 2F, 4F)
                .uv(32, 26).cuboid(-2F, 8F, -2F, 3F, 4F, 4F)
                .uv(52, 35).cuboid(-2F, 12F, -2F, 4F, 2F, 4F)
                , ModelTransform.pivot(6.5F, 1F, 0F));

        root.addChild("right_leg", ModelPartBuilder.create()
                .uv(68, 35).cuboid(-2F, -1F, -2F, 4F, 2F, 4F)
                .uv(0, 26).cuboid(-2F, 1F, -2F, 4F, 5F, 4F)
                .uv(80, 41).cuboid(-2F, 6F, -2F, 4F, 1F, 4F)
                .uv(96, 26).cuboid(-1.5F, 7F, -1.5F, 3F, 4F, 3F)
                .uv(0, 35).cuboid(-2F, 11F, -3F, 4F, 1F, 5F)
                , ModelTransform.pivot(-2.5F, 12F, 0F));

        root.addChild("left_leg", ModelPartBuilder.create()
                .uv(84, 35).cuboid(-2F, -1F, -2F, 4F, 2F, 4F)
                .uv(16, 26).cuboid(-2F, 1F, -2F, 4F, 5F, 4F)
                .uv(96, 41).cuboid(-2F, 6F, -2F, 4F, 1F, 4F)
                .uv(108, 26).cuboid(-1.5F, 7F, -1.5F, 3F, 4F, 3F)
                .uv(18, 35).cuboid(-2F, 11F, -3F, 4F, 1F, 5F)
                , ModelTransform.pivot(2.5F, 12F, 0F));
        return TexturedModelData.of(data, 128, 128);
    }

    @Override
    public void setAngles(ClockworkSoldierEntity entity, float limbAngle, float limbDistance,
                          float animationProgress, float headYaw, float headPitch) {
        this.head.yaw = headYaw * 0.017453292F;
        this.head.pitch = headPitch * 0.017453292F;
        float walk = MathHelper.cos(limbAngle * 0.6662F) * 1.15F * limbDistance;
        float walkOther = MathHelper.cos(limbAngle * 0.6662F + 3.1415927F) * 1.15F * limbDistance;
        this.right_leg.pitch = walk;
        this.left_leg.pitch = walkOther;
        this.left_arm.pitch = walk * 0.75F;
        this.left_arm.roll = 0.06F;
        // 右臂 = 蒸汽锤：平时随步伐小幅摆动，攻击时高高抡下
        this.right_arm.pitch = walkOther * 0.45F - 0.18F;
        this.right_arm.roll = -0.06F;
        float swing = this.handSwingProgress;
        if (swing > 0.0F) {
            float s = MathHelper.sin(MathHelper.sqrt(swing) * 3.1415927F * 2.0F);
            this.right_arm.pitch -= s * 1.35F;
            this.right_arm.yaw = -s * 0.25F;
            this.body.yaw = s * 0.12F;
        } else {
            this.right_arm.yaw = 0.0F;
            this.body.yaw = 0.0F;
        }
        // 走动时躯干轻微起伏（锅炉上下颠）
        this.body.pitch = Math.abs(walk) * 0.08F + 0.03F;
        this.head.pitch += Math.abs(walk) * 0.05F;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay,
                       float red, float green, float blue, float alpha) {
        this.head.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.body.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.right_arm.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.left_arm.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.right_leg.render(matrices, vertices, light, overlay, red, green, blue, alpha);
        this.left_leg.render(matrices, vertices, light, overlay, red, green, blue, alpha);
    }
}
