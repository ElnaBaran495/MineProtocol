package com.Baran.MineProtocol.client;

import net.minecraft.client.Minecraft;

public class ClientHooks {

    public static void openShop(int npcId) {
        Minecraft.getInstance().setScreen(new ShopScreen(npcId));
    }

    public static void openReception(int npcId) {
        Minecraft.getInstance().setScreen(new ReceptionScreen(npcId));
    }
}
