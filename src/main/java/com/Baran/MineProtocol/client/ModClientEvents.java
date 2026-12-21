package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModClientEvents {

    // エンティティの見た目（レンダラー）を登録
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.KOAZI.get(), KoaziRenderer::new);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(MineProtocolItems.DRAGON_BOW.get(),
                    new ResourceLocation("pull"),
                    (stack, level, entity, seed) -> {
                        if (entity == null || entity.getUseItem() != stack) return 0.0F;
                        return (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 20.0F;
                    });

            ItemProperties.register(MineProtocolItems.DRAGON_BOW.get(),
                    new ResourceLocation("pulling"),
                    (stack, level, entity, seed) ->
                            entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);

            // あの釣竿：糸を垂らしている間だけ「cast」のモデルに切り替える
            ItemProperties.register(MineProtocolItems.ASTERIA_FISHING_ROD.get(),
                    new ResourceLocation("cast"),
                    (stack, level, entity, seed) -> {
                        if (!(entity instanceof Player player) || player.fishing == null) return 0.0F;
                        boolean main = player.getMainHandItem() == stack;
                        boolean off = player.getOffhandItem() == stack
                                && !(player.getMainHandItem().getItem() instanceof FishingRodItem);
                        return (main || off) ? 1.0F : 0.0F;
                    });
        });
    }
}