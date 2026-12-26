package com.Baran.MineProtocol.imagine;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

// Eイマジン。形（どのソケットに入るか）、珍しさ、見た目の色、★1〜3ごとの効果を持つ
public class EImagineItem extends Item {

    public static final int MAX_STAR = 3;
    private static final String STAR_KEY = "Star";

    // 効果1つ分。values は★1、★2、★3の値（0 ならその★では付かない）。percent は「%」で表示するか
    public record Stat(Supplier<Attribute> attribute, AttributeModifier.Operation operation, double[] values, boolean percent) {
        public double value(int star) {
            return values[Math.max(1, Math.min(star, values.length)) - 1];
        }
    }

    // 見た目の2色。Mobのイマジンはそのスポーンエッグの色、特別なイマジンは決めた色
    public static abstract class Colors {
        public abstract int get(int tintIndex);

        public static Colors egg(ResourceLocation entity) {
            return new Colors() {
                @Override
                public int get(int tintIndex) {
                    SpawnEggItem egg = SpawnEggItem.byId(ForgeRegistries.ENTITY_TYPES.getValue(entity));
                    return egg == null ? 0x808080 : egg.getColor(tintIndex);
                }
            };
        }

        public static Colors fixed(int primary, int secondary) {
            return new Colors() {
                @Override
                public int get(int tintIndex) {
                    return tintIndex == 0 ? primary : secondary;
                }
            };
        }
    }

    private final ImagineShape shape;
    private final ImagineDefs.Tier tier;
    private final Colors colors;
    private final List<Stat> stats;

    public EImagineItem(ImagineShape shape, ImagineDefs.Tier tier, Colors colors, List<Stat> stats) {
        super(new Item.Properties().stacksTo(1).rarity(switch (tier) {
            case COMMON -> Rarity.COMMON;
            case RARE -> Rarity.UNCOMMON;
            case EPIC -> Rarity.EPIC;
            case SPECIAL -> Rarity.RARE;
        }));
        this.shape = shape;
        this.tier = tier;
        this.colors = colors;
        this.stats = List.copyOf(stats);
    }

    public ImagineShape shape() {
        return shape;
    }

    public ImagineDefs.Tier tier() {
        return tier;
    }

    public List<Stat> stats() {
        return stats;
    }

    // 0 が地の色、1 が模様の色、2（縁）は色を付けない
    public int color(int tintIndex) {
        return tintIndex <= 1 ? colors.get(tintIndex) : 0xFFFFFF;
    }

    public static int getStar(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        int star = tag == null ? 1 : tag.getInt(STAR_KEY);
        return Math.max(1, Math.min(star, MAX_STAR));
    }

    public static ItemStack withStar(ItemStack stack, int star) {
        stack.getOrCreateTag().putInt(STAR_KEY, Math.max(1, Math.min(star, MAX_STAR)));
        return stack;
    }

    // ★1が60%、★2が35%、★3が5%
    public static int randomStar(RandomSource random) {
        int roll = random.nextInt(100);
        return roll < 60 ? 1 : roll < 95 ? 2 : 3;
    }

    @Override
    public Component getName(ItemStack stack) {
        int star = getStar(stack);
        return super.getName(stack).copy().append(Component.literal(" " + "★".repeat(star))
                .withStyle(star >= 3 ? ChatFormatting.GOLD : ChatFormatting.YELLOW));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int star = getStar(stack);
        tooltip.add(Component.translatable("imagine.mineprotocol.tooltip.shape", shape.displayName()).withStyle(ChatFormatting.GRAY));
        for (Stat stat : stats) {
            if (stat.value(star) != 0) tooltip.add(ImagineStats.describe(stat, star).withStyle(ChatFormatting.BLUE));
        }
        tooltip.add(Component.translatable("imagine.mineprotocol.tooltip.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
