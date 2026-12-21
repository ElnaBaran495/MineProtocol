package com.Baran.MineProtocol.shop;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public record ShopEntry(String category, ItemStack goods, Item currency, int price) {
}
