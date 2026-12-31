package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.client.BImagineHud;
import com.Baran.MineProtocol.imagine.ImagineInventory;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// サーバー → クライアント：着けているBイマジンと、残りのクールタイム（-1 は呼び出している間）
public record BImagineStatePacket(ItemStack[] items, int[] left, int[] total) {

    public static void encode(BImagineStatePacket msg, FriendlyByteBuf buf) {
        for (int i = 0; i < ImagineInventory.B_SLOTS; i++) {
            buf.writeItem(msg.items[i]);
            buf.writeInt(msg.left[i]);
            buf.writeVarInt(msg.total[i]);
        }
    }

    public static BImagineStatePacket decode(FriendlyByteBuf buf) {
        int n = ImagineInventory.B_SLOTS;
        BImagineStatePacket msg = new BImagineStatePacket(new ItemStack[n], new int[n], new int[n]);
        for (int i = 0; i < n; i++) {
            msg.items[i] = buf.readItem();
            msg.left[i] = buf.readInt();
            msg.total[i] = buf.readVarInt();
        }
        return msg;
    }

    public static void handle(BImagineStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BImagineHud.setState(msg));
        ctx.get().setPacketHandled(true);
    }
}
