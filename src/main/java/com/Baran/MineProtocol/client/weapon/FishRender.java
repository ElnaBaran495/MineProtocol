package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.client.SeaFishRenderer;
import com.Baran.MineProtocol.item.fish.FishItem;
import com.Baran.MineProtocol.main.MineProtocol;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

// 魚を片手でつるして見せる（捕ったどー）。魚は FishShape の立体で、口を上にしてぶら下げる
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class FishRender {

    // 構えは起動中に作る（あとから増やすと落ちる。HammerRender の説明を見る）
    private static final HumanoidModel.ArmPose POSE = HumanoidModel.ArmPose.create("MINEPROTOCOL_FISH", false, Arms::pose);

    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            return FishItem.showing(entity) && entity.getUsedItemHand() == hand ? POSE : null;
        }
    };

    private static HumanoidArm arm(LivingEntity entity) {
        return entity.getUsedItemHand() == InteractionHand.MAIN_HAND ? entity.getMainArm() : entity.getMainArm().getOpposite();
    }

    private static float length(LivingEntity entity) {
        return ((FishItem) entity.getUseItem().getItem()).length;
    }

    // 別のクラスに分けておく（POSE を作る途中で FishRender を読み込み直さないため）
    private static class Arms {
        // 小さい魚は体の前へ突き出し、大きい魚ほど高く持ち上げる
        private static void pose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
            if (!FishItem.showing(entity)) return;
            ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
            float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F, high = Mth.clamp((length(entity) - 0.5F) / 1.2F, 0.0F, 1.0F);
            part.xRot = Mth.lerp(high, -1.8F, -2.75F);
            part.yRot = side * 0.45F;
            part.zRot = side * Mth.lerp(high, 0.0F, -0.25F);
        }
    }

    // ---------- ほかの人から見た姿 ----------

    // 立体を別に描くので、手に持っているほうの平らな絵は消す。持ち物の欄の絵には効かないように、体を描いている間だけ
    private static boolean hiding;

    public static void registerProperties() {
        for (Item item : ForgeRegistries.ITEMS) {
            if (item instanceof FishItem) ItemProperties.register(item, new ResourceLocation(MineProtocol.MOD_ID, "shown"),
                    (stack, level, entity, seed) -> hiding && entity != null && FishItem.showing(entity) && entity.getUseItem() == stack ? 1.0F : 0.0F);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        hiding = true;
    }

    @SubscribeEvent
    public static void onRenderPost(RenderPlayerEvent.Post event) {
        hiding = false;
    }

    public static class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        public Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player, float walk, float speed, float partial, float age, float yaw, float pitch) {
            if (!FishItem.showing(player) || player.isInvisible()) return;
            HumanoidArm arm = arm(player);
            PoseStack hand = new PoseStack();
            getParentModel().translateToHand(arm, hand);
            Vector3f at = hand.last().pose().transformPosition(new Vector3f(arm == HumanoidArm.RIGHT ? -0.0625F : 0.0625F, 0.62F, 0.0F));
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            // 体のモデルは上下と左右が逆なので、元に戻す。魚は腕の角度に関係なく、まっすぐ下がる
            pose.scale(-1.0F, -1.0F, 1.0F);
            hang(pose, buffer, light, player, length(player), partial);
            pose.popPose();
        }
    }

    // 今の場所に口が来るように、魚をぶら下げる
    private static void hang(PoseStack pose, MultiBufferSource buffer, int light, Player player, float length, float partial) {
        float time = player.getTicksUsingItem() + partial, fresh = Mth.clamp(1.0F - time / 50.0F, 0.0F, 1.0F);
        // 絵の頭から尾までは、絵の一辺の約1.2倍
        float size = length / 1.2F;
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.12F) * 2.5F + Mth.sin(time * 0.9F) * 6.0F * fresh));
        pose.translate(0.0F, -0.54F * size, 0.0F);
        // 絵は左下が頭なので、頭を上に向ける
        pose.mulPose(Axis.ZP.rotationDegrees(-135.0F));
        pose.scale(size, size, size);
        ItemStack stack = player.getUseItem();
        // 持ち上げてすぐは、ぴちぴち動く
        SeaFishRenderer.shape(stack, player.level()).render(pose.last(), buffer.getBuffer(RenderType.entityCutoutNoCull(atlas())), light, OverlayTexture.NO_OVERLAY, time * 1.1F, 0.03F + 0.25F * fresh, 0.0F);
    }

    @SuppressWarnings("deprecation")
    private static ResourceLocation atlas() {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    // ---------- 自分の画面 ----------

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !FishItem.showing(mc.player) || event.getHand() != mc.player.getUsedItemHand()) return;
        if (!(mc.getEntityRenderDispatcher().getRenderer(mc.player) instanceof PlayerRenderer renderer)) return;
        event.setCanceled(true);
        float side = arm(mc.player) == HumanoidArm.RIGHT ? 1.0F : -1.0F, length = length(mc.player);
        // 持ち上げる動き
        float up = Mth.clamp((mc.player.getTicksUsingItem() + event.getPartialTick()) / 5.0F, 0.0F, 1.0F);
        Vector3f hand = new Vector3f(side * 0.42F, Mth.lerp(1.0F - (1.0F - up) * (1.0F - up), -0.6F, 0.3F), -0.95F);
        if (!mc.player.isInvisible()) BowRender.arm(event, renderer.getModel(), mc.player, side > 0, new Vector3f(hand), new Vector3f(side * -0.7F, 0.6F, -0.3F), 2.0F);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        pose.mulPose(Axis.YP.rotationDegrees(side * -12.0F));
        // 近くで見ると大きすぎるので、少し小さく描く
        hang(pose, event.getMultiBufferSource(), event.getPackedLight(), mc.player, Math.min(1.0F, 0.2F + length * 0.5F), event.getPartialTick());
        pose.popPose();
    }
}
