package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.client.ModKeyBindings;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.WeaponActionPacket;
import com.Baran.MineProtocol.weapon.SwordWeaponItem;
import com.Baran.MineProtocol.weapon.WeaponItem;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// スキルのキー入力と、カウンターの左クリック
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class WeaponClientEvents {

    private static final boolean[] held = new boolean[4];

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (event.phase == TickEvent.Phase.START) {
            // 盾を構えている間の左クリックはバニラが捨ててしまうので、その前に拾う
            if (mc.screen == null && ClientWeaponData.counterReady() && mc.player.getMainHandItem().getItem() instanceof SwordWeaponItem) {
                boolean clicked = false;
                while (mc.options.keyAttack.consumeClick()) clicked = true;
                if (clicked) {
                    ClientWeaponData.useCounter();
                    send(WeaponActionPacket.Action.COUNTER, 0);
                }
            }
            return;
        }
        if (!mc.isPaused()) ClientWeaponData.tick();
        boolean usable = mc.screen == null && !mc.player.isSpectator() && mc.player.getMainHandItem().getItem() instanceof WeaponItem;
        for (int i = 0; i < 4; i++) {
            boolean pressed = false;
            while (ModKeyBindings.SKILLS[i].consumeClick()) pressed = true;
            if (pressed && usable && !held[i]) {
                held[i] = true;
                send(WeaponActionPacket.Action.PRESS, i);
            }
            if (held[i] && (!usable || !ModKeyBindings.SKILLS[i].isDown())) {
                held[i] = false;
                send(WeaponActionPacket.Action.RELEASE, i);
            }
        }
    }

    private static void send(WeaponActionPacket.Action action, int skill) {
        ModNetwork.CHANNEL.sendToServer(new WeaponActionPacket(action, skill));
    }

    // ランパートの間は動けない
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!ClientWeaponData.rampart()) return;
        event.getInput().forwardImpulse = 0;
        event.getInput().leftImpulse = 0;
        event.getInput().jumping = false;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientWeaponData.clear();
    }
}
