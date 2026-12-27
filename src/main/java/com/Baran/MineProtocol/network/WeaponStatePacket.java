package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.client.weapon.ClientWeaponData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// サーバー → クライアント：シールドゲージとクールタイム。shield 以外は残りのティック数
public record WeaponStatePacket(float shield, int broken, int counter, int rampart, int[] cooldowns) {

    public static void encode(WeaponStatePacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.shield);
        buf.writeVarInt(msg.broken);
        buf.writeVarInt(msg.counter);
        buf.writeVarInt(msg.rampart);
        buf.writeVarIntArray(msg.cooldowns);
    }

    public static WeaponStatePacket decode(FriendlyByteBuf buf) {
        return new WeaponStatePacket(buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarIntArray(4));
    }

    public static void handle(WeaponStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientWeaponData.setState(msg));
        ctx.get().setPacketHandled(true);
    }
}
