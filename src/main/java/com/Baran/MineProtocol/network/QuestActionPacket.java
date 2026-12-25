package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// クライアント → サーバー：受注、報告、破棄、優先表示、左上表示のオンオフ、猫ボタン
public record QuestActionPacket(Action action, ResourceLocation questId, int npcId, boolean flag) {

    public enum Action { ACCEPT, REPORT, ABANDON, PIN, HUD, CAT }

    public static void encode(QuestActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeResourceLocation(msg.questId);
        buf.writeVarInt(msg.npcId);
        buf.writeBoolean(msg.flag);
    }

    public static QuestActionPacket decode(FriendlyByteBuf buf) {
        return new QuestActionPacket(buf.readEnum(Action.class), buf.readResourceLocation(), buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(QuestActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null) {
            switch (msg.action) {
                case ACCEPT -> QuestLogic.accept(player, msg.npcId, msg.questId);
                case REPORT -> QuestLogic.report(player, msg.npcId, msg.questId);
                case ABANDON -> QuestLogic.abandon(player, msg.questId);
                case PIN -> QuestLogic.setPinned(player, msg.questId, msg.flag);
                case HUD -> QuestLogic.setHudHidden(player, msg.flag);
                case CAT -> QuestLogic.unlockCat(player, msg.npcId);
            }
        }
        ctx.get().setPacketHandled(true);
    }
}
