package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.client.weapon.ClientWeaponData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// サーバー → クライアント：武器のゲージとクールタイム。gauge 以外は残りのティック数。root は動けない時間、cooldowns はスキル1〜4と必殺技
public record WeaponStatePacket(float gauge, int broken, int counter, int root, int[] cooldowns) {

    public static void encode(WeaponStatePacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.gauge);
        buf.writeVarInt(msg.broken);
        buf.writeVarInt(msg.counter);
        buf.writeVarInt(msg.root);
        buf.writeVarIntArray(msg.cooldowns);
    }

    public static WeaponStatePacket decode(FriendlyByteBuf buf) {
        return new WeaponStatePacket(buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarIntArray(5));
    }

    public static void handle(WeaponStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientWeaponData.setState(msg));
        ctx.get().setPacketHandled(true);
    }
}
