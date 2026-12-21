package com.Baran.MineProtocol.shop;

import com.Baran.MineProtocol.villager.ModVillagers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.List;

/**
 * 実際の売り買い。必ずサーバー側だけで動く。
 * クライアントから届く情報（どの村人・何番目の商品か）は信用せず、ここで全部確かめ直す。
 */
public class ShopLogic {

    public static final int BULK_BUY = 10; // Shift+クリックで買う回数

    public static boolean isShopVillager(Entity entity) {
        return entity instanceof Villager villager
                && villager.isAlive()
                && !villager.isBaby()
                && villager.getVillagerData().getProfession() == ModVillagers.KINENHIN.get();
    }

    public static void trade(ServerPlayer player, int villagerId, boolean buy, int index, boolean bulk) {
        Entity villager = player.level().getEntity(villagerId);
        if (!isShopVillager(villager) || player.distanceToSqr(villager) > 8 * 8) return;

        List<ShopEntry> list = buy ? ShopCatalog.buy() : ShopCatalog.sell();
        if (index < 0 || index >= list.size()) return;
        ShopEntry entry = list.get(index);
        Inventory inv = player.getInventory();
        Item goodsItem = entry.goods().getItem();
        int goodsCount = entry.goods().getCount();

        if (buy) {
            int canAfford = inv.countItem(entry.currency()) / entry.price();
            int times = Math.min(bulk ? BULK_BUY : 1, canAfford);
            if (times <= 0) {
                fail(player, Component.translatable("shop.mineprotocol.not_enough",
                        entry.currency().getDescription()));
                return;
            }
            take(player, entry.currency(), entry.price() * times);
            give(player, entry.goods(), goodsCount * times);
        } else {
            int have = inv.countItem(goodsItem) / goodsCount;
            int times = bulk ? have : Math.min(1, have);
            if (times <= 0) {
                fail(player, Component.translatable("shop.mineprotocol.no_item", goodsItem.getDescription()));
                return;
            }
            take(player, goodsItem, goodsCount * times);
            give(player, new ItemStack(entry.currency()), entry.price() * times);
        }

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.2f);
    }

    // インベントリから指定の数だけ取り除く
    private static void take(ServerPlayer player, Item item, int amount) {
        player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), amount,
                player.inventoryMenu.getCraftSlots());
    }

    // 64個ずつに分けて渡す（入りきらない分は足元に落ちる）
    private static void give(ServerPlayer player, ItemStack template, int total) {
        while (total > 0) {
            int n = Math.min(total, template.getMaxStackSize());
            ItemHandlerHelper.giveItemToPlayer(player, template.copyWithCount(n));
            total -= n;
        }
    }

    private static void fail(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.6f, 1.0f);
    }
}
