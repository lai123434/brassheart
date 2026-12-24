#!/usr/bin/env python3
"""《铜芯》Brassheart v0.1 程序化贴图生成器：物品 64x64 / 方块 32x32 / 机甲模型 128x128 / 状态图标 18x18。"""
import os
import random
import math
import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src/main/resources/assets/brassheart")
PREVIEW_DIR = os.path.join(os.path.dirname(ROOT), "deliverables/previews")

# ------------------------------------------------------------------ 调色板
OUT = (14, 16, 24)
BRASS_D = (112, 66, 28)
BRASS_M = (178, 112, 46)
BRASS_L = (232, 172, 82)
BRASS_H = (255, 226, 152)
COPPER_D = (120, 66, 40)
COPPER_M = (196, 116, 70)
COPPER_L = (240, 170, 120)
GEM_D = (12, 100, 126)
GEM_M = (46, 205, 204)
GEM_L = (150, 255, 238)
GEM_W = (240, 255, 255)
STEEL_D = (40, 48, 62)
STEEL_M = (84, 102, 120)
STEEL_L = (160, 186, 204)
DARK = (30, 32, 42)
DARK2 = (46, 50, 64)
DARK3 = (64, 70, 86)
MECH_M = (116, 86, 58)
MECH_L = (172, 134, 88)
MECH_D = (70, 48, 34)


def clamp(v):
    return max(0, min(255, int(v)))


def shade(c, d):
    return (clamp(c[0] + d), clamp(c[1] + d), clamp(c[2] + d))


class Canvas:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.a = np.zeros((h, w, 4), dtype=np.uint8)

    def inb(self, x, y):
        return 0 <= x < self.w and 0 <= y < self.h

    def set(self, x, y, c, a=255):
        if self.inb(x, y):
            self.a[y, x, 0] = clamp(c[0])
            self.a[y, x, 1] = clamp(c[1])
            self.a[y, x, 2] = clamp(c[2])
            self.a[y, x, 3] = a

    def opaque(self, x, y):
        return self.inb(x, y) and self.a[y, x, 3] > 0

    def rect(self, x0, y0, x1, y1, c):
        for y in range(max(0, y0), min(self.h, y1 + 1)):
            for x in range(max(0, x0), min(self.w, x1 + 1)):
                self.set(x, y, c)

    def polygon(self, pts, c):
        m = Image.new("L", (self.w, self.h), 0)
        ImageDraw.Draw(m).polygon(pts, fill=255)
        arr = np.array(m) > 0
        self.a[arr] = (clamp(c[0]), clamp(c[1]), clamp(c[2]), 255)

    def line(self, x0, y0, x1, y1, c):
        dx, dy = abs(x1 - x0), abs(y1 - y0)
        sx = 1 if x0 < x1 else -1
        sy = 1 if y0 < y1 else -1
        err = dx - dy
        while True:
            self.set(x0, y0, c)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 > -dy:
                err -= dy
                x0 += sx
            if e2 < dx:
                err += dx
                y0 += sy

    def outline(self, col=OUT):
        alpha = self.a[:, :, 3] > 0
        dil = np.zeros_like(alpha)
        dil[1:, :] |= alpha[:-1, :]
        dil[:-1, :] |= alpha[1:, :]
        dil[:, 1:] |= alpha[:, :-1]
        dil[:, :-1] |= alpha[:, 1:]
        mask = dil & ~alpha
        self.a[mask, 0] = col[0]
        self.a[mask, 1] = col[1]
        self.a[mask, 2] = col[2]
        self.a[mask, 3] = 255

    def save(self, path):
        os.makedirs(os.path.dirname(path), exist_ok=True)
        Image.fromarray(self.a, "RGBA").save(path)


# ------------------------------------------------------------------ 物品：机甲核心 64x64
def gen_mech_core():
    c = Canvas(64, 64)
    rnd = random.Random(101)
    cx, cy = 31.5, 32.0
    for y in range(64):
        for x in range(64):
            dx, dy = x - cx, y - cy
            ax, ay = abs(dx), abs(dy)
            s1 = max(ax, ay)
            s2 = ax + ay
            if s1 <= 25.5 and s2 <= 39:
                if s1 >= 22.5 or s2 >= 36.2:  # 黄铜外环
                    t = dx + dy
                    if s1 < 23.5 or s2 < 37.2:
                        col = (60, 40, 20)  # 内沟
                    elif t < -12:
                        col = BRASS_H
                    elif t < -2:
                        col = BRASS_L
                    elif t < 12:
                        col = BRASS_M
                    else:
                        col = BRASS_D
                    c.set(x, y, shade(col, rnd.randint(-5, 5)))
                elif s1 >= 19.5 or s2 >= 31.5:  # 暗槽
                    c.set(x, y, DARK2 if (x + y) % 2 == 0 else DARK)
                elif s1 >= 17.2 or s2 >= 28.2:  # 铜内环
                    t = dx + dy
                    col = COPPER_L if t < -6 else (COPPER_M if t < 10 else COPPER_D)
                    c.set(x, y, shade(col, rnd.randint(-4, 4)))
                elif s2 <= 15.2:
                    c.set(x, y, (10, 62, 88))
                elif s2 <= 12.6:  # 青蓝宝石菱形
                    t = dx + dy
                    if dx + dy < -5:
                        col = GEM_L
                    elif dx - dy > 5 or dx + dy > 6:
                        col = GEM_D
                    elif dx > 2 and dy < 2:
                        col = GEM_M
                    else:
                        col = GEM_M if (x + y) % 3 else GEM_L
                    c.set(x, y, col)
                else:  # 钢腔
                    t = dx + dy
                    col = STEEL_M if t < -8 else (STEEL_D if t > 4 else (52, 62, 78))
                    c.set(x, y, shade(col, rnd.randint(-4, 4)))
    # 宝石高光
    for (x, y) in [(28, 28), (29, 27), (30, 27), (27, 29)]:
        c.set(x, y, GEM_W)
    # 铆钉
    for (rx, ry) in [(31, 8), (31, 55), (8, 31), (55, 31), (16, 16), (47, 16), (16, 47), (47, 47)]:
        c.set(rx, ry, BRASS_H)
        c.set(rx + 1, ry, BRASS_L)
        c.set(rx, ry + 1, BRASS_M)
        c.set(rx + 1, ry + 1, BRASS_D)
    # 顶部小阀
    c.rect(28, 2, 35, 7, BRASS_M)
    c.rect(28, 2, 35, 2, BRASS_H)
    c.rect(28, 6, 35, 7, BRASS_D)
    c.rect(30, 3, 31, 5, DARK2)
    c.rect(33, 3, 34, 5, DARK2)
    c.outline()
    return c


# ------------------------------------------------------------------ 物品：黄铜锭 64x64
def gen_brass_ingot():
    c = Canvas(64, 64)
    top = [(7, 34), (23, 17), (57, 17), (41, 34)]
    front = [(7, 34), (41, 34), (41, 50), (7, 50)]
    right = [(41, 34), (57, 17), (57, 33), (41, 50)]
    c.polygon(right, BRASS_D)
    c.polygon(front, BRASS_M)
    c.polygon(top, BRASS_L)
    # 高光与暗边
    c.line(7, 34, 23, 17, BRASS_H)
    c.line(23, 17, 57, 17, BRASS_H)
    c.line(8, 35, 40, 35, BRASS_L)
    c.rect(8, 47, 40, 48, shade(BRASS_D, 10))
    c.line(41, 34, 57, 17, shade(BRASS_D, -20))
    # 前面刻纹
    c.line(12, 43, 28, 43, BRASS_D)
    c.line(12, 45, 24, 45, BRASS_D)
    for (x, y) in [(35, 38), (36, 37), (37, 38), (36, 39)]:
        c.set(x, y, BRASS_H)
    # 宝石铭牌
    for y in range(36, 47):
        for x in range(16, 29):
            dx, dy = x - 22.0, y - 41.0
            s = abs(dx) + abs(dy)
            if s <= 4.2:
                col = GEM_L if dx + dy < 0 else (GEM_D if dx + dy > 3 else GEM_M)
                c.set(x, y, col)
            elif s <= 5.4:
                c.set(x, y, COPPER_D)
    c.set(21, 39, GEM_W)
    c.set(22, 39, GEM_W)
    c.outline()
    return c


# ------------------------------------------------------------------ 物品：铜齿轮 64x64
def gen_gear():
    c = Canvas(64, 64)
    rnd = random.Random(7)
    cx, cy = 31.5, 31.5
    for y in range(64):
        for x in range(64):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            seg = math.pi / 4.0
            da = abs(ang - round(ang / seg) * seg)
            in_tooth = (20.5 <= r <= 28.0) and (da * r <= 5.2)
            if r <= 20.5 or in_tooth:
                t = dx + dy
                if r <= 20.5 and r >= 17.0:
                    col = COPPER_L if t < -4 else (COPPER_M if t < 10 else COPPER_D)
                elif in_tooth:
                    col = COPPER_L if t < -6 else (COPPER_M if t < 8 else COPPER_D)
                elif r >= 13.5:
                    col = BRASS_L if t < -4 else (BRASS_M if t < 8 else BRASS_D)
                elif r >= 7.6:
                    col = DARK2
                elif r >= 6.2:
                    col = (10, 62, 88)
                else:
                    col = GEM_L if (t < -2 or (dx < -1 and dy < -1)) else (GEM_D if t > 4 else GEM_M)
                c.set(x, y, shade(col, rnd.randint(-4, 4)))
    for (x, y) in [(29, 28), (30, 28), (28, 29)]:
        c.set(x, y, GEM_W)
    # 内圈铆钉
    for a in range(0, 360, 45):
        rx = int(round(cx + math.cos(math.radians(a + 22.5)) * 15.2 - 0.5))
        ry = int(round(cy + math.sin(math.radians(a + 22.5)) * 15.2 - 0.5))
        c.set(rx, ry, BRASS_H)
    c.outline()
    return c


# ------------------------------------------------------------------ 物品：蓝宝石 64x64
def gen_sapphire():
    c = Canvas(64, 64)
    outer = [(32, 4), (49, 20), (55, 37), (32, 60), (9, 37), (15, 20)]
    table = [(32, 11), (44, 22), (47, 36), (32, 51), (17, 36), (20, 22)]
    c.polygon(outer, GEM_M)
    # 左侧亮面 / 底部暗面
    c.polygon([(32, 4), (15, 20), (9, 37), (32, 37)], GEM_L)
    c.polygon([(9, 37), (32, 37), (32, 60)], GEM_D)
    c.polygon([(32, 37), (55, 37), (32, 60)], (20, 140, 168))
    c.polygon(table, (120, 245, 235))
    # 切面线
    c.line(32, 11, 32, 51, GEM_L)
    c.line(20, 22, 32, 37, GEM_L)
    c.line(44, 22, 32, 37, GEM_M)
    c.line(17, 36, 32, 37, GEM_L)
    c.line(47, 36, 32, 37, GEM_D)
    c.line(32, 51, 32, 59, (16, 130, 158))
    # 高光
    for (x, y) in [(24, 20), (25, 19), (26, 19), (27, 18), (23, 21)]:
        c.set(x, y, GEM_W)
    c.set(37, 43, GEM_L)
    c.set(38, 42, GEM_L)
    c.outline()
    return c


# ------------------------------------------------------------------ 物品：暗铜燃料块 64x64
def gen_dark_fuel():
    c = Canvas(64, 64)
    rnd = random.Random(33)
    for y in range(64):
        for x in range(64):
            ax, ay = abs(x - 31.5), abs(y - 31.5)
            inside = ax <= 23 and ay <= 21 and not (ax > 16 and ay > 14 and (ax - 16) + (ay - 14) > 11)
            if not inside:
                continue
            if y <= 17 or y >= 47:
                t = (x - 31.5) + (y - 31.5)
                col = BRASS_L if y <= 13 else (BRASS_M if t < 8 else BRASS_D)
                if y >= 50:
                    col = BRASS_D
                c.set(x, y, shade(col, rnd.randint(-5, 5)))
            else:
                v = rnd.randint(-7, 7)
                base = (38, 36, 46) if (x + y) % 4 else (30, 28, 38)
                c.set(x, y, (clamp(base[0] + v), clamp(base[1] + v), clamp(base[2] + v)))
    # 铜箍铆钉
    for rx in (13, 31, 50):
        for ry in (15, 49):
            c.set(rx, ry, BRASS_H)
            c.set(rx + 1, ry, BRASS_H)
            c.set(rx, ry + 1, BRASS_D)
            c.set(rx + 1, ry + 1, BRASS_D)
    # 发光裂纹：主裂纹 + 两条分支
    def crack(start, steps, dxdy):
        x, y = start
        dx, dy = dxdy
        pts = []
        for i in range(steps):
            pts.append((x, y))
            x += dx + rnd.choice([-1, 0, 0, 1])
            y += dy
        return pts

    main = crack((29, 19), 28, (0, 1))
    br1 = crack((29, 30), 12, (-1, 1))
    br2 = crack((31, 34), 12, (1, 1))
    for pts in (main, br1, br2):
        for (x, y) in pts:
            c.set(x, y, (255, 150, 40))
            c.set(x + 1, y, (200, 90, 24))
    for (x, y) in main[::3]:
        c.set(x, y, (255, 226, 120))
    for (x, y) in br1[::3] + br2[::3]:
        c.set(x, y, (255, 200, 90))
    # 少量火星
    for (x, y) in [(24, 24), (38, 28), (22, 39), (40, 42), (35, 22)]:
        c.set(x, y, (255, 180, 70))
    c.outline()
    return c


# ------------------------------------------------------------------ 方块：黄铜块 32x32（可平铺）
def gen_brass_block():
    c = Canvas(32, 32)
    rnd = random.Random(55)
    for y in range(32):
        for x in range(32):
            v = rnd.randint(-5, 5)
            if (x + y) % 5 == 0:
                v += 7
            if (x - y) % 7 == 0:
                v -= 6
            c.set(x, y, shade(BRASS_M, v))
    # 边框
    for i in range(32):
        for (x, y) in [(i, 0), (i, 31), (0, i), (31, i)]:
            c.set(x, y, (88, 52, 24))
        for (x, y) in [(i, 1), (i, 30), (1, i), (30, i)]:
            c.set(x, y, BRASS_D)
    for i in range(2, 30):
        c.set(i, 2, BRASS_L)
        c.set(2, i, BRASS_L)
        c.set(i, 29, (140, 84, 36))
        c.set(29, i, (140, 84, 36))
    # 四角铆钉
    for (rx, ry) in [(5, 5), (24, 5), (5, 24), (24, 24)]:
        c.set(rx, ry, BRASS_H)
        c.set(rx + 1, ry, BRASS_H)
        c.set(rx, ry + 1, BRASS_H)
        c.set(rx + 1, ry + 1, BRASS_D)
        c.set(rx - 1, ry, BRASS_D)
        c.set(rx, ry - 1, BRASS_D)
    # 中心蓝宝石铆牌
    for y in range(11, 21):
        for x in range(11, 21):
            dx, dy = x - 15.5, y - 15.5
            s = abs(dx) + abs(dy)
            if s <= 3.6:
                col = GEM_L if dx + dy < 0 else (GEM_D if dx + dy > 2.5 else GEM_M)
                c.set(x, y, col)
            elif s <= 4.6:
                c.set(x, y, COPPER_D)
            elif s <= 5.6 and (x + y) % 2 == 0:
                c.set(x, y, (120, 72, 32))
    c.set(14, 14, GEM_W)
    c.set(15, 14, GEM_W)
    return c


# ------------------------------------------------------------------ 机甲模型贴图 128x128（v0.2 重绘）
def rivet(c, x, y):
    """一颗铆钉：高光点 + 右下阴影点"""
    c.set(x, y, BRASS_H)
    c.set(x + 1, y + 1, (34, 24, 16))


def paint_box(c, u, v, w, h, d, base, light, dark, rnd, bevel=1, front=None, back=None, top=None, side=None, bottom=None):
    """按箱子 6 面 UV 铺底：竖向渐变（上亮下暗）+ 倒角 + 细噪点，再调用各面回调画细节。"""
    rects = {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + d + w + d, v + d, w, h),
    }
    for kind, (x0, y0, rw, rh) in rects.items():
        for dy in range(rh):
            for dx in range(rw):
                t = dy / max(1, rh - 1)
                f = 1.0 - t * 0.30
                if kind == "top":
                    f = 1.16 - t * 0.08
                elif kind == "bottom":
                    f = 0.56
                col = shade((base[0] * f, base[1] * f, base[2] * f), rnd.randint(-5, 5))
                if kind != "bottom":
                    if dy < bevel:
                        col = shade(col, 22)
                    elif dx < bevel:
                        col = shade(col, 12)
                    if dy >= rh - bevel or dx >= rw - bevel:
                        col = shade(col, -24)
                c.set(x0 + dx, y0 + dy, col)
        cb = {"front": front, "back": back, "top": top, "bottom": bottom}.get(kind)
        if cb is None and kind in ("right", "left"):
            cb = side
        if cb:
            cb(c, x0, y0, rw, rh)
    return rects


def gen_mech_texture():
    """v0.2 全面重绘：暗青铜/钢灰装甲 + 黄铜镶边 + 铆钉 + 面板缝 + 青蓝发光眼缝，告别“塑料橙”。"""
    c = Canvas(128, 128)
    rnd = random.Random(2024)

    IRON = (64, 68, 82)
    IRON_L = (118, 124, 140)
    IRON_D = (36, 38, 50)
    BRONZE = (88, 68, 50)
    BRONZE_L = (146, 112, 76)
    BRONZE_D = (48, 36, 28)
    STEEL_DK = (40, 44, 56)

    # ================= head 9x9x9 @ (0,0)
    def head_front(c, x0, y0, rw, rh):
        for x in range(x0 + 1, x0 + rw - 1):          # 钢质眉甲
            c.set(x, y0, IRON_L if x < x0 + 5 else IRON)
        for y in range(y0 + 1, y0 + 4):               # 深色观察槽
            for x in range(x0 + 1, x0 + rw - 1):
                c.set(x, y, (14, 18, 26))
        for ex, ey in ((x0 + 2, y0 + 2), (x0 + 5, y0 + 2)):   # 发光眼缝
            c.set(ex, ey, GEM_L)
            c.set(ex + 1, ey, GEM_W)
            c.set(ex, ey + 1, GEM_M)
            c.set(ex + 1, ey + 1, GEM_L)
            c.set(ex, ey - 1, GEM_D)
            c.set(ex + 1, ey - 1, GEM_D)
        c.set(x0 + 4, y0 + 2, BRASS_M)                # 鼻梁铜条
        c.set(x0 + 4, y0 + 3, BRASS_D)
        for x in range(x0 + 1, x0 + rw - 1):          # 黄铜颊甲
            c.set(x, y0 + 4, BRASS_M)
            c.set(x, y0 + 5, BRASS_D if (x - x0) % 2 else BRASS_M)
        rivet(c, x0 + 1, y0 + 4)
        rivet(c, x0 + 7, y0 + 4)
        for x in range(x0 + 2, x0 + rw - 2):          # 嘴部格栅
            dark = (x - x0) % 2 == 1
            c.set(x, y0 + 6, (22, 24, 32) if dark else (58, 44, 32))
            c.set(x, y0 + 7, (16, 18, 26) if dark else (42, 30, 24))
        for x in range(x0 + 1, x0 + rw - 1):          # 下巴底边
            c.set(x, y0 + 8, BRONZE_D)

    def head_side(c, x0, y0, rw, rh):
        mid = x0 + rw // 2
        for y in range(y0 + 1, y0 + rh - 1):
            c.set(mid, y, BRASS_D)
            c.set(mid - 1, y, BRASS_M if y % 3 else BRASS_L)
        rivet(c, x0 + 1, y0 + 1)
        rivet(c, x0 + rw - 2, y0 + rh - 2)

    def head_back(c, x0, y0, rw, rh):
        for y in range(y0 + 2, y0 + 7):
            for x in range(x0 + 2, x0 + rw - 2):
                c.set(x, y, (24, 26, 34) if (x + y) % 2 else (56, 42, 30))
        rivet(c, x0 + 1, y0 + 1)
        rivet(c, x0 + rw - 2, y0 + 1)

    paint_box(c, 0, 0, 9, 9, 9, BRONZE, BRONZE_L, BRONZE_D, rnd, front=head_front, side=head_side, back=head_back)
    paint_box(c, 40, 0, 3, 3, 3, BRASS_M, BRASS_L, BRASS_D, rnd)          # 头顶烟囱管

    # ================= body 14x14x9 @ (0,24)
    def body_front(c, x0, y0, rw, rh):
        for i in range(rw):                            # 黄铜外框
            c.set(x0 + i, y0, BRASS_L)
            c.set(x0 + i, y0 + rh - 1, BRASS_D)
        for i in range(1, rh - 1):
            c.set(x0, y0 + i, BRASS_M)
            c.set(x0 + rw - 1, y0 + i, BRASS_D)
        for y in range(y0 + 1, y0 + 10):               # 胸甲内板（略亮青铜）
            for x in range(x0 + 1, x0 + rw - 1):
                c.set(x, y, shade(BRONZE, 16 + (6 - (y - y0)) * 3))
        cx, cy = x0 + 7, y0 + 5                        # 胸口舷窗：圆形铜环 + 蓝宝石
        for y in range(cy - 5, cy + 6):
            for x in range(cx - 5, cx + 6):
                dx, dy = x - cx, y - cy
                d2 = dx * dx + dy * dy
                if d2 <= 9:
                    if dx + dy <= -3:
                        col = GEM_L
                    elif dx + dy <= 0:
                        col = GEM_M
                    elif dx + dy <= 3:
                        col = (30, 172, 182)
                    else:
                        col = GEM_D
                    c.set(x, y, col)
                elif d2 <= 20:
                    if dx + dy < -2:
                        col = BRASS_L
                    elif dx + dy > 3:
                        col = BRASS_D
                    else:
                        col = BRASS_M
                    c.set(x, y, col)
        c.set(cx - 1, cy - 2, GEM_W)
        c.set(cx, cy - 2, GEM_W)
        c.set(cx - 2, cy - 1, GEM_L)
        rivet(c, x0 + 2, y0 + 2)
        rivet(c, x0 + 11, y0 + 2)
        rivet(c, x0 + 2, y0 + 8)
        rivet(c, x0 + 11, y0 + 8)
        for x in range(x0 + 2, x0 + 5):                # 腹部散热格栅
            c.set(x, y0 + 10, (18, 20, 28))
            c.set(x, y0 + 11, (30, 32, 42))
        for x in range(x0 + 9, x0 + 12):
            c.set(x, y0 + 10, (18, 20, 28))
            c.set(x, y0 + 11, (30, 32, 42))
        for x in range(x0 + 1, x0 + rw - 1):          # 腰带 + 带扣
            c.set(x, y0 + 12, BRASS_M)
            c.set(x, y0 + 13, BRASS_D)
        c.set(x0 + 6, y0 + 12, BRASS_H)
        c.set(x0 + 7, y0 + 12, BRASS_H)
        c.set(x0 + 6, y0 + 13, BRASS_L)
        c.set(x0 + 7, y0 + 13, BRASS_M)

    def body_side(c, x0, y0, rw, rh):
        for y in range(y0 + 2, y0 + 10):               # 侧面竖向铜条 + 阴影
            c.set(x0 + 1, y, BRASS_D)
            c.set(x0 + 2, y, shade(BRASS_M, -24))
        for y in range(y0 + 10, y0 + rh - 1):
            c.set(x0 + 1, y, BRASS_D)
        # 腋下散热缝
        for y in range(y0 + 3, y0 + 7):
            c.set(rw - 2 + x0, y, (20, 22, 30))
        rivet(c, x0 + 2, y0 + 2)
        rivet(c, x0 + 2, y0 + 8)
        rivet(c, x0 + rw - 3, y0 + 8)

    def body_back(c, x0, y0, rw, rh):
        for i in range(rw):
            c.set(x0 + i, y0, BRASS_M)
            c.set(x0 + i, y0 + rh - 1, BRASS_D)
        for i in range(6, rh - 1):                    # 交叉背带
            c.set(x0 + i, y0 + i, BRASS_D)
            c.set(x0 + rw - 1 - i, y0 + i, BRASS_D)
        rivet(c, x0 + 2, y0 + 5)
        rivet(c, x0 + rw - 3, y0 + 5)

    paint_box(c, 0, 24, 14, 14, 9, BRONZE, BRONZE_L, BRONZE_D, rnd,
              front=body_front, back=body_back, side=body_side)

    # ================= boiler 11x12x5 @ (50,24)
    def boiler_back(c, x0, y0, rw, rh):
        for x in range(x0 + 1, x0 + rw - 1):          # 顶部黄铜箍
            c.set(x, y0, BRASS_L)
            c.set(x, y0 + 1, BRASS_M)
        for x in range(x0 + 1, x0 + rw - 1):          # 炉口暗框
            for y in range(y0 + 4, y0 + 10):
                c.set(x, y, (22, 18, 20))
        for x in range(x0 + 2, x0 + rw - 2):          # 炉栅竖条 + 橙黄炉火
            bar = (x - x0) % 3 == 0
            for y in range(y0 + 5, y0 + 9):
                if bar:
                    c.set(x, y, (40, 28, 22))
                else:
                    heat = (y - (y0 + 5)) / 3.0
                    lit = 1.0 - heat * 0.55
                    c.set(x, y, (255, int(210 * lit + 40), int(96 * lit + 10)))
        for x in range(x0 + 1, x0 + rw - 1):          # 底部铜箍
            c.set(x, y0 + 10, BRASS_M)
            c.set(x, y0 + 11, BRASS_D)
        rivet(c, x0 + 1, y0 + 3)
        rivet(c, x0 + rw - 2, y0 + 3)

    def boiler_side(c, x0, y0, rw, rh):
        for y in range(y0 + 1, y0 + rh - 1):
            c.set(x0 + rw // 2, y, (36, 26, 20))      # 侧管+阴影
            c.set(x0 + rw // 2 - 1, y, shade(COPPER_M, -10))
        for x in range(x0, x0 + rw):
            c.set(x, y0 + 1, BRASS_D)
            c.set(x, y0 + rh - 2, BRASS_M)

    paint_box(c, 50, 24, 11, 12, 5, (84, 56, 40), COPPER_L, (48, 30, 22), rnd,
              back=boiler_back, side=boiler_side)
    paint_box(c, 50, 44, 3, 3, 3, BRASS_M, BRASS_L, BRASS_D, rnd)         # 锅炉排气管

    # ================= arms 6x14x6，肩甲 8x5x8
    def arm_front(c, x0, y0, rw, rh):
        for x in range(x0 + 1, x0 + rw - 1):          # 上臂铜箍
            c.set(x, y0 + 2, BRASS_M)
            c.set(x, y0 + 3, BRASS_D)
        for y in range(y0 + 4, y0 + 9):               # 臂甲中缝
            c.set(x0 + 2, y, (36, 28, 22))
            c.set(x0 + 3, y, shade(BRONZE, 22))
        for x in range(x0 + 1, x0 + rw - 1):          # 手腕黄铜护腕
            c.set(x, y0 + 9, BRASS_L)
            c.set(x, y0 + 10, BRASS_M)
            c.set(x, y0 + 11, BRASS_D)
        for x in range(x0 + 1, x0 + rw - 1):          # 钢拳套
            c.set(x, y0 + 12, IRON)
            c.set(x, y0 + 13, STEEL_DK)
        c.set(x0 + 1, y0 + 12, IRON_L)
        c.set(x0 + 2, y0 + 12, BRASS_H)
        rivet(c, x0 + 4, y0 + 2)
        rivet(c, x0 + 1, y0 + 9)

    def arm_side(c, x0, y0, rw, rh):
        for y in range(y0 + 4, y0 + 9):
            c.set(x0 + rw - 2, y, (34, 26, 20))
        for x in range(x0, x0 + rw):
            c.set(x, y0 + 10, BRASS_M)
            c.set(x, y0 + 13, STEEL_DK)
        rivet(c, x0 + 1, y0 + 2)

    def shoulder_top(c, x0, y0, rw, rh):
        cx, cy = x0 + rw / 2 - 0.5, y0 + rh / 2 - 0.5
        for y in range(y0, y0 + rh):
            for x in range(x0, x0 + rw):
                d = math.hypot(x - cx, y - cy)
                if d <= 2.2:
                    c.set(x, y, BRASS_L)
                elif d <= 3.4:
                    c.set(x, y, shade(BRASS_M, 8))
        c.set(x0 + rw // 2 - 1, y0 + rh // 2 - 1, BRASS_H)
        c.set(x0 + rw // 2, y0 + rh // 2, BRASS_D)

    def shoulder_front(c, x0, y0, rw, rh):
        for x in range(x0 + 1, x0 + rw - 1):
            c.set(x, y0 + 1, BRASS_L if x < x0 + rw // 2 else BRASS_M)
            c.set(x, y0 + 2, BRASS_M)
            c.set(x, y0 + rh - 1, BRASS_D)
        rivet(c, x0 + 1, y0 + 2)
        rivet(c, x0 + rw - 2, y0 + 2)
        c.set(x0 + rw // 2, y0 + 1, BRASS_H)
        c.set(x0 + rw // 2, y0 + 2, GEM_M)
        c.set(x0 + rw // 2, y0 + 3, GEM_D)

    def shoulder_back(c, x0, y0, rw, rh):
        for x in range(x0 + 1, x0 + rw - 1):
            c.set(x, y0 + 1, BRASS_M)
            c.set(x, y0 + rh - 1, BRASS_D)
        rivet(c, x0 + rw // 2 - 1, y0 + 2)

    paint_box(c, 0, 50, 6, 14, 6, BRONZE, BRONZE_L, BRONZE_D, rnd, front=arm_front, side=arm_side)
    paint_box(c, 26, 50, 8, 5, 8, BRASS_M, BRASS_L, BRASS_D, rnd, front=shoulder_front, top=shoulder_top, back=shoulder_back)
    paint_box(c, 62, 50, 6, 14, 6, BRONZE, BRONZE_L, BRONZE_D, rnd, front=arm_front, side=arm_side)
    paint_box(c, 88, 50, 8, 5, 8, BRASS_M, BRASS_L, BRASS_D, rnd, front=shoulder_front, top=shoulder_top, back=shoulder_back)

    # ================= legs 6x14x6
    def leg_front(c, x0, y0, rw, rh):
        for x in range(x0 + 1, x0 + rw - 1):          # 膝甲（黄铜）
            c.set(x, y0 + 3, BRASS_L)
            c.set(x, y0 + 4, BRASS_M)
            c.set(x, y0 + 5, BRASS_D)
        for y in range(y0 + 6, y0 + 11):              # 胫甲中缝
            c.set(x0 + 3, y, (34, 28, 24))
            c.set(x0 + 2, y, shade(IRON_L, -14))
        for x in range(x0 + 1, x0 + rw - 1):          # 钢靴 + 靴底
            c.set(x, y0 + 12, IRON)
            c.set(x, y0 + 13, STEEL_DK)
        c.set(x0 + 1, y0 + 8, GEM_M)                  # 小腿指示灯
        c.set(x0 + 1, y0 + 9, GEM_D)
        rivet(c, x0 + 4, y0 + 3)
        c.set(x0 + 1, y0 + 12, IRON_L)

    def leg_side(c, x0, y0, rw, rh):
        for y in range(y0 + 6, y0 + 11):
            c.set(x0 + 1, y, (34, 28, 24))
        for x in range(x0, x0 + rw):
            c.set(x, y0 + 4, BRASS_M)
            c.set(x, y0 + 13, STEEL_DK)
        rivet(c, x0 + 1, y0 + 4)

    paint_box(c, 0, 76, 6, 14, 6, IRON, IRON_L, IRON_D, rnd, front=leg_front, side=leg_side)
    paint_box(c, 28, 76, 6, 14, 6, IRON, IRON_L, IRON_D, rnd, front=leg_front, side=leg_side)

    return c


# ------------------------------------------------------------------ 物品：蓝宝石导管 64x64（v0.2 升级）
def gen_sapphire_conduit():
    """黄铜导管 + 蓝宝石能量核心：上下法兰盘、中段玻璃腔内的蓝宝石、铆钉与发光环。"""
    c = Canvas(64, 64)
    rnd = random.Random(202)
    steel = (58, 62, 76)
    steel_l = (112, 120, 138)
    # 上下黄铜法兰
    for (y0, y1) in ((6, 13), (50, 57)):
        for y in range(y0, y1 + 1):
            for x in range(14, 50):
                t = (y - y0) / (y1 - y0)
                if x <= 16 or x >= 47:
                    col = BRASS_D
                elif y == y0:
                    col = BRASS_H if x < 34 else BRASS_L
                elif y == y1:
                    col = BRASS_D
                else:
                    col = shade(BRASS_M, -int(t * 34) + (8 if x < 34 else -6))
                c.set(x, y, shade(col, rnd.randint(-4, 4)))
    # 法兰铆钉
    for rx in (18, 25, 32, 39, 45):
        c.set(rx, 9, BRASS_H)
        c.set(rx, 10, BRASS_D)
        c.set(rx, 53, BRASS_H)
        c.set(rx, 54, BRASS_D)
    # 中段：两侧黄铜立柱
    for y in range(14, 50):
        for x in (14, 15, 16, 17, 46, 47, 48, 49):
            hi = (x in (15, 17, 47, 49))
            c.set(x, y, shade(BRASS_M if hi else BRASS_D, rnd.randint(-4, 4)))
        c.set(14, y, BRASS_L if y % 5 == 0 else BRASS_D)
        c.set(49, y, BRASS_D)
    # 玻璃腔（深青底）
    for y in range(15, 49):
        for x in range(18, 46):
            t = (y - 15) / 33.0
            c.set(x, y, shade((12, 46, 60), int((0.5 - t) * 36) + rnd.randint(-3, 3)))
    # 玻璃腔里的蓝宝石能量核心（菱形）
    cx, cy = 31, 32
    for y in range(17, 48):
        for x in range(19, 44):
            dx, dy = x - cx, y - cy
            s = abs(dx) * 0.85 + abs(dy)
            if s <= 11:
                if dx + dy * 0.6 < -4:
                    col = GEM_L
                elif dx + dy * 0.6 < 1:
                    col = GEM_M
                elif dx + dy * 0.6 < 6:
                    col = (26, 160, 176)
                else:
                    col = GEM_D
                c.set(x, y, col)
    c.set(cx - 2, cy - 4, GEM_W)
    c.set(cx - 1, cy - 4, GEM_W)
    c.set(cx - 3, cy - 3, GEM_W)
    c.set(cx - 2, cy - 3, GEM_L)
    # 玻璃反光竖条
    for y in range(18, 30):
        c.set(21, y, (120, 220, 230))
    for y in range(21, 26):
        c.set(22, y, (70, 160, 180))
    # 发光环（中段上下铜环夹宝石）
    for y in (20, 44):
        for x in range(18, 46):
            c.set(x, y, GEM_M if x % 2 else GEM_L)
    # 顶部小铜嘴
    for y in range(2, 6):
        for x in range(27, 37):
            c.set(x, y, BRASS_M if x < 34 else BRASS_D)
    c.set(28, 2, BRASS_H)
    c.set(29, 2, BRASS_H)
    c.outline()
    return c


# ------------------------------------------------------------------ 物品：加厚黄铜装甲 64x64（v0.2 升级）
def gen_brass_plating():
    """两块叠放的加厚黄铜胸甲板：上板带铆钉与蓝宝石徽记，下板露出边缘与斜切倒角。"""
    c = Canvas(64, 64)
    rnd = random.Random(88)
    # 下板（略偏移，露出右下边缘）
    for y in range(16, 60):
        for x in range(8, 54):
            ax, ay = abs(x - 30.5), abs(y - 37.5)
            cut = ax + ay
            if cut > 30 and (ax > 22 or ay > 18):
                continue
            t = (y - 16) / 43.0
            col = shade(BRASS_D, 10 - int(t * 26) + rnd.randint(-4, 4))
            c.set(x, y, col)
    # 上板（主甲板，八边形切角）
    pts = []
    for y in range(8, 53):
        for x in range(6, 52):
            dx, dy = abs(x - 28.5), abs(y - 30.0)
            if dx > 21 or dy > 20:
                continue
            if dx + dy > 32:
                continue
            pts.append((x, y))
            t = (y - 8) / 44.0
            f = 1.0 - t * 0.34
            col = shade((BRASS_M[0] * f, BRASS_M[1] * f, BRASS_M[2] * f), rnd.randint(-5, 5))
            # 倒角高光/暗边
            if dx > 19.2 and x > 28.5:
                col = BRASS_D
            elif dy > 18.5:
                col = shade(BRASS_D, 14)
            elif x < 11 or y < 11:
                col = BRASS_L
            elif dx + dy > 29.5:
                col = BRASS_D if x > 28.5 else BRASS_L
            c.set(x, y, col)
    # 中央凸起板
    for y in range(17, 43):
        for x in range(14, 44):
            dx, dy = abs(x - 28.5), abs(y - 29.5)
            if dx + dy > 19:
                continue
            t = (y - 17) / 26.0
            col = shade(BRASS_M, 18 - int(t * 34) + rnd.randint(-4, 4))
            if dx + dy > 17:
                col = BRASS_D
            elif y < 20:
                col = BRASS_H
            elif x > 40:
                col = BRASS_D
            c.set(x, y, col)
    # 蓝宝石徽记（菱形）
    cx, cy = 28, 29
    for y in range(cy - 7, cy + 8):
        for x in range(cx - 7, cx + 8):
            dx, dy = x - cx, y - cy
            s = abs(dx) + abs(dy) * 1.05
            if s <= 5.6:
                if dx + dy < -2:
                    col = GEM_L
                elif dx + dy < 2:
                    col = GEM_M
                else:
                    col = GEM_D
                c.set(x, y, col)
            elif s <= 7.2:
                c.set(x, y, BRASS_D if dx + dy > 0 else BRASS_H)
    c.set(cx - 1, cy - 2, GEM_W)
    c.set(cx - 2, cy - 1, GEM_L)
    # 四角铆钉
    for (rx, ry) in ((11, 14), (45, 14), (11, 45), (45, 45), (20, 11), (36, 11)):
        c.set(rx, ry, BRASS_H)
        c.set(rx + 1, ry + 1, BRASS_D)
    # 面板缝
    for x in range(12, 45):
        c.set(x, 47, BRASS_D)
    c.outline()
    return c

# ------------------------------------------------------------------ 状态效果图标 18x18
def gen_effect_icon_mech():
    c = Canvas(18, 18)
    # 烟囱
    c.rect(8, 1, 10, 3, BRASS_L)
    c.set(8, 1, BRASS_H)
    # 头盔
    for y in range(3, 15):
        for x in range(3, 15):
            if (x in (3, 14)) and (y in (3, 14)):
                continue
            t = (x - 8) + (y - 8)
            col = BRASS_L if t < -3 else (BRASS_M if t < 5 else BRASS_D)
            c.set(x, y, col)
    # 面罩
    c.rect(4, 8, 13, 11, (26, 30, 42))
    c.rect(5, 9, 6, 10, GEM_L)
    c.rect(7, 9, 7, 10, GEM_M)
    c.rect(11, 9, 12, 10, GEM_L)
    c.rect(13, 9, 13, 10, GEM_M)
    c.set(5, 9, GEM_W)
    c.set(11, 9, GEM_W)
    c.outline()
    return c


def gen_effect_icon_anchor():
    c = Canvas(18, 18)
    # 锚环
    for (x, y) in [(8, 2), (9, 2), (7, 3), (10, 3), (7, 4), (10, 4), (8, 5), (9, 5)]:
        c.set(x, y, GEM_M)
    c.set(8, 2, GEM_L)
    # 竖杆
    c.rect(8, 5, 9, 14, COPPER_M)
    c.rect(8, 5, 8, 14, COPPER_L)
    # 横杆
    c.rect(5, 7, 12, 8, COPPER_L)
    c.rect(5, 8, 12, 8, COPPER_M)
    # 底弧
    c.rect(4, 14, 13, 14, COPPER_M)
    c.set(4, 14, COPPER_L)
    c.rect(3, 13, 3, 13, COPPER_M)
    c.rect(14, 13, 14, 13, COPPER_M)
    c.rect(3, 12, 3, 12, COPPER_L)
    c.rect(14, 12, 14, 12, COPPER_L)
    # 中心宝石
    c.set(8, 10, GEM_L)
    c.set(9, 10, GEM_M)
    c.set(8, 11, GEM_M)
    c.set(9, 11, GEM_D)
    c.outline()
    return c


# ------------------------------------------------------------------ 方块：蒸汽雷 32x32（v0.3，可平铺）
def gen_steam_mine():
    """暗钢拉丝底座 + 四角黄铜包角铆钉 + 中央圆形雷体（黄铜环 + 暗钢放射纹顶盖）+ 青蓝引信灯。"""
    c = Canvas(32, 32)
    rnd = random.Random(303)
    # 底座：暗钢斜向拉丝
    for y in range(32):
        for x in range(32):
            v = rnd.randint(-6, 6)
            if (x - y) % 4 == 0:
                v += 6
            if (x - y) % 4 == 2:
                v -= 5
            c.set(x, y, shade(STEEL_D, v))
    # 边缘暗角
    for y in range(32):
        for x in range(32):
            e = min(x, y, 31 - x, 31 - y)
            if e == 0:
                c.set(x, y, (20, 22, 30))
            elif e == 1:
                c.set(x, y, shade(STEEL_D, -14))
    # 四角黄铜包角（斜切三角）+ 铆钉
    for (cx, cy, sx, sy) in ((0, 0, 1, 1), (31, 0, -1, 1), (0, 31, 1, -1), (31, 31, -1, -1)):
        for dy in range(0, 7):
            for dx in range(0, 7):
                if dx + dy > 6:
                    continue
                x, y = cx + sx * dx, cy + sy * dy
                if dx + dy == 6 or dx == 0 or dy == 0:
                    col = BRASS_D
                elif dx + dy <= 2:
                    col = BRASS_L
                else:
                    col = BRASS_M
                c.set(x, y, shade(col, rnd.randint(-4, 4)))
        rx, ry = cx + sx * 2, cy + sy * 2
        c.set(rx, ry, BRASS_H)
        c.set(rx + sx, ry + sy, BRASS_D)
    # 中央圆形雷体
    cx0, cy0 = 15.5, 15.5
    for y in range(32):
        for x in range(32):
            dx, dy = x - cx0, y - cy0
            r = math.hypot(dx, dy)
            if r > 11.6:
                continue
            if r > 10.4:
                col = (24, 26, 36)  # 外沿暗边
            elif r > 9.1:
                # 黄铜环：左上受光
                lightv = -(dx + dy) / 13.0
                col = shade(BRASS_M, int(lightv * 26) + rnd.randint(-4, 4))
                if r > 10.15 and dx + dy < -5:
                    col = BRASS_L
            elif r > 7.7:
                col = shade(STEEL_D, 18 if dx + dy < 0 else -4)
            else:
                # 顶盖：暗钢放射纹
                ang = math.atan2(dy, dx)
                seg = int((ang + math.pi) / (math.pi / 8))
                col = shade(STEEL_M if seg % 2 == 0 else DARK3, rnd.randint(-5, 5) + (10 if dx + dy < -3 else 0))
            c.set(x, y, col)
    # 黄铜环上的 8 颗螺栓
    for k in range(8):
        a = k * math.pi / 4 + math.pi / 8
        bx, by = int(round(cx0 + math.cos(a) * 9.75)), int(round(cy0 + math.sin(a) * 9.75))
        c.set(bx, by, BRASS_H if k in (3, 4, 5) else BRASS_L)
        c.set(bx + 1, by + 1, (60, 34, 16))
    # 四根辐条（黄铜）
    for y in range(32):
        for x in range(32):
            dx, dy = x - cx0, y - cy0
            r = math.hypot(dx, dy)
            if 4.7 < r <= 7.7 and (abs(dx) < 0.8 or abs(dy) < 0.8):
                c.set(x, y, BRASS_M if dx + dy > 0 else BRASS_L)
    # 中央引信灯（青蓝发光）
    for y in range(32):
        for x in range(32):
            dx, dy = x - cx0, y - cy0
            r = math.hypot(dx, dy)
            if r <= 4.9:
                if r > 4.1:
                    col = (22, 24, 34)
                elif r > 3.1:
                    col = (96, 52, 24)  # 铜压环
                elif r > 1.9:
                    col = GEM_M
                else:
                    col = GEM_L
                c.set(x, y, col)
    c.set(14, 14, GEM_W)
    c.set(15, 14, GEM_W)
    c.set(14, 15, GEM_W)
    c.set(17, 17, GEM_D)
    return c


# ------------------------------------------------------------------ 物品：烟雾弹 64x64（v0.3）
def gen_smoke_bomb():
    """黄铜球形罐体 + 深钢腰箍与铆钉 + 中心蓝宝石压力表 + 顶部铜阀与导火索 + 冒出的烟团。"""
    c = Canvas(64, 64)
    rnd = random.Random(404)
    cx, cy, R = 29.0, 37.0, 21.5
    # 球形罐体（左上受光）
    for y in range(64):
        for x in range(64):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            if r > R:
                continue
            # 光照：-1..1 沿左上方向
            lv = -(dx * 0.6 + dy * 0.8) / R
            if r > R - 1.6:
                col = BRASS_D if lv > -0.2 else BRASS_M
            elif lv > 0.55:
                col = BRASS_H if (dx + dy) / R < -0.72 else BRASS_L
            elif lv > 0.1:
                col = BRASS_L if lv > 0.32 else BRASS_M
            elif lv > -0.45:
                col = BRASS_M
            else:
                col = BRASS_D
            if r > R - 2.6 and lv < -0.3:
                col = (70, 40, 20)
            c.set(x, y, shade(col, rnd.randint(-4, 4)))
    # 高光斑
    for (hx, hy) in ((20, 23), (21, 22), (22, 22), (20, 24), (23, 21), (19, 25)):
        c.set(hx, hy, BRASS_H)
    # 深钢腰箍（横贯球体中部）
    for y in range(31, 41):
        for x in range(64):
            dx, dy = x - cx, y - cy
            if math.hypot(dx, dy) > R - 0.8:
                continue
            t = (y - 31) / 9.0
            col = shade(STEEL_M if t < 0.35 else (STEEL_D if t < 0.8 else DARK), rnd.randint(-4, 4))
            if y == 31:
                col = STEEL_L
            if y == 40:
                col = (18, 20, 28)
            c.set(x, y, col)
    # 腰箍铆钉
    for rx in (13, 18, 40, 45):
        ry = 35
        c.set(rx, ry, STEEL_L)
        c.set(rx + 1, ry + 1, (18, 20, 28))
    # 中心蓝宝石压力表（圆盘 + 菱形宝石）
    for y in range(24, 48):
        for x in range(20, 39):
            dx, dy = x - 29.0, y - 35.5
            r = math.hypot(dx, dy)
            if r <= 8.6:
                if r > 7.6:
                    col = BRASS_D if dx + dy > 0 else BRASS_H
                elif r > 6.4:
                    col = (24, 26, 36)
                else:
                    col = (10, 52, 66)
                c.set(x, y, col)
    for y in range(27, 45):
        for x in range(22, 37):
            dx, dy = x - 29.0, y - 35.5
            s = abs(dx) + abs(dy) * 1.1
            if s <= 4.6:
                col = GEM_L if dx + dy < -2 else (GEM_M if dx + dy < 2 else GEM_D)
                c.set(x, y, col)
    c.set(28, 33, GEM_W)
    c.set(27, 34, GEM_W)
    c.set(28, 34, GEM_L)
    # 顶部铜阀（颈 + 帽）
    for y in range(8, 18):
        for x in range(24, 36):
            col = BRASS_L if x < 28 else (BRASS_M if x < 32 else BRASS_D)
            if x in (24, 35):
                col = BRASS_D
            c.set(x, y, shade(col, rnd.randint(-4, 4)))
    for x in range(21, 39):
        for y in (10, 11):
            c.set(x, y, BRASS_H if x < 31 else BRASS_M)
        c.set(x, 12, BRASS_D)
    for y in range(15, 18):
        c.set(24, y, BRASS_D)
        c.set(35, y, BRASS_D)
    # 阀颈上的螺纹
    for x in (27, 29, 31, 33):
        c.set(x, 13, BRASS_D)
        c.set(x, 14, BRASS_H)
    # 导火索（从阀顶向右弯出）
    fuse = [(31, 9), (32, 8), (33, 7), (34, 6), (35, 5), (37, 4), (39, 3), (41, 3), (43, 3), (44, 4)]
    for (fx, fy) in fuse:
        c.set(fx, fy, (196, 170, 120))
        c.set(fx, fy + 1, (120, 96, 62))
    # 火花
    for (sx, sy, col) in ((45, 3, (255, 240, 170)), (46, 4, (255, 200, 80)), (45, 5, (255, 150, 50)),
                          (47, 3, (255, 150, 50)), (44, 6, (255, 220, 120)), (47, 5, (255, 120, 40))):
        c.set(sx, sy, col)
    # 烟团（三团叠在右上方）
    def puff(px, py, pr, base):
        for y in range(py - pr, py + pr + 1):
            for x in range(px - pr, px + pr + 1):
                dx, dy = x - px, y - py
                r = math.hypot(dx, dy)
                if r > pr:
                    continue
                lv = -(dx * 0.5 + dy * 0.85) / pr
                if lv > 0.35:
                    col = shade(base, 36)
                elif lv > -0.3:
                    col = base
                else:
                    col = shade(base, -34)
                if r > pr - 1.0:
                    col = shade(base, -52)
                c.set(x, y, shade(col, rnd.randint(-3, 3)))
    puff(52, 12, 7, (150, 158, 170))
    puff(46, 9, 6, (176, 186, 198))
    puff(56, 19, 5, (128, 136, 148))
    # 烟团里的小亮点
    for (hx, hy) in ((49, 6), (50, 6), (52, 8), (43, 5)):
        c.set(hx, hy, (226, 234, 242))
    c.outline()
    return c




# ------------------------------------------------------------------ 物品：黄铜决斗场蓝图 64x64（v0.5）
def gen_arena_blueprint():
    """蓝图卷轴：深蓝图纸 + 白色场地线框（33×33 方框 / 四角灯塔 / 四面大门 / 中央十字）+ 上下黄铜卷轴杆 + 右下铜齿轮印章。"""
    c = Canvas(64, 64)
    rnd = random.Random(505)
    # 1) 图纸主体（略微倾斜的矩形 8..55 x 9..54）
    for y in range(9, 55):
        for x in range(8, 56):
            t = (y - 9) / 45.0
            base = (26 + int(10 * (1 - t)), 70 + int(26 * (1 - t)), 126 + int(30 * (1 - t)))
            # 网格暗纹
            if x % 6 == 0 or y % 6 == 0:
                base = shade(base, -12)
            c.set(x, y, shade(base, rnd.randint(-3, 3)))
    # 2) 场地线框：外框（x 15..48, y 17..46）用亮白线，四角灯塔用黄点
    W = (236, 246, 255)
    for x in range(15, 49):
        c.set(x, 17, W)
        c.set(x, 46, W)
    for y in range(17, 47):
        c.set(15, y, W)
        c.set(48, y, W)
    # 内圈（1 格缩进，偏暗的蓝白）
    IN = (150, 196, 232)
    for x in range(18, 46):
        c.set(x, 20, IN)
        c.set(x, 43, IN)
    for y in range(20, 44):
        c.set(18, y, IN)
        c.set(45, y, IN)
    # 四面大门（留 3 格缺口 → 用黄铜色点标出）
    GATE = (255, 206, 110)
    for k in (-1, 0, 1):
        for (gx, gy) in ((31 + k, 17), (31 + k, 46), (15, 31 + k), (48, 31 + k)):
            c.set(gx, gy, GATE)
            c.set(gx, gy + 1, shade(GATE, -40))
    # 四角灯塔（3x3 黄铜色方块）
    for (px, py) in ((16, 18), (44, 18), (16, 42), (44, 42)):
        for dy in range(3):
            for dx in range(3):
                c.set(px + dx, py + dy, BRASS_H if dx + dy < 2 else BRASS_L)
    # 中央十字 + 中心点
    for x in range(27, 36):
        c.set(x, 31, (190, 226, 255))
    for y in range(27, 35):
        c.set(31, y, (190, 226, 255))
    c.set(31, 31, GEM_L)
    c.set(30, 31, GEM_M)
    # 3) 上下黄铜卷轴杆
    for (ya, yb) in ((6, 10), (53, 57)):
        for y in range(ya, yb + 1):
            for x in range(5, 59):
                col = BRASS_L if y == ya else (BRASS_M if y < yb else BRASS_D)
                if x < 10 or x > 53:
                    col = BRASS_H if y == ya + 1 else BRASS_D
                c.set(x, y, shade(col, rnd.randint(-4, 4)))
        for x in (6, 57):
            c.set(x, (ya + yb) // 2, BRASS_H)
    # 4) 右下角铜齿轮印章
    gx, gy, gr = 47.0, 47.0, 6.2
    for y in range(38, 57):
        for x in range(38, 57):
            dx, dy = x - gx, y - gy
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            tooth = 0.8 * max(0.0, math.cos(ang * 8))
            if r <= gr + tooth:
                if r > gr - 1.2:
                    col = BRASS_H if (dx + dy) < 0 else BRASS_M
                elif r < 2.4:
                    col = BRASS_D
                else:
                    col = BRASS_M
                c.set(x, y, shade(col, rnd.randint(-3, 3)))
    c.set(46, 46, GEM_L)
    c.set(47, 46, GEM_M)
    c.set(46, 47, GEM_M)
    c.outline()
    return c

# ------------------------------------------------------------------ 主流程# ------------------------------------------------------------------ v0.7 物品：锅炉核心 64x64
def gen_boiler_core():
    """发条机兵掉落的锅炉核心：铜壳球形锅炉 + 三道黄铜箍 + 炉门火光 + 顶部压力阀。"""
    c = Canvas(64, 64)
    rnd = random.Random(707)
    cx, cy = 31.5, 35.0
    R = 25.0
    for y in range(64):
        for x in range(64):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            if r > R + 3.2:
                continue
            if r > R + 1.6:
                c.set(x, y, OUT)
                continue
            if r > R - 1.4:
                # 外圈：黄铜受光
                lv = -(dx + dy) / 30.0
                c.set(x, y, shade(BRASS_M, int(lv * 34) + rnd.randint(-5, 5)))
                continue
            # 铜壳球体
            lv = -(dx * 0.8 + dy) / R
            base = shade(COPPER_M, int(-46 + lv * 60) + rnd.randint(-5, 5))
            # 三道黄铜箍
            band = abs(dy + 0.0) < 2.4 or abs(dy - 14.0) < 2.4 or abs(dy + 14.0) < 2.4
            if band:
                hl = -(dx) / R
                base = shade(BRASS_M, int(-20 + hl * 44) + rnd.randint(-4, 4))
            c.set(x, y, base)
    # 炉门：圆角矩形 深色框 + 火焰格栅
    for y in range(30, 46):
        for x in range(21, 43):
            if x in (21, 42) or y in (30, 45):
                c.set(x, y, shade(BRASS_D, rnd.randint(-6, 6)))
            else:
                if x % 4 == 1:
                    c.set(x, y, (26, 22, 22))
                else:
                    t = (y - 31) / 13.0
                    col = shade((255, 196, 60), -int(abs(t - 0.45) * 120) + rnd.randint(-8, 8))
                    if (x + y) % 5 == 0:
                        col = (255, 120, 30)
                    c.set(x, y, col)
    # 炉门四角铆钉
    for (bx, by) in ((23, 32), (40, 32), (23, 43), (40, 43)):
        c.set(bx, by, BRASS_H)
    # 顶部压力阀（黄铜小塔）
    for y in range(5, 15):
        for x in range(27, 37):
            if x in (27, 36) or y == 5:
                c.set(x, y, OUT)
            elif x == 28 or y == 6:
                c.set(x, y, BRASS_H)
            else:
                c.set(x, y, shade(BRASS_M, rnd.randint(-6, 6)))
    for x in range(25, 39):
        c.set(x, 13, BRASS_L)
        c.set(x, 14, BRASS_D)
    # 压力表（右上）
    gx, gy = 45.0, 24.0
    for y in range(17, 32):
        for x in range(38, 53):
            d = math.hypot(x - gx, y - gy)
            if d > 6.2:
                continue
            if d > 5.0:
                c.set(x, y, BRASS_L)
            elif d > 4.0:
                c.set(x, y, (40, 30, 24))
            else:
                c.set(x, y, (226, 220, 198))
    c.line(45, 24, 47, 21, (200, 40, 30))
    c.set(45, 24, BRASS_D)
    # 左上高光
    for (x, y) in ((20, 22), (21, 21), (22, 20), (23, 19), (24, 18)):
        c.set(x, y, (255, 214, 160))
    return c


# ------------------------------------------------------------------ v0.7 物品：蓝宝石碎片 64x64
def gen_sapphire_shard():
    """蓝宝石碎片：细长六棱晶片 + 白热高光 + 星点。"""
    c = Canvas(64, 64)
    rnd = random.Random(717)
    pts = [(36, 4), (46, 18), (44, 44), (36, 60), (22, 56), (17, 22), (24, 10)]
    mask = Image.new("L", (64, 64), 0)
    ImageDraw.Draw(mask).polygon(pts, fill=255)
    m = np.array(mask) > 0
    for y in range(64):
        for x in range(64):
            if not m[y, x]:
                continue
            # 左亮右暗的切面
            if x < 30:
                col = shade(GEM_L, rnd.randint(-8, 8))
            elif x < 37:
                col = shade(GEM_M, rnd.randint(-8, 8))
            else:
                col = shade(GEM_D, 40 + rnd.randint(-8, 8))
            if y > 44:
                col = shade(col, -20)
            c.set(x, y, col)
    # 中棱高光
    c.line(31, 12, 30, 50, GEM_W)
    c.line(32, 16, 31, 44, (210, 255, 250))
    c.line(38, 18, 39, 40, shade(GEM_M, -30))
    # 切面分界线
    c.line(24, 12, 30, 22, (220, 255, 250))
    c.line(44, 18, 31, 30, shade(GEM_D, -10))
    # 星点
    for (x, y) in ((40, 14), (40, 15), (39, 15), (41, 15), (40, 16)):
        c.set(x, y, GEM_W)
    for (x, y) in ((22, 40), (23, 40), (22, 39)):
        c.set(x, y, GEM_L)
    c.outline(OUT)
    return c


# ------------------------------------------------------------------ v0.7 方块：储气罐 32x32
def gen_pressure_tank_block():
    """储气罐：拉丝暗钢罐体 + 四角黄铜包角 + 中央圆形压力表（青蓝指针）+ 上下黄铜箍。"""
    c = Canvas(32, 32)
    rnd = random.Random(733)
    for y in range(32):
        v = rnd.randint(-6, 6)
        if (y % 6) == 0:
            v -= 10
        for x in range(32):
            col = shade(STEEL_D, v + (8 if (x + y) % 9 == 0 else 0))
            c.set(x, y, col)
    # 左右黄铜圆柱边条
    for y in range(32):
        for x in list(range(0, 3)) + list(range(29, 32)):
            edge = x in (0, 31)
            c.set(x, y, (22, 22, 28) if edge else shade(BRASS_M, (14 if x in (1, 30) else -10) + rnd.randint(-4, 4)))
    # 上下黄铜箍
    for x in range(32):
        for y in (0, 1, 30, 31):
            c.set(x, y, shade(BRASS_M if y in (1, 30) else BRASS_D, rnd.randint(-4, 4)))
    # 四角铆钉
    for (rx, ry) in ((3, 3), (28, 3), (3, 28), (28, 28)):
        c.set(rx, ry, BRASS_H)
        c.set(rx, ry + 1, BRASS_D)
    # 中央压力表
    cx, cy = 15.5, 15.5
    for y in range(32):
        for x in range(32):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            if r > 12.3:
                continue
            if r > 11.0:
                col = (20, 22, 30)
            elif r > 9.6:
                lv = -(dx + dy) / 14.0
                col = shade(BRASS_M, int(lv * 30) + rnd.randint(-4, 4))
                if r > 10.9 and dx + dy < -4:
                    col = BRASS_L
            elif r > 8.6:
                col = (40, 30, 24)
            else:
                # 表盘：上亮下暗的米白
                col = shade((232, 224, 200), int(-dy * 1.4))
            c.set(x, y, col)
    # 刻度点
    for k in range(9):
        a = math.pi * (0.8 + k * 0.175)
        tx, ty = int(round(cx + math.cos(a) * 7.0)), int(round(cy + math.sin(a) * 7.0))
        c.set(tx, ty, (60, 40, 30))
    # 指针（青蓝）指向右上
    c.line(16, 16, 19, 11, GEM_M)
    c.line(16, 15, 18, 11, GEM_L)
    c.set(16, 16, BRASS_D)
    c.set(15, 16, BRASS_D)
    # 表盘高光
    c.set(12, 12, (250, 246, 228))
    c.set(13, 12, (250, 246, 228))
    # 顶部小通气管
    for x in range(13, 19):
        c.set(x, 3, BRASS_L if x in (13, 18) else (30, 30, 38))
        c.set(x, 4, BRASS_D)
    return c


# ------------------------------------------------------------------ v0.7 方块：添煤器 32x32
def gen_coal_feeder_block():
    """添煤器：暗钢外壳 + 顶部黄铜漏斗/加煤口 + 中部拱形炉门（炉火）+ 底部黄铜炉栅。"""
    c = Canvas(32, 32)
    rnd = random.Random(737)
    for y in range(32):
        for x in range(32):
            c.set(x, y, shade(DARK2, rnd.randint(-5, 5) + (6 if (y % 8) == 2 else 0)))
    # 黄铜边框
    for i in range(32):
        for (x, y) in ((i, 0), (i, 31), (0, i), (31, i)):
            c.set(x, y, (22, 20, 24))
        for (x, y) in ((i, 1), (i, 30), (1, i), (30, i)):
            c.set(x, y, shade(BRASS_M, rnd.randint(-5, 5)))
    # 顶部加煤漏斗：倒梯形黄铜
    for y in range(3, 11):
        t = (y - 3) / 7.0
        half = int(4 + t * 5)
        for x in range(16 - half, 16 + half):
            if x in (16 - half, 16 + half - 1):
                col = BRASS_D
            else:
                col = shade(BRASS_M, int((1 - t) * 20) + (12 if x < 16 else -8) + rnd.randint(-4, 4))
            c.set(x, y, col)
    # 漏斗口（黑）
    for x in range(13, 19):
        c.set(x, 4, (16, 14, 16))
        c.set(x, 5, (28, 24, 24))
    # 炉门拱（y 13..26, x 6..25）
    for y in range(13, 27):
        for x in range(6, 26):
            # 拱形：顶部两角切掉
            if y < 16 and (x < 6 + (16 - y) or x > 25 - (16 - y)):
                continue
            border = (x in (6, 25) or y == 13 or y == 26 or (y < 16 and (x == 6 + (16 - y) or x == 25 - (16 - y))))
            if border:
                c.set(x, y, shade(BRASS_D, rnd.randint(-4, 4)))
                continue
            # 炉膛内：火焰
            fx = (x - 15.5) / 9.0
            fy = (y - 20.0) / 7.0
            heat = 1.0 - min(1.0, math.hypot(fx, fy) * 1.1)
            if y % 4 == 0:
                col = (30, 22, 20)  # 炉栅横条
            elif heat > 0.45:
                col = (255, 220, 90)
            elif heat > 0.15:
                col = (255, 140, 40)
            else:
                col = (150, 50, 20)
            c.set(x, y, shade(col, rnd.randint(-6, 6)))
    # 炉门竖栅
    for x in (11, 15, 20):
        for y in range(15, 26):
            c.set(x, y, (30, 24, 22))
    # 底部黄铜炉栅条
    for y in (28, 29):
        for x in range(5, 27):
            c.set(x, y, (BRASS_M if (x % 3) else BRASS_D) if y == 28 else (50, 30, 18))
    # 四角铆钉
    for (rx, ry) in ((3, 3), (28, 3), (3, 28), (28, 28)):
        c.set(rx, ry, BRASS_H)
    return c


# ------------------------------------------------------------------ v0.7 方块：维修工位 32x32
def gen_repair_station_block():
    """维修工位：黄铜边框 + 暗钢台面 + 中央大齿轮/扳手徽记 + 青蓝十字指示灯。"""
    c = Canvas(32, 32)
    rnd = random.Random(739)
    for y in range(32):
        for x in range(32):
            c.set(x, y, shade((52, 46, 44), rnd.randint(-5, 5) + (6 if (x + y) % 8 == 0 else 0)))
    # 黄铜边框（2px）
    for i in range(32):
        for (x, y, c2) in ((i, 0, BRASS_D), (i, 1, BRASS_M), (i, 30, BRASS_D), (i, 31, BRASS_D),
                           (0, i, BRASS_D), (1, i, BRASS_M), (30, i, BRASS_D), (31, i, BRASS_D)):
            c.set(x, y, shade(c2, rnd.randint(-4, 4)))
    # 台面斜纹
    for y in range(4, 28):
        for x in range(4, 28):
            if (x - y) % 6 == 0:
                c.set(x, y, shade((int(c.a[y, x, 0]), int(c.a[y, x, 1]), int(c.a[y, x, 2])), 12))
    # 中央齿轮（黄铜）
    cx, cy = 15.5, 15.5
    for y in range(32):
        for x in range(32):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            if r <= 3.4:
                continue
            if r <= 5.6:
                col = (40, 34, 32)  # 内圈暗槽
            elif r <= 10.4:
                tooth = math.cos(ang * 8) > 0.05
                col = shade(BRASS_L if tooth else BRASS_M, rnd.randint(-4, 4) - (10 if dx + dy > 0 else 0))
                if abs(r - 8.2) < 0.6:
                    col = shade(col, -30)
            elif r <= 11.4 and math.cos(ang * 8) > 0.05:
                col = BRASS_D
            else:
                continue
            c.set(x, y, col)
    # 中央青蓝十字（维修标志）
    for d in range(-3, 4):
        c.set(15 + d, 15, GEM_M)
        c.set(16 + d, 15, GEM_M)
        c.set(15, 15 + d, GEM_M)
        c.set(16, 15 + d, GEM_M)
    for d in range(-2, 3):
        c.set(15 + d, 15, GEM_L)
        c.set(15, 15 + d, GEM_L)
    c.set(15, 15, GEM_W)
    c.set(16, 16, GEM_W)
    # 四角铆钉 + 底部状态灯
    for (rx, ry) in ((3, 3), (28, 3), (3, 28), (28, 28)):
        c.set(rx, ry, BRASS_H)
    for x in (13, 14, 15, 16, 17, 18):
        c.set(x, 27, (255, 180, 60) if x in (14, 15, 16, 17) else (60, 40, 20))
    return c



# ------------------------------------------------------------------ v0.8 物品：高压冷凝器 64x64
def gen_condenser():
    """高压冷凝器：铜壳冷凝罐 + 黄铜箍 + 冰薄荷色冷凝格栅视窗 + 顶部阀轮 + 左侧盘管 + 右侧冰霜散热片。"""
    c = Canvas(64, 64)
    rnd = random.Random(808)
    # 左侧铜盘管（竖向蛇形）
    for i, cy in enumerate((20, 27, 34, 41, 48)):
        for x in range(8, 19):
            c.set(x, cy, COPPER_L if i == 0 else COPPER_M)
            c.set(x, cy + 1, COPPER_D)
        if i < 4:
            for y in range(cy, cy + 8):
                c.set(8 if i % 2 == 0 else 17, y, COPPER_M)
                c.set(7 if i % 2 == 0 else 18, y, COPPER_D)
    # 右侧散热片（冰蓝铜片）
    for k in range(6):
        y0 = 18 + k * 6
        for y in range(y0, y0 + 3):
            for x in range(46, 58):
                t = 1 - (x - 46) / 12.0
                c.set(x, y, (int(90 + 90 * t), int(206 + 30 * t), int(200 + 40 * t)))
        for x in range(46, 58):
            c.set(x, y0 + 3, (30, 64, 70))
    for y in range(16, 54):
        c.set(57, y, shade(BRASS_D, rnd.randint(-4, 4)))
        c.set(58, y, shade(BRASS_D, rnd.randint(-4, 4)))
    # 主体铜壳圆柱 x 17..45, y 13..55
    for y in range(13, 56):
        for x in range(17, 46):
            dx = (x - 31.0) / 14.0
            lv = max(0.0, math.cos(dx * math.pi * 0.5))
            col = shade(COPPER_M, int(-58 + lv * 72) + rnd.randint(-4, 4))
            if x in (17, 45) or y in (13, 55):
                col = shade(COPPER_D, rnd.randint(-3, 3))
            c.set(x, y, col)
    # 高光竖条
    for y in range(17, 52):
        c.set(22, y, shade(COPPER_L, 26 + rnd.randint(-6, 6)))
        c.set(23, y, shade(COPPER_L, 10 + rnd.randint(-6, 6)))
    # 黄铜箍 ×2
    for y0 in (18, 46):
        for y in range(y0, y0 + 4):
            for x in range(15, 48):
                if x in (15, 47):
                    c.set(x, y, BRASS_D)
                else:
                    lv = 1 - abs(x - 31) / 17.0
                    c.set(x, y, shade(BRASS_M, int(-26 + lv * 64) + rnd.randint(-3, 3)))
        for x in range(17, 46, 7):
            c.set(x, y0 + 2, BRASS_H)
    # 中央冷凝视窗（冰薄荷色格栅）
    for y in range(25, 45):
        for x in range(21, 42):
            if x in (21, 41) or y in (25, 44):
                c.set(x, y, shade(BRASS_D, rnd.randint(-3, 3)))
    for y in range(27, 43):
        for x in range(23, 40):
            if x in (26, 30, 34, 38):
                c.set(x, y, (24, 42, 46))
            else:
                t = 1 - abs(x - 31.5) / 9.0
                core = 1 - abs(y - 34.5) / 9.0
                k = max(0.0, min(1.0, 0.55 * t + 0.45 * core))
                c.set(x, y, (int(34 + 150 * k), int(172 + 76 * k), int(158 + 88 * k)))
    # 视窗四角铆钉
    for (bx, by) in ((23, 27), (38, 27), (23, 41), (38, 41)):
        c.set(bx, by, BRASS_H)
    # 顶部阀轮（黄铜手轮）
    for y in range(4, 13):
        for x in range(24, 39):
            d = math.hypot((x - 31) / 7.0, (y - 8) / 4.2)
            if d <= 1.0:
                if d > 0.62:
                    c.set(x, y, shade(BRASS_M, int(-10 + 34 * (1 - d)) + rnd.randint(-4, 4)))
                elif d < 0.3:
                    c.set(x, y, BRASS_H)
                else:
                    c.set(x, y, (34, 30, 28))
    for y in range(12, 15):
        for x in range(27, 36):
            c.set(x, y, BRASS_D if x in (27, 35) else BRASS_M)
    # 底部放水阀
    for y in range(55, 60):
        for x in range(27, 36):
            if x in (27, 35) or y == 59:
                c.set(x, y, BRASS_D)
            else:
                c.set(x, y, shade(BRASS_M, rnd.randint(-5, 5)))
    c.set(31, 60, (150, 240, 230))
    c.set(32, 61, (90, 200, 200))
    # 外轮廓描边
    c.outline(OUT)
    return c


def main():
    tex = os.path.join(ASSETS, "textures")
    img_dir = os.path.join(tex, "item")
    os.makedirs(img_dir, exist_ok=True)
    os.makedirs(os.path.join(tex, "block"), exist_ok=True)
    os.makedirs(os.path.join(tex, "entity"), exist_ok=True)
    os.makedirs(os.path.join(tex, "mob_effect"), exist_ok=True)

    items = {
        "mech_core": gen_mech_core(),
        "brass_ingot": gen_brass_ingot(),
        "gear": gen_gear(),
        "sapphire": gen_sapphire(),
        "dark_copper_fuel": gen_dark_fuel(),
        "sapphire_conduit": gen_sapphire_conduit(),
        "brass_plating": gen_brass_plating(),
    }
    for name, cv in items.items():
        cv.save(os.path.join(img_dir, name + ".png"))

    block = gen_brass_block()
    block.save(os.path.join(tex, "block", "brass_block.png"))

    mine = gen_steam_mine()
    mine.save(os.path.join(tex, "block", "steam_mine.png"))
    smoke_bomb = gen_smoke_bomb()
    smoke_bomb.save(os.path.join(img_dir, "smoke_bomb.png"))

    blueprint = gen_arena_blueprint()
    blueprint.save(os.path.join(img_dir, "arena_blueprint.png"))

    # ---------- v0.7：锅炉核心 / 蓝宝石碎片 + 储气罐 / 添煤器 / 维修工位 ----------
    boiler_core = gen_boiler_core()
    boiler_core.save(os.path.join(img_dir, "boiler_core.png"))
    shard = gen_sapphire_shard()
    shard.save(os.path.join(img_dir, "sapphire_shard.png"))
    tank_b = gen_pressure_tank_block()
    tank_b.save(os.path.join(tex, "block", "pressure_tank.png"))
    feeder_b = gen_coal_feeder_block()
    feeder_b.save(os.path.join(tex, "block", "coal_feeder.png"))
    repair_b = gen_repair_station_block()
    repair_b.save(os.path.join(tex, "block", "repair_station.png"))

    # 注意：v0.4 起 mech.png / mech_glow.png 由 tools/gen_mech_model.py 生成（1024²），这里不再覆盖
    mech = None

    gen_effect_icon_mech().save(os.path.join(tex, "mob_effect", "mech_mode.png"))
    gen_effect_icon_anchor().save(os.path.join(tex, "mob_effect", "anchored.png"))

    # 模组图标 128x128
    icon = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    core_img = Image.fromarray(items["mech_core"].a, "RGBA").resize((128, 128), Image.NEAREST)
    icon.paste(core_img, (0, 0))
    icon.save(os.path.join(ASSETS, "icon.png"))

    # ---------- 预览图 ----------
    os.makedirs(PREVIEW_DIR, exist_ok=True)
    cell = 192
    sheet = Image.new("RGBA", (cell * 7, cell + 220), (22, 26, 34, 255))
    order = ["mech_core", "brass_ingot", "gear", "sapphire", "dark_copper_fuel", "sapphire_conduit", "brass_plating"]
    for i, n in enumerate(order):
        im = Image.fromarray(items[n].a, "RGBA").resize((cell, cell), Image.NEAREST)
        sheet.alpha_composite(im, (i * cell, 0))
    b = Image.fromarray(block.a, "RGBA").resize((160, 160), Image.NEAREST)
    sheet.alpha_composite(b, (12, cell + 20))
    ic1 = Image.fromarray(gen_effect_icon_mech().a, "RGBA").resize((54, 54), Image.NEAREST)
    ic2 = Image.fromarray(gen_effect_icon_anchor().a, "RGBA").resize((54, 54), Image.NEAREST)
    sheet.alpha_composite(ic1, (200, cell + 60))
    sheet.alpha_composite(ic2, (270, cell + 60))
    sheet.convert("RGB").save(os.path.join(PREVIEW_DIR, "12_brassheart_物品与贴图预览.png"))

    # ---------- v0.3 预览：烟雾弹 + 蒸汽雷（单块 & 2x2 平铺）----------
    cw, ch = 192, 192
    s3 = Image.new("RGBA", (cw * 3, ch + 176), (22, 26, 34, 255))
    s3.alpha_composite(Image.fromarray(smoke_bomb.a, "RGBA").resize((cw, ch), Image.NEAREST), (0, 0))
    mine_big = Image.fromarray(mine.a, "RGBA").resize((cw, ch), Image.NEAREST)
    s3.alpha_composite(mine_big, (cw, 0))
    for ty in range(2):
        for tx in range(2):
            tile = Image.fromarray(mine.a, "RGBA").resize((cw // 2, ch // 2), Image.NEAREST)
            s3.alpha_composite(tile, (cw * 2 + tx * (cw // 2), ty * (ch // 2)))
    # 底部：烟雾弹 2x 放大细节（左上角裁切）
    zoom = Image.fromarray(smoke_bomb.a, "RGBA").resize((ch + 176 - 16, ch + 176 - 16), Image.NEAREST)
    s3.alpha_composite(zoom.crop((0, 0, 176, 160)), (8, ch + 8))
    mine_zoom = Image.fromarray(mine.a, "RGBA").resize((320, 320), Image.NEAREST).crop((0, 0, 176, 160))
    s3.alpha_composite(mine_zoom, (200, ch + 8))
    s3.convert("RGB").save(os.path.join(PREVIEW_DIR, "13_brassheart_v0.3_陷阱与烟雾.png"))

    # ---------- v0.5 预览：决斗场蓝图（64→256 放大 + 原尺寸）----------
    s5 = Image.new("RGBA", (256 + 64 + 24, 256 + 16), (22, 26, 34, 255))
    s5.alpha_composite(Image.fromarray(blueprint.a, "RGBA").resize((256, 256), Image.NEAREST), (8, 8))
    s5.alpha_composite(Image.fromarray(blueprint.a, "RGBA"), (256 + 16, 8))
    s5.convert("RGB").save(os.path.join(PREVIEW_DIR, "18_brassheart_v0.5_决斗场蓝图.png"))
    # ---------- v0.7 预览：新物品 + 新方块（放大 3x）----------
    s7 = Image.new("RGBA", (192 * 5 + 16, 192 + 16), (22, 26, 34, 255))
    for i, im in enumerate([boiler_core, shard, tank_b, feeder_b, repair_b]):
        s7.alpha_composite(Image.fromarray(im.a, "RGBA").resize((192, 192), Image.NEAREST), (8 + i * 192, 8))
    s7.convert("RGB").save(os.path.join(PREVIEW_DIR, "20_brassheart_v0.7_新物品与新方块.png"))
    # ---------- v0.8：高压冷凝器 ----------
    cond = gen_condenser()
    cond.save(os.path.join(img_dir, "condenser.png"))
    s8 = Image.new("RGBA", (256 + 64 + 24, 256 + 16), (22, 26, 34, 255))
    s8.alpha_composite(Image.fromarray(cond.a, "RGBA").resize((256, 256), Image.NEAREST), (8, 8))
    s8.alpha_composite(Image.fromarray(cond.a, "RGBA"), (256 + 16, 8))
    s8.convert("RGB").save(os.path.join(PREVIEW_DIR, "22_brassheart_v0.8_高压冷凝器.png"))
    print("textures written to", tex)


if __name__ == "__main__":
    main()