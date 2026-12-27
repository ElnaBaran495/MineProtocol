package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.weapon.SwordSkills;
import com.Baran.MineProtocol.weapon.SwordWeaponItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// クライアント → サーバー：スキルのキーを押した・離した、カウンターの左クリック
public record WeaponActionPacket(Action action, int skill) {

    public enum Action { PRESS, RELEASE, COUNTER }

    public static void encode(WeaponActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeByte(msg.skill);
    }

    public static WeaponActionPacket decode(FriendlyByteBuf buf) {
        return new WeaponActionPacket(buf.readEnum(Action.class), buf.readByte());
    }

    public static void handle(WeaponActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null && player.isAlive() && !player.isSpectator() && msg.skill >= 0 && msg.skill < 4
                && player.getMainHandItem().getItem() instanceof SwordWeaponItem) {
            switch (msg.action) {
                case PRESS -> SwordSkills.press(player, msg.skill);
                case RELEASE -> SwordSkills.release(player, msg.skill);
                case COUNTER -> SwordSkills.counter(player);
            }
        }
        ctx.get().setPacketHandled(true);
    }
}
