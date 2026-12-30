package com.Baran.MineProtocol.quest;

import com.Baran.MineProtocol.entity.NpcEntity;
import com.Baran.MineProtocol.imagine.ImagineLab;
import com.Baran.MineProtocol.imagine.ImagineRecipeManager;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.network.ImagineRecipesPacket;
import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.QuestDefsPacket;
import com.Baran.MineProtocol.network.QuestStatePacket;
import com.Baran.MineProtocol.weapon.SkillGrades;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.stats.StatsCounter;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

// 依頼の受注・報告・進み具合・ランクの処理（サーバー側）
public class QuestLogic {

    // ---------- 受注できるかどうか ----------

    public static boolean isReceptionNpc(Entity entity) {
        return entity instanceof NpcEntity npc && npc.isAlive() && npc.getNpcType() == NpcEntity.Type.RECEPTION;
    }

    private static boolean nearReception(ServerPlayer player, int npcId) {
        Entity npc = player.level().getEntity(npcId);
        return isReceptionNpc(npc) && player.distanceToSqr(npc) <= 8 * 8;
    }

    public static boolean isAvailable(PlayerQuestData data, QuestDefinition quest) {
        if (data.accepted.containsKey(quest.id()) || data.completed.contains(quest.id())) return false;
        if (!data.completed.containsAll(quest.requires())) return false;
        if (!quest.unlock().isEmpty() && !data.flags.contains("UNLOCK|" + quest.unlock())) return false;
        return switch (quest.category()) {
            case NORMAL, HIDDEN, CLASS -> quest.rank() <= data.rank;
            case PROMOTION -> quest.rank() == data.rank && data.rank < PlayerQuestData.MAX_RANK
                    && data.clears >= PlayerQuestData.promotionClears(data.rank);
            case TUTORIAL, FISHING -> true;
        };
    }

    // ---------- 受注・報告・破棄 ----------

    public static void accept(ServerPlayer player, int npcId, ResourceLocation id) {
        QuestDefinition quest = QuestManager.get(id);
        if (quest == null || !nearReception(player, npcId)) return;
        PlayerQuestData data = PlayerQuestData.load(player);
        if (!isAvailable(data, quest)) return;
        if (data.accepted.size() >= PlayerQuestData.MAX_ACCEPTED) {
            fail(player, Component.translatable("quest.mineprotocol.msg.full", PlayerQuestData.MAX_ACCEPTED));
            return;
        }

        // ストック（まだ依頼に使っていない累計）から、必要な分を引いて進み具合に入れる
        PlayerQuestData.Active active = new PlayerQuestData.Active(quest.objectives().size());
        for (int i = 0; i < quest.objectives().size(); i++) {
            QuestObjective o = quest.objectives().get(i);
            if (o.type().isFlag()) {
                active.progress[i] = flagProgress(data, o);
            } else {
                int stock = Math.max(0, total(player, data, o) - data.used(o.key()));
                int take = Math.min(o.count(), stock);
                active.progress[i] = take;
                active.owned[i] = take;
                data.used.merge(o.key(), take, Integer::sum);
            }
        }
        data.accepted.put(id, active);
        if (data.pinned.size() < PlayerQuestData.MAX_PINNED) data.pinned.add(id);
        data.save(player);

        sound(player, SoundEvents.BOOK_PAGE_TURN, 1.0F);
        sound(player, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2F);
        player.displayClientMessage(Component.translatable("quest.mineprotocol.msg.accepted", quest.title()), true);
        if (quest.isDone(active.progress)) notifyReady(player, quest);
        sync(player, data);
    }

    public static void report(ServerPlayer player, int npcId, ResourceLocation id) {
        QuestDefinition quest = QuestManager.get(id);
        if (quest == null || !nearReception(player, npcId)) return;
        PlayerQuestData data = PlayerQuestData.load(player);
        PlayerQuestData.Active active = data.accepted.get(id);
        if (active == null || !quest.isDone(active.progress)) return;

        data.accepted.remove(id);
        data.pinned.remove(id);
        data.completed.add(id);
        if (quest.category().countsForPromotion(data.rank)) data.clears++;
        // クエストの報酬で手に入るイマジンのレシピ
        for (ResourceLocation recipe : quest.unlockRecipes()) {
            if (data.flags.add("RECIPE|" + recipe)) {
                player.displayClientMessage(Component.translatable("imagine.mineprotocol.lab.recipe_unlocked")
                        .withStyle(ChatFormatting.LIGHT_PURPLE), false);
            }
        }

        for (ItemStack reward : quest.rewards()) {
            int total = reward.getCount();
            while (total > 0) {
                int n = Math.min(total, reward.getMaxStackSize());
                ItemHandlerHelper.giveItemToPlayer(player, reward.copyWithCount(n));
                total -= n;
            }
        }
        player.displayClientMessage(Component.translatable("quest.mineprotocol.msg.cleared", quest.title())
                .withStyle(ChatFormatting.GOLD), false);
        // 依頼の JSON に clear_message があれば、クリアしたときに案内を出す（新しい依頼の解放など）
        if (!quest.clearMessage().isEmpty()) {
            player.displayClientMessage(Component.literal("★ " + quest.clearMessage())
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), false);
            player.displayClientMessage(Component.literal(quest.clearMessage()).withStyle(ChatFormatting.AQUA), true);
            sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F);
        }

        if (quest.category() == QuestDefinition.Category.PROMOTION && data.rank < PlayerQuestData.MAX_RANK) {
            data.rank++;
            data.clears = 0;
            refreshRankObjectives(player, data);
            sound(player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F);
            player.displayClientMessage(Component.translatable("quest.mineprotocol.msg.rank_up", data.rank)
                    .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), false);
        } else {
            sound(player, SoundEvents.PLAYER_LEVELUP, 1.0F);
        }
        data.save(player);
        // スキルを覚える依頼だったときのために、読み直す
        if (quest.category() == QuestDefinition.Category.CLASS) SkillGrades.refresh(player);
        sync(player, data);
    }

    // 破棄すると、その依頼だけが使ったストックを戻す
    public static void abandon(ServerPlayer player, ResourceLocation id) {
        PlayerQuestData data = PlayerQuestData.load(player);
        PlayerQuestData.Active active = data.accepted.remove(id);
        if (active == null) return;
        QuestDefinition quest = QuestManager.get(id);
        if (quest != null) {
            for (int i = 0; i < quest.objectives().size() && i < active.owned.length; i++) {
                QuestObjective o = quest.objectives().get(i);
                if (!o.type().isFlag()) data.used.put(o.key(), Math.max(0, data.used(o.key()) - active.owned[i]));
            }
        }
        data.pinned.remove(id);
        data.save(player);
        sound(player, SoundEvents.BOOK_PUT, 1.0F);
        sync(player, data);
    }

    public static void setPinned(ServerPlayer player, ResourceLocation id, boolean pin) {
        PlayerQuestData data = PlayerQuestData.load(player);
        if (!data.accepted.containsKey(id)) return;
        if (pin && !data.pinned.contains(id) && data.pinned.size() >= PlayerQuestData.MAX_PINNED) {
            fail(player, Component.translatable("quest.mineprotocol.msg.pin_full", PlayerQuestData.MAX_PINNED));
            return;
        }
        if (pin) data.pinned.add(id); else data.pinned.remove(id);
        data.save(player);
        sync(player, data);
    }

    public static void setHudHidden(ServerPlayer player, boolean hidden) {
        PlayerQuestData data = PlayerQuestData.load(player);
        data.hudHidden = hidden;
        data.save(player);
        sync(player, data);
    }

    // 受付嬢の画面の猫ボタン。冒険者ランク2以上でだけ効く
    public static void unlockCat(ServerPlayer player, int npcId) {
        if (!nearReception(player, npcId)) return;
        PlayerQuestData data = PlayerQuestData.load(player);
        if (data.rank < 2 || !data.flags.add("UNLOCK|cat")) return;
        data.save(player);
        sound(player, SoundEvents.CAT_AMBIENT, 1.0F);
        player.displayClientMessage(Component.translatable("quest.mineprotocol.msg.cat"), true);
        sync(player, data);
    }

    // ---------- 累計とストック ----------

    // 累計。討伐・採掘・クラフト・拾った数はマイクラの統計を使い、それ以外は自前で数える
    private static int total(ServerPlayer player, PlayerQuestData data, QuestObjective o) {
        StatsCounter stats = player.getStats();
        int sum = 0;
        switch (o.type()) {
            case KILL -> {
                for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES) {
                    if (o.matchesEntity(type)) {
                        sum += stats.getValue(Stats.ENTITY_KILLED.get(type))
                                + data.counter("ASSIST|" + ForgeRegistries.ENTITY_TYPES.getKey(type));
                    }
                }
            }
            case MINE -> {
                for (Block block : ForgeRegistries.BLOCKS) if (o.matchesBlock(block)) sum += stats.getValue(Stats.BLOCK_MINED.get(block));
            }
            case CRAFT -> {
                for (Item item : ForgeRegistries.ITEMS) if (o.matchesItem(item)) sum += stats.getValue(Stats.ITEM_CRAFTED.get(item));
            }
            case OBTAIN -> {
                // 拾った数＋作った数（精錬も含む）＋交換所で買った数
                for (Item item : ForgeRegistries.ITEMS) {
                    if (o.matchesItem(item)) {
                        sum += stats.getValue(Stats.ITEM_PICKED_UP.get(item)) + stats.getValue(Stats.ITEM_CRAFTED.get(item))
                                + data.counter("OBTAIN|" + ForgeRegistries.ITEMS.getKey(item));
                    }
                }
            }
            case SHOP -> sum = data.counter("SHOP|any");
            default -> {
                String prefix = o.type().name() + "|";
                for (Map.Entry<String, Integer> e : data.counters.entrySet()) {
                    if (e.getKey().startsWith(prefix) && counterMatches(o, new ResourceLocation(e.getKey().substring(prefix.length())))) {
                        sum += e.getValue();
                    }
                }
            }
        }
        return sum;
    }

    private static boolean counterMatches(QuestObjective o, ResourceLocation id) {
        return switch (o.type()) {
            case SMELT, FISH -> {
                Item item = ForgeRegistries.ITEMS.getValue(id);
                yield item != null && o.matchesItem(item);
            }
            case PET, TAME, BREED, TRADE -> {
                EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(id);
                yield type != null && o.matchesEntity(type);
            }
            default -> o.matchesId(id);
        };
    }

    private static int flagProgress(PlayerQuestData data, QuestObjective o) {
        if (o.type() == QuestObjective.Type.RANK) return data.rank >= o.count() ? o.count() : 0;
        for (String t : o.rawTargets()) if (data.flags.contains(o.type().name() + "|" + t)) return 1;
        return 0;
    }

    // ---------- できごとごとの入口 ----------

    public static void onKill(ServerPlayer player, Entity killed, boolean finishingBlow) {
        EntityType<?> type = killed.getType();
        String counter = finishingBlow ? null : "ASSIST|" + ForgeRegistries.ENTITY_TYPES.getKey(type);
        record(player, QuestObjective.Type.KILL, o -> o.matchesEntity(type), 1, counter);
    }

    public static void onMine(ServerPlayer player, Block block) {
        record(player, QuestObjective.Type.MINE, o -> o.matchesBlock(block), 1, null);
    }

    public static void onItem(ServerPlayer player, QuestObjective.Type type, ItemStack stack) {
        if (stack.isEmpty()) return;
        Item item = stack.getItem();
        boolean ownCounter = type == QuestObjective.Type.SMELT || type == QuestObjective.Type.FISH;
        record(player, type, o -> o.matchesItem(item), stack.getCount(),
                ownCounter ? type.name() + "|" + ForgeRegistries.ITEMS.getKey(item) : null);
    }

    public static void onEntityAction(ServerPlayer player, QuestObjective.Type type, EntityType<?> entityType) {
        record(player, type, o -> o.matchesEntity(entityType), 1, type.name() + "|" + ForgeRegistries.ENTITY_TYPES.getKey(entityType));
    }

    public static void onId(ServerPlayer player, QuestObjective.Type type, ResourceLocation id) {
        record(player, type, o -> o.matchesId(id), 1, type.name() + "|" + id);
    }

    // 武器の行動（剣で倒した、スキルを当てた、防いだ）を数える
    public static void onWeapon(ServerPlayer player, String action, int amount) {
        if (amount <= 0) return;
        ResourceLocation id = new ResourceLocation(MineProtocol.MOD_ID, action);
        record(player, QuestObjective.Type.WEAPON, o -> o.matchesId(id), amount, "WEAPON|" + id);
    }

    // 交換所で買った物は「手に入れる」に数える（拾ったことにはならないので自前で数える）
    public static void onShopBuy(ServerPlayer player, ItemStack goods) {
        if (goods.isEmpty()) return;
        Item item = goods.getItem();
        record(player, QuestObjective.Type.OBTAIN, o -> o.matchesItem(item), goods.getCount(),
                "OBTAIN|" + ForgeRegistries.ITEMS.getKey(item));
    }

    public static void onShop(ServerPlayer player) {
        record(player, QuestObjective.Type.SHOP, o -> true, 1, "SHOP|any");
    }

    // なでるのは同じ個体1回だけ
    public static void onPet(ServerPlayer player, Entity entity) {
        PlayerQuestData data = PlayerQuestData.load(player);
        if (data.petted.contains(entity.getStringUUID())) return;
        if (!isPetTarget(entity.getType())) return;
        data.petted.add(entity.getStringUUID());
        data.save(player);
        onEntityAction(player, QuestObjective.Type.PET, entity.getType());
    }

    private static boolean isPetTarget(EntityType<?> type) {
        for (QuestDefinition q : QuestManager.all()) {
            for (QuestObjective o : q.objectives()) if (o.type() == QuestObjective.Type.PET && o.matchesEntity(type)) return true;
        }
        return false;
    }

    public static void onFlag(ServerPlayer player, QuestObjective.Type type, String target) {
        PlayerQuestData data = PlayerQuestData.load(player);
        if (!data.flags.add(type.name() + "|" + target)) return;
        boolean changed = false;
        for (Map.Entry<ResourceLocation, PlayerQuestData.Active> e : data.accepted.entrySet()) {
            QuestDefinition quest = QuestManager.get(e.getKey());
            if (quest == null) continue;
            int[] progress = fit(e.getValue(), quest);
            boolean wasDone = quest.isDone(progress);
            for (int i = 0; i < progress.length; i++) {
                QuestObjective o = quest.objectives().get(i);
                if (o.type() == type && o.rawTargets().contains(target) && progress[i] < 1) {
                    progress[i] = 1;
                    changed = true;
                }
            }
            if (!wasDone && quest.isDone(progress)) notifyReady(player, quest);
        }
        data.save(player);
        if (changed) sync(player, data);
    }

    private static void refreshRankObjectives(ServerPlayer player, PlayerQuestData data) {
        for (Map.Entry<ResourceLocation, PlayerQuestData.Active> e : data.accepted.entrySet()) {
            QuestDefinition quest = QuestManager.get(e.getKey());
            if (quest == null) continue;
            int[] progress = fit(e.getValue(), quest);
            boolean wasDone = quest.isDone(progress);
            for (int i = 0; i < progress.length; i++) {
                QuestObjective o = quest.objectives().get(i);
                if (o.type() == QuestObjective.Type.RANK) progress[i] = flagProgress(data, o);
            }
            if (!wasDone && quest.isDone(progress)) notifyReady(player, quest);
        }
    }

    // 受注中の依頼すべてに進み具合を足す。同じストックの名前の目標が複数あっても、使うストックは1回分だけ
    private static void record(ServerPlayer player, QuestObjective.Type type, Predicate<QuestObjective> match,
                               int amount, String counterKey) {
        PlayerQuestData data = PlayerQuestData.load(player);
        if (counterKey != null) data.addCounter(counterKey, amount);

        Map<String, Integer> consumed = new HashMap<>();
        Map<String, List<Object[]>> consumers = new HashMap<>();
        boolean changed = false;

        for (Map.Entry<ResourceLocation, PlayerQuestData.Active> e : data.accepted.entrySet()) {
            QuestDefinition quest = QuestManager.get(e.getKey());
            if (quest == null) continue;
            PlayerQuestData.Active active = e.getValue();
            int[] progress = fit(active, quest);
            boolean wasDone = quest.isDone(progress);

            for (int i = 0; i < progress.length; i++) {
                QuestObjective o = quest.objectives().get(i);
                if (o.type() != type || !match.test(o)) continue;
                int add = Math.min(amount, o.count() - progress[i]);
                if (add <= 0) continue;
                progress[i] += add;
                changed = true;
                consumed.merge(o.key(), add, Math::max);
                consumers.computeIfAbsent(o.key(), k -> new ArrayList<>()).add(new Object[]{active, i, add});
            }
            if (!wasDone && quest.isDone(progress)) notifyReady(player, quest);
        }

        consumed.forEach((key, add) -> data.used.merge(key, add, Integer::sum));
        consumers.forEach((key, list) -> {
            if (list.size() == 1) {
                Object[] c = list.get(0);
                ((PlayerQuestData.Active) c[0]).owned[(int) c[1]] += (int) c[2];
            }
        });

        if (changed || counterKey != null) data.save(player);
        if (changed) sync(player, data);
    }

    // 依頼の JSON が変わって目標の数が変わっても壊れないように、配列の長さを合わせる
    private static int[] fit(PlayerQuestData.Active active, QuestDefinition quest) {
        int n = quest.objectives().size();
        if (active.progress.length != n) active.progress = Arrays.copyOf(active.progress, n);
        if (active.owned.length != n) active.owned = Arrays.copyOf(active.owned, n);
        return active.progress;
    }

    // ---------- 建造物の中にいるか ----------

    public static void checkStructures(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        PlayerQuestData data = PlayerQuestData.load(player);
        for (String target : QuestManager.visitTargets()) {
            if (data.flags.contains("VISIT|" + target)) continue;
            boolean inside;
            if (target.startsWith("#")) {
                inside = level.structureManager().getStructureWithPieceAt(pos,
                        TagKey.create(Registries.STRUCTURE, new ResourceLocation(target.substring(1)))).isValid();
            } else {
                inside = level.structureManager().getStructureWithPieceAt(pos,
                        ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(target))).isValid();
            }
            if (inside) onFlag(player, QuestObjective.Type.VISIT, target);
        }
    }

    // ---------- クライアントへ送る ----------

    public static void sync(ServerPlayer player) {
        sync(player, PlayerQuestData.load(player));
    }

    private static void sync(ServerPlayer player, PlayerQuestData data) {
        List<ResourceLocation> available = new ArrayList<>();
        for (QuestDefinition quest : QuestManager.all()) if (isAvailable(data, quest)) available.add(quest.id());
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new QuestStatePacket(orderedProgress(data), new ArrayList<>(data.pinned), available, data.hudHidden,
                        data.rank, data.clears, PlayerQuestData.promotionClears(data.rank), data.flags.contains("UNLOCK|cat"),
                        pity(data), unlockedRecipes(data)));
    }

    private static Map<ResourceLocation, int[]> orderedProgress(PlayerQuestData data) {
        Map<ResourceLocation, int[]> map = new LinkedHashMap<>();
        data.accepted.forEach((id, a) -> map.put(id, a.progress));
        return map;
    }

    private static Map<ResourceLocation, Integer> pity(PlayerQuestData data) {
        Map<ResourceLocation, Integer> map = new HashMap<>();
        data.counters.forEach((key, value) -> {
            if (key.startsWith(ImagineLab.PITY_PREFIX)) map.put(new ResourceLocation(key.substring(ImagineLab.PITY_PREFIX.length())), value);
        });
        return map;
    }

    private static List<ResourceLocation> unlockedRecipes(PlayerQuestData data) {
        List<ResourceLocation> list = new ArrayList<>();
        for (String flag : data.flags) if (flag.startsWith("RECIPE|")) list.add(new ResourceLocation(flag.substring(7)));
        return list;
    }

    public static void syncDefinitions(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ImagineRecipesPacket(new ArrayList<>(ImagineRecipeManager.all())));
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new QuestDefsPacket(new ArrayList<>(QuestManager.all())));
    }

    private static void notifyReady(ServerPlayer player, QuestDefinition quest) {
        sound(player, SoundEvents.NOTE_BLOCK_BELL.value(), 1.0F);
        player.displayClientMessage(Component.translatable("quest.mineprotocol.msg.ready", quest.title())
                .withStyle(ChatFormatting.GREEN), true);
    }

    private static void sound(ServerPlayer player, SoundEvent event, float pitch) {
        player.playNotifySound(event, SoundSource.PLAYERS, 0.8F, pitch);
    }

    private static void fail(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
        sound(player, SoundEvents.VILLAGER_NO, 1.0F);
    }
}
