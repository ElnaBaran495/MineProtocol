package com.Baran.MineProtocol.quest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

// 依頼の目標1つ分。targets は ID か「#タグ」の並び（どれか1つに当てはまればよい）
public record QuestObjective(Type type, List<String> targets, int count, String label, String text) {

    public enum Type {
        KILL, MINE, CRAFT, SMELT, FISH, BREW, LOOT, VISIT, DIMENSION, PET, TAME, BREED, TRADE, OBTAIN, SHOP, RANK,
        // クラスクエスト用。target は「mineprotocol:sword_kill（剣で倒した）」や「mineprotocol:shield_charge（スキルを当てた）」など
        WEAPON;

        // 数ではなく「達成したかどうか」だけの目標
        public boolean isFlag() {
            return this == VISIT || this == DIMENSION || this == RANK;
        }
    }

    public static QuestObjective fromJson(JsonObject json) {
        Type type = Type.valueOf(GsonHelper.getAsString(json, "type").toUpperCase());
        List<String> targets = new ArrayList<>();
        if (json.has("target")) {
            JsonElement t = json.get("target");
            if (t.isJsonArray()) t.getAsJsonArray().forEach(e -> targets.add(e.getAsString()));
            else targets.add(t.getAsString());
        }
        int count = Math.max(1, GsonHelper.getAsInt(json, "count", 1));
        if (type == Type.VISIT || type == Type.DIMENSION) count = 1;
        return new QuestObjective(type, List.copyOf(targets), count,
                GsonHelper.getAsString(json, "label", ""), GsonHelper.getAsString(json, "text", ""));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeEnum(type);
        buf.writeCollection(targets, FriendlyByteBuf::writeUtf);
        buf.writeVarInt(count);
        buf.writeUtf(label);
        buf.writeUtf(text);
    }

    public static QuestObjective read(FriendlyByteBuf buf) {
        return new QuestObjective(buf.readEnum(Type.class), buf.readList(FriendlyByteBuf::readUtf),
                buf.readVarInt(), buf.readUtf(), buf.readUtf());
    }

    // ストックを分けて数えるための名前
    public String key() {
        return type.name() + "|" + String.join(",", targets);
    }

    private static boolean isTag(String target) {
        return target.startsWith("#");
    }

    private static ResourceLocation idOf(String target) {
        return new ResourceLocation(isTag(target) ? target.substring(1) : target);
    }

    public boolean matchesEntity(EntityType<?> entityType) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entityType);
        for (String t : targets) {
            if (isTag(t) ? entityType.is(TagKey.create(Registries.ENTITY_TYPE, idOf(t))) : idOf(t).equals(id)) return true;
        }
        return false;
    }

    public boolean matchesBlock(Block block) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
        for (String t : targets) {
            if (isTag(t) ? block.defaultBlockState().is(TagKey.create(Registries.BLOCK, idOf(t))) : idOf(t).equals(id)) return true;
        }
        return false;
    }

    public boolean matchesItem(Item item) {
        // 対象を書かなければ、どのアイテムでもよい（「1回釣りをする」など）
        if (targets.isEmpty()) return true;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        for (String t : targets) {
            if (isTag(t) ? item.builtInRegistryHolder().is(TagKey.create(Registries.ITEM, idOf(t))) : idOf(t).equals(id)) return true;
        }
        return false;
    }

    // ポーション、宝箱、ディメンションなど、タグを使わないもの
    public boolean matchesId(ResourceLocation id) {
        for (String t : targets) if (!isTag(t) && idOf(t).equals(id)) return true;
        return false;
    }

    public List<String> rawTargets() {
        return targets;
    }

    // 「ゾンビを10体倒す」のような文。text があればそれをそのまま使う
    public Component describe() {
        if (!text.isEmpty()) return Component.literal(text);
        String key = "quest.mineprotocol.objective." + type.name().toLowerCase();
        if (type == Type.RANK) return Component.translatable(key, count);
        if (type == Type.SHOP) return Component.translatable(key, count);
        return Component.translatable(key, name(), count);
    }

    private Component name() {
        if (!label.isEmpty()) return Component.literal(label);
        if (targets.isEmpty() || isTag(targets.get(0))) return Component.literal(String.join(",", targets));
        ResourceLocation id = idOf(targets.get(0));
        switch (type) {
            case KILL, PET, TAME, BREED, TRADE -> {
                EntityType<?> e = ForgeRegistries.ENTITY_TYPES.getValue(id);
                if (e != null) return e.getDescription();
            }
            case MINE -> {
                Block b = ForgeRegistries.BLOCKS.getValue(id);
                if (b != null) return b.getName();
            }
            case CRAFT, SMELT, FISH, OBTAIN -> {
                Item i = ForgeRegistries.ITEMS.getValue(id);
                if (i != null) return i.getDescription();
            }
            default -> {
            }
        }
        return Component.literal(id.toString());
    }
}
