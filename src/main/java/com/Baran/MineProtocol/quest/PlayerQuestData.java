package com.Baran.MineProtocol.quest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

// プレイヤーごとの依頼の状態。死んでも消えない場所（PlayerPersisted）に保存する
public class PlayerQuestData {

    public static final int MAX_ACCEPTED = 20;
    public static final int MAX_PINNED = 3;
    public static final int MAX_RANK = 10;
    // 今のランクから昇格試験までに必要なクリア数（ランク1〜9）
    private static final int[] PROMOTION_CLEARS = {3, 4, 5, 5, 6, 6, 7, 7, 8};
    private static final String KEY = "mineprotocol_quests";

    // 受注中の依頼。progress は進み具合、owned はこの依頼だけが使ったストック（破棄したときに戻す分）
    public static class Active {
        public int[] progress;
        public int[] owned;

        public Active(int size) {
            progress = new int[size];
            owned = new int[size];
        }
    }

    public final Map<ResourceLocation, Active> accepted = new LinkedHashMap<>();
    public final Set<ResourceLocation> completed = new LinkedHashSet<>();
    public final Set<ResourceLocation> pinned = new LinkedHashSet<>();
    public final Set<String> flags = new LinkedHashSet<>();
    public final Set<String> petted = new LinkedHashSet<>();
    public final Map<String, Integer> counters = new HashMap<>();
    public final Map<String, Integer> used = new HashMap<>();
    public boolean hudHidden;
    public int rank = 1;
    public int clears;

    public static int promotionClears(int rank) {
        return rank >= 1 && rank <= PROMOTION_CLEARS.length ? PROMOTION_CLEARS[rank - 1] : 0;
    }

    public int counter(String key) {
        return counters.getOrDefault(key, 0);
    }

    public void addCounter(String key, int amount) {
        counters.merge(key, amount, Integer::sum);
    }

    public int used(String key) {
        return used.getOrDefault(key, 0);
    }

    public static PlayerQuestData load(Player player) {
        PlayerQuestData data = new PlayerQuestData();
        CompoundTag tag = persisted(player).getCompound(KEY);

        for (Tag t : tag.getList("Accepted", Tag.TAG_COMPOUND)) {
            CompoundTag q = (CompoundTag) t;
            Active active = new Active(0);
            active.progress = q.getIntArray("Progress");
            active.owned = q.getIntArray("Owned");
            if (active.owned.length != active.progress.length) active.owned = new int[active.progress.length];
            data.accepted.put(new ResourceLocation(q.getString("Id")), active);
        }
        for (Tag t : tag.getList("Completed", Tag.TAG_STRING)) data.completed.add(new ResourceLocation(t.getAsString()));
        for (Tag t : tag.getList("Pinned", Tag.TAG_STRING)) data.pinned.add(new ResourceLocation(t.getAsString()));
        for (Tag t : tag.getList("Flags", Tag.TAG_STRING)) data.flags.add(t.getAsString());
        for (Tag t : tag.getList("Petted", Tag.TAG_STRING)) data.petted.add(t.getAsString());
        CompoundTag counters = tag.getCompound("Counters");
        for (String k : counters.getAllKeys()) data.counters.put(k, counters.getInt(k));
        CompoundTag used = tag.getCompound("Used");
        for (String k : used.getAllKeys()) data.used.put(k, used.getInt(k));
        data.hudHidden = tag.getBoolean("HudHidden");
        data.rank = Math.max(1, tag.getInt("Rank"));
        data.clears = tag.getInt("Clears");
        return data;
    }

    public void save(Player player) {
        CompoundTag tag = new CompoundTag();

        ListTag acceptedList = new ListTag();
        accepted.forEach((id, active) -> {
            CompoundTag q = new CompoundTag();
            q.putString("Id", id.toString());
            q.putIntArray("Progress", active.progress);
            q.putIntArray("Owned", active.owned);
            acceptedList.add(q);
        });
        tag.put("Accepted", acceptedList);
        tag.put("Completed", toList(completed.stream().map(ResourceLocation::toString).toList()));
        tag.put("Pinned", toList(pinned.stream().map(ResourceLocation::toString).toList()));
        tag.put("Flags", toList(flags));
        tag.put("Petted", toList(petted));
        CompoundTag countersTag = new CompoundTag();
        counters.forEach(countersTag::putInt);
        tag.put("Counters", countersTag);
        CompoundTag usedTag = new CompoundTag();
        used.forEach(usedTag::putInt);
        tag.put("Used", usedTag);
        tag.putBoolean("HudHidden", hudHidden);
        tag.putInt("Rank", rank);
        tag.putInt("Clears", clears);

        CompoundTag persisted = persisted(player);
        persisted.put(KEY, tag);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static CompoundTag persisted(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static ListTag toList(Iterable<String> values) {
        ListTag list = new ListTag();
        values.forEach(v -> list.add(StringTag.valueOf(v)));
        return list;
    }
}
