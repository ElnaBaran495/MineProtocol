package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.imagine.ImagineLab;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// クライアント → サーバー：イマジン研究所で作りたい
public record ImagineCraftPacket(int npcId, ResourceLocation recipeId) {

    public static void encode(ImagineCraftPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.npcId);
        buf.writeResourceLocation(msg.recipeId);
    }

    public static ImagineCraftPacket decode(FriendlyByteBuf buf) {
        return new ImagineCraftPacket(buf.readVarInt(), buf.readResourceLocation());
    }

    public static void handle(ImagineCraftPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null) ImagineLab.craft(player, msg.npcId, msg.recipeId);
        ctx.get().setPacketHandled(true);
    }
}
