package com.Baran.MineProtocol.quest;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// data/*/quests/ の JSON をすべて読み込む（/reload でも読み直す）
public class QuestManager extends SimpleJsonResourceReloadListener {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static Map<ResourceLocation, QuestDefinition> quests = Map.of();
    private static Set<String> visitTargets = Set.of();

    public QuestManager() {
        super(new Gson(), "quests");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<QuestDefinition> loaded = new ArrayList<>();
        files.forEach((id, json) -> {
            try {
                loaded.add(QuestDefinition.fromJson(id, json.getAsJsonObject()));
            } catch (Exception e) {
                LOGGER.error("Failed to load quest {}: {}", id, e.getMessage());
            }
        });
        loaded.sort(Comparator.comparingInt(QuestDefinition::order).thenComparing(q -> q.id().toString()));

        Map<ResourceLocation, QuestDefinition> map = new LinkedHashMap<>();
        loaded.forEach(q -> map.put(q.id(), q));
        quests = map;

        Set<String> visits = new LinkedHashSet<>();
        for (QuestDefinition q : loaded) {
            for (QuestObjective o : q.objectives()) if (o.type() == QuestObjective.Type.VISIT) visits.addAll(o.rawTargets());
        }
        visitTargets = visits;
        LOGGER.info("Loaded {} quests", map.size());
    }

    public static QuestDefinition get(ResourceLocation id) {
        return quests.get(id);
    }

    // 「建造物に入る」目標に出てくる建造物の一覧（中にいるかを調べる対象）
    public static Set<String> visitTargets() {
        return visitTargets;
    }

    public static Collection<QuestDefinition> all() {
        return quests.values();
    }
}
