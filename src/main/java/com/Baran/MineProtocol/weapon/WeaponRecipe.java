package com.Baran.MineProtocol.weapon;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

// 1シリーズ分の作成素材（どの武器種でも同じ）。data/<namespace>/weapon_recipes/<シリーズ>.json から読み込む
public record WeaponRecipe(WeaponSeries series, int rank, List<ItemStack> ingredients) {

    public static WeaponRecipe fromJson(JsonObject json) {
        WeaponSeries series = WeaponSeries.byId(GsonHelper.getAsString(json, "series"));
        if (series == null) throw new JsonParseException("unknown series");
        List<ItemStack> ingredients = new ArrayList<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "ingredients")) {
            JsonObject o = e.getAsJsonObject();
            ResourceLocation id = new ResourceLocation(GsonHelper.getAsString(o, "item"));
            if (!ForgeRegistries.ITEMS.containsKey(id)) throw new JsonParseException("unknown item " + id);
            Item item = ForgeRegistries.ITEMS.getValue(id);
            ingredients.add(new ItemStack(item, GsonHelper.getAsInt(o, "count", 1)));
        }
        return new WeaponRecipe(series, GsonHelper.getAsInt(json, "rank", 1), List.copyOf(ingredients));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeEnum(series);
        buf.writeVarInt(rank);
        buf.writeCollection(ingredients, FriendlyByteBuf::writeItem);
    }

    public static WeaponRecipe read(FriendlyByteBuf buf) {
        return new WeaponRecipe(buf.readEnum(WeaponSeries.class), buf.readVarInt(), buf.readList(FriendlyByteBuf::readItem));
    }
}
