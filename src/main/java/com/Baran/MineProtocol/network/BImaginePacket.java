package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.imagine.BImagines;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// クライアント → サーバー：Bイマジンを呼び出したい。slot は 0 か 1
public record BImaginePacket(int slot) {

    public static void encode(BImaginePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.slot);
    }

    public static BImaginePacket decode(FriendlyByteBuf buf) {
        return new BImaginePacket(buf.readVarInt());
    }

    public static void handle(BImaginePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null) BImagines.summon(player, msg.slot);
        ctx.get().setPacketHandled(true);
    }
}
