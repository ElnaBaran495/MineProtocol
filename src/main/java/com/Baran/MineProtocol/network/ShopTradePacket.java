package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.shop.ShopLogic;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// 「この村人から、買う／売るの◯番目を、1回（またはまとめて）」をサーバーに伝える
public record ShopTradePacket(int villagerId, boolean buy, int index, boolean bulk) {

    public static void encode(ShopTradePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.villagerId);
        buf.writeBoolean(msg.buy);
        buf.writeVarInt(msg.index);
        buf.writeBoolean(msg.bulk);
    }

    public static ShopTradePacket decode(FriendlyByteBuf buf) {
        return new ShopTradePacket(buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(ShopTradePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null) {
            ShopLogic.trade(player, msg.villagerId, msg.buy, msg.index, msg.bulk);
        }
        ctx.get().setPacketHandled(true);
    }
}
