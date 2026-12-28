package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.weapon.SkillGrades;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// クライアント → サーバー：スキルを1段階強化する
public record SkillUpgradePacket(String skill) {

    public static void encode(SkillUpgradePacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.skill, 64);
    }

    public static SkillUpgradePacket decode(FriendlyByteBuf buf) {
        return new SkillUpgradePacket(buf.readUtf(64));
    }

    public static void handle(SkillUpgradePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null && player.isAlive()) SkillGrades.upgrade(player, msg.skill);
        ctx.get().setPacketHandled(true);
    }
}
