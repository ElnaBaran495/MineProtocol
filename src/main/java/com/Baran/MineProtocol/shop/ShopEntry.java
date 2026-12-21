package com.Baran.MineProtocol.shop;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 交換所の1行分。
 * 「買う」なら goods を受け取って currency を price 個払う。
 * 「売る」なら goods を渡して currency を price 個受け取る。
 */
public record ShopEntry(String category, ItemStack goods, Item currency, int price) {
}
