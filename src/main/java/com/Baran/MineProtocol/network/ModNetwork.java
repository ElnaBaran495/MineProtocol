package com.Baran.MineProtocol.network;

import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {

    private static final String VERSION = "18";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MineProtocol.MOD_ID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        CHANNEL.messageBuilder(ShopTradePacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ShopTradePacket::encode)
                .decoder(ShopTradePacket::decode)
                .consumerMainThread(ShopTradePacket::handle)
                .add();
        CHANNEL.messageBuilder(QuestActionPacket.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(QuestActionPacket::encode)
                .decoder(QuestActionPacket::decode)
                .consumerMainThread(QuestActionPacket::handle)
                .add();
        CHANNEL.messageBuilder(QuestDefsPacket.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(QuestDefsPacket::encode)
                .decoder(QuestDefsPacket::decode)
                .consumerMainThread(QuestDefsPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenImaginePacket.class, 4, NetworkDirection.PLAY_TO_SERVER)
                .encoder(OpenImaginePacket::encode)
                .decoder(OpenImaginePacket::decode)
                .consumerMainThread(OpenImaginePacket::handle)
                .add();
        CHANNEL.messageBuilder(ImagineRecipesPacket.class, 5, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ImagineRecipesPacket::encode)
                .decoder(ImagineRecipesPacket::decode)
                .consumerMainThread(ImagineRecipesPacket::handle)
                .add();
        CHANNEL.messageBuilder(ImagineCraftPacket.class, 6, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ImagineCraftPacket::encode)
                .decoder(ImagineCraftPacket::decode)
                .consumerMainThread(ImagineCraftPacket::handle)
                .add();
        CHANNEL.messageBuilder(WeaponActionPacket.class, 7, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WeaponActionPacket::encode)
                .decoder(WeaponActionPacket::decode)
                .consumerMainThread(WeaponActionPacket::handle)
                .add();
        CHANNEL.messageBuilder(WeaponStatePacket.class, 8, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WeaponStatePacket::encode)
                .decoder(WeaponStatePacket::decode)
                .consumerMainThread(WeaponStatePacket::handle)
                .add();
        CHANNEL.messageBuilder(WeaponRecipesPacket.class, 9, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WeaponRecipesPacket::encode)
                .decoder(WeaponRecipesPacket::decode)
                .consumerMainThread(WeaponRecipesPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenRenseigiPacket.class, 10, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenRenseigiPacket::encode)
                .decoder(OpenRenseigiPacket::decode)
                .consumerMainThread(OpenRenseigiPacket::handle)
                .add();
        CHANNEL.messageBuilder(RenseigiActionPacket.class, 11, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RenseigiActionPacket::encode)
                .decoder(RenseigiActionPacket::decode)
                .consumerMainThread(RenseigiActionPacket::handle)
                .add();
        CHANNEL.messageBuilder(SkillGradesPacket.class, 12, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SkillGradesPacket::encode)
                .decoder(SkillGradesPacket::decode)
                .consumerMainThread(SkillGradesPacket::handle)
                .add();
        CHANNEL.messageBuilder(SkillUpgradePacket.class, 13, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SkillUpgradePacket::encode)
                .decoder(SkillUpgradePacket::decode)
                .consumerMainThread(SkillUpgradePacket::handle)
                .add();
        CHANNEL.messageBuilder(SkillFxPacket.class, 14, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SkillFxPacket::encode)
                .decoder(SkillFxPacket::decode)
                .consumerMainThread(SkillFxPacket::handle)
                .add();
        CHANNEL.messageBuilder(BImaginePacket.class, 15, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BImaginePacket::encode)
                .decoder(BImaginePacket::decode)
                .consumerMainThread(BImaginePacket::handle)
                .add();
        CHANNEL.messageBuilder(BImagineStatePacket.class, 16, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BImagineStatePacket::encode)
                .decoder(BImagineStatePacket::decode)
                .consumerMainThread(BImagineStatePacket::handle)
                .add();
        CHANNEL.messageBuilder(QuestStatePacket.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(QuestStatePacket::encode)
                .decoder(QuestStatePacket::decode)
                .consumerMainThread(QuestStatePacket::handle)
                .add();
    }
}
