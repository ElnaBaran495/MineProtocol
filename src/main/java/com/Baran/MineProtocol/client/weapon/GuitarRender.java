package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.network.SkillFxPacket;
import com.Baran.MineProtocol.weapon.WeaponDefs;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.item.ItemProperties;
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
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.Map;
import java.util.WeakHashMap;

// ギターの持ち方。普段は演奏の構え、殴っている間だけネックを握る。ギターの位置と角度は models/item/guitar_pose.json
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class GuitarRender {

    private static final int STRUM_TICKS = 8;
    // 残り時間（ティック）
    private static final Map<Player, Integer> SMASH = new WeakHashMap<>(), STRUM = new WeakHashMap<>();
    private static float shake;

    public static void registerProperties() {
        for (RegistryObject<Item> guitar : WeaponDefs.WEAPONS.get(WeaponKind.GUITAR).values()) {
            ItemProperties.register(guitar.get(), new ResourceLocation(MineProtocol.MOD_ID, "smash"),
                    (stack, level, entity, seed) -> entity instanceof Player player && SMASH.containsKey(player) ? 1.0F : 0.0F);
        }
    }

    // サーバーから：殴った（SMASH）か、弾いた（STRUM）
    static void receive(SkillFxPacket msg) {
        if (Minecraft.getInstance().level == null || !(Minecraft.getInstance().level.getEntity(msg.owner()) instanceof Player player)) return;
        if (msg.type() == SkillFxPacket.SMASH) {
            SMASH.put(player, msg.ticks());
        } else {
            SMASH.remove(player);
            STRUM.put(player, STRUM_TICKS);
        }
    }

    private static boolean isGuitar(ItemStack stack) {
        return stack.getItem() instanceof WeaponItem w && w.kind() == WeaponKind.GUITAR;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !event.player.level().isClientSide) return;
        boolean guitar = isGuitar(event.player.getMainHandItem());
        SMASH.computeIfPresent(event.player, (p, t) -> guitar && t > 1 ? t - 1 : null);
        STRUM.computeIfPresent(event.player, (p, t) -> guitar && t > 1 ? t - 1 : null);
    }

    // 弾いた直後ほど大きく、だんだん小さくなる揺れ
    private static float strum(LivingEntity entity, float partial) {
        Integer left = entity instanceof Player player ? STRUM.get(player) : null;
        if (left == null) return 0.0F;
        float t = Math.max(0.0F, Math.min(1.0F, (left - partial) / STRUM_TICKS));
        return Mth.sin((1.0F - t) * Mth.TWO_PI * 1.5F) * t;
    }

    // ---------- ほかの人から見た姿 ----------

    static HumanoidModel.ArmPose pose(LivingEntity entity) {
        return entity instanceof Player player && SMASH.containsKey(player) ? null : PLAY;
    }

    // 構えは、プレイヤーが1回でも描かれる前に作る（バニラが構えの数を最初に1回だけ数えるので、あとから増やすと落ちる）。
    // このクラスは起動のときに読み込まれるので、ここに置けば間に合う
    private static final HumanoidModel.ArmPose PLAY = HumanoidModel.ArmPose.create("MINEPROTOCOL_GUITAR", true, Pose::play);

    private static class Pose {
        // 利き手は弦の上、反対の手はネック
        private static void play(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
            boolean right = arm == HumanoidArm.RIGHT;
            ModelPart main = right ? model.rightArm : model.leftArm, other = right ? model.leftArm : model.rightArm;
            float side = right ? 1.0F : -1.0F, swing = strum(entity, Minecraft.getInstance().getFrameTime());
            main.xRot = -0.624F + swing * 0.12F;
            main.yRot = -0.593F * side;
            main.zRot = 0.0F;
            other.xRot = -0.922F + swing * 0.06F;
            other.yRot = -0.157F * side;
            other.zRot = 0.0F;
        }
    }

    // ---------- 自分の画面 ----------

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() == InteractionHand.MAIN_HAND) {
            shake = isGuitar(event.getItemStack()) && Minecraft.getInstance().player != null ? strum(Minecraft.getInstance().player, event.getPartialTick()) * 0.05F : 0.0F;
            event.getPoseStack().translate(0, shake, 0);
        } else {
            // 左手には影響させない
            event.getPoseStack().translate(0, -shake, 0);
            shake = 0.0F;
        }
    }
}
