package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.client.weapon.ClientWeaponData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.Map;
import java.util.function.Supplier;

// サーバー → クライアント：スキルごとの段階（1〜4）
public record SkillGradesPacket(Map<String, Integer> grades) {

    public static void encode(SkillGradesPacket msg, FriendlyByteBuf buf) {
        buf.writeMap(msg.grades, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeVarInt);
    }

    public static SkillGradesPacket decode(FriendlyByteBuf buf) {
        return new SkillGradesPacket(buf.readMap(FriendlyByteBuf::readUtf, FriendlyByteBuf::readVarInt));
    }

    public static void handle(SkillGradesPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientWeaponData.setGrades(msg.grades));
        ctx.get().setPacketHandled(true);
    }
}
