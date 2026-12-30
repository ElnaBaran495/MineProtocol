package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.network.SkillFxPacket;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

// 斧の、跳んで叩きつける技。両手の斧を振り上げて跳び、着地で同時に叩きつける。軽い武器なので、体は倒さない
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class AxeRender {

    private static final int RAISE = 1;
    private static final float RAISE_TICKS = 5.0F, RAISE_MAX = 60.0F, HIT = 2.5F, STAY = 7.0F, SLAM_TICKS = 12.0F;

    private record Move(int type, int start) {
    }

    private static final Map<Player, Move> MOVES = new WeakHashMap<>();

    // 構えは起動中に作る（あとから増やすと落ちる。HammerRender の説明を見る）
    static final HumanoidModel.ArmPose POSE = HumanoidModel.ArmPose.create("MINEPROTOCOL_AXE_SLAM", false, Arms::pose);

    static void receive(SkillFxPacket msg) {
        if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(msg.owner()) instanceof Player player) {
            MOVES.put(player, new Move(msg.ticks(), player.tickCount));
        }
    }

    static boolean active(LivingEntity entity) {
        if (!(entity instanceof Player player)) return false;
        Move move = MOVES.get(player);
        if (move == null) return false;
        if (player.getMainHandItem().getItem() instanceof WeaponItem weapon && weapon.kind() == WeaponKind.AXE
                && player.tickCount - move.start < (move.type == RAISE ? RAISE_MAX : SLAM_TICKS)) return true;
        MOVES.remove(player);
        return false;
    }

    // 普段の値 rest から、振り上げた値 up、叩きつけた値 down へ動かして、最後に rest へ戻す
    private static float at(Player player, float partial, float rest, float up, float down) {
        Move move = MOVES.get(player);
        float t = player.tickCount + partial - move.start;
        if (move.type == RAISE) return mix(rest, up, t / RAISE_TICKS);
        return t < HIT ? mix(up, down, t / HIT) : t < STAY ? down : mix(down, rest, (t - STAY) / (SLAM_TICKS - STAY));
    }

    private static float mix(float a, float b, float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return a + (b - a) * t * t * (3.0F - 2.0F * t);
    }

    private static class Arms {
        private static void pose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
            if (!(entity instanceof Player player) || !active(player)) return;
            boolean right = arm == HumanoidArm.RIGHT;
            ModelPart part = right ? model.rightArm : model.leftArm;
            float side = right ? 1.0F : -1.0F, partial = Minecraft.getInstance().getFrameTime();
            model.attackTime = 0.0F;
            // 頭の上では少し開き、叩きつけるときは真ん中に寄せる
            part.xRot = at(player, partial, part.xRot * 0.5F - 0.3F, -2.9F, 0.2F);
            part.yRot = side * at(player, partial, 0.0F, 0.0F, -0.35F);
            part.zRot = side * at(player, partial, 0.0F, 0.2F, 0.0F);
        }
    }

    // 自分の画面の動き。この技の間でなければ false
    static boolean hand(PoseStack pose, Player player, HumanoidArm arm, float partial) {
        if (!active(player)) return false;
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        pose.translate(side * at(player, partial, 0.56F, 0.42F, 0.3F), at(player, partial, -0.52F, 0.1F, -0.72F), at(player, partial, -0.72F, -0.75F, -0.9F));
        pose.mulPose(Axis.XP.rotationDegrees(at(player, partial, 0.0F, 25.0F, -80.0F)));
        return true;
    }
}
