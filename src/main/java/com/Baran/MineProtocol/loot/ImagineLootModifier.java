package com.Baran.MineProtocol.loot;

import com.Baran.MineProtocol.imagine.EImagineItem;
import com.Baran.MineProtocol.imagine.ImagineDefs;
import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Supplier;

// 敵のドロップと宝箱に、Eイマジン（★ランダム）を足す。中身の一覧は ImagineDefs にある
public class ImagineLootModifier extends LootModifier {

    public static final Supplier<Codec<ImagineLootModifier>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, ImagineLootModifier::new)));

    public ImagineLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        ResourceLocation table = context.getQueriedLootTableId();

        // プレイヤーが倒したときだけ（トラップでは落ちない）
        ImagineDefs.Drop drop = ImagineDefs.DROPS.get(table);
        if (drop != null && context.hasParam(LootContextParams.LAST_DAMAGE_PLAYER)
                && context.getRandom().nextFloat() < drop.chance()) {
            add(loot, drop, context);
        }

        List<ImagineDefs.Drop> chest = ImagineDefs.CHESTS.get(table);
        if (chest != null) {
            for (ImagineDefs.Drop entry : chest) {
                if (context.getRandom().nextFloat() < entry.chance()) add(loot, entry, context);
            }
        }
        return loot;
    }

    private static void add(ObjectArrayList<ItemStack> loot, ImagineDefs.Drop drop, LootContext context) {
        Item item = ImagineDefs.get(drop.item());
        if (item != null) loot.add(EImagineItem.withStar(new ItemStack(item), EImagineItem.randomStar(context.getRandom())));
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
