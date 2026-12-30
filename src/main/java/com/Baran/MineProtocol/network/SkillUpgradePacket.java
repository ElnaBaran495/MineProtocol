package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.weapon.SkillGrades;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// クライアント → サーバー：スキルを1段階強化する（branch が 0）、αかβを選ぶ（1 か 2）、キーに置く（EQUIP＋0〜3）
public record SkillUpgradePacket(String skill, int branch) {

    public static final int EQUIP = 10;

    public static void encode(SkillUpgradePacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.skill, 64);
        buf.writeByte(msg.branch);
    }

    public static SkillUpgradePacket decode(FriendlyByteBuf buf) {
        return new SkillUpgradePacket(buf.readUtf(64), buf.readByte());
    }

    public static void handle(SkillUpgradePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null && player.isAlive()) {
            if (msg.branch == 0) SkillGrades.upgrade(player, msg.skill);
            else if (msg.branch >= EQUIP) SkillGrades.equip(player, msg.skill, msg.branch - EQUIP);
            else SkillGrades.choose(player, msg.skill, msg.branch);
        }
        ctx.get().setPacketHandled(true);
    }
}
