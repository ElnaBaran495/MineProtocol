package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.client.weapon.SkillScreen;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.network.BImaginePacket;
import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.OpenImaginePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class ClientForgeEvents {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        while (ModKeyBindings.QUEST_LOG.consumeClick()) {
            if (mc.screen == null && mc.player != null) mc.setScreen(new QuestLogScreen());
        }
        while (ModKeyBindings.SKILL_INFO.consumeClick()) {
            if (mc.screen == null && mc.player != null) mc.setScreen(new SkillScreen(mc.player.getMainHandItem()));
        }
        while (ModKeyBindings.IMAGINE.consumeClick()) {
            if (mc.screen == null && mc.player != null) ModNetwork.CHANNEL.sendToServer(new OpenImaginePacket());
        }
    }

    @SubscribeEvent
    public static void onBattleKeys(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.player == null) return;
        if (!mc.isPaused()) BImagineHud.tick();
        for (int i = 0; i < ModKeyBindings.BATTLE.length; i++) {
            while (ModKeyBindings.BATTLE[i].consumeClick()) {
                if (mc.screen == null) ModNetwork.CHANNEL.sendToServer(new BImaginePacket(i));
            }
        }
    }

    // インベントリ画面に、イマジンの画面を開くボタンを足す（レシピ本のボタンの右）
    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen screen) {
            event.addListener(new ImagineButton(screen));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientQuestData.clear();
        BImagineHud.clear();
    }
}
