package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.network.SkillFxPacket;
import com.Baran.MineProtocol.weapon.Motions;
import com.Baran.MineProtocol.weapon.WeaponDefs;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

// 槍と杖と剣の動き（弓は BowRender）。武器の場所と向きを先に決めて、腕をそこへ伸ばす（バニラは逆で、武器が腕にくっついて動く）。
// 動きの形は MotionTable、どの技でどの動きをするかはサーバー側（SkillTools.motion）で決める
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class MotionRender {

    private static final float ARM = 9.5F;             // 肩から手のひらまでの長さ
    private static final int SWING_TICKS = 8, SWORD_TICKS = 10, COMBO_RESET = 40, HIDE_TICKS = 16;
    private static final float SPEAR_SIZE = 1.05F, SPEAR_VIEW = 0.8F, STAFF_SIZE = 0.9F, STAFF_VIEW = 0.68F, SWORD_SIZE = 0.95F, SWORD_VIEW = 0.85F;
    // 左クリックの4段。1〜3段目は片手で振り、4段目は両手で突く（2段目の2回目は、サーバーから届く）
    private static final int[] SWORD_COMBO = {Motions.SWORD_SLASH, Motions.SWORD_RETURN, Motions.SWORD_CLEAVE};
    private static final int[] COMBO = {Motions.SPEAR_SWEEP, Motions.SPEAR_BACK, Motions.SPEAR_BACK, Motions.SPEAR_THRUST};

    private static class State {
        private WeaponKind kind;
        private int id, start, end, blend;     // end は終わる時間。構えなら使わない
        private float[] from;                  // 前の動きの最後の形。ここから少しずつ次の動きに変わる
        private int combo, comboAt = -1000, lastSwing = -99;
        private float tilt, tiltBefore;        // 急降下で、頭から前へ倒れる角度
        private int hideFrom, hideUntil;       // 投げた槍が飛んでいる間は、手元の槍を隠す
        private boolean skill;                 // 技の動きの間は、左クリックの振りで上書きしない
    }

    private static final Map<Player, State> STATES = new WeakHashMap<>();

    // 構えは起動中に作る（あとから増やすと落ちる。HammerRender の説明を見る）
    private static final HumanoidModel.ArmPose POSE = HumanoidModel.ArmPose.create("MINEPROTOCOL_MOTION", false, Arms::pose);

    // 今描いているプレイヤー。描き終わったら消す
    private static Player drawing;
    private static HumanoidModel<?> model;
    private static float[] shape;
    private static boolean view;

    private static WeaponKind held(Player player) {
        return player.getMainHandItem().getItem() instanceof WeaponItem weapon && (weapon.kind() == WeaponKind.SPEAR || weapon.kind() == WeaponKind.STAFF || weapon.kind() == WeaponKind.SWORD) ? weapon.kind() : null;
    }

    private static int idle(Player player, WeaponKind kind) {
        return kind == WeaponKind.SPEAR ? Motions.SPEAR_IDLE : kind == WeaponKind.SWORD ? Motions.SWORD_IDLE : player.isUsingItem() ? Motions.STAFF_PRAY : Motions.STAFF_IDLE;
    }

    private static State state(Player player, WeaponKind kind) {
        State state = STATES.computeIfAbsent(player, p -> new State());
        if (state.kind != kind) {
            state.kind = kind;
            state.from = null;
            state.skill = false;
            state.id = idle(player, kind);
        }
        return state;
    }

    // ---------- 動きの進み方 ----------

    static void receive(SkillFxPacket msg) {
        if (Minecraft.getInstance().level == null || !(Minecraft.getInstance().level.getEntity(msg.owner()) instanceof Player player)) return;
        WeaponKind kind = held(player);
        int id = msg.color();
        if (kind == null || kind != Motions.kind(id)) return;
        State state = state(player, kind);
        float[][] keys = MotionTable.BODY.get(id);
        // 同じ形のまま待つ動きなら、時間だけ延ばす
        if (state.skill && state.id == id && keys != null && keys.length == 1) state.end = player.tickCount + msg.ticks();
        else start(player, state, id, msg.ticks(), true);
    }

    private static void start(Player player, State state, int id, int ticks, boolean skill) {
        state.from = shape(player, state, 0.0F);
        state.id = id;
        state.start = player.tickCount;
        state.end = player.tickCount + ticks;
        state.blend = Math.min(2, Math.max(1, ticks / 3));
        state.skill = skill;
        state.hideFrom = state.hideUntil = 0;
        if (id == Motions.SPEAR_THROW) {
            state.hideFrom = player.tickCount + 3;
            state.hideUntil = player.tickCount + HIDE_TICKS;
        }
    }

    private static boolean isIdle(State state) {
        return state.id == Motions.SPEAR_IDLE || state.id == Motions.STAFF_IDLE || state.id == Motions.SWORD_IDLE || state.id == Motions.STAFF_PRAY && !state.skill;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || !player.level().isClientSide) return;
        WeaponKind kind = held(player);
        if (kind == null) {
            STATES.remove(player);
            return;
        }
        State state = state(player, kind);
        tilt(player, state);
        int swing = player.swinging ? player.swingTime : -99;
        boolean began = player.swinging && (state.lastSwing == -99 || swing < state.lastSwing);
        state.lastSwing = swing;
        if (!isIdle(state) && player.tickCount >= state.end) state.skill = false;
        if (began && kind != WeaponKind.STAFF && !state.skill) {
            int[] combo = kind == WeaponKind.SPEAR ? COMBO : SWORD_COMBO;
            state.combo = player.tickCount - state.comboAt > COMBO_RESET ? 0 : (state.combo + 1) % combo.length;
            state.comboAt = player.tickCount;
            start(player, state, combo[state.combo], kind == WeaponKind.SPEAR ? SWING_TICKS : SWORD_TICKS, false);
            return;
        }
        int idle = idle(player, kind);
        if (state.id != idle && !state.skill && (isIdle(state) || player.tickCount >= state.end)) {
            start(player, state, idle, 0, false);
            state.blend = 4;
        }
    }

    // 急降下の間は、頭が落ちていく方向を向くまで倒れる。ほかの動きになったら起き上がる
    private static void tilt(Player player, State state) {
        state.tiltBefore = state.tilt;
        float to = 0.0F;
        if (state.id == Motions.SPEAR_DIVE) {
            double x = player.getX() - player.xo, y = player.getY() - player.yo, z = player.getZ() - player.zo;
            to = y < -0.1D ? 90.0F + (float) Math.toDegrees(Math.atan2(-y, Math.sqrt(x * x + z * z))) : 140.0F;
        }
        state.tilt += (to - state.tilt) * 0.55F;
        if (to == 0.0F && state.tilt < 2.0F) state.tilt = 0.0F;
    }

    private static boolean hidden(Player player) {
        State state = STATES.get(player);
        return state != null && player.tickCount >= state.hideFrom && player.tickCount < state.hideUntil;
    }

    private static float[] shape(Player player, State state, float partial) {
        float age = Math.max(0.0F, player.tickCount + partial - state.start);
        float[] now = MotionTable.at(state.id, state.end > state.start ? age / (state.end - state.start) : 0.0F);
        if (state.from == null || age >= state.blend) return now;
        float t = age / state.blend;
        for (int i = 0; i < now.length; i++) now[i] = Mth.lerp(t, state.from[i], now[i]);
        return now;
    }

    // ---------- ほかの人から見た動き ----------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        drawing = null;
        WeaponKind kind = held(player);
        // 泳ぐときと飛ぶときは、バニラの腕の動きに任せる
        if (kind == null || SpinRender.spinning(player) || player.isVisuallySwimming() || player.isFallFlying() || player.isSleeping()) return;
        drawing = player;
        model = event.getRenderer().getModel();
        State state = state(player, kind);
        shape = shape(player, state, event.getPartialTick());
        float tilt = Mth.lerp(event.getPartialTick(), state.tiltBefore, state.tilt);
        if (tilt > 0.0F) SpinRender.tumble(event, tilt, false, 0.0F);
        if (player.getMainArm() == HumanoidArm.RIGHT) model.rightArmPose = POSE;
        else model.leftArmPose = POSE;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderPost(RenderPlayerEvent.Post event) {
        drawing = null;
        model = null;
    }

    // MotionTable の {右, 上, 前} を、プレイヤーのモデルの向き（右と上と前がマイナス）に直す。左利きなら左右を反対にする
    private static Vector3f body(int i, boolean left) {
        return new Vector3f(left ? shape[i] : -shape[i], -shape[i + 1], -shape[i + 2]);
    }

    static class Arms {
        private static void pose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
            if (drawing != entity) return;
            boolean left = arm == HumanoidArm.LEFT;
            ModelPart main = left ? model.leftArm : model.rightArm, other = left ? model.rightArm : model.leftArm;
            float side = left ? 1.0F : -1.0F;
            model.attackTime = 0.0F;
            // しゃがむと、このあとで腕が前に傾くので、先に引いておく
            float crouch = model.crouching ? 0.4F : 0.0F;
            Vector3f hand = body(0, left).normalize(ARM), tip = body(3, left).normalize();
            turn(main, hand, 1.0F, crouch);
            float both = Mth.clamp(shape[9], 0.0F, 1.0F);
            if (both > 0.0F) {
                // 反対の手は、柄の上で腕がちょうど届く場所を握る
                Vector3f from = new Vector3f(hand).add(side * 10.0F, 0.0F, 0.0F);
                float b = from.dot(tip), d = b * b - (from.lengthSquared() - ARM * ARM);
                float reach = Mth.clamp(-b + (d > 0.0F ? Mth.sqrt(d) : 0.0F), 2.5F, STATES.get(drawing).id == Motions.STAFF_PRAY ? 3.5F : 13.0F);
                turn(other, from.add(new Vector3f(tip).mul(reach)), both, crouch);
            }
            // 剣：盾で防ぐときと、盾で突進するときは、左手を前に出す
            int id = STATES.get(drawing).id;
            if (id == Motions.SWORD_RUSH || id == Motions.SWORD_BASH || drawing.isUsingItem() && held(drawing) == WeaponKind.SWORD) {
                other.xRot = (id == Motions.SWORD_BASH ? -1.45F : -0.95F) - crouch;
                other.yRot = -side * 0.5F;
                other.zRot = 0.0F;
            }
            // 祈るときは、頭を下げる
            if (STATES.get(drawing).id == Motions.STAFF_PRAY) model.head.xRot = 0.5F;
        }

        // 腕を to の方向へ、いちばん近い回り方で向ける
        static void turn(ModelPart part, Vector3f to, float rate, float crouch) {
            Matrix3f m = new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), new Vector3f(to).normalize()).get(new Matrix3f());
            float x = (float) Math.atan2(m.m12(), m.m22()), y = (float) Math.asin(Mth.clamp(-m.m02(), -1.0F, 1.0F)), z = (float) Math.atan2(m.m01(), m.m00());
            part.xRot = Mth.lerp(rate, part.xRot, x) - crouch * rate;
            part.yRot = Mth.lerp(rate, part.yRot, y);
            part.zRot = Mth.lerp(rate, part.zRot, z);
        }
    }

    // ---------- 武器を置く ----------

    // 自分の画面の武器を、このクラスで動かすか（WeaponPoses から呼ぶ）
    static boolean hand(Player player, float partial) {
        WeaponKind kind = held(player);
        if (kind == null) return false;
        shape = shape(player, state(player, kind), partial);
        view = true;
        return true;
    }

    // at に握る場所、tip に穂先、up に刃の上を向ける。絵は左下が柄の端、右上が穂先
    static void place(PoseStack pose, Vector3f at, Vector3f tip, Vector3f up, float grip, float size) {
        tip.normalize();
        up.sub(new Vector3f(tip).mul(up.dot(tip)));
        if (up.lengthSquared() < 1.0E-4F) up.set(tip.y, tip.z, tip.x).sub(new Vector3f(tip).mul(tip.y * tip.x + tip.z * tip.y + tip.x * tip.z));
        up.normalize();
        float q = Mth.SQRT_OF_TWO / 2.0F;
        Matrix3f m = new Matrix3f(new Vector3f(tip).sub(up).mul(q), new Vector3f(tip).add(up).mul(q), new Vector3f(tip).cross(up));
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(new Quaternionf().setFromNormalized(m));
        pose.scale(size, size, size);
        pose.translate(-grip, -grip, 0.0F);
    }

    private static boolean place(ItemDisplayContext context, PoseStack pose, boolean left) {
        int v = MotionTable.BODY_SIZE;
        if (context.firstPerson()) {
            if (!view) return false;
            view = false;
            float side = left ? -1.0F : 1.0F;
            WeaponKind kind = held(Minecraft.getInstance().player);
            place(pose, new Vector3f(side * shape[v], shape[v + 1], -shape[v + 2]), new Vector3f(side * shape[v + 3], shape[v + 4], -shape[v + 5]),
                    new Vector3f(side * shape[v + 6], shape[v + 7], -shape[v + 8]), kind == WeaponKind.SPEAR ? -0.15F : kind == WeaponKind.SWORD ? -0.3F : -0.1F,
                    kind == WeaponKind.SPEAR ? SPEAR_VIEW : kind == WeaponKind.SWORD ? SWORD_VIEW : STAFF_VIEW);
            return true;
        }
        if (drawing == null || context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) return false;
        if (left != (drawing.getMainArm() == HumanoidArm.LEFT) || !(model instanceof PlayerModel<?> body)) return false;
        Vector3f hand = hand(body, left);
        leaveHand(pose, body, left);
        WeaponKind kind = held(drawing);
        place(pose, hand, body(3, left), body(6, left), shape[10], kind == WeaponKind.SPEAR ? SPEAR_SIZE : kind == WeaponKind.SWORD ? SWORD_SIZE : STAFF_SIZE);
        return true;
    }

    private static Matrix4f arm(PlayerModel<?> model, boolean left) {
        PoseStack arm = new PoseStack();
        model.translateToHand(left ? HumanoidArm.LEFT : HumanoidArm.RIGHT, arm);
        return arm.last().pose();
    }

    // 手のひらの場所。実際の腕から調べる
    static Vector3f hand(PlayerModel<?> model, boolean left) {
        return arm(model, left).transformPosition(new Vector3f((left ? 1.0F : -1.0F) / 16.0F, ARM / 16.0F, 0.0F));
    }

    // 持ち物を描くときは手の場所にいるので、体の真ん中まで戻る（ItemInHandLayer の逆）
    static void leaveHand(PoseStack pose, PlayerModel<?> model, boolean left) {
        Matrix4f matrix = arm(model, left);
        Vector3f shoulder = matrix.getTranslation(new Vector3f());
        pose.translate((left ? 1.0F : -1.0F) / 16.0F, -0.125F, 0.625F);
        pose.mulPose(Axis.YP.rotationDegrees(-180.0F));
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.mulPose(matrix.getNormalizedRotation(new Quaternionf()).conjugate());
        pose.translate(-shoulder.x, -shoulder.y, -shoulder.z);
    }

    // 槍と杖と剣のモデルを包んで、手に持って描くときの場所だけを変える
    private static class Model extends BakedModelWrapper<BakedModel> {
        private Model(BakedModel original) {
            super(original);
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
            Player player = context.firstPerson() ? Minecraft.getInstance().player : drawing;
            if (!place(context, pose, left)) return super.applyTransform(context, pose, left);
            if (player != null && hidden(player)) pose.scale(0.0F, 0.0F, 0.0F);
            return this;
        }
    }

    public static void wrapModels(Map<ResourceLocation, BakedModel> models) {
        for (WeaponKind kind : new WeaponKind[]{WeaponKind.SPEAR, WeaponKind.STAFF, WeaponKind.SWORD}) {
            for (RegistryObject<Item> item : WeaponDefs.WEAPONS.get(kind).values()) {
                models.computeIfPresent(new ModelResourceLocation(item.getId(), "inventory"), (key, original) -> new Model(original));
            }
        }
        BowRender.wrapModels(models);
    }
}
