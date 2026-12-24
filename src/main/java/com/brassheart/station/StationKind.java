package com.brassheart.station;

/**
 * v0.7 后勤三件套：储气罐 / 添煤器 / 维修工位。三种方块共用一个方块实体类与一个 BlockEntityType。
 */
public enum StationKind {
    /** 储气罐：存植物燃料换来的气压（上限 400），6 格内的机甲自动抽气 */
    PRESSURE_TANK("pressure_tank", 400),
    /** 添煤器：往里投煤，自动烧给 5 格内的储气罐；没罐子就直接喂 6 格内的机甲 */
    COAL_FEEDER("coal_feeder", 600),
    /** 维修工位：投入铜锭/黄铜锭换维修点（上限 200），每 0.5 秒给 6 格内机甲 +1 耐久 */
    REPAIR_STATION("repair_station", 200);

    public final String id;
    public final int capacity;

    StationKind(String id, int capacity) {
        this.id = id;
        this.capacity = capacity;
    }

    public String nameKey() {
        return "block.brassheart." + id;
    }

    public String tooltipKey(int line) {
        return "tooltip.brassheart." + id + "." + line;
    }
}