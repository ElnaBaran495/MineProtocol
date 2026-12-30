package com.Baran.MineProtocol.weapon;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// アビリティプラグ。G1〜G4 は NBT に持つ
public class PlugItem extends Item {

    private static final String GRADE_KEY = "Grade";
    private static final int[] GRADE_COLORS = {0xC58A5A, 0xD9DEE6, 0xFFD34D, 0xF07BFF};

    private final PlugType type;

    public PlugItem(PlugType type) {
        super(new Item.Properties());
        this.type = type;
    }

    public PlugType type() {
        return type;
    }

    public static int grade(ItemStack stack) {
        return stack.getTag() == null || !stack.getTag().contains(GRADE_KEY) ? 1 : Math.max(1, Math.min(stack.getTag().getInt(GRADE_KEY), PlugType.MAX_GRADE));
    }

    public static ItemStack create(PlugType type, int grade) {
        ItemStack stack = new ItemStack(WeaponDefs.PLUGS.get(type).get());
        stack.getOrCreateTag().putInt(GRADE_KEY, Math.max(1, Math.min(grade, type.maxGrade)));
        return stack;
    }

    // 渡した種類の中から、どれも同じ確率で選ぶ
    public static ItemStack random(RandomSource random, List<PlugType> types, int grade) {
        return create(types.get(random.nextInt(types.size())), grade);
    }

    // 「勇猛G1」のような短い名前（画面や武器の説明に使う）
    public static Component shortName(PlugType type, int grade) {
        return Component.translatable("item.mineprotocol.plug_" + type.id).append("G" + grade);
    }

    // 0：帯（Gの色）、1：本体（プラグの色）
    public int color(ItemStack stack, int tint) {
        return tint == 0 ? GRADE_COLORS[grade(stack) - 1] : tint == 1 ? type.color : 0xFFFFFF;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("weapon.mineprotocol.plug.name", shortName(type, grade(stack)));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (PlugType.Stat stat : type.stats) {
            tooltip.add(PlugType.describe(stat, grade(stack)).copy().withStyle(stat.value(grade(stack)) < 0 ? ChatFormatting.RED : ChatFormatting.BLUE));
        }
        if (type.group == PlugType.Group.SKILL) {
            boolean all = type.skill == PlugType.ALL;
            tooltip.add(Component.translatable("weapon.mineprotocol.plug." + (type.power ? "power" : "cooldown"),
                    Component.translatable(all ? "weapon.mineprotocol.plug." + type.id : "skill.mineprotocol." + type.id), Math.round(type.skillValue(grade(stack)) * 100)).withStyle(ChatFormatting.BLUE));
            tooltip.add((all ? Component.translatable("weapon.mineprotocol.plug.any") : Component.translatable("weapon.mineprotocol.plug.only", Component.translatable("weapon.mineprotocol.kind." + type.kind.id))).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("weapon.mineprotocol.plug.cost", type.cost(grade(stack))).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("weapon.mineprotocol.plug.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
