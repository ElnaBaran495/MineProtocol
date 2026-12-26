package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.imagine.ImagineRecipe;
import com.Baran.MineProtocol.quest.QuestDefinition;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// サーバーから届いた依頼の情報を、画面に出すためにクライアント側で持っておく
public class ClientQuestData {

    private static Map<ResourceLocation, QuestDefinition> definitions = new LinkedHashMap<>();
    private static Map<ResourceLocation, int[]> accepted = new LinkedHashMap<>();
    private static List<ResourceLocation> pinned = List.of();
    private static List<ResourceLocation> available = List.of();
    private static boolean hudHidden;
    private static int rank = 1;
    private static int clears;
    private static int clearsNeeded;
    private static boolean catUnlocked;
    private static Map<ResourceLocation, Integer> pity = Map.of();
    private static List<ResourceLocation> unlockedRecipes = List.of();
    private static List<ImagineRecipe> recipes = List.of();

    public static void setDefinitions(List<QuestDefinition> list) {
        Map<ResourceLocation, QuestDefinition> map = new LinkedHashMap<>();
        list.forEach(q -> map.put(q.id(), q));
        definitions = map;
    }

    public static void setState(Map<ResourceLocation, int[]> acceptedQuests, List<ResourceLocation> pinnedQuests,
                                List<ResourceLocation> availableQuests, boolean hidden,
                                int playerRank, int playerClears, int needed, boolean cat,
                                Map<ResourceLocation, Integer> imaginePity, List<ResourceLocation> recipeUnlocks) {
        accepted = new LinkedHashMap<>(acceptedQuests);
        pinned = List.copyOf(pinnedQuests);
        available = List.copyOf(availableQuests);
        hudHidden = hidden;
        rank = playerRank;
        clears = playerClears;
        clearsNeeded = needed;
        catUnlocked = cat;
        pity = Map.copyOf(imaginePity);
        unlockedRecipes = List.copyOf(recipeUnlocks);
    }

    public static void setRecipes(List<ImagineRecipe> list) {
        recipes = List.copyOf(list);
    }

    public static List<ImagineRecipe> recipes() {
        return recipes;
    }

    // そのイマジンを、★3が出ないまま何回作ったか
    public static int pity(ResourceLocation recipeId) {
        return pity.getOrDefault(recipeId, 0);
    }

    // ランクとレシピの解放の両方を満たしているか
    public static boolean canCraft(ImagineRecipe recipe) {
        return rank >= recipe.rank() && (!recipe.unlock() || unlockedRecipes.contains(recipe.id()));
    }

    public static int rank() {
        return rank;
    }

    public static int clears() {
        return clears;
    }

    public static int clearsNeeded() {
        return clearsNeeded;
    }

    public static boolean catUnlocked() {
        return catUnlocked;
    }

    public static void clear() {
        definitions = new LinkedHashMap<>();
        accepted = new LinkedHashMap<>();
        pinned = List.of();
        available = List.of();
        hudHidden = false;
        rank = 1;
        clears = 0;
        clearsNeeded = 0;
        catUnlocked = false;
    }

    public static QuestDefinition get(ResourceLocation id) {
        return definitions.get(id);
    }

    public static int[] progress(ResourceLocation id) {
        return accepted.get(id);
    }

    public static boolean isAccepted(ResourceLocation id) {
        return accepted.containsKey(id);
    }

    public static boolean isDone(ResourceLocation id) {
        QuestDefinition quest = get(id);
        int[] progress = progress(id);
        return quest != null && progress != null && quest.isDone(progress);
    }

    public static List<ResourceLocation> acceptedIds() {
        List<ResourceLocation> list = new ArrayList<>();
        for (ResourceLocation id : accepted.keySet()) if (definitions.containsKey(id)) list.add(id);
        return list;
    }

    public static List<ResourceLocation> availableIds() {
        List<ResourceLocation> list = new ArrayList<>();
        for (ResourceLocation id : available) if (definitions.containsKey(id)) list.add(id);
        return list;
    }

    public static List<ResourceLocation> pinnedIds() {
        List<ResourceLocation> list = new ArrayList<>();
        for (ResourceLocation id : pinned) if (definitions.containsKey(id) && accepted.containsKey(id)) list.add(id);
        return list;
    }

    public static boolean isPinned(ResourceLocation id) {
        return pinned.contains(id);
    }

    public static boolean hudHidden() {
        return hudHidden;
    }

    public static int acceptedCount() {
        return accepted.size();
    }
}
