package com.Baran.MineProtocol.client;

import net.minecraft.client.Minecraft;

// クライアント専用の処理の入り口。共通のコードからはここ経由でしか画面を触らない
public class ClientHooks {

    public static void openShop(int villagerId) {
        Minecraft.getInstance().setScreen(new ShopScreen(villagerId));
    }
}
