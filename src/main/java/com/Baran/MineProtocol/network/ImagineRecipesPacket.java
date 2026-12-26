package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.client.ClientQuestData;
import com.Baran.MineProtocol.imagine.ImagineRecipe;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

// サーバー → クライアント：イマジン研究所のレシピの一覧
public record ImagineRecipesPacket(List<ImagineRecipe> recipes) {

    public static void encode(ImagineRecipesPacket msg, FriendlyByteBuf buf) {
        buf.writeCollection(msg.recipes, (b, r) -> r.write(b));
    }

    public static ImagineRecipesPacket decode(FriendlyByteBuf buf) {
        return new ImagineRecipesPacket(buf.readList(ImagineRecipe::read));
    }

    public static void handle(ImagineRecipesPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientQuestData.setRecipes(msg.recipes));
        ctx.get().setPacketHandled(true);
    }
}
