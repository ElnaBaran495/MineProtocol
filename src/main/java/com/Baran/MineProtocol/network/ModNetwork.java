package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {

    private static final String VERSION = "3";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MineProtocol.MOD_ID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        CHANNEL.messageBuilder(ShopTradePacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ShopTradePacket::encode)
                .decoder(ShopTradePacket::decode)
                .consumerMainThread(ShopTradePacket::handle)
                .add();
        CHANNEL.messageBuilder(QuestActionPacket.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(QuestActionPacket::encode)
                .decoder(QuestActionPacket::decode)
                .consumerMainThread(QuestActionPacket::handle)
                .add();
        CHANNEL.messageBuilder(QuestDefsPacket.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(QuestDefsPacket::encode)
                .decoder(QuestDefsPacket::decode)
                .consumerMainThread(QuestDefsPacket::handle)
                .add();
        CHANNEL.messageBuilder(QuestStatePacket.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(QuestStatePacket::encode)
                .decoder(QuestStatePacket::decode)
                .consumerMainThread(QuestStatePacket::handle)
                .add();
    }
}
