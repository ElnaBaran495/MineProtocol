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
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

// 回転する技の動き。体を回すのは描くときだけで、カメラと本当の向きは変えない。
// 自分の画面では、武器が右から左へ何度も横切る
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class SpinRender {

    private static class Spin {
        private WeaponKind kind;
        private float angle, before, speed;   // 上から見て左回りの角度と、1ティックに回る角度
        private int left;                     // 残りのティック。0 になったら、正面を向くまで回って終わる
        private final float[] real = new float[4];
        private boolean turned;
        private int lie;                      // 体を寝かせて回る（0：寝かせない、DRILL：頭を前に、WHEEL：横向きに）
        private float lean, leanBefore;       // 今どれだけ寝ているか
    }

    private static final int DRILL = 1, WHEEL = 2;
    private static final Map<Player, Spin> SPINS = new WeakHashMap<>();

    // 構えは起動中に作る（あとから増やすと落ちる。HammerRender の説明を見る）
    static final HumanoidModel.ArmPose POSE = HumanoidModel.ArmPose.create("MINEPROTOCOL_SPIN", false, Pose::arm);

    static boolean spinning(LivingEntity entity) {
        return entity instanceof Player player && SPINS.containsKey(player);
    }

    private static WeaponKind held(Player player) {
        return player.getMainHandItem().getItem() instanceof WeaponItem weapon ? weapon.kind() : null;
    }

    static void receive(SkillFxPacket msg) {
        if (Minecraft.getInstance().level == null || !(Minecraft.getInstance().level.getEntity(msg.owner()) instanceof Player player)) return;
        WeaponKind kind = held(player);
        if (kind != WeaponKind.AXE && kind != WeaponKind.HAMMER && kind != WeaponKind.SPEAR && kind != WeaponKind.SWORD) return;
        // すでに回っていれば、角度はそのままで続ける
        Spin spin = SPINS.computeIfAbsent(player, p -> new Spin());
        spin.kind = kind;
        spin.speed = msg.radius();
        spin.lie = msg.color();
        spin.left = msg.ticks();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !event.player.level().isClientSide) return;
        Spin spin = SPINS.get(event.player);
        if (spin == null) return;
        if (held(event.player) != spin.kind || !event.player.isAlive()) {
            SPINS.remove(event.player);
            return;
        }
        // 数が大きくなりすぎないように、1周ごとに戻す
        if (spin.angle >= 720.0F) spin.angle -= 360.0F;
        spin.before = spin.angle;
        spin.leanBefore = spin.lean;
        spin.lean += ((spin.lie != 0 && spin.left > 0 ? 90.0F : 0.0F) - spin.lean) * 0.6F;
        if (spin.left > 0) {
            spin.left--;
            spin.angle += spin.speed;
            return;
        }
        float front = Mth.ceil((spin.angle - 0.5F) / 360.0F) * 360.0F;
        if (front - spin.angle >= 0.5F) spin.angle = Math.min(front, spin.angle + spin.speed);
        else if (spin.lean < 5.0F) SPINS.remove(event.player);
    }

    // ---------- ほかの人から見た動き ----------

    // 描く間だけ体と頭の向きを変えて、終わったら戻す
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        Player p = event.getEntity();
        Spin spin = SPINS.get(p);
        if (spin == null) return;
        // 先に体を寝かせてから、体の軸のまわりに回す
        if (spin.lie != 0) tumble(event, Mth.lerp(event.getPartialTick(), spin.leanBefore, spin.lean), spin.lie == WHEEL, 0.0F);
        if (!spin.turned) {
            spin.real[0] = p.yBodyRot;
            spin.real[1] = p.yBodyRotO;
            spin.real[2] = p.yHeadRot;
            spin.real[3] = p.yHeadRotO;
            spin.turned = true;
        }
        float turn = Mth.lerp(event.getPartialTick(), spin.before, spin.angle);
        p.yBodyRot = spin.real[0] - turn;
        p.yBodyRotO = spin.real[1] - turn;
        p.yHeadRot = spin.real[2] - turn;
        p.yHeadRotO = spin.real[3] - turn;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderPost(RenderPlayerEvent.Post event) {
        if (tumbling) event.getPoseStack().popPose();
        tumbling = false;
        Player p = event.getEntity();
        Spin spin = SPINS.get(p);
        if (spin == null || !spin.turned) return;
        p.yBodyRot = spin.real[0];
        p.yBodyRotO = spin.real[1];
        p.yHeadRot = spin.real[2];
        p.yHeadRotO = spin.real[3];
        spin.turned = false;
    }

    private static boolean tumbling;

    // 体の真ん中を中心に、頭から前へ（sideways なら左へ）degrees だけ倒して描く。lift は地面から浮かせる高さ。槍とハンマーの急降下でも使う
    static void tumble(RenderPlayerEvent.Pre event, float degrees, boolean sideways, float lift) {
        Player p = event.getEntity();
        PoseStack pose = event.getPoseStack();
        float yaw = Mth.rotLerp(event.getPartialTick(), p.yBodyRotO, p.yBodyRot), middle = p.getBbHeight() / 2.0F;
        pose.pushPose();
        pose.translate(0.0F, middle + lift, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose((sideways ? Axis.ZN : Axis.XP).rotationDegrees(degrees));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(0.0F, -middle, 0.0F);
        tumbling = true;
    }

    // 名前まで一緒に回らないように、倒れている間は隠す
    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {
        if (tumbling && event.getEntity() instanceof Player) event.setResult(Event.Result.DENY);
    }

    private static class Pose {
        // 斧：両腕を風車のように広げて、刃を先にする。ハンマー：腕をまっすぐ横に伸ばす。槍：頭の上に持ち上げる
        private static void arm(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
            boolean right = arm == HumanoidArm.RIGHT;
            ModelPart part = right ? model.rightArm : model.leftArm, other = right ? model.leftArm : model.rightArm;
            float side = right ? 1.0F : -1.0F;
            WeaponKind kind = entity instanceof Player player && SPINS.containsKey(player) ? SPINS.get(player).kind : null;
            model.attackTime = 0.0F;
            if (kind == WeaponKind.AXE || kind == WeaponKind.SWORD) {
                if (right) set(part, -139.8F, 8.7F, -91.6F);
                else set(part, 40.2F, -8.7F, -88.4F);
            } else if (kind == WeaponKind.SPEAR) {
                set(part, -172.0F, 0.0F, 0.0F);
            } else {
                set(part, 0.0F, 0.0F, side * 82.0F);
                set(other, 0.0F, 0.0F, side * -50.0F);
            }
        }

        private static void set(ModelPart part, float x, float y, float z) {
            part.xRot = x * Mth.DEG_TO_RAD;
            part.yRot = y * Mth.DEG_TO_RAD;
            part.zRot = z * Mth.DEG_TO_RAD;
        }
    }

    // ---------- 自分の画面の動き ----------

    // 体のまわりを回る位置に武器を置く。回っていなければ false
    static boolean hand(PoseStack pose, Player player, HumanoidArm arm, float partial) {
        Spin spin = SPINS.get(player);
        // 剣のときの左手の盾は、回さずに持ったままにする
        if (spin == null || spin.kind == WeaponKind.SWORD && arm != player.getMainArm()) return false;
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F, turn = Mth.lerp(partial, spin.before, spin.angle) - side * 90.0F;
        if (spin.lie == DRILL) {
            // 画面の中心のまわりを、時計回りに回る。左右の斧は反対側
            pose.translate(0.0F, 0.0F, -0.85F);
            pose.mulPose(Axis.ZP.rotationDegrees(-turn));
            pose.translate(0.0F, -0.2F, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(-75.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(80.0F));
            pose.mulPose(Axis.XP.rotationDegrees(-65.0F));
            return true;
        }
        if (spin.lie == WHEEL) {
            // 上から前、下へと、縦に回って見える。2本とも同じ道を通り、半周ずれて続く
            pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, spin.before, spin.angle) + (side > 0.0F ? 20.0F : 200.0F)));
            pose.translate(0.0F, 0.0F, -0.8F);
            pose.mulPose(Axis.XP.rotationDegrees(-65.0F));
            return true;
        }
        switch (spin.kind) {
            case AXE, SWORD -> {
                pose.mulPose(Axis.YP.rotationDegrees(turn));
                pose.translate(0.0F, -0.42F, -0.75F);
                pose.mulPose(Axis.ZP.rotationDegrees(80.0F));
                pose.mulPose(Axis.XP.rotationDegrees(-65.0F));
            }
            case SPEAR -> {
                pose.translate(0.0F, 0.62F, -0.5F);
                pose.mulPose(Axis.YP.rotationDegrees(turn));
                pose.translate(0.0F, 0.0F, -0.35F);
                pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
            }
            default -> {
                pose.mulPose(Axis.YP.rotationDegrees(turn));
                pose.translate(side * 0.1F, -0.42F, -0.75F);
            }
        }
        return true;
    }
}
