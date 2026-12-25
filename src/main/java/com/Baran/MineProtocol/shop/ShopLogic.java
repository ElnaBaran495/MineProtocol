package com.Baran.MineProtocol.shop;

import com.Baran.MineProtocol.entity.NpcEntity;
import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.List;

public class ShopLogic {

    public static final int BULK_BUY = 10;

    public static boolean isShopNpc(Entity entity) {
        return entity instanceof NpcEntity npc
                && npc.isAlive()
                && npc.getNpcType() == NpcEntity.Type.SHOP;
    }

    public static void trade(ServerPlayer player, int npcId, boolean buy, int index, boolean bulk) {
        Entity npc = player.level().getEntity(npcId);
        if (!isShopNpc(npc) || player.distanceToSqr(npc) > 8 * 8) return;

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
            QuestLogic.onShopBuy(player, entry.goods().copyWithCount(goodsCount * times));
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
        QuestLogic.onShop(player);
    }

    private static void take(ServerPlayer player, Item item, int amount) {
        player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), amount,
                player.inventoryMenu.getCraftSlots());
    }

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
