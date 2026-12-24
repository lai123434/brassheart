#!/usr/bin/env python3
"""《铜芯》v0.7 发条机兵（clockwork_soldier）：128×128 贴图 + ClockworkSoldierModel.java 同源生成。

运行：python3 tools/gen_mob_clockwork.py
输出：
  src/main/resources/assets/brassheart/textures/entity/clockwork_soldier.png
  src/main/java/com/brassheart/client/ClockworkSoldierModel.java
  ../deliverables/previews/21_brassheart_v0.7_发条机兵贴图.png
"""
import os
import math
import random
import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA_OUT = os.path.join(ROOT, "src/main/java/com/brassheart/client/ClockworkSoldierModel.java")
TEX_OUT = os.path.join(ROOT, "src/main/resources/assets/brassheart/textures/entity/clockwork_soldier.png")
PREVIEW_DIR = os.path.join(os.path.dirname(ROOT), "deliverables/previews")

TEX = 128

PAL = {
    "copper_dark": (104, 64, 42),
    "copper": (146, 92, 60),
    "copper_light": (186, 124, 78),
    "brass": (182, 116, 48),
    "brass_mid": (206, 142, 62),
    "brass_light": (236, 178, 88),
    "steel_dark": (54, 60, 74),
    "steel": (86, 98, 114),
    "steel_light": (156, 174, 192),
    "gear": (190, 124, 52),
    "glow": (70, 220, 225),
    "gem": (60, 210, 215),
    "furnace": (58, 40, 32),
}


def clamp(v):
    return max(0, min(255, int(v)))


def shade(c, d):
    return (clamp(c[0] + d), clamp(c[1] + d), clamp(c[2] + d))


# ------------------------------------------------------------------ 模型定义（单位：像素，1px = 1/16 格）
# 约定与玩家模型一致：脚底 y=24；头枢轴 (0,0,0)；躯干枢轴 (0,12,0)（腰部）
def box(part, x, y, z, w, h, d, style, decor=None):
    return dict(part=part, x=x, y=y, z=z, w=w, h=h, d=d, style=style, decor=decor)


PARTS = {
    "head": dict(pivot=(0.0, 0.0, 0.0), boxes=[
        box("head", -3.5, -7.0, -3.5, 7, 7, 7, "copper_dark"),
        box("head", -3.0, -6.0, -4.0, 6, 3, 1, "brass", "faceplate"),
        box("head", -2.5, -5.25, -4.25, 2, 1, 1, "glow"),
        box("head", 0.5, -5.25, -4.25, 2, 1, 1, "glow"),
        box("head", -3.5, -6.5, -4.25, 7, 1, 1, "brass_light"),
        box("head", -3.0, -3.0, -3.75, 6, 2, 1, "steel_dark", "grille"),
        box("head", -2.0, -8.0, -2.0, 4, 1, 4, "brass"),
        box("head", -1.0, -8.75, -1.0, 2, 1, 2, "steel_light"),
        box("head", -4.25, -5.25, -1.5, 1, 3, 3, "gear"),
        box("head", 3.25, -5.25, -1.5, 1, 3, 3, "gear"),
        box("head", -4.0, -7.0, 1.0, 1, 1, 2, "steel"),
        box("head", 3.0, -7.0, 1.0, 1, 1, 2, "steel"),
    ]),
    "body": dict(pivot=(0.0, 12.0, 0.0), boxes=[
        box("body", -5.0, -11.0, -3.0, 10, 11, 6, "copper_dark"),
        box("body", -4.0, -10.0, -3.5, 8, 6, 1, "brass", "chest"),
        box("body", -1.5, -8.25, -4.0, 3, 3, 1, "gem"),
        box("body", -2.0, -8.75, -4.0, 4, 1, 1, "brass_light"),
        box("body", -2.0, -4.75, -4.0, 4, 1, 1, "brass_light"),
        box("body", -5.25, -2.0, -3.25, 10, 2, 7, "brass_mid"),
        box("body", -1.5, -2.25, -3.5, 3, 2, 1, "brass_light"),
        box("body", -7.5, -11.5, -3.0, 2, 3, 6, "brass", "pauldron"),
        box("body", 5.5, -11.5, -3.0, 2, 3, 6, "brass", "pauldron"),
        box("body", -4.0, -10.0, 3.0, 8, 8, 3, "copper"),
        box("body", -4.0, -7.5, 2.75, 8, 1, 4, "brass"),
        box("body", -4.0, -4.5, 2.75, 8, 1, 4, "brass"),
        box("body", -2.5, -6.5, 6.0, 5, 3, 1, "furnace"),
        box("body", -1.5, -14.0, 3.5, 3, 4, 3, "steel"),
        box("body", -2.0, -15.0, 3.0, 4, 1, 4, "brass"),
        box("body", -1.0, -4.0, 6.0, 2, 2, 2, "brass"),
        box("body", -3.0, -5.5, 8.0, 6, 1, 1, "brass_light"),
        box("body", -3.0, -2.5, 8.0, 6, 1, 1, "brass_light"),
    ]),
    "right_arm": dict(pivot=(-6.5, 1.0, 0.0), boxes=[
        box("right_arm", -3.0, -2.0, -3.0, 4, 3, 6, "brass", "pauldron"),
        box("right_arm", -2.0, 1.0, -2.0, 4, 5, 4, "copper_dark"),
        box("right_arm", -3.0, 6.0, -2.0, 5, 2, 5, "gear"),
        box("right_arm", -3.0, 8.0, -3.0, 5, 4, 5, "brass_mid", "gauntlet"),
        box("right_arm", -2.0, 12.0, -2.0, 3, 1, 4, "steel_light"),
        box("right_arm", -1.0, 9.0, -3.5, 1, 2, 1, "steel_light"),
    ]),
    "left_arm": dict(pivot=(6.5, 1.0, 0.0), boxes=[
        box("left_arm", -1.0, -2.0, -3.0, 4, 3, 6, "brass", "pauldron"),
        box("left_arm", -2.0, 1.0, -2.0, 4, 5, 4, "copper_dark"),
        box("left_arm", -2.0, 6.0, -2.0, 4, 2, 4, "gear"),
        box("left_arm", -2.0, 8.0, -2.0, 3, 4, 4, "copper"),
        box("left_arm", -2.0, 12.0, -2.0, 4, 2, 4, "steel_dark"),
    ]),
    "right_leg": dict(pivot=(-2.5, 12.0, 0.0), boxes=[
        box("right_leg", -2.0, -1.0, -2.0, 4, 2, 4, "gear"),
        box("right_leg", -2.0, 1.0, -2.0, 4, 5, 4, "copper_dark"),
        box("right_leg", -2.0, 6.0, -2.0, 4, 1, 4, "brass"),
        box("right_leg", -1.5, 7.0, -1.5, 3, 4, 3, "copper"),
        box("right_leg", -2.0, 11.0, -3.0, 4, 1, 5, "steel_dark"),
    ]),
    "left_leg": dict(pivot=(2.5, 12.0, 0.0), boxes=[
        box("left_leg", -2.0, -1.0, -2.0, 4, 2, 4, "gear"),
        box("left_leg", -2.0, 1.0, -2.0, 4, 5, 4, "copper_dark"),
        box("left_leg", -2.0, 6.0, -2.0, 4, 1, 4, "brass"),
        box("left_leg", -1.5, 7.0, -1.5, 3, 4, 3, "copper"),
        box("left_leg", -2.0, 11.0, -3.0, 4, 1, 5, "steel_dark"),
    ]),
}
PART_ORDER = ["head", "body", "right_arm", "left_arm", "right_leg", "left_leg"]


# ------------------------------------------------------------------ 贴图排版（标准盒式展开）
def pack_boxes():
    boxes = []
    for p in PART_ORDER:
        boxes.extend(PARTS[p]["boxes"])
    order = sorted(range(len(boxes)), key=lambda i: (-(boxes[i]["d"] + boxes[i]["h"]), -(2 * (boxes[i]["d"] + boxes[i]["w"]))))
    x = y = 0
    shelf_h = 0
    for i in order:
        b = boxes[i]
        bw = 2 * (b["d"] + b["w"])
        bh = b["d"] + b["h"]
        if x + bw > TEX:
            x = 0
            y += shelf_h
            shelf_h = 0
        if y + bh > TEX:
            raise RuntimeError("texture overflow at box %d (%s)" % (i, b["style"]))
        b["u"], b["v"] = x, y
        x += bw
        shelf_h = max(shelf_h, bh)
    return boxes


# ------------------------------------------------------------------ 画布
class Canvas:
    def __init__(self, w):
        self.a = np.zeros((w, w, 4), dtype=np.uint8)

    def set(self, x, y, c, a=255):
        if 0 <= x < TEX and 0 <= y < TEX:
            self.a[y, x] = (clamp(c[0]), clamp(c[1]), clamp(c[2]), a)

    def get(self, x, y):
        return tuple(int(v) for v in self.a[y, x][:3])


def paint_face(cv, x0, y0, w, h, style, role, rnd, decor):
    base = PAL[style]
    if style in ("glow", "gem"):
        # 发光：中心亮 → 边缘青 → 边框暗
        for yy in range(h):
            for xx in range(w):
                dx = (xx + 0.5) / w - 0.5
                dy = (yy + 0.5) / h - 0.5
                d = math.hypot(dx, dy) * 2.0
                if d < 0.35:
                    col = (240, 255, 255)
                elif d < 0.7:
                    col = (110, 240, 240) if role in ("front", "top") else (70, 205, 210)
                else:
                    col = (26, 96, 120)
                cv.set(x0 + xx, y0 + yy, col)
        return
    if style == "furnace":
        for yy in range(h):
            for xx in range(w):
                row = yy % 3
                if xx % 5 == 2:
                    col = (34, 26, 24)  # 炉栅竖条
                elif row == 1:
                    col = (255, 196, 60) if (xx + yy) % 3 else (255, 120, 30)
                elif row == 0:
                    col = (255, 110, 24)
                else:
                    col = (96, 34, 16)
                cv.set(x0 + xx, y0 + yy, shade(col, rnd.randint(-6, 6)))
        return

    rb = 0
    if role == "top":
        rb = 30
    elif role == "bottom":
        rb = -24
    elif role == "front":
        rb = 4
    elif role == "back":
        rb = -8
    else:
        rb = -2

    for yy in range(h):
        for xx in range(w):
            # 竖向渐变 + 细噪声
            grad = int(6 - 12 * (yy / max(1, h - 1)))
            col = shade(base, rb + grad + rnd.randint(-5, 5))
            # 倒角
            if yy == 0 or xx == 0:
                col = shade(col, 16)
            elif yy == h - 1 or xx == w - 1:
                col = shade(col, -20)
            cv.set(x0 + xx, y0 + yy, col)

    # 铜板接缝（大面）
    if style.startswith("copper") and h >= 6 and role in ("side", "front", "back"):
        for yy in range(1, h - 1, 4):
            for xx in range(1, w - 1):
                cv.set(x0 + xx, y0 + yy, shade(cv.get(x0 + xx, y0 + yy), -14))
            cv.set(x0 + 1, y0 + yy, shade(cv.get(x0 + 1, y0 + yy), 18))

    # 铆钉（四角）
    if style.startswith(("brass", "copper", "steel")) and w >= 4 and h >= 4:
        for (rx, ry) in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
            cv.set(x0 + rx, y0 + ry, shade(base, 44 + rb))
            cv.set(x0 + rx + (1 if rx == 1 else -1), y0 + ry + (1 if ry == 1 else -1), shade(base, -40 + rb))

    if style == "gear":
        # 齿轮：正面画成齿圈
        cx, cy = (w - 1) / 2.0, (h - 1) / 2.0
        rmax = min(w, h) / 2.0
        for yy in range(h):
            for xx in range(w):
                dx, dy = xx - cx, yy - cy
                r = math.hypot(dx, dy)
                ang = math.atan2(dy, dx)
                if r <= rmax * 0.22:
                    col = (30, 26, 24)  # 轴孔
                elif r <= rmax * 0.42:
                    col = shade((220, 160, 70), rb + rnd.randint(-5, 5))  # 轴套
                elif r <= rmax * 0.80:
                    tooth = math.cos(ang * 8) > 0.15
                    col = shade((236, 178, 88) if tooth else (120, 74, 34), rb + rnd.randint(-4, 4))
                elif r <= rmax * 0.95 and math.cos(ang * 8) > 0.15:
                    col = shade((246, 196, 110), rb)
                else:
                    continue
                cv.set(x0 + xx, y0 + yy, col)

    if decor == "chest":
        # 胸甲板：中缝 + 上下横条
        for xx in range(1, w - 1):
            cv.set(x0 + xx, y0 + h // 2, shade(cv.get(x0 + xx, y0 + h // 2), -22))
        for xx in range(1, w - 1):
            cv.set(x0 + xx, y0 + 1, shade(cv.get(x0 + xx, y0 + 1), 22))
            cv.set(x0 + xx, y0 + h - 2, shade(cv.get(x0 + xx, y0 + h - 2), -18))
    if decor == "grille":
        for yy in range(1, h - 1):
            for xx in range(w):
                if xx % 2 == 0:
                    cv.set(x0 + xx, y0 + yy, (24, 26, 34))
                else:
                    cv.set(x0 + xx, y0 + yy, (78, 88, 104))
    if decor == "pauldron":
        for yy in range(1, h - 1):
            cv.set(x0 + 1, y0 + yy, shade(cv.get(x0 + 1, y0 + yy), 24))
            cv.set(x0 + w - 2, y0 + yy, shade(cv.get(x0 + w - 2, y0 + yy), -24))
    if decor == "gauntlet":
        for xx in range(1, w - 1):
            cv.set(x0 + xx, y0 + h - 2, (52, 56, 70))
        cv.set(x0 + w // 2, y0 + 1, (36, 40, 54))
        cv.set(x0 + w // 2, y0 + 2, (36, 40, 54))


def paint_all():
    boxes = pack_boxes()
    cv = Canvas(TEX)
    rnd = random.Random(707)
    for b in boxes:
        u, v, w, h, d = b["u"], b["v"], b["w"], b["h"], b["d"]
        style = b["style"]
        decor = b["decor"]
        faces = [
            (u + d, v, w, d, "top"),
            (u + d + w, v, w, d, "bottom"),
            (u, v + d, d, h, "side"),
            (u + d, v + d, w, h, "front"),
            (u + d + w, v + d, d, h, "side"),
            (u + d + w + d, v + d, w, h, "back"),
        ]
        for (fx, fy, fw, fh, role) in faces:
            paint_face(cv, fx, fy, fw, fh, style, role, rnd, decor)
    return cv, boxes


# ------------------------------------------------------------------ 输出 Java 模型
def fnum(v):
    if abs(v - round(v)) < 1e-6:
        return "%dF" % int(round(v))
    s = ("%.2f" % v).rstrip("0").rstrip(".")
    return s + "F"


def write_java():
    lines = []
    lines.append("package com.brassheart.client;")
    lines.append("")
    lines.append("import com.brassheart.entity.ClockworkSoldierEntity;")
    lines.append("import net.minecraft.client.model.ModelData;")
    lines.append("import net.minecraft.client.model.ModelPart;")
    lines.append("import net.minecraft.client.model.ModelPartBuilder;")
    lines.append("import net.minecraft.client.model.ModelPartData;")
    lines.append("import net.minecraft.client.model.ModelTransform;")
    lines.append("import net.minecraft.client.model.TexturedModelData;")
    lines.append("import net.minecraft.client.render.VertexConsumer;")
    lines.append("import net.minecraft.client.render.entity.model.EntityModel;")
    lines.append("import net.minecraft.client.util.math.MatrixStack;")
    lines.append("import net.minecraft.util.math.MathHelper;")
    lines.append("")
    lines.append("/**")
    lines.append(" * 发条机兵（v0.7）模型：由 tools/gen_mob_clockwork.py 与 clockwork_soldier.png 同源生成，请勿手改。")
    lines.append(" * 128×128 贴图 / 1 像素 = 1/16 格；6 个部件：头、躯干（含背部锅炉+发条钥匙）、蒸汽锤右臂、左臂、双腿。")
    lines.append(" */")
    lines.append("public class ClockworkSoldierModel extends EntityModel<ClockworkSoldierEntity> {")
    for p in PART_ORDER:
        lines.append("    private final ModelPart %s;" % p)
    lines.append("")
    lines.append("    public ClockworkSoldierModel(ModelPart root) {")
    for p in PART_ORDER:
        lines.append("        this.%s = root.getChild(\"%s\");" % (p, p))
    lines.append("    }")
    lines.append("")
    lines.append("    public static TexturedModelData getTexturedModelData() {")
    lines.append("        ModelData data = new ModelData();")
    lines.append("        ModelPartData root = data.getRoot();")
    for p in PART_ORDER:
        part = PARTS[p]
        lines.append("")
        lines.append("        root.addChild(\"%s\", ModelPartBuilder.create()" % p)
        for b in part["boxes"]:
            lines.append("                .uv(%d, %d).cuboid(%s, %s, %s, %s, %s, %s)" % (
                b["u"], b["v"], fnum(b["x"]), fnum(b["y"]), fnum(b["z"]),
                fnum(b["w"]), fnum(b["h"]), fnum(b["d"])))
        px, py, pz = part["pivot"]
        lines.append("                , ModelTransform.pivot(%s, %s, %s));" % (fnum(px), fnum(py), fnum(pz)))
    lines.append("        return TexturedModelData.of(data, %d, %d);" % (TEX, TEX))
    lines.append("    }")
    lines.append("")
    lines.append("    @Override")
    lines.append("    public void setAngles(ClockworkSoldierEntity entity, float limbAngle, float limbDistance,")
    lines.append("                          float animationProgress, float headYaw, float headPitch) {")
    lines.append("        this.head.yaw = headYaw * 0.017453292F;")
    lines.append("        this.head.pitch = headPitch * 0.017453292F;")
    lines.append("        float walk = MathHelper.cos(limbAngle * 0.6662F) * 1.15F * limbDistance;")
    lines.append("        float walkOther = MathHelper.cos(limbAngle * 0.6662F + 3.1415927F) * 1.15F * limbDistance;")
    lines.append("        this.right_leg.pitch = walk;")
    lines.append("        this.left_leg.pitch = walkOther;")
    lines.append("        this.left_arm.pitch = walk * 0.75F;")
    lines.append("        this.left_arm.roll = 0.06F;")
    lines.append("        // 右臂 = 蒸汽锤：平时随步伐小幅摆动，攻击时高高抡下")
    lines.append("        this.right_arm.pitch = walkOther * 0.45F - 0.18F;")
    lines.append("        this.right_arm.roll = -0.06F;")
    lines.append("        float swing = this.handSwingProgress;")
    lines.append("        if (swing > 0.0F) {")
    lines.append("            float s = MathHelper.sin(MathHelper.sqrt(swing) * 3.1415927F * 2.0F);")
    lines.append("            this.right_arm.pitch -= s * 1.35F;")
    lines.append("            this.right_arm.yaw = -s * 0.25F;")
    lines.append("            this.body.yaw = s * 0.12F;")
    lines.append("        } else {")
    lines.append("            this.right_arm.yaw = 0.0F;")
    lines.append("            this.body.yaw = 0.0F;")
    lines.append("        }")
    lines.append("        // 走动时躯干轻微起伏（锅炉上下颠）")
    lines.append("        this.body.pitch = Math.abs(walk) * 0.08F + 0.03F;")
    lines.append("        this.head.pitch += Math.abs(walk) * 0.05F;")
    lines.append("    }")
    lines.append("")
    lines.append("    @Override")
    lines.append("    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay,")
    lines.append("                       float red, float green, float blue, float alpha) {")
    for p in PART_ORDER:
        lines.append("        this.%s.render(matrices, vertices, light, overlay, red, green, blue, alpha);" % p)
    lines.append("    }")
    lines.append("}")
    with open(JAVA_OUT, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


def main():
    cv, boxes = paint_all()
    os.makedirs(os.path.dirname(TEX_OUT), exist_ok=True)
    Image.fromarray(cv.a, "RGBA").save(TEX_OUT)
    write_java()
    os.makedirs(PREVIEW_DIR, exist_ok=True)
    prev = Image.fromarray(cv.a, "RGBA").resize((512, 512), Image.NEAREST)
    bg = Image.new("RGBA", (512, 512), (22, 26, 34, 255))
    bg.alpha_composite(prev)
    bg.convert("RGB").save(os.path.join(PREVIEW_DIR, "21_brassheart_v0.7_发条机兵贴图.png"))
    print("boxes:", len(boxes), "texture:", TEX_OUT, "model:", JAVA_OUT)


if __name__ == "__main__":
    main()