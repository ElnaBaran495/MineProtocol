package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.weapon.SwordSkills;
import com.Baran.MineProtocol.weapon.SwordWeaponItem;
import com.Baran.MineProtocol.weapon.UltSkills;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponSkills;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// クライアント → サーバー：スキルのキーを押した・離した、カウンターの左クリック、弓と杖の左クリック、武器を振った合図（音を出すため）、必殺技、ギターの左クリックの長押し
public record WeaponActionPacket(Action action, int skill) {

    public enum Action { PRESS, RELEASE, COUNTER, PRIMARY, SWING, ULT, HOLD }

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
                && player.getMainHandItem().getItem() instanceof WeaponItem) {
            switch (msg.action) {
                case PRESS -> WeaponSkills.press(player, msg.skill);
                case RELEASE -> WeaponSkills.release(player, msg.skill);
                case COUNTER -> {
                    if (player.getMainHandItem().getItem() instanceof SwordWeaponItem) SwordSkills.counter(player);
                }
                case PRIMARY -> WeaponSkills.primary(player);
                case ULT -> UltSkills.press(player);
                case HOLD -> WeaponSkills.hold(player);
                case SWING -> WeaponSkills.swingSound(player);
            }
        }
        ctx.get().setPacketHandled(true);
    }
}
