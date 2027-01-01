package com.Baran.MineProtocol.imagine;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import com.Baran.MineProtocol.weapon.SkillTools;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.Map;
import java.util.function.Supplier;

// 家畜にエサをあげると、お礼にイデアをもらえる。数は動物の種類ごとに、プレイヤー別に数える（どの1頭にあげてもよい）
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class FeedIdeas {

    // お礼までの回数と、もらったあと次に数え始めるまでの時間（ネームドの休みと同じ10分）
    private static final int NEED = 10;
    private static final long REST = 20 * 60 * 10;
    private static final String KEY = "MineProtocolFeed";

    private static final Map<EntityType<?>, Supplier<Item>> IDEAS = Map.of(
            EntityType.COW, MineProtocolItems.IDEA_COW,
            EntityType.SHEEP, MineProtocolItems.IDEA_SHEEP,
            EntityType.RABBIT, MineProtocolItems.IDEA_RABBIT,
            EntityType.MOOSHROOM, MineProtocolItems.IDEA_MOOSHROOM,
            EntityType.HORSE, MineProtocolItems.IDEA_HORSE,
            EntityType.GOAT, MineProtocolItems.IDEA_GOAT);

    @SubscribeEvent
    public static void onFeed(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getTarget() instanceof Animal animal) || !animal.isAlive() || animal.isBaby()) return;
        Supplier<Item> idea = IDEAS.get(animal.getType());
        ItemStack food = player.getMainHandItem();
        if (idea == null || !animal.isFood(food)) return;
        // ウマは、なつかせてから。なつかせるためのエサと、繁殖に使う金のエサは、もとの使い方のままにする
        boolean horse = animal instanceof AbstractHorse;
        if (horse && (!((AbstractHorse) animal).isTamed() || food.is(Items.GOLDEN_CARROT) || food.is(Items.GOLDEN_APPLE) || food.is(Items.ENCHANTED_GOLDEN_APPLE))) return;

        CompoundTag data = data(player);
        String id = EntityType.getKey(animal.getType()).getPath();
        long now = player.server.overworld().getGameTime();
        if (now < data.getLong(id + "Rest")) {
            player.displayClientMessage(Component.translatable("feed.mineprotocol.full", animal.getType().getDescription()).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        // 繁殖できるときは、もとの動きに食べさせる。できないときは、ここで食べさせる
        if (horse || animal.getAge() != 0 || !animal.canFallInLove()) {
            if (!player.getAbilities().instabuild) food.shrink(1);
            animal.heal(2.0F);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            player.swing(InteractionHand.MAIN_HAND, true);
        }
        player.serverLevel().sendParticles(ParticleTypes.HEART, animal.getX(), animal.getY(1.0D) + 0.2D, animal.getZ(), 2, 0.3D, 0.1D, 0.3D, 0.0D);
        player.level().playSound(null, animal, SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, SkillTools.VOLUME, 1.0F);

        int count = data.getInt(id) + 1;
        if (count < NEED) {
            data.putInt(id, count);
            player.displayClientMessage(Component.translatable("feed.mineprotocol.progress", animal.getType().getDescription(), count, NEED).withStyle(ChatFormatting.GREEN), true);
            return;
        }
        data.remove(id);
        data.putLong(id + "Rest", now + REST);
        ItemStack thanks = new ItemStack(idea.get());
        player.displayClientMessage(Component.translatable("feed.mineprotocol.thanks", animal.getType().getDescription(), thanks.getHoverName(), 1).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, SkillTools.VOLUME, 1.4F);
        ItemHandlerHelper.giveItemToPlayer(player, thanks);
    }

    // 死んでも消えない場所に記録する
    private static CompoundTag data(ServerPlayer player) {
        return child(child(player.getPersistentData(), Player.PERSISTED_NBT_TAG), KEY);
    }

    private static CompoundTag child(CompoundTag tag, String key) {
        if (!tag.contains(key)) tag.put(key, new CompoundTag());
        return tag.getCompound(key);
    }
}
