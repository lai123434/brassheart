package com.brassheart.mech;

/**
 * 《铜芯》数值表（ROADMAP 第 4 节初值表 + v0.2 新增）。
 */
public final class MechBalance {
    private MechBalance() {
    }

    public static final float MAX_PRESSURE = 100f;
    public static final float MAX_HEAT = 100f;
    public static final float MAX_DURABILITY = 100f;
    public static final float START_PRESSURE = 50f;

    // 蒸汽霰弹炮
    public static final float SHOTGUN_COST = 5f;
    public static final float SHOTGUN_HEAT = 3f;
    public static final int SHOTGUN_COOLDOWN = 10;          // 0.5 s
    public static final int SHOTGUN_PELLETS = 4;            // v0.5：3 → 4 发
    public static final float SHOTGUN_DAMAGE = 4.5f;        // v0.5：4 → 4.5
    public static final double SHOTGUN_RANGE = 20.0;        // v0.5：12 → 20 格（用户反馈“太短”）
    public static final double SHOTGUN_SPREAD_DEG = 7.0;

    // 黄铜脉冲炮
    public static final float PULSE_COST = 30f;
    public static final float PULSE_HEAT = 15f;
    public static final int PULSE_CHARGE_TICKS = 24;        // v0.5：50 → 24（满蓄力 2.5 s → 1.2 s）
    public static final int PULSE_MIN_TICKS = 5;            // v0.5：10 → 5（蓄 0.25 s 即可放）
    public static final int PULSE_COOLDOWN = 100;           // v0.5：160 → 100（8 s → 5 s）
    public static final float PULSE_MIN_DAMAGE = 10f;       // v0.5：8 → 10
    public static final float PULSE_MAX_DAMAGE = 24f;       // v0.5：20 → 24
    public static final double PULSE_MIN_RANGE = 32.0;      // v0.5：20 → 32 格
    public static final double PULSE_MAX_RANGE = 64.0;      // v0.5：40 → 64 格

    // v0.6 RK 大炮（黄铜脉冲炮重做）：命中即爆炸炸方块 + 周围一圈火环 + 点燃实体
    public static final float PULSE_BLAST_POWER_MIN = 1.0f;      // 最小蓄力爆炸威力（≈2 格坑）
    public static final float PULSE_BLAST_POWER_MAX = 2.3f;      // 满蓄力爆炸威力（≈4~5 格坑）
    public static final double PULSE_FIRE_RING_MIN = 3.4;        // 最小蓄力火环半径（格）
    public static final double PULSE_FIRE_RING_MAX = 5.6;        // 满蓄力火环半径（格），双环带：R 与 R+0.9
    public static final int PULSE_FIRE_SECONDS = 6;              // 火环内实体着火秒数
    public static final int PULSE_FIRE_RING_POINTS = 30;         // 每圈采样点数

    // 燃料
    public static final float FUEL_COAL = 40f;
    public static final float FUEL_CHARCOAL = 32f;
    public static final float FUEL_DARK_COPPER = 120f;
    public static final float FUEL_BURN_RATE = 0.4f;        // 每 tick 转化为气压的量

    // 温度
    public static final float COOL_NATURAL = 0.06f;         // 每 tick（v0.2.2：0.25→0.06，原值 5/s 让霰弹 3/发永远追不上，过热与泄压实际触发不了）
    public static final float COOL_OVERHEAT_NATURAL = 0.03f;// 过热期间自然冷却更慢（v0.2.2：0.05→0.03）
    public static final float COOL_VENT = 1.25f;            // 泄压阀每 tick 降温
    public static final int VENT_DURATION = 100;            // 泄压阀最长 5 s
    public static final float OVERHEAT_UNLOCK = 40f;        // 温度降到 40 以下解除过热
    public static final float OVERHEAT_SELF_DAMAGE = 0.02f; // 过热期间每 tick 掉耐久
    public static final int OVERHEAT_STEAM_INTERVAL = 10;   // 每 0.5 s 喷汽伤怪一次
    public static final float OVERHEAT_STEAM_DAMAGE = 2f;
    public static final double OVERHEAT_STEAM_RADIUS = 3.5;

    // 泄压喷汽（v0.2：开阀瞬间的一圈蒸汽爆发 —— 清场 + 位移 + 降温）
    public static final double VENT_BURST_RADIUS = 4.5;
    public static final float VENT_BURST_DAMAGE = 3f;
    public static final double VENT_BURST_KNOCKBACK = 1.15;
    public static final double VENT_BURST_SELF_PUSH = 0.45;  // 机动形态下自己向反方向弹一点

    // 蒸汽护盾（v0.2，C 键开/关）
    public static final float SHIELD_COST_PER_TICK = 0.4f;  // 8 气压/秒
    public static final int SHIELD_MAX_TICKS = 240;         // 最长 12 s
    public static final double SHIELD_RADIUS = 1.25;

    // 液压拳（v0.2，机动形态左键）
    public static final float PUNCH_COST = 6f;
    public static final float PUNCH_HEAT = 2f;
    public static final int PUNCH_COOLDOWN = 20;            // 1 s
    public static final float PUNCH_DAMAGE = 9f;            // v0.5：7 → 9
    public static final double PUNCH_RANGE = 4.5;           // v0.5：3.2 → 4.5 格
    public static final double PUNCH_KNOCKBACK = 1.35;      // v0.5：1.25 → 1.35
    public static final double PUNCH_BOX_EXPAND = 0.85;     // v0.5：0.6 → 0.85（大拳套更好命中）

    // 升级（v0.2）
    public static final float UPGRADE_PRESSURE_BONUS = 25f; // 蓝宝石导管：气压上限 +25
    public static final float SAPPHIRE_PULSE_COST = 25f;    // 蓝宝石导管：脉冲炮耗气 30 → 25
    public static final float SAPPHIRE_PULSE_DAMAGE_MULT = 1.2f; // 脉冲炮伤害 ×1.2
    public static final float UPGRADE_DURABILITY_BONUS = 25f; // 加厚黄铜装甲：耐久上限 +25
    public static final double UPGRADE_ARMOR_BONUS = 4.0;   // 加厚黄铜装甲：护甲 +4

    // 陷阱：蒸汽雷（v0.3）
    public static final int MINE_ARM_TICKS = 20;            // 放下后 1 秒引信
    public static final double MINE_TRIGGER_RADIUS = 2.2;   // 敌对生物靠近多少格引爆
    public static final double MINE_BLAST_RADIUS = 4.0;     // 爆炸范围
    public static final float MINE_DAMAGE = 9f;             // 中心伤害（边缘线性衰减 35%）
    public static final double MINE_KNOCKBACK = 1.1;
    // 烟雾弹 + 联动（v0.3）
    public static final double SMOKE_RADIUS = 4.5;
    public static final int SMOKE_DURATION = 160;           // 8 秒（NBT 计时）
    public static final int SMOKE_EFFECT_INTERVAL = 10;     // 每 0.5 秒给烟内怪物上一次 debuff
    public static final int SMOKE_BLIND_TICKS = 70;         // 失明 3.5 秒
    public static final int SMOKE_SLOW_TICKS = 50;          // 缓慢 II 2.5 秒
    public static final double MINE_SMOKE_RADIUS_BONUS = 1.5; // 烟里引爆：4.0 → 5.5
    public static final float MINE_SMOKE_DAMAGE_BONUS = 4f; // 烟里引爆：9 → 13

    // 后勤站（v0.7）
    public static final double STATION_RANGE = 6.0;         // 储气罐 / 添煤器 / 维修工位的作用半径（格）
    public static final int REPAIR_POINT_COPPER = 10;       // 维修工位：1 铜锭 = 10 维修点
    public static final int REPAIR_POINT_BRASS = 15;        // 维修工位：1 黄铜锭 = 15 维修点

    // 高压冷凝器（v0.8 第三升级线）
    public static final float CONDENSER_COOL_NATURAL_MULT = 1.6f;   // 自然散热 0.06 → 0.096/tick
    public static final float CONDENSER_COOL_VENT_MULT = 1.35f;     // 泄压降温 1.25 → 1.6875/tick
    public static final float CONDENSER_HEAT_GAIN_MULT = 0.75f;     // 开火/出拳产热 ×0.75

    // 副武器：追踪火箭（v0.8，高压冷凝器解锁 + 锚定）
    public static final float ROCKET_COST = 18f;
    public static final float ROCKET_HEAT = 8f;
    public static final int ROCKET_COOLDOWN = 60;           // 3 s
    public static final float ROCKET_DAMAGE = 14f;          // 爆心伤害，边缘线性衰减到 40%
    public static final double ROCKET_BLAST_RADIUS = 3.2;
    public static final double ROCKET_KNOCKBACK = 0.85;
    public static final double ROCKET_SPEED = 0.95;         // 格/tick
    public static final double ROCKET_TURN_RATE = 0.22;     // 弧度/tick（约 12.6°/tick），追踪转向速度上限
    public static final int ROCKET_MAX_TICKS = 140;         // 7 s 未命中自爆
    public static final double ROCKET_TARGET_RANGE = 36.0;  // 索敌半径
    public static final double ROCKET_HIT_RADIUS = 1.3;     // 近炸引信半径
    public static final int ROCKET_FIRE_SECONDS = 4;

    // 副武器：电磁网（v0.8）
    public static final float NET_COST = 22f;
    public static final float NET_HEAT = 10f;
    public static final int NET_COOLDOWN = 80;              // 4 s
    public static final double NET_RANGE = 18.0;
    public static final double NET_RADIUS = 4.5;
    public static final int NET_DURATION = 100;             // 5 s
    public static final int NET_INTERVAL = 10;              // 每 0.5 s 放电一次
    public static final float NET_DAMAGE = 3f;
    public static final int NET_SLOW_TICKS = 30;            // 缓慢 III 1.5 s
    public static final int NET_GLOW_TICKS = 60;            // 发光 3 s（高亮可见）

    // 火 + 蒸汽联动（v0.8）
    public static final float VENT_FIRE_BONUS_DAMAGE = 4f;  // 泄压蒸汽灼烧正在着火的敌人：3 → 7
    public static final double VENT_FIRE_EXTINGUISH_RADIUS = 3.5; // 泄压顺带浇灭周围地面火焰

    // 耐久 / 维修 / 属性
    public static final float BACKSTAB_MULT = 1.5f;
    public static final float REPAIR_COPPER = 10f;
    public static final float REPAIR_BRASS = 15f;
    public static final float MECH_SPEED_MULT = -0.25f;     // MULTIPLY_TOTAL → ×0.75
    public static final double MECH_ARMOR = 12.0;
    public static final double MECH_KNOCKBACK_RESIST = 1.0;
    public static final int EJECT_RESIST_TICKS = 60;
}