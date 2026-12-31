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

    // その場に残る円、円を全部消す、両手の斧を同時に振る（ticks が 1 なら振り上げたまま、2 なら叩きつけ）、ギターで殴る（ticks の間ネックを握る）、ギターを弾く、ハンマーの振り方（ticks は HammerRender の番号）、ハンマーの頭が飛んでいるか、体ごと回る（radius は1ティックに回る角度、color が 1 なら頭を前に、2 なら横向きに体を寝かせて回る）、槍と杖の動き（color は Motions の番号）、必殺技のカットイン（color は帯の色）
    public static final int AREA = 0, CLEAR = 1, BOTH_HANDS = 2, SMASH = 3, STRUM = 4, HAMMER = 5, HEAD = 6, SPIN = 7, MOTION = 8, CUT_IN = 9;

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
