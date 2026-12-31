package com.Baran.MineProtocol.imagine;

import com.Baran.MineProtocol.weapon.PlugType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// Bイマジン。着けてキーを押すと、Mobを呼び出して技を1つ出す。Eイマジンと違い、★はない
public class BImagineItem extends Item {

    private final BKind kind;

    public BImagineItem(BKind kind) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
        this.kind = kind;
    }

    public BKind kind() {
        return kind;
    }

    public MutableComponent describe() {
        return Component.translatable("imagine.mineprotocol.b." + kind.id);
    }

    public MutableComponent typeText() {
        return Component.translatable(switch (kind.role) {
            case ATTACK -> "imagine.mineprotocol.b.type";
            case SUPPORT -> "imagine.mineprotocol.b.type.support";
            case HEAL -> "imagine.mineprotocol.b.type.heal";
        });
    }

    // 「アビリティ：生命の奔流G1」
    public MutableComponent abilityText() {
        return Component.translatable("imagine.mineprotocol.b.ability",
                Component.translatable("item.mineprotocol.plug_" + kind.ability.id).append("G" + kind.grade));
    }

    // アビリティの効果。Eイマジンと同じ形にして、同じ仕組みで反映する
    public List<EImagineItem.Stat> stats() {
        return kind.ability.stats.stream().map(stat -> {
            double value = stat.value(kind.grade);
            return new EImagineItem.Stat(stat.attribute(), PlugType.operation(), new double[]{value, value, value}, stat.percent());
        }).toList();
    }

    // 「威力 250%×3体　鈍足4秒」のような値
    public MutableComponent power() {
        return Component.translatable("imagine.mineprotocol.b." + kind.id + ".power");
    }

    public MutableComponent cooldownText() {
        return Component.translatable("imagine.mineprotocol.b.cooldown", kind.cooldown() / 20);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(typeText().withStyle(ChatFormatting.GRAY));
        tooltip.add(describe().withStyle(ChatFormatting.WHITE));
        tooltip.add(power().withStyle(ChatFormatting.BLUE));
        tooltip.add(cooldownText().withStyle(ChatFormatting.BLUE));
        tooltip.add(abilityText().withStyle(ChatFormatting.GOLD));
        for (EImagineItem.Stat stat : stats()) tooltip.add(ImagineStats.describe(stat, 1).withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("imagine.mineprotocol.b.hint", Component.keybind("key.mineprotocol.battle1"),
                Component.keybind("key.mineprotocol.battle2")).withStyle(ChatFormatting.DARK_GRAY));
    }
}
