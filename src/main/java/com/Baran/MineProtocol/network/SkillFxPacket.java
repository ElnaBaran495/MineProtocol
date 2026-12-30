package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.client.weapon.AreaCircles;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// サーバー → クライアント：スキルの見た目だけのお知らせ。owner は使ったプレイヤー、ticks は残る時間
public record SkillFxPacket(int owner, int type, Vec3 pos, float radius, int color, int ticks) {

    // その場に残る円、プレイヤーと一緒に動く円、円を全部消す、両手の斧を同時に振る
    public static final int AREA = 0, AURA = 1, CLEAR = 2, BOTH_HANDS = 3;

    public static void encode(SkillFxPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.owner);
        buf.writeByte(msg.type);
        buf.writeDouble(msg.pos.x);
        buf.writeDouble(msg.pos.y);
        buf.writeDouble(msg.pos.z);
        buf.writeFloat(msg.radius);
        buf.writeInt(msg.color);
        buf.writeVarInt(msg.ticks);
    }

    public static SkillFxPacket decode(FriendlyByteBuf buf) {
        return new SkillFxPacket(buf.readVarInt(), buf.readByte(), new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readFloat(), buf.readInt(), buf.readVarInt());
    }

    public static void handle(SkillFxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AreaCircles.receive(msg));
        ctx.get().setPacketHandled(true);
    }
}
