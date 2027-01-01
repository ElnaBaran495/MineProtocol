package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.client.FishShape;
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

// 魚を片手でつるして見せる（捕ったどー）。魚は FishShape の立体で、尾を持って、頭を下にぶら下げる。釣ったばかりなので、暴れ続ける
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class FishRender {

    // 構えは起動中に作る（あとから増やすと落ちる。HammerRender の説明を見る）
    private static final HumanoidModel.ArmPose POSE = HumanoidModel.ArmPose.create("MINEPROTOCOL_FISH", false, Arms::pose);

    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            return !plain && FishItem.showing(entity) && entity.getUsedItemHand() == hand ? POSE : null;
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
            if (plain || !FishItem.showing(entity)) return;
            ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
            float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F, high = Mth.clamp((length(entity) - 0.6F) / 1.1F, 0.0F, 1.0F);
            // 魚に引っぱられて、腕も少し揺れる
            float time = entity.getTicksUsingItem() + Minecraft.getInstance().getFrameTime(), pull = fight(time) * 0.05F * Math.min(1.5F, length(entity));
            part.xRot = Mth.lerp(high, -1.9F, -2.95F) + Mth.sin(time * 1.3F) * pull;
            part.yRot = side * 0.45F;
            part.zRot = side * Mth.lerp(high, 0.0F, -0.2F) + Mth.sin(time * 1.7F) * pull;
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

    // 魚の暴れぐあい（0.3〜1）。暴れては少し休むのを、不ぞろいにくり返す
    private static float fight(float time) {
        return 0.3F + 0.7F * Mth.clamp(0.35F + Mth.sin(time * 0.19F) * 0.6F + Mth.sin(time * 0.43F + 1.0F) * 0.45F, 0.0F, 1.0F);
    }

    // 今の場所に尾が来るように、魚をぶら下げる
    private static void hang(PoseStack pose, MultiBufferSource buffer, int light, Player player, float length, float partial) {
        FishShape shape = SeaFishRenderer.shape(player.getUseItem(), player.level());
        float[] ends = shape.ends();
        float time = player.getTicksUsingItem() + partial, size = length / (ends[1] - ends[0]), fight = fight(time);
        // 大きい魚ほど、ゆっくり大きく暴れる
        float fast = 1.0F / Mth.sqrt(Math.max(0.6F, length));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 1.5F * fast) * 11.0F * fight));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(time * 1.1F * fast + 1.0F) * 9.0F * fight));
        pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(time * 0.8F * fast) * 22.0F * fight));
        // 尾の付け根をにぎる
        pose.translate(0.0F, -ends[1] * size + 0.05F, 0.0F);
        // 絵は右上が尾なので、尾を上に向ける
        pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
        pose.scale(size, size, size);
        shape.render(pose.last(), buffer.getBuffer(RenderType.entityCutoutNoCull(atlas())), light, OverlayTexture.NO_OVERLAY, time * 1.9F * fast, -0.1F - 0.3F * fight, 0.0F);
    }

    @SuppressWarnings("deprecation")
    private static ResourceLocation atlas() {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    // ---------- 自分の画面 ----------

    // 普段の手を、どれだけ持ち上げるか。魚は、手の横（画面の内側）に出す
    private static final float HAND_X = 0.08F, HAND_Y = 0.65F, HAND_Z = -0.15F, FISH_X = -0.4F, FISH_Y = 0.08F, FISH_Z = 0.1F;
    // 持ち上げても腕の切れ目が見えないように、ひじのほうへ伸ばす
    private static final float ARM_LENGTH = 1.8F;
    // 自分の画面の手を描いている間は、外から見た腕の形を使わない
    private static boolean plain;

    // マイクラの、何も持っていないときの手と同じ場所と向き。高さだけ変える
    private static void hand(PoseStack pose, float side, float y) {
        pose.translate(side * (HAND_X + 0.64F), y - 0.6F, HAND_Z - 0.72F);
        pose.mulPose(Axis.YP.rotationDegrees(side * 45.0F));
        pose.translate(-side, 3.6F, 3.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(side * 120.0F));
        pose.mulPose(Axis.XP.rotationDegrees(200.0F));
        pose.mulPose(Axis.YP.rotationDegrees(side * -135.0F));
        pose.translate(side * 5.6F, 0.0F, 0.0F);
        pose.translate(0.0F, 0.6875F, 0.0F);
        pose.scale(1.0F, ARM_LENGTH, 1.0F);
        pose.translate(0.0F, -0.6875F, 0.0F);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !FishItem.showing(mc.player) || event.getHand() != mc.player.getUsedItemHand()) return;
        if (!(mc.getEntityRenderDispatcher().getRenderer(mc.player) instanceof PlayerRenderer renderer)) return;
        event.setCanceled(true);
        boolean right = arm(mc.player) == HumanoidArm.RIGHT;
        float side = right ? 1.0F : -1.0F;
        // 持ち上げる動き
        float up = Mth.clamp((mc.player.getTicksUsingItem() + event.getPartialTick()) / 5.0F, 0.0F, 1.0F), y = Mth.lerp(1.0F - (1.0F - up) * (1.0F - up), -0.3F, HAND_Y);
        PoseStack pose = event.getPoseStack();
        if (!mc.player.isInvisible()) {
            pose.pushPose();
            hand(pose, side, y);
            plain = true;
            try {
                if (right) renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), mc.player);
                else renderer.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), mc.player);
            } finally {
                plain = false;
            }
            pose.popPose();
        }
        PoseStack fist = new PoseStack();
        hand(fist, side, y);
        Vector3f at = fist.last().pose().transformPosition(new Vector3f(side * -0.375F, 0.6875F, 0.0F));
        pose.pushPose();
        pose.translate(at.x + side * FISH_X, at.y + FISH_Y, at.z + FISH_Z);
        pose.mulPose(Axis.YP.rotationDegrees(side * -8.0F));
        // 近くで見ると大きすぎるので、少し小さく描く
        hang(pose, event.getMultiBufferSource(), event.getPackedLight(), mc.player, Math.min(1.05F, 0.32F + length(mc.player) * 0.42F), event.getPartialTick());
        pose.popPose();
    }
}
