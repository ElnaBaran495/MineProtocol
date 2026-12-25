package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.client.ClientQuestData;
import com.Baran.MineProtocol.quest.QuestDefinition;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

// サーバー → クライアント：依頼の中身（名前、文、目標、報酬）
public record QuestDefsPacket(List<QuestDefinition> quests) {

    public static void encode(QuestDefsPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.quests.size());
        msg.quests.forEach(q -> q.write(buf));
    }

    public static QuestDefsPacket decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<QuestDefinition> list = new ArrayList<>();
        for (int i = 0; i < n; i++) list.add(QuestDefinition.read(buf));
        return new QuestDefsPacket(list);
    }

    public static void handle(QuestDefsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientQuestData.setDefinitions(msg.quests));
        ctx.get().setPacketHandled(true);
    }
}
