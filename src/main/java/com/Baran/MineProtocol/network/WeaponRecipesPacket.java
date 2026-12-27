package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.client.weapon.ClientWeaponData;
import com.Baran.MineProtocol.weapon.WeaponRecipe;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

// サーバー → クライアント：シリーズごとの作成素材
public record WeaponRecipesPacket(List<WeaponRecipe> recipes) {

    public static void encode(WeaponRecipesPacket msg, FriendlyByteBuf buf) {
        buf.writeCollection(msg.recipes, (b, r) -> r.write(b));
    }

    public static WeaponRecipesPacket decode(FriendlyByteBuf buf) {
        return new WeaponRecipesPacket(buf.readList(WeaponRecipe::read));
    }

    public static void handle(WeaponRecipesPacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientWeaponData.setRecipes(msg.recipes));
        ctx.get().setPacketHandled(true);
    }
}
