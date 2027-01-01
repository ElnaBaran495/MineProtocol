package com.Baran.MineProtocol.client;

import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import com.Baran.MineProtocol.client.weapon.FishRender;
import com.Baran.MineProtocol.client.weapon.ClientWeaponData;
import com.Baran.MineProtocol.client.weapon.RenseigiRenderer;
import com.Baran.MineProtocol.client.weapon.GuitarRender;
import com.Baran.MineProtocol.client.weapon.HammerRender;
import com.Baran.MineProtocol.client.weapon.MotionRender;
import com.Baran.MineProtocol.client.weapon.ShieldRender;
import com.Baran.MineProtocol.client.weapon.WeaponHud;
import com.Baran.MineProtocol.regi.MineProtocolBlocks;
import com.Baran.MineProtocol.weapon.PlugItem;
import com.Baran.MineProtocol.weapon.WeaponDefs;
import com.Baran.MineProtocol.weapon.WeaponKind;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.imagine.EImagineItem;
import com.Baran.MineProtocol.imagine.ImagineDefs;
import com.Baran.MineProtocol.imagine.ModMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.registries.RegistryObject;
import com.Baran.MineProtocol.client.weapon.UltCutIn;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModClientEvents {

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.KOAZI.get(), KoaziRenderer::new);
        event.registerEntityRenderer(ModEntities.SUZUME.get(), SeaFishRenderer::new);
        event.registerEntityRenderer(ModEntities.KUJYAKU.get(), SeaFishRenderer::new);
        event.registerEntityRenderer(ModEntities.HUGU.get(), SeaFishRenderer::new);
        event.registerEntityRenderer(ModEntities.ANKOU.get(), SeaFishRenderer::new);
        event.registerEntityRenderer(ModEntities.KATUO.get(), SeaFishRenderer::new);
        event.registerEntityRenderer(ModEntities.TUNA.get(), SeaFishRenderer::new);
        event.registerEntityRenderer(ModEntities.NPC.get(), NpcRenderer::new);
        event.registerEntityRenderer(ModEntities.NAPPO.get(), NappoRenderer::new);
        event.registerEntityRenderer(ModEntities.URIBO.get(), UriboRenderer::new);
        event.registerEntityRenderer(ModEntities.NAMED_PINK_URIBO.get(), UriboRenderer::new);
        event.registerEntityRenderer(ModEntities.LAND_FOX.get(), LandFoxRenderer::new);
        event.registerEntityRenderer(ModEntities.NAMED_LAND_FOX.get(), LandFoxRenderer::new);
        event.registerEntityRenderer(ModEntities.NAPPO_SPIT.get(), NappoSpitRenderer::new);
        event.registerEntityRenderer(ModEntities.NAMED_NAPPO.get(), NappoRenderer::new);
        event.registerEntityRenderer(ModEntities.NAMED_SILVER_NAPPO.get(), NappoRenderer::new);
        event.registerEntityRenderer(ModEntities.NAMED_GOLD_NAPPO.get(), NappoRenderer::new);
        NamedRenderers.register(event);
        event.registerEntityRenderer(ModEntities.SUMMON.get(), SummonRenderer::new);
        event.registerBlockEntityRenderer(MineProtocolBlocks.BlockEntities.TENKYU_RENSEIGI.get(), RenseigiRenderer::new);
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(NappoModel.LAYER, NappoModel::createLayer);
        event.registerLayerDefinition(UriboModel.LAYER, UriboModel::createLayer);
    }

    // 槍と杖は、動きに合わせて持つ場所を変える
    @SubscribeEvent
    public static void onModels(ModelEvent.ModifyBakingResult event) {
        MotionRender.wrapModels(event.getModels());
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(ModKeyBindings.QUEST_LOG);
        event.register(ModKeyBindings.IMAGINE);
        event.register(ModKeyBindings.SKILL_INFO);
        event.register(ModKeyBindings.ULT);
        for (KeyMapping skill : ModKeyBindings.SKILLS) event.register(skill);
        for (KeyMapping battle : ModKeyBindings.BATTLE) event.register(battle);
    }

    // Eイマジンの地の色と模様の色（スポーンエッグと同じ仕組み）
    @SubscribeEvent
    public static void onItemColors(RegisterColorHandlersEvent.Item event) {
        for (RegistryObject<Item> imagine : ImagineDefs.ITEMS.values()) {
            event.register((stack, tint) -> ((EImagineItem) stack.getItem()).color(tint), imagine.get());
        }
        for (RegistryObject<Item> plug : WeaponDefs.PLUGS.values()) {
            event.register((stack, tint) -> ((PlugItem) stack.getItem()).color(stack, tint), plug.get());
        }
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("quest_hud", QuestHud::render);
        event.registerAboveAll("ult_cut_in", UltCutIn::render);
        // 防具の表示のすぐ上に出すので、防具のあとに描く
        event.registerAbove(VanillaGuiOverlay.ARMOR_LEVEL.id(), "weapon_hud", WeaponHud::render);
        event.registerAbove(VanillaGuiOverlay.MOUNT_HEALTH.id(), "battle_hud", BImagineHud::render);
    }

    // 魚をつるして見せるときの、立体の魚
    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new FishRender.Layer(renderer));
        }
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.IMAGINE.get(), ImagineScreen::new);
            ShieldRender.registerProperties();
            GuitarRender.registerProperties();
            HammerRender.registerProperties();
            FishRender.registerProperties();

            for (RegistryObject<Item> bow : WeaponDefs.WEAPONS.get(WeaponKind.BOW).values()) {
                ItemProperties.register(bow.get(),
                        new ResourceLocation("pull"),
                        (stack, level, entity, seed) -> {
                            if (entity == null || entity.getUseItem() != stack) return 0.0F;
                            return (stack.getUseDuration() - entity.getUseItemRemainingTicks())
                                    / (ClientWeaponData.skillDraw && entity instanceof LocalPlayer ? 8.0F : 20.0F);
                        });

                ItemProperties.register(bow.get(),
                        new ResourceLocation("pulling"),
                        (stack, level, entity, seed) ->
                                entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
            }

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
