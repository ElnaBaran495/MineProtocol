package com.Baran.MineProtocol.loot;

import com.Baran.MineProtocol.quest.QuestLogic;
import com.Baran.MineProtocol.quest.QuestObjective;
import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

// 中身は変えずに、「誰がどの宝箱（または怪しげな砂）を初めて開けたか」だけを依頼に知らせる
public class QuestLootTracker extends LootModifier {

    public static final Supplier<Codec<QuestLootTracker>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, QuestLootTracker::new)));

    public QuestLootTracker(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        ResourceLocation table = context.getQueriedLootTableId();
        String path = table.getPath();
        if ((path.startsWith("chests/") || path.startsWith("archaeology/"))
                && context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player) {
            QuestLogic.onId(player, QuestObjective.Type.LOOT, table);
        }
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
