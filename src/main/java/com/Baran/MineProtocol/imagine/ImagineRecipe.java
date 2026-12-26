package com.Baran.MineProtocol.imagine;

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

// イマジン研究所のレシピ1件。data/<namespace>/imagine_recipes/<名前>.json から読み込む
// rank：作れるようになる冒険者ランク、unlock：true ならクエストの報酬でレシピを手に入れるまで作れない
public record ImagineRecipe(ResourceLocation id, Item result, int rank, boolean unlock, List<ItemStack> ingredients) {

    public static ImagineRecipe fromJson(ResourceLocation id, JsonObject json) {
        Item result = ForgeRegistries.ITEMS.getValue(new ResourceLocation(GsonHelper.getAsString(json, "result")));
        List<ItemStack> ingredients = new ArrayList<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "ingredients")) {
            JsonObject o = e.getAsJsonObject();
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(GsonHelper.getAsString(o, "item")));
            if (item != null) ingredients.add(new ItemStack(item, GsonHelper.getAsInt(o, "count", 1)));
        }
        return new ImagineRecipe(id, result, GsonHelper.getAsInt(json, "rank", 1), GsonHelper.getAsBoolean(json, "unlock", false),
                List.copyOf(ingredients));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeResourceLocation(id);
        buf.writeItem(new ItemStack(result));
        buf.writeVarInt(rank);
        buf.writeBoolean(unlock);
        buf.writeVarInt(ingredients.size());
        ingredients.forEach(s -> {
            buf.writeItem(s.copyWithCount(1));
            buf.writeVarInt(s.getCount());
        });
    }

    public static ImagineRecipe read(FriendlyByteBuf buf) {
        ResourceLocation id = buf.readResourceLocation();
        Item result = buf.readItem().getItem();
        int rank = buf.readVarInt();
        boolean unlock = buf.readBoolean();
        int n = buf.readVarInt();
        List<ItemStack> ingredients = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ItemStack stack = buf.readItem();
            ingredients.add(stack.copyWithCount(buf.readVarInt()));
        }
        return new ImagineRecipe(id, result, rank, unlock, ingredients);
    }
}
