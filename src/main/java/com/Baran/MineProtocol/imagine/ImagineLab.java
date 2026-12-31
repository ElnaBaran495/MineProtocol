package com.Baran.MineProtocol.imagine;

import com.Baran.MineProtocol.entity.NpcEntity;
import com.Baran.MineProtocol.quest.PlayerQuestData;
import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

// イマジン研究所でイマジンを作る（サーバー側）。★1が60%、★2が35%、★3が5%。
// 同じイマジンを★3が出ないまま10回作ると、次は★3確定（天井はイマジンごとに別々に数える）。
// Bイマジンだけは★がなく、抽選もしない
public class ImagineLab {

    public static final int PITY = 10;
    public static final String PITY_PREFIX = "IMAGINE_PITY|";

    public static String pityKey(ResourceLocation recipeId) {
        return PITY_PREFIX + recipeId;
    }

    public static boolean isLabNpc(Entity entity) {
        return entity instanceof NpcEntity npc && npc.isAlive() && npc.getNpcType() == NpcEntity.Type.LAB;
    }

    public static boolean canCraft(PlayerQuestData data, ImagineRecipe recipe) {
        return data.rank >= recipe.rank() && (!recipe.unlock() || data.flags.contains("RECIPE|" + recipe.id()));
    }

    // 手持ちの数（NBT は見ない。★付きのイマジンなどを素材にしないので問題ない）
    public static int count(ServerPlayer player, ItemStack wanted) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) if (stack.is(wanted.getItem())) n += stack.getCount();
        return n;
    }

    public static void craft(ServerPlayer player, int npcId, ResourceLocation recipeId) {
        Entity npc = player.level().getEntity(npcId);
        ImagineRecipe recipe = ImagineRecipeManager.get(recipeId);
        if (!isLabNpc(npc) || player.distanceToSqr(npc) > 8 * 8 || recipe == null) return;
        PlayerQuestData data = PlayerQuestData.load(player);
        if (!canCraft(data, recipe)) return;

        for (ItemStack need : recipe.ingredients()) {
            if (count(player, need) < need.getCount()) {
                player.displayClientMessage(Component.translatable("imagine.mineprotocol.lab.not_enough"), true);
                player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8F, 1.0F);
                return;
            }
        }
        for (ItemStack need : recipe.ingredients()) {
            player.getInventory().clearOrCountMatchingItems(s -> s.is(need.getItem()), need.getCount(), player.inventoryMenu.getCraftSlots());
        }

        // Bイマジンに★はない。作れば必ず同じものができる
        if (recipe.result() instanceof BImagineItem) {
            ItemStack battle = new ItemStack(recipe.result());
            ItemHandlerHelper.giveItemToPlayer(player, battle.copy());
            player.playNotifySound(SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.0F);
            player.displayClientMessage(Component.translatable("imagine.mineprotocol.lab.crafted", battle.getHoverName()), false);
            QuestLogic.sync(player);
            return;
        }

        String key = pityKey(recipe.id());
        int pity = data.counter(key);
        int star = pity + 1 >= PITY ? 3 : EImagineItem.randomStar(player.getRandom());
        if (star == 3) data.counters.remove(key); else data.counters.put(key, pity + 1);
        data.save(player);

        ItemStack result = EImagineItem.withStar(new ItemStack(recipe.result()), star);
        ItemHandlerHelper.giveItemToPlayer(player, result.copy());
        player.playNotifySound(star == 3 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.PLAYERS, 0.8F, star == 2 ? 1.2F : 1.0F);
        player.displayClientMessage(Component.translatable("imagine.mineprotocol.lab.crafted", result.getHoverName())
                .withStyle(star == 3 ? ChatFormatting.GOLD : ChatFormatting.WHITE), false);
        QuestLogic.sync(player);
    }
}
