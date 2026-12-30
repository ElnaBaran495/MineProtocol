package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.network.SkillFxPacket;
import com.Baran.MineProtocol.weapon.HammerSkills;
import com.Baran.MineProtocol.weapon.WeaponDefs;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.Map;
import java.util.WeakHashMap;

// ハンマーの見た目：トンファーのように腕に沿わせる持ち方、横に振り回す動き、持ったらすぐ見えるようにする処理。
// ハンマーの位置と角度は models/item/hammer_pose.json
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class HammerRender {

    private static final Map<Player, Integer> SWINGS = new WeakHashMap<>();
    private static float raised;

    // 振り方。何も言われなければ横振りで、続けて振ると向きが逆になる
    public static final int SWEEP = 0, SLAM = 1, SHOT = 2, BACK = 3, LIFT = 4, DIVE = 5, IMPACT = 6, SMASH = 7;
    // 跳んで叩きつける技の、それぞれの長さ（LIFT と DIVE は、次の動きが来るまで続く）
    private static final int LIFT_TICKS = 40, DIVE_TICKS = 60, IMPACT_TICKS = 14;
    // 体が前へ倒れる角度と、地面から浮く高さ {今の角度, 前の角度, 今の高さ, 前の高さ}
    private static final Map<Player, float[]> LEAN = new WeakHashMap<>();
    // 左クリックの3段：右から左、左から右、上から叩きつけ。COMBO_RESET の間振らなければ、1段目に戻る
    private static final int[] COMBO = {SWEEP, BACK, SMASH};
    private static final int COMBO_RESET = 55;
    private static final Map<Player, Integer> STYLES = new WeakHashMap<>(), LAST = new WeakHashMap<>();
    private static final Map<Player, Integer> STEPS = new WeakHashMap<>();

    static boolean isHammer(ItemStack stack) {
        return stack.getItem() instanceof WeaponItem w && w.kind() == WeaponKind.HAMMER;
    }

    // バニラの振る動きは0.3秒で終わるので、ハンマーだけ自分で進める
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || !player.level().isClientSide) return;
        int t = SWINGS.getOrDefault(player, 0);
        lean(player, t);
        if (!isHammer(player.getMainHandItem())) {
            if (t > 0) SWINGS.remove(player);
            STYLES.remove(player);
            return;
        }
        if (t == 0 && !player.swinging) return;
        int length = switch (STYLES.getOrDefault(player, SWEEP)) {
            case LIFT -> LIFT_TICKS;
            case DIVE -> DIVE_TICKS;
            case IMPACT -> IMPACT_TICKS;
            default -> HammerSkills.SWING_TICKS;
        };
        if (t == 0 && !STYLES.containsKey(player)) {
            int step = player.tickCount - LAST.getOrDefault(player, -1000) > COMBO_RESET ? 0 : (STEPS.getOrDefault(player, -1) + 1) % COMBO.length;
            STEPS.put(player, step);
            LAST.put(player, player.tickCount);
            STYLES.put(player, COMBO[step]);
        }
        t++;
        player.oAttackAnim = Math.min(1.0F, (t - 1) / (float) length);
        if (t >= length) {
            player.attackAnim = 0;
            SWINGS.remove(player);
            STYLES.remove(player);
        } else {
            player.attackAnim = t / (float) length;
            SWINGS.put(player, t);
        }
    }

    // 跳ぶときは少しのけぞり、落ちるときは頭から突っ込み、叩きつけた瞬間は体が浮いたままになる
    private static void lean(Player player, int t) {
        float[] now = LEAN.get(player);
        int style = t > 0 && isHammer(player.getMainHandItem()) ? STYLES.getOrDefault(player, SWEEP) : SWEEP;
        if (now == null) {
            if (style < LIFT) return;
            LEAN.put(player, now = new float[4]);
        }
        float to = 0.0F, lift = 0.0F;
        if (style == LIFT) {
            to = -15.0F;
        } else if (style == DIVE) {
            double x = player.getX() - player.xo, y = player.getY() - player.yo, z = player.getZ() - player.zo;
            to = y < -0.1D ? 90.0F + (float) Math.toDegrees(Math.atan2(-y, Math.sqrt(x * x + z * z))) : 135.0F;
            to = Math.min(to, 150.0F);
        } else if (style == IMPACT && t < IMPACT_TICKS / 2) {
            to = 135.0F;
            lift = 0.45F;
        }
        now[1] = now[0];
        now[3] = now[2];
        now[0] += (to - now[0]) * 0.55F;
        now[2] += (lift - now[2]) * 0.7F;
        if (style < LIFT && Math.abs(now[0]) < 2.0F) LEAN.remove(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        float[] now = LEAN.get(event.getEntity());
        if (now == null || SpinRender.spinning(event.getEntity())) return;
        float partial = event.getPartialTick();
        SpinRender.tumble(event, Mth.lerp(partial, now[1], now[0]), false, Mth.lerp(partial, now[3], now[2]));
    }

    // 頭が飛んでいる間は手元のハンマーを柄だけに、飛んでいる玉は頭だけにする
    private static final Map<Player, Boolean> HEAD_OUT = new WeakHashMap<>();

    public static void registerProperties() {
        for (RegistryObject<Item> hammer : WeaponDefs.WEAPONS.get(WeaponKind.HAMMER).values()) {
            ItemProperties.register(hammer.get(), new ResourceLocation(MineProtocol.MOD_ID, "part"), (stack, level, entity, seed) -> {
                if (stack.getTag() != null && stack.getTag().getBoolean(HammerSkills.BALL)) return 1.0F;
                return entity instanceof Player player && HEAD_OUT.containsKey(player) && player.getMainHandItem() == stack ? 0.5F : 0.0F;
            });
        }
    }

    // サーバーから：叩きつける技（SLAM）か、玉を撃つ技（SHOT）。すぐにその動きを始める
    static void receive(SkillFxPacket msg) {
        if (Minecraft.getInstance().level == null || !(Minecraft.getInstance().level.getEntity(msg.owner()) instanceof Player player)) return;
        if (msg.type() == SkillFxPacket.HEAD) {
            if (msg.ticks() == 1) HEAD_OUT.put(player, true);
            else HEAD_OUT.remove(player);
            return;
        }
        STYLES.put(player, msg.ticks());
        SWINGS.put(player, 1);
    }

    // ---------- 動き ----------

    // 時間（0〜1）と値の並びを、なめらかにつなぐ。rest は普段の値で、そこから始まってそこへ戻る
    private static float curve(float t, float rest, float... keys) {
        float time = 0.0F, value = rest;
        for (int i = 0; i < keys.length; i += 2) {
            if (t <= keys[i]) return mix(value, keys[i + 1], (t - time) / Math.max(0.001F, keys[i] - time));
            time = keys[i];
            value = keys[i + 1];
        }
        return mix(value, rest, (t - time) / Math.max(0.001F, 1.0F - time));
    }

    private static float mix(float a, float b, float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return a + (b - a) * t * t * (3.0F - 2.0F * t);
    }

    static HumanoidModel.ArmPose pose() {
        return TONFA;
    }

    // 構えは、プレイヤーが1回でも描かれる前に作る（バニラが構えの数を最初に1回だけ数えるので、あとから増やすと落ちる）。
    // このクラスは起動のときに読み込まれるので、ここに置けば間に合う
    private static final HumanoidModel.ArmPose TONFA = HumanoidModel.ArmPose.create("MINEPROTOCOL_TONFA", false, Pose::tonfa);

    private static class Pose {
        // ほかの人から見た腕の動き
        private static void tonfa(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
            ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
            float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F, t = model.attackTime;
            // 歩くときの腕の振りは半分にする
            float x = part.xRot * 0.5F - 0.35F, y = -0.15F;
            part.zRot = 0.0F;
            if (t > 0.0F && entity instanceof Player player) {
                // バニラの縦に振る動きを止めて、自分で動かす
                model.attackTime = 0.0F;
                switch (STYLES.getOrDefault(player, SWEEP)) {
                    case SLAM -> {
                        x = curve(t, x, 0.02F, -2.9F, 0.25F, -0.7F, 0.6F, -0.7F);
                        y = -0.2F;
                    }
                    // 大きく振りかぶってから、ダメージが入る瞬間（3ティック目）に叩きつける
                    case SMASH -> {
                        x = curve(t, x, 0.12F, -3.0F, 0.28F, -0.55F, 0.7F, -0.5F);
                        y = -0.2F;
                    }
                    case LIFT -> x = curve(t, x, 0.12F, -3.3F, 1.0F, -3.3F);
                    case DIVE -> x = curve(t, -3.3F, 0.05F, -3.0F, 1.0F, -3.0F);
                    // 体が前に倒れているので、頭の上から胸の前へ振ると、玉がちょうど真下の地面に当たる
                    case IMPACT -> x = curve(t, x, 0.02F, -3.0F, 0.15F, -2.3F, 0.5F, -2.2F);
                    case SHOT -> {
                        x = curve(t, x, 0.15F, -1.6F, 0.6F, -1.5F);
                        y = -0.1F;
                    }
                    case BACK -> {
                        x = curve(t, x, 0.12F, -1.1F, 0.5F, -1.9F);
                        y = curve(t, y, 0.12F, -0.9F, 0.5F, 0.9F);
                    }
                    default -> {
                        x = curve(t, x, 0.12F, -1.3F, 0.5F, -1.45F);
                        y = curve(t, y, 0.12F, 0.9F, 0.5F, -0.9F);
                    }
                }
            }
            part.xRot = x;
            part.yRot = y * side;
        }
    }

    // 自分の画面の動き
    static boolean hand(PoseStack pose, Player player, HumanoidArm arm, float equip, float t) {
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F, yaw = 0.0F, pitch = 0.0F, push = 0.0F;
        if (t > 0.0F) switch (STYLES.getOrDefault(player, SWEEP)) {
            case SMASH -> {
                yaw = curve(t, 0.0F, 0.2F, 12.0F, 0.7F, 12.0F);
                pitch = curve(t, 0.0F, 0.12F, 50.0F, 0.28F, -16.0F, 0.7F, -16.0F);
            }
            case LIFT -> pitch = curve(t, 0.0F, 0.12F, 45.0F, 1.0F, 45.0F);
            case DIVE -> pitch = 45.0F;
            case SLAM, IMPACT -> {
                yaw = curve(t, 0.0F, 0.2F, 12.0F, 0.6F, 12.0F);
                pitch = curve(t, 0.0F, 0.02F, 50.0F, 0.25F, -14.0F, 0.6F, -14.0F);
            }
            case SHOT -> push = curve(t, 0.0F, 0.12F, -0.35F, 0.3F, 0.1F);
            case BACK -> {
                yaw = curve(t, 0.0F, 0.12F, 60.0F, 0.5F, -40.0F);
                pitch = curve(t, 0.0F, 0.2F, 0.0F, 0.5F, 18.0F);
            }
            default -> yaw = curve(t, 0.0F, 0.12F, -40.0F, 0.5F, 75.0F);
        }
        // 肩のあたりを中心に回す
        pose.translate(side * 0.25F, -0.6F, 0.15F + push);
        pose.mulPose(Axis.YP.rotationDegrees(side * yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.translate(side * -0.25F, 0.6F, -0.15F);
        pose.translate(side * 0.56F, -0.52F - equip * 0.6F, -0.72F);
        return true;
    }

    // バニラは次に攻撃できるまで武器を下げておくので、攻撃の遅いハンマーは長い間見えない。下げるぶんを打ち消す
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() == InteractionHand.MAIN_HAND) {
            raised = isHammer(event.getItemStack()) && !SpinRender.spinning(Minecraft.getInstance().player) ? event.getEquipProgress() * 0.6F : 0;
            event.getPoseStack().translate(0, raised, 0);
        } else {
            // 左手には影響させない
            event.getPoseStack().translate(0, -raised, 0);
            raised = 0;
        }
    }
}
