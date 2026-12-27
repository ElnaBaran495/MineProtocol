package com.Baran.MineProtocol.quest;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.weapon.WeaponItem;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.brewing.PlayerBrewedPotionEvent;
import net.minecraftforge.event.entity.living.AnimalTameEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class QuestEvents {

    // 一度でもダメージを与えたプレイヤーを、倒されるまで敵に記録しておく
    private static final String DAMAGERS = "mineprotocol_damagers";

    @SubscribeEvent
    public static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new QuestManager());
        event.addListener(new com.Baran.MineProtocol.imagine.ImagineRecipeManager());
    }

    // ログイン時と /reload 時に、依頼の中身と状態を送る
    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            QuestLogic.syncDefinitions(event.getPlayer());
            QuestLogic.sync(event.getPlayer());
        } else {
            for (ServerPlayer player : event.getPlayerList().getPlayers()) {
                QuestLogic.syncDefinitions(player);
                QuestLogic.sync(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            QuestLogic.onFlag(player, QuestObjective.Type.DIMENSION, player.level().dimension().location().toString());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) QuestLogic.sync(player);
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            QuestLogic.onFlag(player, QuestObjective.Type.DIMENSION, event.getTo().location().toString());
        }
    }

    // 2秒に1回、建造物の中にいるかを調べる
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 40 == 0) {
            QuestLogic.checkStructures(player);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        LivingEntity target = event.getEntity();
        if (target == player) return;

        ListTag list = target.getPersistentData().getList(DAMAGERS, Tag.TAG_INT_ARRAY);
        for (Tag t : list) {
            if (NbtUtils.loadUUID(t).equals(player.getUUID())) return;
        }
        list.add(NbtUtils.createUUID(player.getUUID()));
        target.getPersistentData().put(DAMAGERS, list);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || target.getServer() == null) return;

        // 新しい武器で敵にとどめを刺した数（クラスクエスト用）
        if (target instanceof Enemy && event.getSource().is(DamageTypes.PLAYER_ATTACK) && event.getSource().getEntity() instanceof ServerPlayer killer
                && killer.getMainHandItem().getItem() instanceof WeaponItem weapon) {
            QuestLogic.onWeapon(killer, weapon.kind().id + "_kill", 1);
        }

        for (Tag t : target.getPersistentData().getList(DAMAGERS, Tag.TAG_INT_ARRAY)) {
            UUID uuid = NbtUtils.loadUUID(t);
            ServerPlayer player = target.getServer().getPlayerList().getPlayer(uuid);
            if (player != null) QuestLogic.onKill(player, target, event.getSource().getEntity() == player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && !player.isCreative() && !player.isSpectator()) {
            QuestLogic.onMine(player, event.getState().getBlock());
        }
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            QuestLogic.onItem(player, QuestObjective.Type.CRAFT, event.getCrafting());
            QuestLogic.onItem(player, QuestObjective.Type.OBTAIN, event.getCrafting());
        }
    }

    @SubscribeEvent
    public static void onSmelt(PlayerEvent.ItemSmeltedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            QuestLogic.onItem(player, QuestObjective.Type.SMELT, event.getSmelting());
            QuestLogic.onItem(player, QuestObjective.Type.OBTAIN, event.getSmelting());
        }
    }

    @SubscribeEvent
    public static void onPickup(PlayerEvent.ItemPickupEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) QuestLogic.onItem(player, QuestObjective.Type.OBTAIN, event.getStack());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFished(ItemFishedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            for (ItemStack stack : event.getDrops()) QuestLogic.onItem(player, QuestObjective.Type.FISH, stack);
        }
    }

    @SubscribeEvent
    public static void onBrew(PlayerBrewedPotionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            var potion = ForgeRegistries.POTIONS.getKey(PotionUtils.getPotion(event.getStack()));
            if (potion != null) QuestLogic.onId(player, QuestObjective.Type.BREW, potion);
        }
    }

    @SubscribeEvent
    public static void onTame(AnimalTameEvent event) {
        if (event.getTamer() instanceof ServerPlayer player) {
            QuestLogic.onEntityAction(player, QuestObjective.Type.TAME, event.getAnimal().getType());
        }
    }

    @SubscribeEvent
    public static void onBreed(BabyEntitySpawnEvent event) {
        if (event.getCausedByPlayer() instanceof ServerPlayer player && event.getParentA() != null) {
            QuestLogic.onEntityAction(player, QuestObjective.Type.BREED, event.getParentA().getType());
        }
    }

    @SubscribeEvent
    public static void onTrade(TradeWithVillagerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            QuestLogic.onEntityAction(player, QuestObjective.Type.TRADE, event.getAbstractVillager().getType());
        }
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) {
            QuestLogic.onPet(player, event.getTarget());
        }
    }
}
