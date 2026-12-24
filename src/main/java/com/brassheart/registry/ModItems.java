package com.brassheart.registry;

import com.brassheart.BrassheartMod;
import com.brassheart.mech.MechManager;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 物品注册。
 * v0.5：机甲核心改为“进入/退出”一键切换；关键物品加悬停说明（tooltip）；新增「黄铜决斗场蓝图」。
 */
public final class ModItems {
    private ModItems() {
    }

    /** 机甲核心：右键上机甲；已在机甲里再右键 = 下机甲（不消耗） */
    public static final Item MECH_CORE = register("mech_core", new MechCoreItem(new Item.Settings().maxCount(1).rarity(net.minecraft.util.Rarity.EPIC)));

    /** 黄铜锭：合金材料、维修材料 */
    public static final Item BRASS_INGOT = register("brass_ingot", new Item(new Item.Settings()));

    /** 铜齿轮：高级配方材料 */
    public static final Item GEAR = register("gear", new Item(new Item.Settings()));

    /** 蓝宝石：升级材料（v0.2 用于合成「蓝宝石导管」） */
    public static final Item SAPPHIRE = register("sapphire", new Item(new Item.Settings().rarity(net.minecraft.util.Rarity.RARE)));

    /** 暗铜燃料块：高级燃料（120 气压） */
    public static final Item DARK_COPPER_FUEL = register("dark_copper_fuel", new Item(new Item.Settings()));

    /** v0.2 升级：蓝宝石导管 —— 气压上限 +25、脉冲炮耗气 30→25、脉冲伤害 ×1.2（永久，右键使用） */
    public static final Item SAPPHIRE_CONDUIT = register("sapphire_conduit",
            new UpgradeItem(new Item.Settings().maxCount(1).rarity(net.minecraft.util.Rarity.RARE), "sapphire"));

    /** v0.2 升级：加厚黄铜装甲 —— 耐久上限 +25、护甲 +4（永久，右键使用） */
    public static final Item BRASS_PLATING = register("brass_plating",
            new UpgradeItem(new Item.Settings().maxCount(1).rarity(net.minecraft.util.Rarity.RARE), "armor"));

    /** v0.8 第三升级：高压冷凝器 —— 散热 +60% / 泄压 +35% / 产热 -25%，并解锁副武器火控（追踪火箭、电磁网） */
    public static final Item CONDENSER = register("condenser",
            new UpgradeItem(new Item.Settings().maxCount(1).rarity(net.minecraft.util.Rarity.RARE), "condenser"));

    /** v0.3 烟雾弹：右键在 12 格内落点放一团 8 秒烟雾（NBT 计时），烟内怪物失明 + 缓慢 II，烟里引爆蒸汽雷增伤 */
    public static final Item SMOKE_BOMB = register("smoke_bomb",
            new com.brassheart.trap.SmokeBombItem(new Item.Settings().maxCount(16)));

    /** v0.5 黄铜决斗场蓝图：右键以脚下为中心生成 33×33 的机甲决斗场（清场 + 铺地 + 围墙 + 四角灯塔 + 四面大门） */
    public static final Item ARENA_BLUEPRINT = register("arena_blueprint",
            new ArenaBlueprintItem(new Item.Settings().maxCount(4).rarity(net.minecraft.util.Rarity.RARE)));

    /** v0.7 锅炉核心：发条机兵掉落，用于合成「储气罐」 */
    public static final Item BOILER_CORE = register("boiler_core", new MaterialItem(new Item.Settings().rarity(net.minecraft.util.Rarity.RARE), "boiler_core"));

    /** v0.7 蓝宝石碎片：发条机兵掉落，4 个合成 1 颗蓝宝石 */
    public static final Item SAPPHIRE_SHARD = register("sapphire_shard", new MaterialItem(new Item.Settings(), "sapphire_shard"));

    /** v0.7 发条机兵刷怪蛋 */
    public static final Item CLOCKWORK_SOLDIER_SPAWN_EGG = register("clockwork_soldier_spawn_egg",
            new net.minecraft.item.SpawnEggItem(com.brassheart.registry.ModEntities.CLOCKWORK_SOLDIER, 0xB87333, 0x35D6D6, new Item.Settings()));

    private static Item register(String name, Item item) {
        net.minecraft.registry.Registry.register(net.minecraft.registry.Registries.ITEM,
                new net.minecraft.util.Identifier(BrassheartMod.MOD_ID, name), item);
        return item;
    }

    public static void register() {
    }

    /** v0.7 纯材料物品（锅炉核心 / 蓝宝石碎片）：只带三行悬停说明 */
    public static class MaterialItem extends Item {
        private final String key;

        public MaterialItem(Settings settings, String key) {
            super(settings);
            this.key = key;
        }

        @Override
        public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
            String base = "tooltip.brassheart." + key;
            tooltip.add(Text.translatable(base + ".1").formatted(Formatting.GRAY));
            tooltip.add(Text.translatable(base + ".2").formatted(Formatting.GOLD));
        }
    }

    /** 机甲核心物品：右键进入机甲形态；已在机甲内 → 右键退出机甲（v0.5 开关式） */
    public static class MechCoreItem extends Item {
        public MechCoreItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!world.isClient && user instanceof ServerPlayerEntity sp) {
                MechManager.tryToggleMech(sp);
            }
            return TypedActionResult.success(stack, world.isClient);
        }

        @Override
        public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
            tooltip.add(Text.translatable("tooltip.brassheart.mech_core.1").formatted(Formatting.GRAY));
            tooltip.add(Text.translatable("tooltip.brassheart.mech_core.2").formatted(Formatting.AQUA));
            tooltip.add(Text.translatable("tooltip.brassheart.mech_core.3").formatted(Formatting.DARK_GRAY));
        }
    }

    /** 升级物品：右键把永久升级装到玩家机甲上（每件只能用一次，装上后机甲外观会变化） */
    public static class UpgradeItem extends Item {
        private final String kind;

        public UpgradeItem(Settings settings, String kind) {
            super(settings);
            this.kind = kind;
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!world.isClient && user instanceof ServerPlayerEntity sp) {
                MechManager.tryApplyUpgrade(sp, stack, kind);
            }
            return TypedActionResult.success(stack, world.isClient);
        }

        @Override
        public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
            String key;
            if ("sapphire".equals(kind)) {
                key = "tooltip.brassheart.sapphire_conduit";
            } else if ("armor".equals(kind)) {
                key = "tooltip.brassheart.brass_plating";
            } else {
                key = "tooltip.brassheart.condenser";
            }
            tooltip.add(Text.translatable(key + ".1").formatted(Formatting.GRAY));
            tooltip.add(Text.translatable(key + ".2").formatted(Formatting.GOLD));
            tooltip.add(Text.translatable(key + ".3").formatted(Formatting.DARK_GRAY));
        }
    }

    /** v0.5 决斗场蓝图 */
    public static class ArenaBlueprintItem extends Item {
        public ArenaBlueprintItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!world.isClient && user instanceof ServerPlayerEntity sp) {
                if (com.brassheart.arena.ArenaBuilder.build(sp)) {
                    if (!sp.isCreative()) {
                        stack.decrement(1);
                    }
                    return TypedActionResult.consume(stack);
                }
                return TypedActionResult.fail(stack);
            }
            return TypedActionResult.success(stack, world.isClient);
        }

        @Override
        public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
            tooltip.add(Text.translatable("tooltip.brassheart.arena_blueprint.1").formatted(Formatting.GRAY));
            tooltip.add(Text.translatable("tooltip.brassheart.arena_blueprint.2").formatted(Formatting.GOLD));
            tooltip.add(Text.translatable("tooltip.brassheart.arena_blueprint.3").formatted(Formatting.DARK_GRAY));
        }
    }
}