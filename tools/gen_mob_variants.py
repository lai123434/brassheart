#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""《铜芯》v0.8 发条机兵变体贴图：从 clockwork_soldier.png 换色派生两种兵种。

  clockwork_ballista.png —— 发条弩炮机兵：黄铜/铜 → 青蓝青铜（冷色），保留青色宝石
  clockwork_captain.png  —— 发条队长：黄铜/铜 → 赤铜绯红（暖红），保留青色宝石
运行：python3 tools/gen_mob_variants.py
输出：src/main/resources/assets/brassheart/textures/entity/clockwork_{ballista,captain}.png
      ../deliverables/previews/23_brassheart_v0.8_机兵变体贴图.png
"""
import os
import colorsys
import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX_DIR = os.path.join(ROOT, "src/main/resources/assets/brassheart/textures/entity")
PREVIEW_DIR = os.path.join(os.path.dirname(ROOT), "deliverables/previews")


def recolor(src, target_hue_deg, sat_mul, val_mul, hue_lo=12.0, hue_hi=62.0):
    arr = np.array(src.convert("RGBA"), dtype=np.float32)
    out = arr.copy()
    h, w = arr.shape[:2]
    for y in range(h):
        for x in range(w):
            if arr[y, x, 3] == 0:
                continue
            r, g, b = arr[y, x, 0] / 255.0, arr[y, x, 1] / 255.0, arr[y, x, 2] / 255.0
            hh, ss, vv = colorsys.rgb_to_hsv(r, g, b)
            hd = hh * 360.0
            if ss < 0.15 or hd < hue_lo or hd > hue_hi:
                continue
            t = (hd - 28.0) / 34.0  # -0.47 .. 1.0
            nh = (target_hue_deg + t * 9.0) / 360.0
            ns = min(1.0, ss * sat_mul)
            nv = min(1.0, vv * val_mul)
            nr, ng, nb = colorsys.hsv_to_rgb(nh % 1.0, ns, nv)
            out[y, x, 0] = nr * 255.0
            out[y, x, 1] = ng * 255.0
            out[y, x, 2] = nb * 255.0
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")


def main():
    src = Image.open(os.path.join(TEX_DIR, "clockwork_soldier.png")).convert("RGBA")
    ballista = recolor(src, 186.0, 0.98, 1.03)
    captain = recolor(src, 356.0, 1.12, 0.98)
    ballista.save(os.path.join(TEX_DIR, "clockwork_ballista.png"))
    captain.save(os.path.join(TEX_DIR, "clockwork_captain.png"))

    os.makedirs(PREVIEW_DIR, exist_ok=True)
    cell = 320
    label_h = 26
    sheet = Image.new("RGB", (cell * 3 + 32, cell + label_h + 24), (20, 24, 34))
    drw = ImageDraw.Draw(sheet)
    for i, (label, im) in enumerate((("SOLDIER  (v0.7)", src), ("BALLISTA  (v0.8)", ballista), ("CAPTAIN  (v0.8)", captain))):
        bg = Image.new("RGBA", im.size, (40, 46, 60, 255))
        bg.alpha_composite(im)
        big = bg.convert("RGB").resize((cell, cell), Image.NEAREST)
        x0 = 8 + i * (cell + 8)
        sheet.paste(big, (x0, 8))
        drw.text((x0 + 6, 8 + cell + 6), label, fill=(150, 210, 230))
    out = os.path.join(PREVIEW_DIR, "23_brassheart_v0.8_机兵变体贴图.png")
    sheet.save(out)
    print("[tex] clockwork_ballista.png / clockwork_captain.png saved")
    print("[preview] saved", out, sheet.size)


if __name__ == "__main__":
    main()
