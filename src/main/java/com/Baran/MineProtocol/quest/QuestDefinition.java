package com.Baran.MineProtocol.quest;

import com.Baran.MineProtocol.weapon.PlugItem;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

// 依頼1件分。data/<namespace>/quests/<名前>.json から読み込む
public record QuestDefinition(ResourceLocation id, Category category, int rank, String title, String flavor, int order,
                              List<QuestObjective> objectives, List<ItemStack> rewards,
                              List<ResourceLocation> requires, String unlock, String clearMessage,
                              List<ResourceLocation> unlockRecipes) {

    public enum Category {
        TUTORIAL, NORMAL, PROMOTION, FISHING, HIDDEN, CLASS;

        // 昇格に必要なクリア数に入るかどうか。チュートリアルはランク1（ランク2への昇格）のときだけ数える
        public boolean countsForPromotion(int rank) {
            return this == NORMAL || this == HIDDEN || (this == TUTORIAL && rank == 1);
        }
    }

    public static QuestDefinition fromJson(ResourceLocation id, JsonObject json) {
        List<QuestObjective> objectives = new ArrayList<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "objectives")) {
            objectives.add(QuestObjective.fromJson(e.getAsJsonObject()));
        }

        List<ItemStack> rewards = new ArrayList<>();
        if (json.has("rewards")) {
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "rewards")) {
                JsonObject r = e.getAsJsonObject();
                Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(GsonHelper.getAsString(r, "item")));
                if (item == null) continue;
                // アビリティプラグは "grade" で G1〜G4 を決める
                ItemStack reward = item instanceof PlugItem plug ? PlugItem.create(plug.type(), GsonHelper.getAsInt(r, "grade", 1)) : new ItemStack(item);
                reward.setCount(GsonHelper.getAsInt(r, "count", 1));
                rewards.add(reward);
            }
        }

        List<ResourceLocation> unlockRecipes = new ArrayList<>();
        if (json.has("unlock_recipes")) {
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "unlock_recipes")) unlockRecipes.add(new ResourceLocation(e.getAsString()));
        }

        List<ResourceLocation> requires = new ArrayList<>();
        if (json.has("requires")) {
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "requires")) requires.add(new ResourceLocation(e.getAsString()));
        }

        return new QuestDefinition(id,
                Category.valueOf(GsonHelper.getAsString(json, "category", "normal").toUpperCase()),
                GsonHelper.getAsInt(json, "rank", 1),
                GsonHelper.getAsString(json, "title"),
                GsonHelper.getAsString(json, "flavor", ""),
                GsonHelper.getAsInt(json, "order", 0),
                List.copyOf(objectives), List.copyOf(rewards), List.copyOf(requires),
                GsonHelper.getAsString(json, "unlock", ""),
                GsonHelper.getAsString(json, "clear_message", ""),
                List.copyOf(unlockRecipes));
    }

    // 依頼の系統（絞り込み用）。最初の目標の種類で決める
    public enum Kind { BATTLE, GATHER, CRAFT, EXPLORE, OTHER }

    public Kind kind() {
        if (objectives.isEmpty()) return Kind.OTHER;
        return switch (objectives.get(0).type()) {
            case KILL, WEAPON -> Kind.BATTLE;
            case MINE, OBTAIN, FISH -> Kind.GATHER;
            case CRAFT, SMELT, BREW -> Kind.CRAFT;
            case VISIT, DIMENSION, LOOT -> Kind.EXPLORE;
            default -> Kind.OTHER;
        };
    }

    public boolean isDone(int[] progress) {
        for (int i = 0; i < objectives.size(); i++) {
            if (i >= progress.length || progress[i] < objectives.get(i).count()) return false;
        }
        return true;
    }

    // クライアントへ送るときは、受注条件（requires、unlock）とクリア時の案内は送らない
    public void write(FriendlyByteBuf buf) {
        buf.writeResourceLocation(id);
        buf.writeEnum(category);
        buf.writeVarInt(rank);
        buf.writeUtf(title);
        buf.writeUtf(flavor);
        buf.writeVarInt(order);
        buf.writeCollection(objectives, (b, o) -> o.write(b));
        buf.writeVarInt(rewards.size());
        rewards.forEach(s -> {
            buf.writeItem(s.copyWithCount(1));
            buf.writeVarInt(s.getCount());
        });
    }

    public static QuestDefinition read(FriendlyByteBuf buf) {
        ResourceLocation id = buf.readResourceLocation();
        Category category = buf.readEnum(Category.class);
        int rank = buf.readVarInt();
        String title = buf.readUtf();
        String flavor = buf.readUtf();
        int order = buf.readVarInt();
        List<QuestObjective> objectives = buf.readList(QuestObjective::read);
        int m = buf.readVarInt();
        List<ItemStack> rewards = new ArrayList<>();
        for (int i = 0; i < m; i++) {
            ItemStack stack = buf.readItem();
            rewards.add(stack.copyWithCount(buf.readVarInt()));
        }
        return new QuestDefinition(id, category, rank, title, flavor, order, objectives, rewards, List.of(), "", "", List.of());
    }
}
