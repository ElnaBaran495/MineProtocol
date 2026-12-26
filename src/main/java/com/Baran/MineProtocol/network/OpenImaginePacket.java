package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.imagine.ImagineCapability;
import com.Baran.MineProtocol.imagine.ImagineMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import java.util.function.Supplier;

// クライアント → サーバー：イマジンの画面を開きたい
public record OpenImaginePacket() {

    public static void encode(OpenImaginePacket msg, FriendlyByteBuf buf) {
    }

    public static OpenImaginePacket decode(FriendlyByteBuf buf) {
        return new OpenImaginePacket();
    }

    public static void handle(OpenImaginePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null && player.isAlive()) {
            NetworkHooks.openScreen(player, new SimpleMenuProvider(
                    (id, inventory, p) -> new ImagineMenu(id, inventory, ImagineCapability.get(player)),
                    Component.translatable("imagine.mineprotocol.title")));
        }
        ctx.get().setPacketHandled(true);
    }
}
