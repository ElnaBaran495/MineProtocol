package com.Baran.MineProtocol.weapon;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

// 建造物の宝箱に、アビリティプラグをまれに足す。chance は1つの宝箱に入る確率
public class PlugLootModifier extends LootModifier {

    public static final Supplier<Codec<PlugLootModifier>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst)
                    .and(Codec.FLOAT.fieldOf("chance").forGetter(m -> m.chance))
                    .apply(inst, PlugLootModifier::new)));

    // スキル系はクエスト専用なので入れない
    private static final List<PlugType> PLUGS = Arrays.stream(PlugType.values()).filter(t -> t.group != PlugType.Group.SKILL).toList();

    private final float chance;

    public PlugLootModifier(LootItemCondition[] conditions, float chance) {
        super(conditions);
        this.chance = chance;
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!context.getQueriedLootTableId().getPath().startsWith("chests/") || context.getRandom().nextFloat() >= chance) return loot;
        // G1が70%、G2が20%、G3が8%、G4が2%
        int roll = context.getRandom().nextInt(100);
        loot.add(PlugItem.random(context.getRandom(), PLUGS, roll < 70 ? 1 : roll < 90 ? 2 : roll < 98 ? 3 : 4));
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
