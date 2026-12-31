package com.Baran.MineProtocol.imagine;

import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class ImagineEvents {

    private static final ResourceLocation KEY = new ResourceLocation(MineProtocol.MOD_ID, "imagines");

    @SubscribeEvent
    public static void onAttach(AttachCapabilitiesEvent<net.minecraft.world.entity.Entity> event) {
        if (event.getObject() instanceof Player player) {
            event.addCapability(KEY, new ImagineCapability.Provider(player));
        }
    }

    // 死んだとき、keepInventory がオフならイマジンも落とす
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) return;
        if (player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        ImagineInventory inventory = ImagineCapability.get(player);
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.extractItem(slot, 64, false);
            if (!stack.isEmpty()) {
                event.getDrops().add(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack));
            }
        }
    }

    // 生き返ったとき・エンドから戻ったときは、新しいプレイヤーに中身を移す
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        original.reviveCaps();
        ImagineInventory from = ImagineCapability.get(original);
        ImagineInventory to = ImagineCapability.get(event.getEntity());
        to.deserializeNBT(from.serializeNBT());
        original.invalidateCaps();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        ImagineStats.apply(event.getEntity());
        if (event.getEntity() instanceof ServerPlayer player) BImagines.sync(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        ImagineStats.apply(event.getEntity());
        if (event.getEntity() instanceof ServerPlayer player) BImagines.sync(player);
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        ImagineStats.apply(event.getEntity());
        if (event.getEntity() instanceof ServerPlayer player) BImagines.sync(player);
    }

    @Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBus {
        @SubscribeEvent
        public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
            event.register(ImagineInventory.class);
        }
    }
}
