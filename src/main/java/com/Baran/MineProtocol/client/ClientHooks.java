package com.Baran.MineProtocol.client;

import net.minecraft.client.Minecraft;

public class ClientHooks {

    public static void openShop(int villagerId) {
        Minecraft.getInstance().setScreen(new ShopScreen(villagerId));
    }
}
