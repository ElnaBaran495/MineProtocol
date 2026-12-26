package com.Baran.MineProtocol.imagine;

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
import java.util.List;
import java.util.Map;

// data/*/imagine_recipes/ の JSON をすべて読み込む（/reload でも読み直す）。ランクの低い順に並べる
public class ImagineRecipeManager extends SimpleJsonResourceReloadListener {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static Map<ResourceLocation, ImagineRecipe> recipes = Map.of();

    public ImagineRecipeManager() {
        super(new Gson(), "imagine_recipes");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<ImagineRecipe> loaded = new ArrayList<>();
        files.forEach((id, json) -> {
            try {
                ImagineRecipe recipe = ImagineRecipe.fromJson(id, json.getAsJsonObject());
                if (recipe.result() != null) loaded.add(recipe);
            } catch (Exception e) {
                LOGGER.error("Failed to load imagine recipe {}: {}", id, e.getMessage());
            }
        });
        loaded.sort(Comparator.comparingInt(ImagineRecipe::rank).thenComparing(r -> r.id().toString()));
        Map<ResourceLocation, ImagineRecipe> map = new LinkedHashMap<>();
        loaded.forEach(r -> map.put(r.id(), r));
        recipes = map;
        LOGGER.info("Loaded {} imagine recipes", map.size());
    }

    public static ImagineRecipe get(ResourceLocation id) {
        return recipes.get(id);
    }

    public static Collection<ImagineRecipe> all() {
        return recipes.values();
    }
}
