package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

// クライアント⇔サーバーの通信路。今は「交換所で売り買いしたい」という1種類だけ
public class ModNetwork {

    private static final String VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MineProtocol.MOD_ID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        CHANNEL.messageBuilder(ShopTradePacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ShopTradePacket::encode)
                .decoder(ShopTradePacket::decode)
                .consumerMainThread(ShopTradePacket::handle)
                .add();
    }
}
