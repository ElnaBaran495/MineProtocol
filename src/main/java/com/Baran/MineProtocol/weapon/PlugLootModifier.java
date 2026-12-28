package com.Baran.MineProtocol.weapon;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

// 建造物の宝箱と、決まった10体の敵のドロップに、アビリティプラグをまれに足す。chance は1つの宝箱に入る確率
public class PlugLootModifier extends LootModifier {

    public static final Supplier<Codec<PlugLootModifier>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst)
                    .and(Codec.FLOAT.fieldOf("chance").forGetter(m -> m.chance))
                    .apply(inst, PlugLootModifier::new)));

    // スキル系はクエスト専用なので入れない
    private static final List<PlugType> PLUGS = Arrays.stream(PlugType.values()).filter(t -> t.group != PlugType.Group.SKILL).toList();

    // 敵が落とす複合プラグ。1体につき1種類で、プレイヤーが倒したときだけ落とす
    private record Drop(PlugType plug, float chance) {
    }

    private static final Map<String, Drop> DROPS = Map.ofEntries(
            drop("creeper", PlugType.KAKAN, 0.03F),
            drop("enderman", PlugType.SHISHI, 0.03F),
            drop("cave_spider", PlugType.PARAMEDIC, 0.03F),
            drop("husk", PlugType.KEISEN, 0.03F),
            drop("stray", PlugType.SEIZON, 0.03F),
            drop("blaze", PlugType.MOSHIN, 0.03F),
            drop("wither_skeleton", PlugType.SENSHI, 0.04F),
            drop("magma_cube", PlugType.HAGANE, 0.015F),
            drop("guardian", PlugType.SHUGOSHA, 0.03F),
            drop("shulker", PlugType.TEPPEKI, 0.05F));

    // Gの抽選（G1、G2、G3 までの合計。残りがG4）
    private static final int[] MOB_ODDS = {60, 90, 98}, CHEST_ODDS = {70, 90, 98}, GOOD_ODDS = {45, 78, 95}, BEST_ODDS = {20, 55, 88};
    // 危ない場所の宝箱ほど、高いGが出る
    private static final Set<String> GOOD_CHESTS = Set.of("nether_bridge", "stronghold_corridor", "stronghold_crossing", "stronghold_library", "woodland_mansion");
    private static final Set<String> BEST_CHESTS = Set.of("end_city_treasure", "ancient_city", "ancient_city_ice_box", "bastion_treasure", "bastion_other", "bastion_bridge", "bastion_hoglin_stable");

    private static Map.Entry<String, Drop> drop(String mob, PlugType plug, float chance) {
        return Map.entry(mob, new Drop(plug, chance));
    }

    private static int grade(LootContext context, int[] odds) {
        int roll = context.getRandom().nextInt(100);
        return roll < odds[0] ? 1 : roll < odds[1] ? 2 : roll < odds[2] ? 3 : 4;
    }

    private final float chance;

    public PlugLootModifier(LootItemCondition[] conditions, float chance) {
        super(conditions);
        this.chance = chance;
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        String path = context.getQueriedLootTableId().getPath();
        if (path.startsWith("entities/") && context.hasParam(LootContextParams.LAST_DAMAGE_PLAYER)) {
            Drop drop = context.getQueriedLootTableId().getNamespace().equals("minecraft") ? DROPS.get(path.substring(9)) : null;
            if (drop != null && context.getRandom().nextFloat() < drop.chance) loot.add(PlugItem.create(drop.plug, grade(context, MOB_ODDS)));
        }
        if (path.startsWith("chests/") && context.getRandom().nextFloat() < chance) {
            String place = path.substring(7);
            loot.add(PlugItem.random(context.getRandom(), PLUGS, grade(context, BEST_CHESTS.contains(place) ? BEST_ODDS : GOOD_CHESTS.contains(place) ? GOOD_ODDS : CHEST_ODDS)));
        }
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
