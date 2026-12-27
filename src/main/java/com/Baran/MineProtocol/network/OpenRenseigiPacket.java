package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.client.weapon.ClientWeaponData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// サーバー → クライアント：転球練成儀の画面を開く。pity はシリーズごとの天井の数
public record OpenRenseigiPacket(BlockPos pos, int[] pity) {

    public static void encode(OpenRenseigiPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarIntArray(msg.pity);
    }

    public static OpenRenseigiPacket decode(FriendlyByteBuf buf) {
        return new OpenRenseigiPacket(buf.readBlockPos(), buf.readVarIntArray(64));
    }

    public static void handle(OpenRenseigiPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientWeaponData.openRenseigi(msg.pos, msg.pity));
        ctx.get().setPacketHandled(true);
    }
}
