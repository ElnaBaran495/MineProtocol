package com.Baran.MineProtocol.imagine;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// 着けているイマジンの効果を、プレイヤーの属性に反映する
public class ImagineStats {

    private static Set<Attribute> attributes;

    // イマジンが上げる属性の一覧。古い効果は、着け替えのたびにこの全部から消してから付け直す
    private static Set<Attribute> attributes() {
        if (attributes == null) {
            Set<Attribute> set = new LinkedHashSet<>();
            for (RegistryObject<Item> item : ImagineDefs.ITEMS.values()) {
                if (item.get() instanceof EImagineItem imagine) imagine.stats().forEach(s -> set.add(s.attribute().get()));
            }
            for (RegistryObject<Item> item : BImagineDefs.ITEMS.values()) {
                if (item.get() instanceof BImagineItem imagine) imagine.stats().forEach(s -> set.add(s.attribute().get()));
            }
            attributes = set;
        }
        return attributes;
    }

    // そのイマジンの効果。Eイマジンは★で変わり、Bイマジンはアビリティの分だけ
    public static List<EImagineItem.Stat> stats(ItemStack stack) {
        if (stack.getItem() instanceof EImagineItem imagine) return imagine.stats();
        return stack.getItem() instanceof BImagineItem imagine ? imagine.stats() : List.of();
    }

    private static UUID uuid(int slot, Attribute attribute) {
        String key = "mineprotocol:imagine/" + slot + "/" + ForgeRegistries.ATTRIBUTES.getKey(attribute);
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }

    public static void apply(Player player) {
        ImagineInventory inventory = ImagineCapability.get(player);
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            for (Attribute attribute : attributes()) {
                AttributeInstance instance = player.getAttribute(attribute);
                if (instance != null) instance.removeModifier(uuid(slot, attribute));
            }
            ItemStack stack = inventory.getStackInSlot(slot);
            int star = EImagineItem.getStar(stack);
            for (EImagineItem.Stat stat : stats(stack)) {
                double value = stat.value(star);
                AttributeInstance instance = player.getAttribute(stat.attribute().get());
                if (instance == null || value == 0) continue;
                instance.addTransientModifier(new AttributeModifier(uuid(slot, stat.attribute().get()), "Imagine", value, stat.operation()));
            }
        }
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    // 「+2 最大体力」「+10% 移動速度」のような文
    public static MutableComponent describe(EImagineItem.Stat stat, int star) {
        double value = stat.value(star);
        Component name = Component.translatable(stat.attribute().get().getDescriptionId());
        String number;
        if (stat.percent()) {
            number = Math.round(value * 100) + "%";
        } else {
            number = value == Math.floor(value) ? String.valueOf((int) value) : String.valueOf(value);
        }
        return Component.literal("+" + number + " ").append(name);
    }
}
