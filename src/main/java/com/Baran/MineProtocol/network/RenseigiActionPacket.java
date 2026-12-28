package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.weapon.WeaponForge;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.Baran.MineProtocol.weapon.WeaponSeries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// クライアント → サーバー：武器を作る（a：武器種、b：シリーズ）、プラグを着ける（a：持ち物の番号）、はずす（a：何番目か）、プラグ2つを虎の巻に替える（a と b：持ち物の番号）
public record RenseigiActionPacket(Action action, BlockPos pos, int a, int b) {

    public enum Action { CRAFT, ATTACH, DETACH, EXCHANGE }

    public static void encode(RenseigiActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.a);
        buf.writeVarInt(msg.b);
    }

    public static RenseigiActionPacket decode(FriendlyByteBuf buf) {
        return new RenseigiActionPacket(buf.readEnum(Action.class), buf.readBlockPos(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(RenseigiActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null && player.isAlive()) {
            switch (msg.action) {
                case CRAFT -> {
                    if (msg.a >= 0 && msg.a < WeaponKind.values().length && msg.b >= 0 && msg.b < WeaponSeries.values().length) {
                        WeaponForge.craft(player, msg.pos, WeaponKind.values()[msg.a], WeaponSeries.values()[msg.b]);
                    }
                }
                case ATTACH -> WeaponForge.attach(player, msg.pos, msg.a);
                case EXCHANGE -> WeaponForge.exchange(player, msg.pos, msg.a, msg.b);
                case DETACH -> WeaponForge.detach(player, msg.pos, msg.a);
            }
        }
        ctx.get().setPacketHandled(true);
    }
}
