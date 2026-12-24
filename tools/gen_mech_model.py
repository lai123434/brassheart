#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
《铜芯》Brassheart v0.4 —— 机甲高密度 3D 模型 & 贴图生成器
============================================================
相比 v0.3 的 11 个立方体 + 128x128 贴图（1 texel = 1 模型单位）：
  * 97 个精细 cuboid：分层肩甲/眉甲/面罩/颚栅/核心宝石框/锅炉箍/压力表/管道/膝甲/靴子...
  * 贴图密度 4 texel/模型单位，1024x1024 图集（每个面 24~52 像素宽的渐变装甲）
  * 额外生成 1024x1024 发光贴图 mech_glow.png（眼罩、核心蓝宝石、炉栅、压力表、烟囱口余烬、小腿指示灯），
    由 MechFeatureRenderer 用 RenderLayer.getEyes 做加色发光层
  * 自动 UV 货架打包，直接输出 MechModel.java（保持字段名/接口不变）
  * 自带 numpy 软件光栅化器，生成多角度预览 deliverables/previews/14_brassheart_v0.4_机甲新模型.png

用法: python3 tools/gen_mech_model.py
"""
import os
import math
import random

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src/main/resources/assets/brassheart")
PREVIEW_DIR = os.path.join(os.path.dirname(ROOT), "deliverables/previews")
JAVA_DIR = os.path.join(ROOT, "src/main/java/com/brassheart/client")
TEX_DIR = os.path.join(ASSETS, "textures/entity")

D = 4          # texel / 模型单位
ATLAS = 1024   # 图集边长
PAD = 6
SNAP = 4       # 坐标/尺寸吸附到 0.25 单位（保证 4x 密度下为整数像素）


def q(v):
    return round(v * SNAP) / SNAP


# ------------------------------------------------------------------ 材质
# base 中间调 / light 高光 / dark 暗部 / hi 镜面高光
MATS = {
    "brass":   dict(base=(176, 116, 50),  light=(240, 188, 98),  dark=(88, 54, 24),  hi=(255, 232, 162)),
    "brass_d": dict(base=(126, 84, 38),   light=(188, 136, 68),  dark=(64, 40, 20),  hi=(232, 192, 116)),
    "bronze":  dict(base=(110, 80, 56),   light=(166, 126, 84),  dark=(52, 36, 26),  hi=(206, 168, 118)),
    "steel":   dict(base=(70, 80, 98),    light=(128, 142, 162), dark=(32, 38, 50),  hi=(176, 196, 216)),
    "iron":    dict(base=(48, 52, 64),    light=(92, 100, 118),  dark=(20, 22, 30),  hi=(132, 142, 162)),
    "copper":  dict(base=(172, 94, 54),   light=(238, 158, 106), dark=(88, 44, 26),  hi=(255, 200, 152)),
    "dark":    dict(base=(24, 26, 34),    light=(42, 46, 58),    dark=(12, 14, 20),  hi=(68, 74, 90)),
    "gem":     dict(base=(16, 72, 96),    light=(40, 150, 176),  dark=(8, 30, 46),   hi=(140, 236, 244)),
}

# 每个朝向的环境光系数（顶面最亮、底面最暗）
FACE_SHADE = dict(top=1.12, bottom=0.62, front=1.03, back=0.88, right=0.94, left=0.82)


def clamp8(a):
    return np.clip(a, 0, 255).astype(np.uint8)


def blend(base_rgb, target, t):
    """把 base_rgb 向 target 混 t (0..1)，返回 3 元组"""
    return tuple(int(round(base_rgb[i] + (target[i] - base_rgb[i]) * t)) for i in range(3))


# ------------------------------------------------------------------ 部件与 cuboid 定义
# 每项: (x, y, z, w, h, d, mat, style)
# style 键:
#   riv:  'tb' | 'corners' | 'mid' | None      铆钉
#   seam: float | None                          水平装甲接缝(0..1)
#   slats:'h' / 'v' + n  → ('h', 3)             格栅条
#   trim: 'top' | 'bottom' | None               亮边
#   streak: 'v' | 'h' | None                    拉丝/铜管高光条
#   glow: 'visor'|'gem'|'furnace'|'dial'|'ember'|'lamp'|None

HEAD = [
    (-4.5, -8.5, -4.5, 9.0, 8.25, 9.0, "steel", dict(riv="tb", seam=0.72)),                     # 0 头盔主体
    (-3.75, -9.75, -3.75, 7.5, 1.25, 7.5, "brass", dict(riv="corners")),                        # 1 头顶冠板
    (-0.75, -10.5, -2.5, 1.5, 0.75, 5.0, "brass", dict(trim="top")),                             # 2 头脊
    (-5.0, -7.0, -5.25, 10.0, 1.25, 1.25, "brass", dict(riv="tb")),                              # 3 眉甲
    (-4.5, -5.75, -5.25, 1.0, 2.25, 0.75, "brass", dict(trim="top")),                            # 4 面罩框 右
    (3.5, -5.75, -5.25, 1.0, 2.25, 0.75, "brass", dict(trim="top")),                             # 5 面罩框 左
    (-3.5, -5.5, -5.0, 7.0, 1.75, 0.75, "dark", dict(glow="visor")),                             # 6 发光眼罩
    (-2.75, -4.0, -4.9, 5.5, 3.0, 0.65, "iron", dict(slats=("h", 3))),                           # 7 颚部格栅
    (-4.75, -4.25, -3.25, 0.5, 4.0, 3.0, "brass", dict()),                                       # 8 颊甲 右
    (4.25, -4.25, -3.25, 0.5, 4.0, 3.0, "brass", dict()),                                        # 9 颊甲 左
    (-5.0, -7.25, -1.25, 0.5, 3.25, 1.25, "copper", dict(streak="v")),                            # 10 太阳穴管 右
    (4.5, -7.25, -1.25, 0.5, 3.25, 1.25, "copper", dict(streak="v")),                             # 11 太阳穴管 左
    (-5.25, -4.75, -1.0, 0.5, 2.0, 2.0, "brass", dict(trim="top")),                               # 12 耳轴 右
    (4.75, -4.75, -1.0, 0.5, 2.0, 2.0, "brass", dict(trim="top")),                                # 13 耳轴 左
    (-2.5, -0.5, -2.5, 5.0, 1.0, 5.0, "iron", dict()),                                           # 14 脖颈
    (-3.5, -8.25, 4.25, 7.0, 6.25, 0.5, "brass", dict(riv="tb", seam=0.5)),                       # 15 后脑护板
    # v0.6 按概念图补细节：头顶蒸汽哨阀 + 后脑冷却管
    (-0.5, -11.75, 0.25, 1.0, 1.5, 1.0, "brass", dict(trim="top")),                               # 16 头顶蒸汽哨阀
    (0.5, -11.0, 0.0, 0.75, 0.75, 2.75, "copper", dict(streak="h")),                              # 17 哨阀横管
    (-5.25, -6.25, 3.0, 0.5, 3.25, 2.0, "copper", dict(streak="v")),                              # 18 后脑冷却管 右
    (4.75, -6.25, 3.0, 0.5, 3.25, 2.0, "copper", dict(streak="v")),                               # 19 后脑冷却管 左
]

BODY = [
    (-6.0, -0.5, -3.75, 12.0, 10.5, 7.5, "steel", dict(riv="tb", seam=0.55)),                    # 0 躯干
    (-6.5, -1.25, -4.25, 13.0, 0.75, 8.5, "brass", dict()),                                      # 1 上围圈
    (-6.5, 9.0, -4.25, 13.0, 0.75, 8.5, "brass", dict()),                                        # 2 下围圈
    (-5.5, 0.25, -5.0, 11.0, 6.5, 1.25, "brass", dict(riv="corners", seam=0.3)),                  # 3 胸甲板
    (-5.0, 1.25, -5.25, 1.5, 4.5, 0.5, "copper", dict(streak="v")),                               # 4 胸口侧条 右
    (3.5, 1.25, -5.25, 1.5, 4.5, 0.5, "copper", dict(streak="v")),                                # 5 胸口侧条 左
    (-3.0, 1.25, -5.5, 6.0, 4.5, 0.75, "brass", dict(riv="corners")),                             # 6 核心宝石框
    (-1.5, 2.0, -6.0, 3.0, 3.0, 0.5, "gem", dict(glow="gem")),                                    # 7 核心蓝宝石
    (-4.75, 10.0, -3.0, 9.5, 2.5, 6.0, "iron", dict(slats=("h", 2))),                             # 8 腹部分节
    (-5.5, 11.25, -3.75, 11.0, 2.0, 7.5, "brass", dict(riv="tb")),                                # 9 腰带
    (-2.0, 11.5, -4.25, 4.0, 1.5, 0.5, "brass", dict(trim="top")),                                # 10 腰扣
    (-7.25, 11.5, -2.5, 1.5, 3.0, 5.0, "brass_d", dict(riv="tb")),                                # 11 胯甲 右
    (5.75, 11.5, -2.5, 1.5, 3.0, 5.0, "brass_d", dict(riv="tb")),                                 # 12 胯甲 左
    # v0.6 按概念图补细节：腰腹青蓝发光槽（两侧铜框）
    (-2.5, 9.75, -3.6, 0.75, 1.75, 0.5, "bronze", dict(trim="top")),                              # 13 腰腹发光槽框 右
    (1.75, 9.75, -3.6, 0.75, 1.75, 0.5, "bronze", dict(trim="top")),                              # 14 腰腹发光槽框 左
    (-1.75, 10.0, -3.65, 3.5, 1.25, 0.55, "gem", dict(glow="tube")),                              # 15 腰腹发光槽
]

BOILER = [
    (-5.25, 0.0, 3.5, 10.5, 11.5, 5.25, "copper", dict(riv="tb", streak="v", seam=0.62)),        # 0 锅炉壳
    (-4.0, -0.75, 4.25, 8.0, 0.75, 3.5, "copper", dict()),                                        # 1 顶盖
    (-5.5, 1.5, 3.25, 11.0, 1.5, 5.75, "brass", dict(riv="tb")),                                  # 2 上箍
    (-5.5, 5.0, 3.0, 11.0, 1.25, 6.25, "brass", dict(riv="mid")),                                 # 3 中箍
    (-5.5, 9.0, 3.25, 11.0, 1.5, 5.75, "brass", dict(riv="tb")),                                  # 4 下箍
    (-2.5, 3.0, 8.75, 5.0, 4.75, 0.5, "brass", dict(riv="corners")),                              # 5 炉门框
    (-2.0, 3.5, 9.0, 4.0, 3.75, 0.5, "iron", dict(glow="furnace")),                               # 6 发光炉栅
    (-4.75, 5.5, 8.75, 2.25, 2.25, 0.5, "brass", dict()),                                         # 7 压力表圈
    (-4.5, 5.75, 9.0, 1.75, 1.75, 0.5, "dark", dict(glow="dial")),                                # 8 发光表盘
    (2.75, -1.25, 6.25, 1.5, 1.5, 1.5, "brass", dict(riv="corners")),                             # 9 安全阀
    (3.25, -1.75, 6.75, 0.5, 0.5, 0.5, "copper", dict()),                                         # 10 阀杆
    (-1.5, -4.0, 5.75, 3.0, 4.25, 3.0, "brass", dict(streak="v", seam=0.35)),                     # 11 烟囱
    (-2.0, -4.5, 5.25, 4.0, 0.75, 4.0, "brass", dict(trim="top")),                                # 12 烟囱口沿
    (-1.0, -4.75, 6.25, 2.0, 0.5, 2.0, "dark", dict(glow="ember")),                               # 13 烟囱口余烬
    (-6.25, 2.5, 4.0, 0.75, 5.5, 1.5, "copper", dict(streak="v")),                                # 14 左回水管
    (-6.25, 2.5, 2.75, 0.75, 1.5, 1.5, "copper", dict()),                                         # 15 回水弯头
    (5.5, 2.5, 4.0, 0.75, 5.5, 1.5, "copper", dict(streak="v")),                                  # 16 右回水管
    (5.5, 2.5, 2.75, 0.75, 1.5, 1.5, "copper", dict()),                                           # 17 回水弯头
    # v0.6 按概念图补细节：背部两颗外露传动齿轮
    (-5.25, 3.75, 8.5, 2.0, 2.0, 0.75, "brass", dict(riv="corners")),                             # 18 背部传动齿轮 左
    (3.25, 6.25, 8.5, 2.0, 2.0, 0.75, "brass", dict(riv="corners")),                              # 19 背部传动齿轮 右
]

# 手臂/腿以枢轴为局部原点书写（右臂 cx=-1.0，右腿 cx=0），左臂/左腿由 x' = -x - w 镜像生成
CX = -1.0
RIGHT_ARM = [
    (CX - 2.5, -1.0, -2.5, 5.0, 2.75, 5.0, "iron", dict()),                                       # 0 肩关节
    (CX - 4.25, -5.0, -4.25, 8.5, 4.5, 8.5, "brass", dict(riv="tb", seam=0.45)),                  # 1 大肩甲
    (CX - 4.5, -1.25, -4.5, 9.0, 1.0, 9.0, "brass_d", dict(riv="tb")),                            # 2 肩甲下沿
    (CX - 1.0, -6.0, -4.0, 2.0, 1.0, 8.0, "brass", dict(trim="top")),                             # 3 肩甲脊
    (CX - 2.25, -5.25, -5.0, 1.25, 1.25, 0.75, "brass", dict(trim="top")),                        # 4 肩甲前钉
    (CX - 2.25, -5.25, 4.25, 1.25, 1.25, 0.75, "brass", dict(trim="top")),                        # 5 肩甲后钉
    (CX - 2.25, 0.5, -2.25, 4.5, 4.5, 4.5, "steel", dict()),                                      # 6 上臂
    (CX - 3.0, 4.0, -3.0, 6.0, 1.75, 6.0, "brass", dict(riv="tb")),                               # 7 肘环（v0.5 加大）
    (CX - 3.25, 5.75, -3.25, 6.5, 4.75, 6.5, "brass", dict(riv="tb", seam=0.5)),                  # 8 前臂（v0.5 加粗加长）
    (CX - 3.25, 5.75, -3.25, 6.5, 1.0, 6.5, "brass", dict(trim="top")),                           # 9 前臂护圈
    (CX - 3.75, 6.75, -0.75, 0.5, 3.25, 1.5, "copper", dict(streak="v")),                         # 10 前臂外侧铜管
    (CX - 3.5, 10.25, -3.5, 7.0, 3.25, 7.0, "iron", dict()),                                      # 11 大拳套（v0.5：4.5³ → 7×3.25×7）
    (CX - 3.25, 10.75, -4.0, 6.5, 2.25, 0.75, "brass", dict(trim="top")),                         # 12 指节护板（加大）
    (CX + 3.5, 10.5, -1.5, 1.25, 2.5, 3.0, "brass_d", dict(trim="top")),                          # 13 拇指（v0.5 新增）
    # v0.6 按概念图补细节：前臂两条青蓝发光导管 + 肩甲前铜边
    (CX - 2.75, 6.25, -3.65, 1.25, 3.5, 0.5, "gem", dict(glow="tube")),                           # 14 前臂发光导管 A
    (CX + 0.5, 6.25, -3.65, 1.25, 3.5, 0.5, "gem", dict(glow="tube")),                            # 15 前臂发光导管 B
    (CX - 2.25, -2.5, -4.75, 4.5, 1.0, 0.75, "copper", dict(streak="h")),                         # 16 肩甲前铜边
]

RIGHT_LEG = [
    (-2.75, 0.0, -2.75, 5.5, 5.5, 5.5, "steel", dict(riv="tb", seam=0.6)),                        # 0 大腿
    (-3.0, 0.0, -3.0, 6.0, 1.0, 6.0, "brass", dict(riv="tb")),                                    # 1 大腿箍
    (-2.75, 4.25, -3.5, 5.5, 2.5, 1.5, "brass", dict(trim="top")),                                # 2 膝甲
    (-1.25, 4.75, -4.0, 2.5, 1.5, 0.5, "brass", dict(trim="top")),                                # 3 膝钉
    (-3.0, 5.25, -3.0, 6.0, 4.5, 6.0, "brass", dict(riv="tb", seam=0.5)),                         # 4 小腿
    (-0.75, 5.5, -3.5, 1.5, 4.0, 0.5, "brass", dict(trim="top")),                                 # 5 小腿脊
    (-3.5, 5.75, -0.75, 0.5, 3.0, 1.5, "copper", dict(streak="v")),                               # 6 小腿外侧铜管
    (-2.25, 6.0, -3.25, 1.0, 1.0, 0.5, "dark", dict(glow="lamp")),                                # 7 小腿指示灯
    (-2.75, 9.5, -2.75, 5.5, 1.0, 5.5, "iron", dict()),                                           # 8 脚踝
    (-3.25, 10.25, -3.25, 6.5, 2.0, 7.25, "iron", dict(riv="tb")),                                # 9 靴子
    (-3.25, 10.5, -4.25, 6.5, 1.5, 1.0, "brass", dict(trim="top")),                               # 10 鞋头
    (-3.25, 10.5, 3.75, 6.5, 1.5, 1.0, "brass", dict(trim="top")),                                # 11 鞋跟
]


# ---------------------------------------------------------------- v0.5 升级外观部件
# 加厚黄铜装甲（up_armor）：肩甲/胸甲/护臂/腿甲/裙甲外挂一层亮黄铜板
ARMOR_BODY = [
    (-6.25, 0.25, -5.5, 2.75, 5.25, 0.75, "brass", dict(riv="corners", seam=0.5)),                 # 0 胸甲外板 右
    (3.5, 0.25, -5.5, 2.75, 5.25, 0.75, "brass", dict(riv="corners", seam=0.5)),                   # 1 胸甲外板 左
    (-7.25, -1.5, -4.75, 14.5, 1.0, 9.5, "brass", dict(riv="tb")),                                 # 2 护颈肩圈
    (-8.25, 11.25, -3.0, 1.5, 4.0, 6.0, "brass", dict(riv="tb")),                                  # 3 胯部外甲 右
    (6.75, 11.25, -3.0, 1.5, 4.0, 6.0, "brass", dict(riv="tb")),                                   # 4 胯部外甲 左
    (-2.5, 13.0, -4.25, 5.0, 2.75, 0.75, "brass", dict(riv="tb")),                                 # 5 前裙甲
]
ARMOR_ARM = [
    (CX - 5.25, -5.25, -4.5, 1.25, 5.25, 9.0, "brass", dict(riv="tb", seam=0.5)),                  # 0 肩甲外板
    (CX - 5.75, -4.25, -2.0, 0.75, 3.5, 4.0, "brass", dict(trim="top")),                           # 1 肩甲外翼
    (CX - 4.0, 5.75, -4.0, 8.0, 4.75, 8.0, "brass", dict(riv="corners", seam=0.5)),                # 2 护臂外甲（包住前臂）
    (CX - 4.5, 6.5, -1.25, 0.75, 3.5, 2.5, "brass", dict(trim="top")),                             # 3 护臂侧刃
    (CX - 3.0, 10.5, 3.25, 6.0, 1.5, 0.75, "brass", dict(trim="top")),                             # 4 拳背甲
]
ARMOR_LEG = [
    (-3.75, 0.75, -3.0, 1.25, 3.5, 6.0, "brass", dict(riv="tb")),                                  # 0 大腿侧甲
    (-3.75, 5.25, -3.0, 1.0, 4.5, 6.0, "brass", dict(riv="tb")),                                   # 1 小腿外甲
    (2.75, 5.25, -3.0, 1.0, 4.5, 6.0, "brass", dict(riv="tb")),                                    # 2 小腿内甲
    (-2.75, 4.25, -4.25, 5.5, 2.5, 1.0, "brass", dict(trim="top")),                                # 3 加厚膝甲
    (-2.75, 10.5, -4.75, 5.5, 1.5, 0.75, "brass", dict(trim="top")),                               # 4 靴面甲
]
# 蓝宝石导管（up_sapphire）：背部两根发光导管 + 锅炉顶蓝晶 + 手臂/大腿发光导管与指节晶石
TUBE_BOILER = [
    (-4.75, 2.0, 8.75, 1.25, 6.75, 1.25, "gem", dict(glow="tube")),                                # 0 背部左导管
    (3.5, 2.0, 8.75, 1.25, 6.75, 1.25, "gem", dict(glow="tube")),                                  # 1 背部右导管
    (-4.75, 8.75, 8.5, 1.25, 0.75, 1.75, "brass", dict(trim="top")),                               # 2 上接环 左
    (3.5, 8.75, 8.5, 1.25, 0.75, 1.75, "brass", dict(trim="top")),                                 # 3 上接环 右
    (-4.75, 1.25, 8.5, 1.25, 0.75, 1.75, "brass", dict()),                                         # 4 下接环 左
    (3.5, 1.25, 8.5, 1.25, 0.75, 1.75, "brass", dict()),                                           # 5 下接环 右
    (-1.25, -1.75, 4.25, 2.5, 1.0, 1.25, "gem", dict(glow="gem")),                                 # 6 锅炉顶蓝晶
]
TUBE_ARM = [
    (CX - 3.0, 0.75, -0.75, 0.75, 4.0, 1.5, "gem", dict(glow="tube")),                             # 0 上臂发光导管
    (CX - 1.25, 11.0, -4.25, 2.5, 1.75, 0.5, "gem", dict(glow="gem")),                             # 1 指节晶石
]
TUBE_LEG = [
    (-0.75, 1.25, -3.25, 1.5, 2.75, 0.5, "gem", dict(glow="tube")),                                # 0 大腿前导管
]# v0.8 高压冷凝器（up_condenser）：锅炉背后加挂一排散热栅 + 冰绿色冷凝发光槽 + 两侧冷凝回流管
CONDENSER_BOILER = [
    (-5.25, 9.5, 8.25, 10.5, 2.75, 1.25, "iron", dict(slats=("v", 9), trim="top", riv="tb")),     # 0 散热栅格
    (-5.75, 9.25, 8.25, 11.5, 0.5, 1.75, "brass", dict(riv="tb")),                                 # 1 上压条
    (-5.75, 12.0, 8.25, 11.5, 0.75, 1.75, "brass", dict(riv="tb")),                                # 2 下托架
    (-5.0, 10.25, 9.5, 10.0, 0.75, 0.5, "dark", dict(glow="condense")),                            # 3 冷凝发光槽
    (-6.25, 9.25, 8.0, 0.75, 3.5, 0.75, "copper", dict(streak="v")),                               # 4 左侧冷凝管
    (5.5, 9.25, 8.0, 0.75, 3.5, 0.75, "copper", dict(streak="v")),                                 # 5 右侧冷凝管
]



def mirror_boxes(boxes):
    out = []
    for (x, y, z, w, h, d, mat, st) in boxes:
        out.append((q(-x - w), q(y), q(z), q(w), q(h), q(d), mat, st))
    return out


def snap_boxes(boxes):
    out = []
    for (x, y, z, w, h, d, mat, st) in boxes:
        out.append((q(x), q(y), q(z), q(w), q(h), q(d), mat, st))
    return out


BASE_PART_COUNT = 7   # 前 7 个是初代机甲本体，之后的都是升级外观部件（按 ClientMech flags 条件渲染）
PARTS = [
    ("head", 0.0, 0.0, 0.0, snap_boxes(HEAD)),
    ("body", 0.0, 0.0, 0.0, snap_boxes(BODY)),
    ("boiler", 0.0, 0.0, 0.0, snap_boxes(BOILER)),
    ("right_arm", -5.0, 2.0, 0.0, snap_boxes(RIGHT_ARM)),
    ("left_arm", 5.0, 2.0, 0.0, mirror_boxes(snap_boxes(RIGHT_ARM))),
    ("right_leg", -1.9, 12.0, 0.0, snap_boxes(RIGHT_LEG)),
    ("left_leg", 1.9, 12.0, 0.0, mirror_boxes(snap_boxes(RIGHT_LEG))),
    # ---- 加厚黄铜装甲
    ("up_armor_body", 0.0, 0.0, 0.0, snap_boxes(ARMOR_BODY)),
    ("up_armor_right_arm", -5.0, 2.0, 0.0, snap_boxes(ARMOR_ARM)),
    ("up_armor_left_arm", 5.0, 2.0, 0.0, mirror_boxes(snap_boxes(ARMOR_ARM))),
    ("up_armor_right_leg", -1.9, 12.0, 0.0, snap_boxes(ARMOR_LEG)),
    ("up_armor_left_leg", 1.9, 12.0, 0.0, mirror_boxes(snap_boxes(ARMOR_LEG))),
    # ---- 蓝宝石导管
    ("up_sapphire_boiler", 0.0, 0.0, 0.0, snap_boxes(TUBE_BOILER)),
    ("up_sapphire_right_arm", -5.0, 2.0, 0.0, snap_boxes(TUBE_ARM)),
    ("up_sapphire_left_arm", 5.0, 2.0, 0.0, mirror_boxes(snap_boxes(TUBE_ARM))),
    ("up_sapphire_right_leg", -1.9, 12.0, 0.0, snap_boxes(TUBE_LEG)),
    ("up_sapphire_left_leg", 1.9, 12.0, 0.0, mirror_boxes(snap_boxes(TUBE_LEG))),
    # ---- 高压冷凝器（v0.8）
    ("up_condenser_boiler", 0.0, 0.0, 0.0, snap_boxes(CONDENSER_BOILER)),
]


# ------------------------------------------------------------------ 贴图绘制工具
def face_rects(u, v, tw, th, td):
    """原版 Cuboid 的盒式 UV 展开，全部以 texel 为单位"""
    return {
        "top":    (u + td, v, tw, td),
        "bottom": (u + td + tw, v, tw, td),
        "right":  (u, v + td, td, th),
        "front":  (u + td, v + td, tw, th),
        "left":   (u + td + tw, v + td, td, th),
        "back":   (u + td + tw + td, v + td, tw, th),
    }


def dot(img, cx, cy, rad, rgb, spec=True, dark=(0, 0, 0)):
    """画一颗铆钉：rad=1 → 3x3，rad=2 → 5x5"""
    H, W = img.shape[:2]
    for dy in range(-rad, rad + 1):
        for dx in range(-rad, rad + 1):
            if dx * dx + dy * dy > rad * rad + 1:
                continue
            x, y = cx + dx, cy + dy
            if not (0 <= x < W and 0 <= y < H):
                continue
            d = math.hypot(dx, dy) / (rad + 0.001)
            if d > 0.8:
                c = blend(rgb, dark, 0.55)
            else:
                c = blend(rgb, (255, 255, 255), 0.25 - 0.3 * d)
            img[y, x] = (c[0], c[1], c[2], 255)
    if spec and rad >= 1:
        x, y = cx - rad // 2, cy - rad // 2
        if 0 <= x < W and 0 <= y < H:
            img[y, x, :3] = 255


def paint_face(img, gimg, x0, y0, rw, rh, face, mat, style, rng):
    if rw <= 0 or rh <= 0:
        return
    m = MATS[mat]
    base = np.array(m["base"], dtype=np.float64)
    light = np.array(m["light"], dtype=np.float64)
    dark = np.array(m["dark"], dtype=np.float64)
    hi = np.array(m["hi"], dtype=np.float64)

    ys = (np.arange(rh)[:, None] + 0.5) / rh          # 0 顶 → 1 底
    xs = (np.arange(rw)[None, :] + 0.5) / rw          # 0 左 → 1 右
    shade = FACE_SHADE.get(face, 1.0)
    lum = (1.10 - 0.30 * ys) * (1.03 - 0.10 * xs) * shade      # 顶部亮、底部暗、左侧受光
    # 基础渐变：暗部→中间调→高光 三段混色
    t = np.clip((lum - 0.55) / 0.75, 0.0, 1.0)
    col = dark[None, None, :] * (1 - t[..., None]) + base[None, None, :] * t[..., None]
    hl = np.clip((lum - 1.02) / 0.28, 0.0, 1.0)
    col = col + (light[None, None, :] - col) * (hl[..., None] * 0.55)
    # 细腻的逐像素抖动（±4），模拟喷漆/磨砂金属
    jit = rng.integers(-4, 5, size=(rh, rw, 1)).astype(np.float64)
    col = col + jit * (0.6 + 0.4 * (1 - t[..., None] * 0.3))

    # 横向拉丝（金属纹理）
    if style.get("streak") == "v":
        streak_ix = (np.arange(rw) % 4)
        s = np.where(streak_ix == 1, 10.0, np.where(streak_ix == 3, -8.0, 0.0))
        col = col + s[None, :, None]
        cxp = rw * 0.30
        band = np.exp(-((np.arange(rw)[None, :] - cxp) ** 2) / (2 * (rw * 0.07) ** 2))
        col = col + (hi[None, None, :] - col) * (band[..., None] * 0.38)
    elif style.get("streak") == "h":
        streak_iy = (np.arange(rh) % 4)
        s = np.where(streak_iy == 1, 8.0, np.where(streak_iy == 3, -6.0, 0.0))
        col = col + s[:, None, None]
        cyp = rh * 0.30
        band = np.exp(-((np.arange(rh)[:, None] - cyp) ** 2) / (2 * (rh * 0.07) ** 2))
        col = col + (hi[None, None, :] - col) * (band[..., None] * 0.35)

    # 顶边亮 / 底边暗（倒角）
    if rh >= 6:
        col[0:2, :, :] = col[0:2, :, :] + 26
        col[2:3, :, :] = col[2:3, :, :] + 10
        col[-2:, :, :] = col[-2:, :, :] - 34
        col[-3:-2, :, :] = col[-3:-2, :, :] - 14
    if rw >= 6:
        col[:, 0:2, :] = col[:, 0:2, :] + 16
        col[:, -2:, :] = col[:, -2:, :] - 24

    sub = np.clip(col, 0, 255).astype(np.uint8)
    img[y0:y0 + rh, x0:x0 + rw, :3] = sub
    img[y0:y0 + rh, x0:x0 + rw, 3] = 255

    # ---------------- 细节层（在 uint8 上直接画）
    rect = img[max(0, y0):y0 + rh, max(0, x0):x0 + rw]  # 视图

    def put(px, py, rgb, a=255):
        gx, gy = x0 + px, y0 + py
        if 0 <= px < rw and 0 <= py < rh:
            img[gy, gx, :3] = np.clip(rgb, 0, 255)
            img[gy, gx, 3] = a

    def get(px, py):
        return tuple(int(v) for v in img[y0 + py, x0 + px, :3])

    # 面板接缝
    seam = style.get("seam")
    if seam is not None and rh >= 10:
        sy = int(round(seam * rh))
        for dx in range(rw):
            c = get(dx, sy)
            put(dx, sy, tuple(int(v * 0.45) for v in c))
            if sy + 1 < rh:
                c2 = get(dx, sy + 1)
                put(dx, sy + 1, blend(c2, (255, 255, 255), 0.18))

    # 格栅条
    slats = style.get("slats")
    if slats:
        mode, n = slats
        if mode == "h" and rh >= 8:
            for i in range(1, n):
                gy = int(round(rh * i / n))
                for dx in range(1, rw - 1):
                    c = get(dx, gy)
                    put(dx, gy, tuple(int(v * 0.30) for v in c))
                if gy + 1 < rh:
                    for dx in range(1, rw - 1):
                        c = get(dx, gy + 1)
                        put(dx, gy + 1, tuple(int(min(255, v * 1.25 + 6)) for v in c))
        elif mode == "v" and rw >= 8:
            for i in range(1, n):
                gx = int(round(rw * i / n))
                for dy in range(1, rh - 1):
                    c = get(gx, dy)
                    put(gx, dy, tuple(int(v * 0.30) for v in c))

    # 顶部亮边
    trim = style.get("trim")
    if trim == "top" and rh >= 4:
        for dx in range(rw):
            for dy in range(min(3, rh)):
                c = get(dx, dy)
                w = (1.0 - dy / 3.0) * 0.55
                put(dx, dy, blend(c, m["hi"], w))
    elif trim == "bottom" and rh >= 4:
        for dx in range(rw):
            for dy in range(max(0, rh - 3), rh):
                c = get(dx, dy)
                w = ((dy - (rh - 3)) / 3.0 + 0.35) * 0.45
                put(dx, dy, blend(c, m["light"], w))

    # 铆钉
    riv = style.get("riv")
    if riv and rw >= 8 and rh >= 8:
        rad = 1 if min(rw, rh) < 22 else 2
        inset = rad + 3
        if riv == "corners":
            pts = [(inset, inset), (rw - inset - 1, inset), (inset, rh - inset - 1), (rw - inset - 1, rh - inset - 1)]
        elif riv == "tb":
            pts = [(inset, inset), (rw - inset - 1, inset), (inset, rh - inset - 1), (rw - inset - 1, rh - inset - 1)]
            n = max(0, rw // 18)
            for i in range(1, n + 1):
                px = int(round(rw * i / (n + 1)))
                pts.append((px, inset))
                pts.append((px, rh - inset - 1))
        elif riv == "mid":
            pts = [(inset, rh // 2), (rw - inset - 1, rh // 2)]
            n = max(0, rw // 18)
            for i in range(1, n + 1):
                pts.append((int(round(rw * i / (n + 1))), rh // 2))
        else:
            pts = []
        rgb = blend(m["light"], m["hi"], 0.45)
        for (px, py) in pts:
            dot(img, x0 + px, y0 + py, rad, rgb, dark=m["dark"])

    # ---------------- 发光贴图绘制
    glow = style.get("glow")
    if glow:
        paint_glow(gimg, x0, y0, rw, rh, face, glow, rng)


def paint_glow(gimg, x0, y0, rw, rh, face, glow, rng):
    H, W = gimg.shape[:2]
    ys = (np.arange(rh)[:, None] + 0.5) / rh
    xs = (np.arange(rw)[None, :] + 0.5) / rw
    out = np.zeros((rh, rw, 4), dtype=np.uint8)

    if glow == "visor":
        # 青色发光眼罩：中心亮白，两侧深青；正中一道竖直细缝把眼罩分成两片“眼睛”
        ex = np.abs(xs - 0.5)
        core = np.exp(-((ex / 0.22) ** 2)) * np.exp(-(((ys - 0.5) / 0.36) ** 2))
        r = 20 + 170 * core
        g = 150 + 100 * core
        b = 185 + 68 * core
        a = np.full((rh, rw), 255)
        split = ex < 0.028
        a = np.where(split, 0, a)
        edge_y = (ys < 0.06) | (ys > 0.94)
        a = np.where(edge_y, 0, a)
        out[..., 0] = np.clip(r, 0, 255)
        out[..., 1] = np.clip(g, 0, 255)
        out[..., 2] = np.clip(b, 0, 255)
        out[..., 3] = a
    elif glow == "gem":
        # 六边形切割的蓝宝石：径向渐变 + 切面高光十字
        dx = xs - 0.5
        dy = ys - 0.5
        hexd = np.maximum(np.abs(dx), np.abs(dy) * 1.1 + np.abs(dx) * 0.5) * 2.0
        rad = np.sqrt(dx * dx + dy * dy) * 2.0
        t = np.clip(1.15 - rad, 0, 1)
        r = 10 + 205 * (t ** 2.4)
        g = 120 + 130 * (t ** 1.1)
        b = 150 + 100 * (t ** 1.1)
        facet = (np.abs(np.abs(dx) - np.abs(dy)) < 0.045) & (rad < 0.92)
        r = np.where(facet, 235, r)
        g = np.where(facet, 255, g)
        b = np.where(facet, 255, b)
        a = np.where(hexd <= 1.02, 255, 0)
        a = np.where(hexd > 0.93, 120, a)
        out[..., 0] = np.clip(r, 0, 255)
        out[..., 1] = np.clip(g, 0, 255)
        out[..., 2] = np.clip(b, 0, 255)
        out[..., 3] = a
    elif glow == "furnace":
        # 炉栅后的火焰：下方炽黄、上方暗红，纵向火舌 + 竖向铁栏（透明）
        n_bars = 5
        for i in range(rw):
            fx = (i + 0.5) / rw
            bar_phase = (fx * n_bars) % 1.0
            if bar_phase < 0.26:      # 铁栏 → 透明
                continue
            for j in range(rh):
                fy = (j + 0.5) / rh
                flame_t = np.clip(1.0 - fy * 1.05, 0, 1)       # 底 1 → 顶 0
                flick = 0.82 + 0.18 * math.sin(fx * 23.0 + fy * 9.0) + rng.uniform(-0.06, 0.06)
                tt = np.clip(flame_t * flick, 0, 1)
                r = 255
                g = 70 + 180 * (tt ** 1.25)
                b = 10 + 95 * (tt ** 3.2)
                out[j, i] = (int(min(255, r)), int(min(255, g)), int(min(255, b)), 255)
        # 零星飞溅的火星
        for _ in range(max(3, rw * rh // 60)):
            j = rng.integers(0, rh)
            i = rng.integers(0, rw)
            out[j, i] = (255, 230, 140, 255)
    elif glow == "dial":
        # 发光表盘：青白盘面 + 暗色刻度 + 亮白指针
        dx = xs - 0.5
        dy = ys - 0.5
        rad = np.sqrt(dx * dx + dy * dy)
        on = rad <= 0.43
        r = 120 + 110 * np.clip(1 - rad * 2.2, 0, 1)
        g = 225 + 30 * np.clip(1 - rad * 2.2, 0, 1)
        b = 225 + 30 * np.clip(1 - rad * 2.2, 0, 1)
        a = np.where(on, 255, 0)
        # 刻度环：距离环带 0.34~0.40
        ring = (rad > 0.34) & (rad < 0.40)
        r = np.where(ring, 25, r)
        g = np.where(ring, 80, g)
        b = np.where(ring, 95, b)
        out[..., 0] = np.clip(r, 0, 255)
        out[..., 1] = np.clip(g, 0, 255)
        out[..., 2] = np.clip(b, 0, 255)
        out[..., 3] = a
        # 指针：从中心指向右上（-65°）
        cx, cy = rw / 2.0, rh / 2.0
        ang = math.radians(-55)
        L = min(rw, rh) * 0.36
        for s in np.linspace(0, 1, int(L * 2) + 1):
            px = int(round(cx + math.cos(ang) * L * s))
            py = int(round(cy + math.sin(ang) * L * s))
            if 0 <= px < rw and 0 <= py < rh:
                if out[py, px, 3] > 0:
                    out[py, px] = (255, 60, 30, 255)
                    if px + 1 < rw:
                        out[py, px + 1] = (255, 90, 50, 255)
        for j in range(cy.__int__() - 1, int(cy) + 2):
            for i in range(int(cx) - 1, int(cx) + 2):
                if 0 <= i < rw and 0 <= j < rh:
                    out[j, i] = (255, 255, 255, 255)
    elif glow == "ember":
        # 烟囱口余烬：炽热橙色斑块
        r = np.full((rh, rw), 255.0)
        g = 120 + 110 * np.clip(1 - ys * 1.1, 0, 1) + rng.integers(-25, 26, size=(rh, rw))
        b = 25 + 40 * np.clip(1 - ys, 0, 1)
        out[..., 0] = np.clip(r, 0, 255)
        out[..., 1] = np.clip(g, 0, 255)
        out[..., 2] = np.clip(b, 0, 255)
        out[..., 3] = 255
    elif glow == "tube":
        # v0.5 蓝宝石导管：通体发光，中央一条白热芯线 + 两侧青色辉光
        core = np.exp(-(((xs - 0.5) / 0.26) ** 2))
        r = 20 + 150 * core
        g = 150 + 105 * core
        b = 205 + 50 * core
        out[..., 0] = np.clip(r, 0, 255)
        out[..., 1] = np.clip(g, 0, 255)
        out[..., 2] = np.clip(b, 0, 255)
        out[..., 3] = 255
    elif glow == "condense":
        # v0.8 高压冷凝器：冰薄荷色冷凝芯线
        core = np.exp(-(((ys - 0.5) / 0.34) ** 2))
        r = 30 + 130 * core
        g = 170 + 80 * core
        b = 140 + 100 * core
        out[..., 0] = np.clip(r, 0, 255)
        out[..., 1] = np.clip(g, 0, 255)
        out[..., 2] = np.clip(b, 0, 255)
        out[..., 3] = 255
    elif glow == "lamp":
        core = np.exp(-(((xs - 0.5) / 0.3) ** 2 + ((ys - 0.5) / 0.3) ** 2))
        r = 40 + 180 * core
        g = 190 + 65 * core
        b = 215 + 40 * core
        out[..., 0] = np.clip(r, 0, 255)
        out[..., 1] = np.clip(g, 0, 255)
        out[..., 2] = np.clip(b, 0, 255)
        out[..., 3] = 255

    # 写入（只覆盖 alpha>0 的像素）
    dst = gimg[y0:y0 + rh, x0:x0 + rw]
    m = out[..., 3] > 0
    dst[m] = out[m]


# ------------------------------------------------------------------ 打包 + 生成贴图
def build_textures():
    rng = np.random.default_rng(20261224)
    # 1) 收集所有 boxes 并货架打包
    all_items = []  # (part_idx, box_idx, box)
    for pi, (pname, px, py, pz, boxes) in enumerate(PARTS):
        for bi, box in enumerate(boxes):
            all_items.append((pi, bi, box))
    meta = []
    for (pi, bi, (x, y, z, w, h, d, mat, st)) in all_items:
        tw, th, td = int(round(w * D)), int(round(h * D)), int(round(d * D))
        meta.append(dict(pi=pi, bi=bi, tw=tw, th=th, td=td, fw=2 * td + 2 * tw, fh=td + th))
    order = sorted(range(len(meta)), key=lambda i: (-meta[i]["fh"], -meta[i]["fw"]))

    def align(t):
        # 原版 Cuboid 的 UV 原点必须是整数：textureScale=1/D 会把 uv 乘 D，
        # 所以打包出的 u/v 必须对齐到 D 的整数倍（uv(u//D, v//D) 才能 1:1 落回原位）。
        return ((t + D - 1) // D) * D

    x = align(PAD)
    y = align(PAD)
    shelf_h = 0
    for i in order:
        m = meta[i]
        if x + m["fw"] + PAD > ATLAS:
            x = align(PAD)
            y = align(y + shelf_h + PAD)
            shelf_h = 0
        if y + m["fh"] + PAD > ATLAS:
            raise RuntimeError("图集溢出: need > %d" % ATLAS)
        assert x % D == 0 and y % D == 0, (x, y)
        m["u"], m["v"] = x, y
        x = align(x + m["fw"] + PAD)
        shelf_h = max(shelf_h, m["fh"])
    print("[pack] boxes=%d  used height=%d / %d  fill=%.1f%%" % (
        len(meta), y + shelf_h + PAD, ATLAS,
        100.0 * sum(m["fw"] * m["fh"] for m in meta) / (ATLAS * ATLAS)))

    base = np.zeros((ATLAS, ATLAS, 4), dtype=np.uint8)
    glow = np.zeros((ATLAS, ATLAS, 4), dtype=np.uint8)

    # v0.8：前 LEGACY_BOX_COUNT(=153) 个盒子沿用原 rng 流（像素与 v0.5~v0.7 完全一致），新增部件用独立 rng 流
    LEGACY_BOX_COUNT = 153
    rng2 = np.random.default_rng(20261225)
    for i in order:
        m = meta[i]
        pi, bi, box = all_items[i]
        x, y, z, w, h, d, mat, st = box
        rects = face_rects(m["u"], m["v"], m["tw"], m["th"], m["td"])
        r = rng if i < LEGACY_BOX_COUNT else rng2
        for face, (fx, fy, rw, rh) in rects.items():
            paint_face(base, glow, fx, fy, rw, rh, face, mat, st, r)
        m["box"] = box

    os.makedirs(TEX_DIR, exist_ok=True)
    Image.fromarray(base, "RGBA").save(os.path.join(TEX_DIR, "mech.png"))
    Image.fromarray(glow, "RGBA").save(os.path.join(TEX_DIR, "mech_glow.png"))
    print("[tex] mech.png / mech_glow.png saved:", ATLAS, "x", ATLAS)
    return meta, all_items, base, glow


# ------------------------------------------------------------------ Java 输出
def fmt(v):
    s = ("%.2f" % v).rstrip("0").rstrip(".")
    if s in ("", "-0"):
        s = "0"
    return s + "F"


def emit_java(meta, all_items):
    # 组织 part → lines
    by_part = {i: [] for i in range(len(PARTS))}
    for i, m in enumerate(meta):
        pi, bi, box = all_items[i]
        x, y, z, w, h, d, mat, st = box
        by_part[pi].append((m["u"], m["v"], x, y, z, w, h, d))

    lines = []
    lines.append("package com.brassheart.client;")
    lines.append("")
    lines.append("import net.minecraft.client.model.Dilation;")
    lines.append("import net.minecraft.client.model.ModelData;")
    lines.append("import net.minecraft.client.model.ModelPart;")
    lines.append("import net.minecraft.client.model.ModelPartBuilder;")
    lines.append("import net.minecraft.client.model.ModelPartData;")
    lines.append("import net.minecraft.client.model.ModelTransform;")
    lines.append("import net.minecraft.client.model.TexturedModelData;")
    lines.append("import net.minecraft.client.network.AbstractClientPlayerEntity;")
    lines.append("import net.minecraft.client.render.VertexConsumer;")
    lines.append("import net.minecraft.client.render.entity.model.EntityModel;")
    lines.append("import net.minecraft.client.util.math.MatrixStack;")
    lines.append("")
    lines.append("/**")
    lines.append(" * 蒸汽朋克机甲外甲模型 v0.5（由 tools/gen_mech_model.py 自动生成，请勿手改）。")
    lines.append(" * %d 个 cuboid + %d×%d 贴图图集（密度 %d texel/单位），发光细节见 mech_glow.png。" % (
        len(meta), ATLAS, ATLAS, D))
    lines.append(" * 骨架枢轴与玩家原生模型一致，直接复制玩家模型的摆动角度。")
    lines.append(" */")
    def camel(name):
        parts_ = name.split("_")
        return parts_[0] + "".join(p[:1].upper() + p[1:] for p in parts_[1:])

    field_names = [camel(p[0]) for p in PARTS]
    base_fields = field_names[:BASE_PART_COUNT]
    lines.append("public class MechModel extends EntityModel<AbstractClientPlayerEntity> {")
    for fn in field_names:
        lines.append("    public final ModelPart %s;" % fn)
    lines.append("")
    lines.append("    public MechModel(ModelPart root) {")
    for fn, p in zip(field_names, PARTS):
        lines.append('        this.%s = root.getChild("%s");' % (fn, p[0]))
    lines.append("    }")
    lines.append("")
    lines.append("    public static TexturedModelData getTexturedModelData() {")
    lines.append("        ModelData data = new ModelData();")
    lines.append("        ModelPartData root = data.getRoot();")
    lines.append("")
    for pi, (pname, px, py, pz, boxes) in enumerate(PARTS):
        lines.append("        root.addChild(\"%s\", ModelPartBuilder.create()" % pname)
        rows = by_part[pi]
        for k, (u, v, x, y, z, w, h, d) in enumerate(rows):
            tail = ""  # 链式调用，行间无逗号
            assert u % D == 0 and v % D == 0
            # 关键：原版 Cuboid 的盒式 UV 覆盖面积 = 尺寸(单位) × 1 texel，和贴图分辨率无关。
            # 想拿到 D texel/单位，必须用 (Dilation, textureScaleX, textureScaleY)=(0, 1/D, 1/D)
            # 的 cuboid 重载：它把 UV 原点和覆盖面积同时放大 D 倍（实测 1.20.1：
            # squish = texW * textureScale，Quad 顶点 uv = rect / squish）。
            lines.append("                        .uv(%d, %d).cuboid(%s, %s, %s, %s, %s, %s, new Dilation(0.0F), %s, %s)%s" % (
                u // D, v // D, fmt(x), fmt(y), fmt(z), fmt(w), fmt(h), fmt(d),
                fmt(1.0 / D), fmt(1.0 / D), tail))
        lines.append("                , ModelTransform.pivot(%s, %s, %s));" % (fmt(px), fmt(py), fmt(pz)))
        lines.append("")
    lines.append("        return TexturedModelData.of(data, %d, %d);" % (ATLAS, ATLAS))
    lines.append("    }")
    lines.append("")
    lines.append("    @Override")
    lines.append("    public void setAngles(AbstractClientPlayerEntity entity, float limbAngle, float limbDistance,")
    lines.append("                          float animationProgress, float headYaw, float headPitch) {")
    lines.append("        // 角度由 MechFeatureRenderer 从玩家模型复制")
    lines.append("    }")
    lines.append("")
    lines.append("    @Override")
    lines.append("    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay,")
    lines.append("                       float red, float green, float blue, float alpha) {")
    lines.append("        // 只画初代本体；升级部件（upArmor*/upSapphire*）由 MechFeatureRenderer 按升级状态逐件调用 render")
    for fn in base_fields:
        lines.append("        this.%s.render(matrices, vertices, light, overlay, red, green, blue, alpha);" % fn)
    lines.append("    }")
    lines.append("}")
    out_java = os.path.join(JAVA_DIR, "MechModel.java")
    with open(out_java, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    print("[java] wrote", out_java, len(lines), "lines")


# ------------------------------------------------------------------ 软件光栅化预览
def gather_world_boxes(all_items):
    """把全部 cuboid 转为世界坐标 (x0,y0,z0,x1,y1,z1) 及贴图 UV 信息"""
    wb = []
    for i, m in enumerate(all_items):
        # meta 顺序 == all_items 顺序，但 uv 存在 meta 里
        pass
    return wb


def render_view(meta, all_items, base, glow, yaw_deg=0.0, S=9.0, crop=None, bg_top=(46, 52, 66), bg_bot=(20, 22, 30), part_filter=None):
    """
    meta[i]['uv'] 对应 all_items[i]。
    crop: None 或 (xmin, ymin, xmax, ymax) 模型世界坐标（y 向下，模型头顶约 -10.5、脚底 24.5）
    返回 PIL.Image
    """
    if crop is None:
        crop = (-13.0, -11.0, 13.0, 25.2)
    xmin, ymin, xmax, ymax = crop
    W = int(math.ceil((xmax - xmin) * S))
    H = int(math.ceil((ymax - ymin) * S))
    canvas = np.zeros((H, W, 3), dtype=np.float32)
    # 背景垂直渐变
    for yy in range(H):
        tt = yy / max(H - 1, 1)
        canvas[yy, :, :] = np.array(bg_top) * (1 - tt) + np.array(bg_bot) * tt
    zbuf = np.full((H, W), -1e9, dtype=np.float32)

    th = math.radians(yaw_deg)
    ct, st = math.cos(th), math.sin(th)

    def to_screen(p):
        x, y, z = p
        xr = x * ct + z * st
        zr = -x * st + z * ct
        sx = (xr - xmin) * S
        sy = (y - ymin) * S
        depth = -zr           # 越大越靠近相机（相机在 -Z 一侧看向 +Z）
        return sx, sy, depth

    def draw_quad(pts, fu, fv, rect, glow_pass=False):
        rx, ry, rw, rh = rect
        scr = [to_screen(p) for p in pts]
        for tri_idx in ((0, 1, 2), (0, 2, 3)):
            a, b, c = [scr[k] for k in tri_idx]
            (ax, ay, ad), (bx, by, bd), (cx_, cy_, cd) = a, b, c
            fxa, fya = fu[tri_idx[0]], fv[tri_idx[0]]
            fxb, fyb = fu[tri_idx[1]], fv[tri_idx[1]]
            fxc, fyc = fu[tri_idx[2]], fv[tri_idx[2]]
            minx = int(max(0, math.floor(min(ax, bx, cx_))))
            maxx = int(min(W - 1, math.ceil(max(ax, bx, cx_))))
            miny = int(max(0, math.floor(min(ay, by, cy_))))
            maxy = int(min(H - 1, math.ceil(max(ay, by, cy_))))
            if maxx < minx or maxy < miny:
                continue
            denom = (by - cy_) * (ax - cx_) + (cx_ - bx) * (ay - cy_)
            if abs(denom) < 1e-9:
                continue
            X, Y = np.meshgrid(np.arange(minx, maxx + 1) + 0.5, np.arange(miny, maxy + 1) + 0.5)
            w0 = ((by - cy_) * (X - cx_) + (cx_ - bx) * (Y - cy_)) / denom
            w1 = ((cy_ - ay) * (X - cx_) + (ax - cx_) * (Y - cy_)) / denom
            w2 = 1.0 - w0 - w1
            inside = (w0 >= -1e-4) & (w1 >= -1e-4) & (w2 >= -1e-4)
            if not inside.any():
                continue
            depth = w0 * ad + w1 * bd + w2 * cd
            fu_p = w0 * fxa + w1 * fxb + w2 * fxc
            fv_p = w0 * fya + w1 * fyb + w2 * fyc
            tx = np.clip((rx + np.clip(fu_p, 0, 0.9999) * rw).astype(np.int32), 0, ATLAS - 1)
            ty = np.clip((ry + np.clip(fv_p, 0, 0.9999) * rh).astype(np.int32), 0, ATLAS - 1)
            sub_z = zbuf[miny:maxy + 1, minx:maxx + 1]
            sub_c = canvas[miny:maxy + 1, minx:maxx + 1]
            if not glow_pass:
                tex = base[ty, tx]
                ok = inside & (tex[..., 3] > 127) & (depth > sub_z)
                if ok.any():
                    sub_z[ok] = depth[ok]
                    sub_c[ok] = tex[ok][:, :3]
            else:
                tex = glow[ty, tx]
                ok = inside & (tex[..., 3] > 0) & (depth >= sub_z - 1e-3)
                if ok.any():
                    vals = sub_c[ok] + tex[ok][:, :3].astype(np.float32)
                    sub_c[ok] = np.clip(vals, 0, 255)

    # 收集几何并绘制（先全部底图，再全部发光层）
    quads = []
    for i, m in enumerate(meta):
        pi, bi, (x, y, z, w, h, d, mat, sty) = all_items[i]
        if part_filter is not None and pi not in part_filter:
            continue
        _, px, py, pz, _ = PARTS[pi]
        x0, y0, z0 = x + px, y + py, z + pz
        x1, y1, z1 = x0 + w, y0 + h, z0 + d
        rects = face_rects(m["u"], m["v"], m["tw"], m["th"], m["td"])
        # 每个面: 4 个角点 + fu/fv
        quads.append(([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)],
                      [0, 1, 1, 0], [0, 0, 1, 1], rects["front"]))
        quads.append(([(x1, y0, z1), (x0, y0, z1), (x0, y1, z1), (x1, y1, z1)],
                      [0, 1, 1, 0], [0, 0, 1, 1], rects["back"]))
        # 以下朝向按 1.20.1 ModelPart$Cuboid 运行时顶点 UV 实测反推：
        # 顶/底面的贴图 v=0 在 +z（背面）一侧；x0（右）侧面的贴图 u=0 在 +z 一侧。
        quads.append(([(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)],
                      [0, 1, 1, 0], [1, 1, 0, 0], rects["top"]))
        quads.append(([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
                      [0, 1, 1, 0], [1, 1, 0, 0], rects["bottom"]))
        quads.append(([(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)],
                      [1, 0, 0, 1], [0, 0, 1, 1], rects["right"]))
        quads.append(([(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)],
                      [0, 1, 1, 0], [0, 0, 1, 1], rects["left"]))
    for (pts, fu, fv, rect) in quads:
        draw_quad(pts, fu, fv, rect, glow_pass=False)
    for (pts, fu, fv, rect) in quads:
        # 只有带发光贴图的盒面才需要画一遍发光层
        if glow[rect[1]:rect[1] + rect[3], rect[0]:rect[0] + rect[2], 3].max() > 0:
            draw_quad(pts, fu, fv, rect, glow_pass=True)

    return Image.fromarray(np.clip(canvas, 0, 255).astype(np.uint8), "RGB")


def part_indices(name_prefix):
    return {i for i, p in enumerate(PARTS) if p[0].startswith(name_prefix)}


def make_preview(meta, all_items, base, glow):
    os.makedirs(PREVIEW_DIR, exist_ok=True)
    base_ix = set(range(BASE_PART_COUNT))
    armor_ix = base_ix | part_indices("up_armor")
    sap_ix = base_ix | part_indices("up_sapphire")
    cond_ix = base_ix | part_indices("up_condenser")
    full_ix = set(range(len(PARTS)))

    # 1) 初代本体四视图（v0.5 拳头加大后）
    panels = [
        render_view(meta, all_items, base, glow, yaw_deg=0, S=8.5, part_filter=base_ix),
        render_view(meta, all_items, base, glow, yaw_deg=-38, S=8.5, part_filter=base_ix),
        render_view(meta, all_items, base, glow, yaw_deg=180, S=8.5, part_filter=base_ix),
    ]
    closeup = render_view(meta, all_items, base, glow, yaw_deg=-18, S=19.0,
                          crop=(-11.0, -11.0, 11.0, 12.5), bg_top=(40, 46, 60), bg_bot=(20, 22, 30),
                          part_filter=base_ix)
    gap = 10
    W = sum(p.width for p in panels) + gap * (len(panels) + 1) + closeup.width + gap
    H = max(max(p.height for p in panels), closeup.height) + gap * 2
    out = Image.new("RGB", (W, H), (16, 18, 26))
    x = gap
    for p in panels:
        out.paste(p, (x, gap + (H - gap * 2 - p.height) // 2))
        x += p.width + gap
    out.paste(closeup, (x, gap + (H - gap * 2 - closeup.height) // 2))
    path = os.path.join(PREVIEW_DIR, "14_brassheart_v0.4_机甲新模型.png")
    out.save(path)
    print("[preview] saved", path, out.size)

    # 2) v0.5 四种形态图鉴：初代 / +蓝宝石导管 / +加厚黄铜装甲 / 完全体（两视角：正面偏侧 + 背面偏侧）
    forms = [
        ("Lv.1  STANDARD", base_ix),
        ("Lv.2  + SAPPHIRE CONDUIT", sap_ix),
        ("Lv.2  + BRASS ARMOR", armor_ix),
        ("Lv.3  + CONDENSER", cond_ix),
        ("Lv.4  FULL UPGRADE", full_ix),
    ]
    S = 4.8
    crop = (-15.0, -11.5, 15.0, 27.5)
    cellw = int(math.ceil((crop[2] - crop[0]) * S))
    cellh = int(math.ceil((crop[3] - crop[1]) * S))
    head_h = 26
    label_h = 22
    g2 = 8
    W2 = g2 + len(forms) * (cellw * 2 + g2)
    H2 = g2 + head_h + cellh + label_h + g2
    sheet = Image.new("RGB", (W2, H2), (14, 16, 24))
    drw = ImageDraw.Draw(sheet)
    for i, (label, ix) in enumerate(forms):
        cx0 = g2 + i * (cellw * 2 + g2)
        front = render_view(meta, all_items, base, glow, yaw_deg=-32, S=S, crop=crop, part_filter=ix,
                            bg_top=(44, 50, 68), bg_bot=(18, 20, 28))
        back = render_view(meta, all_items, base, glow, yaw_deg=148, S=S, crop=crop, part_filter=ix,
                           bg_top=(36, 42, 58), bg_bot=(18, 20, 28))
        sheet.paste(front, (cx0, g2 + head_h))
        sheet.paste(back, (cx0 + cellw, g2 + head_h))
        drw.rectangle([cx0, g2 + head_h + cellh, cx0 + cellw * 2, g2 + head_h + cellh + label_h], fill=(24, 27, 38))
        drw.text((cx0 + 6, g2 + head_h + cellh + 5), label, fill=(150, 210, 230))
    forms_path = os.path.join(PREVIEW_DIR, "17_brassheart_v0.5_机甲形态图鉴.png")
    sheet.save(forms_path)
    print("[preview] saved", forms_path, sheet.size)

    # 贴图检查图
    Image.fromarray(base, "RGBA").resize((ATLAS // 2, ATLAS // 2), Image.NEAREST).save("/tmp/mech_atlas_half.png")
    return path


def main():
    meta, all_items, base, glow = build_textures()
    emit_java(meta, all_items)
    make_preview(meta, all_items, base, glow)


if __name__ == "__main__":
    main()