package com.Baran.MineProtocol.weapon;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

// data/*/weapon_recipes/ の JSON を読み込む（/reload でも読み直す）
public class WeaponRecipeManager extends SimpleJsonResourceReloadListener {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static Map<WeaponSeries, WeaponRecipe> recipes = Map.of();

    public WeaponRecipeManager() {
        super(new Gson(), "weapon_recipes");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<WeaponSeries, WeaponRecipe> map = new EnumMap<>(WeaponSeries.class);
        files.forEach((id, json) -> {
            try {
                WeaponRecipe recipe = WeaponRecipe.fromJson(json.getAsJsonObject());
                map.put(recipe.series(), recipe);
            } catch (Exception e) {
                LOGGER.error("Failed to load weapon recipe {}: {}", id, e.getMessage());
            }
        });
        recipes = map;
        LOGGER.info("Loaded {} weapon recipes", map.size());
    }

    public static WeaponRecipe get(WeaponSeries series) {
        return recipes.get(series);
    }

    public static List<WeaponRecipe> all() {
        return List.copyOf(recipes.values());
    }
}
