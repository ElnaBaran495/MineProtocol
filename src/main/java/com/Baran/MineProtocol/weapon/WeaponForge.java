package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.imagine.ImagineLab;
import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.OpenRenseigiPacket;
import com.Baran.MineProtocol.quest.PlayerQuestData;
import com.Baran.MineProtocol.quest.QuestLogic;
import com.Baran.MineProtocol.regi.MineProtocolBlocks;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.network.PacketDistributor;

// 転球練成儀での作成と、プラグの付け外し（サーバー側）
public class WeaponForge {

    // 4ソケットが出ないまま19本作ると、20本目は確定（シリーズごとに数える）
    public static final int PITY = 20;
    private static final String PITY_PREFIX = "WEAPON_PITY|";

    public static boolean isNear(Player player, BlockPos pos) {
        return player.level().isLoaded(pos) && player.level().getBlockState(pos).is(MineProtocolBlocks.Blocks.TENKYU_RENSEIGI.get())
                && player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 8 * 8;
    }

    // 画面を開く。すでに開いていれば、天井の数だけ更新される
    public static void open(ServerPlayer player, BlockPos pos) {
        PlayerQuestData data = PlayerQuestData.load(player);
        int[] pity = new int[WeaponSeries.values().length];
        for (WeaponSeries s : WeaponSeries.values()) pity[s.ordinal()] = data.counter(PITY_PREFIX + s.id);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenRenseigiPacket(pos, pity));
    }

    public static void craft(ServerPlayer player, BlockPos pos, WeaponKind kind, WeaponSeries series) {
        WeaponRecipe recipe = WeaponRecipeManager.get(series);
        if (recipe == null || !isNear(player, pos)) return;
        PlayerQuestData data = PlayerQuestData.load(player);
        if (data.rank < recipe.rank()) return;
        for (ItemStack need : recipe.ingredients()) {
            if (ImagineLab.count(player, need) < need.getCount()) {
                player.displayClientMessage(Component.translatable("imagine.mineprotocol.lab.not_enough"), true);
                player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8F, 1.0F);
                return;
            }
        }
        for (ItemStack need : recipe.ingredients()) {
            player.getInventory().clearOrCountMatchingItems(s -> s.is(need.getItem()), need.getCount(), player.inventoryMenu.getCraftSlots());
        }

        String key = PITY_PREFIX + series.id;
        int pity = data.counter(key);
        int sockets = pity + 1 >= PITY ? WeaponData.MAX_SOCKETS : WeaponData.randomSockets(player.getRandom());
        boolean best = sockets == WeaponData.MAX_SOCKETS;
        if (best) data.counters.remove(key); else data.counters.put(key, pity + 1);
        data.save(player);
        QuestLogic.onWeapon(player, "weapon_craft", 1);

        ItemStack result = WeaponData.withSockets(new ItemStack(WeaponDefs.weapon(kind, series)), sockets);
        Component name = result.getHoverName();
        ItemHandlerHelper.giveItemToPlayer(player, result);
        player.playNotifySound(best ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.0F);
        player.displayClientMessage(Component.translatable("weapon.mineprotocol.crafted", name, sockets)
                .withStyle(best ? ChatFormatting.GOLD : ChatFormatting.WHITE), false);
        open(player, pos);
    }

    // ホットバーにある武器（1本だけ）。付け外しはこの武器に対して行う
    public static ItemStack hotbarWeapon(Player player) {
        Inventory inventory = player.getInventory();
        if (inventory.getSelected().getItem() instanceof WeaponItem) return inventory.getSelected();
        for (int i = 0; i < Inventory.getSelectionSize(); i++) {
            if (inventory.getItem(i).getItem() instanceof WeaponItem) return inventory.getItem(i);
        }
        return ItemStack.EMPTY;
    }

    public static int pasteCount(Player player) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) if (stack.is(MineProtocolItems.UNION_PASTE.get())) n += stack.getCount();
        return n;
    }

    // クリエイティブでは、なくても着けられる
    public static boolean hasPaste(Player player) {
        return player.getAbilities().instabuild || pasteCount(player) > 0;
    }

    public static void attach(ServerPlayer player, BlockPos pos, int slot) {
        ItemStack weapon = hotbarWeapon(player);
        if (!isNear(player, pos) || weapon.isEmpty() || slot < 0 || slot >= player.getInventory().items.size()) return;
        ItemStack plug = player.getInventory().items.get(slot);
        if (!(plug.getItem() instanceof PlugItem item) || !WeaponData.canAttach(weapon, item.type(), PlugItem.grade(plug))) return;
        // ユニオンペーストを1個使う（はずしても戻らない）
        if (!hasPaste(player)) {
            player.displayClientMessage(Component.translatable("weapon.mineprotocol.no_paste"), true);
            player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8F, 1.0F);
            return;
        }
        if (!player.getAbilities().instabuild) {
            player.getInventory().clearOrCountMatchingItems(s -> s.is(MineProtocolItems.UNION_PASTE.get()), 1, player.inventoryMenu.getCraftSlots());
        }
        WeaponData.attach(weapon, item.type(), PlugItem.grade(plug));
        plug.shrink(1);
        QuestLogic.onWeapon(player, "plug_attach", 1);
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    // 同じGの複合プラグ2つを、クラス虎の巻1冊に替える（G1・G2はG1の虎の巻、G3・G4はG3の虎の巻）。a と b は持ち物の番号
    public static void exchange(ServerPlayer player, BlockPos pos, int a, int b) {
        var items = player.getInventory().items;
        if (!isNear(player, pos) || a < 0 || b < 0 || a >= items.size() || b >= items.size()) return;
        ItemStack first = items.get(a), second = items.get(b);
        if (!canExchange(first, second) || a == b && first.getCount() < 2) return;
        ItemStack result = exchangeResult(PlugItem.grade(first));
        first.shrink(1);
        second.shrink(1);
        ItemHandlerHelper.giveItemToPlayer(player, result);
        player.playNotifySound(SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    public static boolean isComposite(ItemStack stack) {
        return stack.getItem() instanceof PlugItem plug && plug.type().group == PlugType.Group.COMPOSITE;
    }

    public static boolean canExchange(ItemStack a, ItemStack b) {
        return isComposite(a) && isComposite(b) && PlugItem.grade(a) == PlugItem.grade(b);
    }

    public static ItemStack exchangeResult(int grade) {
        return new ItemStack(grade <= 2 ? MineProtocolItems.TORANOMAKI_G1.get() : MineProtocolItems.TORANOMAKI_G3.get());
    }

    public static void detach(ServerPlayer player, BlockPos pos, int index) {
        ItemStack weapon = hotbarWeapon(player);
        if (!isNear(player, pos) || weapon.isEmpty()) return;
        WeaponData.Plug plug = WeaponData.detach(weapon, index);
        if (plug == null) return;
        ItemHandlerHelper.giveItemToPlayer(player, PlugItem.create(plug.type(), plug.grade()));
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
