package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.weapon.SwordWeaponItem;
import com.Baran.MineProtocol.weapon.WeaponDefs;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.Baran.MineProtocol.weapon.WeaponSeries;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// 剣を持っている間は左手に武器と同じ色の盾を、斧を持っている間は2本目の斧を出す（見た目だけ。本物の持ち物は変えない）
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class ShieldRender {

    private static final String SERIES_KEY = "Series";
    private static final Map<WeaponSeries, ItemStack> SHIELDS = new EnumMap<>(WeaponSeries.class);
    private static final Map<UUID, ItemStack> HIDDEN = new HashMap<>();

    public static void registerProperties() {
        ItemProperties.register(WeaponDefs.SHIELD.get(), new ResourceLocation(MineProtocol.MOD_ID, "series"),
                (stack, level, entity, seed) -> stack.getTag() == null ? 0.0F : stack.getTag().getInt(SERIES_KEY) / 10.0F);
        ItemProperties.register(WeaponDefs.SHIELD.get(), new ResourceLocation(MineProtocol.MOD_ID, "blocking"),
                (stack, level, entity, seed) -> entity != null && isGuarding(entity) ? 1.0F : 0.0F);
    }

    // 両手の斧を同時に振っている時間の終わり（鍵はプレイヤーの番号）
    private static final Map<Integer, Long> BOTH = new HashMap<>();
    // 三人称で、左手も右手と同じように振る形
    private static final HumanoidModel.ArmPose BOTH_POSE = HumanoidModel.ArmPose.create("MINEPROTOCOL_BOTH_AXES", false, (model, entity, arm) -> {
        boolean left = arm == HumanoidArm.LEFT;
        ModelPart part = left ? model.leftArm : model.rightArm;
        float t = model.attackTime, rest = 1.0F - t;
        float down = Mth.sin((1.0F - rest * rest * rest * rest) * Mth.PI), head = Mth.sin(t * Mth.PI) * -(model.head.xRot - 0.7F) * 0.75F;
        part.xRot = part.xRot * 0.5F - Mth.PI / 10.0F - down * 1.2F - head;
        part.yRot = (left ? 1.0F : -1.0F) * down * 0.5F;
        part.zRot = (left ? 1.0F : -1.0F) * Mth.sin(t * Mth.PI) * 0.4F;
    });

    static void swingBoth(int player, long now) {
        BOTH.put(player, now + 8);
        // ほかの振りの途中でも、最初から振り直す
        if (Minecraft.getInstance().level.getEntity(player) instanceof Player p) {
            p.swinging = true;
            p.swingTime = -1;
            p.swingingArm = InteractionHand.MAIN_HAND;
        }
    }

    private static boolean isBoth(Player player) {
        long until = BOTH.getOrDefault(player.getId(), 0L), now = player.level().getGameTime();
        return now < until && until - now <= 8;
    }

    private static ItemStack shield(WeaponSeries series) {
        return SHIELDS.computeIfAbsent(series, s -> {
            ItemStack stack = new ItemStack(WeaponDefs.SHIELD.get());
            stack.getOrCreateTag().putInt(SERIES_KEY, s.ordinal());
            return stack;
        });
    }

    private static WeaponKind main(Player player) {
        return player.getMainHandItem().getItem() instanceof WeaponItem weapon ? weapon.kind() : null;
    }

    // 左手に出す物。何も出さない武器なら null
    private static ItemStack leftHand(Player player) {
        ItemStack main = player.getMainHandItem();
        if (!(main.getItem() instanceof WeaponItem weapon)) return null;
        return switch (weapon.kind()) {
            case SWORD -> shield(weapon.series());
            case AXE -> main;
            default -> null;
        };
    }

    private static boolean isGuarding(LivingEntity entity) {
        return entity.isUsingItem() && entity.getUseItem().getItem() instanceof SwordWeaponItem
                || entity == Minecraft.getInstance().player && ClientWeaponData.rooted();
    }

    // 三人称：描く間だけ左手の持ち物を盾に入れ替え、終わったら戻す
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        ItemStack left = leftHand(player);
        if (player.isSpectator() || left == null) return;
        HIDDEN.put(player.getUUID(), player.getInventory().offhand.get(0));
        player.getInventory().offhand.set(0, left);
        HumanoidModel.ArmPose pose = SpinRender.spinning(player) ? main(player) == WeaponKind.AXE ? SpinRender.POSE : HumanoidModel.ArmPose.BLOCK : AxeRender.active(player) ? AxeRender.POSE : isGuarding(player) ? HumanoidModel.ArmPose.BLOCK : isBoth(player) ? BOTH_POSE : HumanoidModel.ArmPose.ITEM;
        if (player.getMainArm() == HumanoidArm.RIGHT) event.getRenderer().getModel().leftArmPose = pose;
        else event.getRenderer().getModel().rightArmPose = pose;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        ItemStack original = HIDDEN.remove(event.getEntity().getUUID());
        if (original != null) event.getEntity().getInventory().offhand.set(0, original);
    }

    // 一人称：左手の描画を盾に置き換える
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        ItemStack stack = event.getHand() != InteractionHand.OFF_HAND || player == null ? null : leftHand(player);
        if (stack == null) return;
        event.setCanceled(true);
        boolean left = player.getMainArm() == HumanoidArm.RIGHT;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        HumanoidArm arm = left ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
        if (!SpinRender.hand(pose, player, arm, event.getPartialTick()) && !AxeRender.hand(pose, player, arm, event.getPartialTick())) swing(pose, player, event, left ? -1 : 1);
        Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, stack,
                left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, left,
                pose, event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
    }

    // バニラの右手の振りと同じ動きを、左手でもする
    private static void swing(PoseStack pose, LocalPlayer player, RenderHandEvent event, int side) {
        float swing = isBoth(player) ? player.getAttackAnim(event.getPartialTick()) : event.getSwingProgress(), root = Mth.sqrt(swing);
        pose.translate(side * -0.4F * Mth.sin(root * Mth.PI), 0.2F * Mth.sin(root * Mth.TWO_PI), -0.2F * Mth.sin(swing * Mth.PI));
        pose.translate(side * 0.56F, -0.52F + event.getEquipProgress() * -0.6F, -0.72F);
        pose.mulPose(Axis.YP.rotationDegrees(side * (45.0F + Mth.sin(swing * swing * Mth.PI) * -20.0F)));
        float f = Mth.sin(root * Mth.PI);
        pose.mulPose(Axis.ZP.rotationDegrees(side * f * -20.0F));
        pose.mulPose(Axis.XP.rotationDegrees(f * -80.0F));
        pose.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
    }
}
