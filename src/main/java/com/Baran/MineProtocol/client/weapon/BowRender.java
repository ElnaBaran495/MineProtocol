package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.weapon.WeaponDefs;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

// 弓の持ち方。本当は右手に持っているが、左手に持たせて右手で弦を引く（左利きなら反対）。
// 引いている間は体を横に向けて、左肩から狙う
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class BowRender {

    private static final float SIZE = 0.95F, VIEW = 0.9F, ARM_VIEW = 0.46F, DIP = 0.22F, STANCE = 60.0F;   // STANCE は、引くときに体を横に向ける角度
    private static final float GRIP = 0.2F, STRING = 0.36F;                   // 弓の絵の真ん中から、握る場所と、いっぱいに引いた弦までの長さ
    private static final float MOVE_TICKS = 6.0F;                             // 普段の形から、引く形に変わるまでの時間
    private static final int FOLLOW = 6;                                      // 撃ったあと、狙った形のままでいる時間

    private static class State {
        private float draw, before;      // 0 なら普段の持ち方、1 なら狙っている形
        private float pull;              // 弦をどれだけ引いているか
        private int until;
        private float body, bodyO;
        private boolean turned;
    }

    private static final Map<Player, State> STATES = new WeakHashMap<>();
    // 構えは起動中に作る（あとから増やすと落ちる。HammerRender の説明を見る）
    private static final HumanoidModel.ArmPose POSE = HumanoidModel.ArmPose.create("MINEPROTOCOL_BOW", false, Arms::pose);

    private static Player drawing;
    private static PlayerModel<?> model;
    private static float amount;
    private static View view;
    private static Vector3f arrow, limb;    // 矢の向きと、弓の上の端の向き

    private static boolean isBow(Player player) {
        return player.getMainHandItem().getItem() instanceof WeaponItem weapon && weapon.kind() == WeaponKind.BOW;
    }

    // 引かずに撃つ技でも、少しの間狙う形になる
    static void shot(Player player) {
        if (isBow(player)) STATES.computeIfAbsent(player, p -> new State()).until = player.tickCount + FOLLOW + 2;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || !player.level().isClientSide) return;
        if (!isBow(player)) {
            STATES.remove(player);
            return;
        }
        State state = STATES.computeIfAbsent(player, p -> new State());
        boolean using = player.isUsingItem();
        if (using) {
            state.until = player.tickCount + FOLLOW;
            state.pull = Math.min(1.0F, player.getTicksUsingItem() / (ClientWeaponData.skillDraw && player == Minecraft.getInstance().player ? 8.0F : 20.0F));
        }
        state.before = state.draw;
        state.draw = Mth.clamp(state.draw + (using || player.tickCount < state.until ? 1.0F : -1.0F) / MOVE_TICKS, 0.0F, 1.0F);
    }

    private static float amount(State state, float partial) {
        return smooth(Mth.lerp(partial, state.before, state.draw));
    }

    // ---------- ほかの人から見た動き ----------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        drawing = null;
        if (!isBow(player) || player.isVisuallySwimming() || player.isFallFlying() || player.isSleeping()) return;
        State state = STATES.computeIfAbsent(player, p -> new State());
        drawing = player;
        model = event.getRenderer().getModel();
        amount = amount(state, event.getPartialTick());
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        if (right) model.rightArmPose = POSE;
        else model.leftArmPose = POSE;
        // 頭は狙う方向のまま、体だけを横に向ける
        state.body = player.yBodyRot;
        state.bodyO = player.yBodyRotO;
        state.turned = true;
        float partial = event.getPartialTick(), head = Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot);
        player.yBodyRot = player.yBodyRotO = Mth.rotLerp(amount, Mth.rotLerp(partial, state.bodyO, state.body), head + (right ? STANCE : -STANCE));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderPost(RenderPlayerEvent.Post event) {
        drawing = null;
        model = null;
        State state = STATES.get(event.getEntity());
        if (state == null || !state.turned) return;
        event.getEntity().yBodyRot = state.body;
        event.getEntity().yBodyRotO = state.bodyO;
        state.turned = false;
    }

    private static Vector3f mix(Vector3f a, Vector3f b, float t) {
        return new Vector3f(a).lerp(b, t);
    }

    private static class Arms {
        // モデルの向き（下と後ろがプラス）で計算する。長さは16が1ブロック
        private static void pose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm main) {
            if (drawing != entity) return;
            float m = main == HumanoidArm.RIGHT ? 1.0F : -1.0F, crouch = model.crouching ? 0.4F : 0.0F;
            ModelPart pulling = m > 0 ? model.rightArm : model.leftArm, holding = m > 0 ? model.leftArm : model.rightArm;
            model.attackTime = 0.0F;
            float yaw = model.head.yRot, pitch = model.head.xRot;
            Vector3f aim = new Vector3f(-Mth.sin(yaw) * Mth.cos(pitch), Mth.sin(pitch), -Mth.cos(yaw) * Mth.cos(pitch));
            Vector3f side = new Vector3f(Mth.cos(yaw), 0.0F, -Mth.sin(yaw)).mul(m);
            // 弓を持つ手は、狙う方向より少し内側へ。こうすると、引いた弦がちょうど胸の前に来る
            Vector3f hold = new Vector3f(aim).mul(8.0F).add(new Vector3f(side).mul(-4.9F));
            Vector3f string = new Vector3f(m * 10.0F, 0.0F, 0.0F).add(hold).sub(new Vector3f(aim).mul((GRIP + STRING * STATES.get(drawing).pull) * 16.0F * SIZE));
            MotionRender.Arms.turn(holding, mix(new Vector3f(m * 0.1F, 1.0F, -0.35F).normalize(9.5F), hold, amount), 1.0F, crouch);
            MotionRender.Arms.turn(pulling, string, amount, crouch);
            // 普段は、弓を下に向けて持つ
            arrow = mix(new Vector3f(0.0F, 1.0F, -0.45F).normalize(), aim, amount).normalize();
            limb = mix(new Vector3f(0.0F, -0.45F, -1.0F).normalize(), new Vector3f(0.0F, -1.0F, 0.0F), amount);
            limb.sub(new Vector3f(arrow).mul(limb.dot(arrow))).normalize();
        }
    }

    // ---------- 自分の画面 ----------

    // 普段は左手で画面の左に持ち、引くときは、いったん下げてから斜めに寝かせて、画面の右へ持ってくる。
    // t は 0 なら普段、1 なら引いた形。at は握る場所、to は矢の向き、up は弓の上の端の向き（{右, 上, 後ろ}）
    private static class View {
        private final Vector3f at, to, up;

        private View(float side, float t) {
            float turn = smooth((t - 0.3F) / 0.7F), move = smooth(t);
            at = mix(new Vector3f(-0.6F, -0.42F, -0.95F), new Vector3f(0.26F, -0.33F, -1.0F), move).sub(0.0F, DIP * Mth.sin(Mth.PI * move), 0.0F);
            // 引いたときの矢は、照準の方向を向く
            to = mix(new Vector3f(0.25F, 0.05F, -1.0F).normalize(), new Vector3f(-0.26F, 0.33F, -1.8F).normalize(), turn).normalize();
            float angle = Mth.lerp(turn, -8.0F, 44.0F) * Mth.DEG_TO_RAD;
            up = new Vector3f(Mth.sin(angle), Mth.cos(angle), 0.0F);
            up.sub(new Vector3f(to).mul(up.dot(to))).normalize();
            for (Vector3f v : new Vector3f[]{at, to, up}) v.x *= side;
        }
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    static boolean hand(Player player, HumanoidArm arm, float partial) {
        if (!isBow(player)) return false;
        State state = STATES.computeIfAbsent(player, p -> new State());
        view = new View(arm == HumanoidArm.RIGHT ? 1.0F : -1.0F, Mth.lerp(partial, state.before, state.draw));
        return true;
    }

    // 弓を持つ左腕と、引いている間は弦を引く右腕も描く
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getHand() != InteractionHand.MAIN_HAND || mc.player == null || !isBow(mc.player) || mc.player.isInvisible()) return;
        State state = STATES.get(mc.player);
        if (state == null || !(mc.getEntityRenderDispatcher().getRenderer(mc.player) instanceof PlayerRenderer renderer)) return;
        float side = mc.player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F, t = Mth.lerp(event.getPartialTick(), state.before, state.draw), move = smooth(t);
        View v = new View(side, t);
        Vector3f reach = mix(new Vector3f(0.15F, 0.6F, -0.45F), new Vector3f(0.75F, 0.25F, -0.45F), move);
        reach.x *= side;
        arm(event, renderer.getModel(), mc.player, side < 0, v.at, reach, 2.2F);
        if (t < 0.05F) return;
        // 弦を引く手は、画面の下から上がってくる
        Vector3f string = new Vector3f(v.to).mul(-(GRIP + STRING * state.pull) * VIEW).add(v.at).sub(0.0F, (1.0F - move) * 0.45F, 0.0F);
        arm(event, renderer.getModel(), mc.player, side > 0, string, new Vector3f(side * -0.25F, 0.5F, -0.6F), 1.8F);
    }

    // hand に手のひらが来るように、forward の方向へ腕を伸ばす
    private static void arm(RenderHandEvent event, PlayerModel<AbstractClientPlayer> model, AbstractClientPlayer player, boolean right, Vector3f hand, Vector3f forward, float length) {
        ModelPart part = right ? model.rightArm : model.leftArm, sleeve = right ? model.rightSleeve : model.leftSleeve;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(hand.x, hand.y, hand.z);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), forward.normalize()));
        // 腕の切れ目が見えないように、縦に伸ばして画面の外まで届かせる
        pose.scale(ARM_VIEW, ARM_VIEW * length, ARM_VIEW);
        pose.translate((right ? 1.0F : -1.0F) / 16.0F, -9.0F / 16.0F, 0.0F);
        part.setPos(0.0F, 0.0F, 0.0F);
        part.setRotation(0.0F, 0.0F, 0.0F);
        part.visible = true;
        VertexConsumer skin = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation()));
        part.render(pose, skin, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
        sleeve.copyFrom(part);
        sleeve.render(pose, skin, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
        part.setPos(right ? -5.0F : 5.0F, 2.0F, 0.0F);
        pose.popPose();
    }

    // ---------- 弓を置く ----------

    private static boolean place(ItemDisplayContext context, PoseStack pose, boolean left) {
        if (context.firstPerson()) {
            if (view == null) return false;
            put(pose, view.at, view.up, view.to, VIEW);
            view = null;
            return true;
        }
        if (drawing == null || arrow == null || context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) return false;
        if (left != (drawing.getMainArm() == HumanoidArm.LEFT)) return false;
        // 右手に持っていることになっているので、左手の場所へ移す
        Vector3f hand = MotionRender.hand(model, !left);
        MotionRender.leaveHand(pose, model, left);
        put(pose, hand, new Vector3f(limb), new Vector3f(arrow), SIZE);
        return true;
    }

    // 弓の絵は、左上が矢の向き、右上が弓の上の端
    private static void put(PoseStack pose, Vector3f at, Vector3f up, Vector3f to, float size) {
        MotionRender.place(pose, at, up, to, 0.0F, size);
        pose.translate(0.156F, -0.125F, 0.0F);
    }

    private static class Model extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides overrides;

        private Model(BakedModel original) {
            super(original);
            // 引いているときの絵に替わっても、同じ場所に描く
            Map<BakedModel, BakedModel> wrapped = new HashMap<>();
            overrides = new ItemOverrides() {
                @Override
                public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
                    BakedModel now = original.getOverrides().resolve(original, stack, level, entity, seed);
                    return now == null || now == original ? Model.this : wrapped.computeIfAbsent(now, Model::new);
                }
            };
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
            return place(context, pose, left) ? this : super.applyTransform(context, pose, left);
        }
    }

    static void wrapModels(Map<ResourceLocation, BakedModel> models) {
        for (RegistryObject<Item> item : WeaponDefs.WEAPONS.get(WeaponKind.BOW).values()) {
            models.computeIfPresent(new ModelResourceLocation(item.getId(), "inventory"), (key, original) -> new Model(original));
        }
    }
}
