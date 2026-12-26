package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.client.ClientQuestData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

// サーバー → クライアント：受注中の依頼と進み具合、優先表示、受けられる依頼
public record QuestStatePacket(Map<ResourceLocation, int[]> accepted, List<ResourceLocation> pinned,
                               List<ResourceLocation> available, boolean hudHidden,
                               int rank, int clears, int clearsNeeded, boolean catUnlocked,
                               Map<ResourceLocation, Integer> pity, List<ResourceLocation> unlockedRecipes) {

    public static void encode(QuestStatePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.accepted.size());
        msg.accepted.forEach((id, progress) -> {
            buf.writeResourceLocation(id);
            buf.writeVarIntArray(progress);
        });
        buf.writeCollection(msg.pinned, FriendlyByteBuf::writeResourceLocation);
        buf.writeCollection(msg.available, FriendlyByteBuf::writeResourceLocation);
        buf.writeBoolean(msg.hudHidden);
        buf.writeVarInt(msg.rank);
        buf.writeVarInt(msg.clears);
        buf.writeVarInt(msg.clearsNeeded);
        buf.writeBoolean(msg.catUnlocked);
        buf.writeMap(msg.pity, FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::writeVarInt);
        buf.writeCollection(msg.unlockedRecipes, FriendlyByteBuf::writeResourceLocation);
    }

    public static QuestStatePacket decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        Map<ResourceLocation, int[]> accepted = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) accepted.put(buf.readResourceLocation(), buf.readVarIntArray());
        List<ResourceLocation> pinned = buf.readList(FriendlyByteBuf::readResourceLocation);
        List<ResourceLocation> available = buf.readList(FriendlyByteBuf::readResourceLocation);
        return new QuestStatePacket(accepted, pinned, available, buf.readBoolean(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(),
                buf.readMap(FriendlyByteBuf::readResourceLocation, FriendlyByteBuf::readVarInt),
                buf.readList(FriendlyByteBuf::readResourceLocation));
    }

    public static void handle(QuestStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientQuestData.setState(msg.accepted, msg.pinned, msg.available, msg.hudHidden,
                        msg.rank, msg.clears, msg.clearsNeeded, msg.catUnlocked, msg.pity, msg.unlockedRecipes));
        ctx.get().setPacketHandled(true);
    }
}
