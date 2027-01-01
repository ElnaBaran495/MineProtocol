package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.network.ModNetwork;
import com.Baran.MineProtocol.network.SkillFxPacket;
import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;

// スキルを作るときに共通で使う道具（サーバー側）
public class SkillTools {

    public static final String FX_TAG = "mineprotocol_fx";

    public static long now(ServerPlayer player) {
        return player.level().getGameTime();
    }

    // ticks 後に実行する。武器を持ち替えたり倒れたりすると取り消される（連続攻撃など）
    public static void later(ServerPlayer player, int ticks, Runnable run) {
        WeaponStates.State state = WeaponStates.get(player);
        state.tasks.add(new WeaponStates.Task(now(player) + ticks, run, state.kind, false, state.cast));
    }

    // 武器を持ち替えても続ける（地面に残るエリア、回復やEPが続くバフ、毒など）。倒れたときだけ止まる
    public static void lasting(ServerPlayer player, int ticks, Runnable run) {
        WeaponStates.State state = WeaponStates.get(player);
        state.tasks.add(new WeaponStates.Task(now(player) + ticks, run, state.kind, true, state.cast));
    }

    // プラグを調べる武器。しまったあとに続いているエリアなら、使ったときの武器
    public static ItemStack gear(ServerPlayer player) {
        WeaponStates.State state = WeaponStates.get(player);
        WeaponStates.Gear gear = state.kind == null || WeaponSkills.held(player) == state.kind ? null : state.gear.get(state.kind);
        return gear == null ? player.getMainHandItem() : gear.stack();
    }

    // ---------- スキルの段階 ----------

    public static int grade(ServerPlayer player, int skill) {
        WeaponKind kind = WeaponStates.get(player).kind;
        return kind == null ? 1 : SkillGrades.get(player, kind.skill(skill));
    }

    // ベーススキルの段階（0：左クリック、1：右クリック）
    public static int base(ServerPlayer player, int button) {
        WeaponKind kind = WeaponStates.get(player).kind;
        return kind == null ? 1 : SkillGrades.get(player, kind.base(button));
    }

    public static boolean alpha(ServerPlayer player, int skill) {
        return branch(player, skill) == 1;
    }

    public static boolean beta(ServerPlayer player, int skill) {
        return branch(player, skill) == 2;
    }

    public static int branch(ServerPlayer player, int skill) {
        WeaponKind kind = WeaponStates.get(player).kind;
        return kind == null ? 0 : SkillGrades.branch(player, kind.skill(skill));
    }

    // {G1, G2, G3, G4} の並びから、今の段階の値を選ぶ
    public static double at(ServerPlayer player, int skill, double[] values) {
        return values[grade(player, skill) - 1];
    }

    public static int at(ServerPlayer player, int skill, int[] values) {
        return values[grade(player, skill) - 1];
    }

    // ---------- プラグ ----------

    public static double power(ServerPlayer player, int skill, double base) {
        WeaponStates.State state = WeaponStates.get(player);
        // イグニッションで強くなっているスキルなら、その分も掛ける
        double ignite = state.kind == WeaponKind.AXE && state.igniteSkill == skill ? state.igniteMult : 1.0D;
        double boost = state.kind == WeaponKind.HAMMER || state.kind == WeaponKind.SPEAR ? state.boost(state.kind)[skill] : 1.0D;
        return base * ignite * boost * (1.0D + WeaponData.skillBonus(gear(player), skill, true));
    }

    // クールタイム。スキルの攻撃や効果が終わってから数え始める
    public static void cooldown(ServerPlayer player, int skill, int ticks) {
        WeaponStates.State state = WeaponStates.get(player);
        state.holdCooldown(state.kind, skill, Math.round(ticks * WeaponCombat.quickRate(player) * (1.0D - WeaponData.skillBonus(gear(player), skill, false))), now(player), false);
    }

    // 右クリックのクールタイム。ホットバーのアイテムにも、バニラと同じ白い表示を出す
    public static boolean startRight(ServerPlayer player, int ticks) {
        WeaponStates.State state = WeaponStates.get(player);
        if (!state.ready(state.kind, 4, now(player))) return false;
        state.holdCooldown(state.kind, 4, ticks, now(player), true);
        return true;
    }

    // ---------- 当てる ----------

    public static List<LivingEntity> around(ServerPlayer player, Vec3 center, double radius) {
        return WeaponCombat.targets(player, AABB.ofSize(center, radius * 2, 5.0D, radius * 2)).stream().filter(e -> {
            double reach = radius + e.getBbWidth() / 2, x = e.getX() - center.x, z = e.getZ() - center.z;
            return x * x + z * z <= reach * reach;
        }).toList();
    }

    // まとめて当てて、クラスクエストに数える。返り値は減らしたHPの合計
    public static float hitAll(ServerPlayer player, List<LivingEntity> targets, double power, String quest) {
        float total = 0;
        int hits = 0;
        for (LivingEntity e : targets) {
            float dealt = WeaponCombat.hit(player, e, power);
            if (dealt < 0) continue;
            total += dealt;
            hits++;
        }
        if (quest != null) QuestLogic.onWeapon(player, quest, hits);
        return total;
    }

    // 見ている場所。敵がいれば敵の足元、いなければブロック、なければ range 先の地面
    public static Vec3 aim(Player player, double range) {
        return aim(player, player.getEyePosition(), player.getLookAngle(), range);
    }

    // クライアントでも、弓の予測円を出すために使う
    public static Vec3 aim(Player player, Vec3 from, Vec3 look, double range) {
        Vec3 to = from.add(look.scale(range));
        Vec3 end = clip(player, from, to);
        LivingEntity best = null;
        double dist = Double.MAX_VALUE;
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(1.0D), e -> e != player && e.isAlive())) {
            Optional<Vec3> hit = e.getBoundingBox().inflate(0.4D).clip(from, end);
            if (hit.isPresent() && hit.get().distanceToSqr(from) < dist) {
                best = e;
                dist = hit.get().distanceToSqr(from);
            }
        }
        if (best != null) return best.position();
        Vec3 down = clip(player, end.add(0, 0.2D, 0), end.add(0, -12.0D, 0));
        return down.y > end.y - 11.9D ? down : end;
    }

    public static Vec3 clip(Player player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
    }

    // 敵を center のほうへ引き寄せる
    public static void pull(LivingEntity target, Vec3 center, double strength) {
        if (CrowdControl.isBoss(target)) return;
        Vec3 to = center.subtract(target.position());
        double length = to.horizontalDistance();
        if (length < 1.2D) return;
        double speed = Math.min(strength, length * 0.25D);
        target.setDeltaMovement(to.x / length * speed, 0.15D, to.z / length * speed);
        target.hurtMarked = true;
    }

    // ---------- 動く ----------

    public static void push(ServerPlayer player, Vec3 motion) {
        player.setDeltaMovement(motion);
        player.hurtMarked = true;
    }

    // 跳んで、着地したら land を実行する。diveAt ティック目から急降下する（0 なら急降下しない）
    public static void leap(ServerPlayer player, Vec3 motion, int diveAt, Runnable land) {
        WeaponStates.State state = WeaponStates.get(player);
        push(player, motion);
        state.leapStart = now(player);
        state.diveAt = diveAt;
        state.onLand = land;
        state.noFallUntil = now(player) + 100;
    }

    // 左右に動いている量と、前（＋）後ろ（−）に動いている量
    public static double sideways(ServerPlayer player) {
        Vec3 look = WeaponCombat.flatLook(player), move = WeaponStates.get(player).move;
        return Math.abs(move.x * -look.z + move.z * look.x);
    }

    public static double forward(ServerPlayer player) {
        Vec3 look = WeaponCombat.flatLook(player), move = WeaponStates.get(player).move;
        return move.x * look.x + move.z * look.z;
    }

    // ---------- 見た目と音 ----------

    // 斧は、右と左を交互に振る
    public static void swing(ServerPlayer player) {
        WeaponStates.State state = WeaponStates.get(player);
        boolean left = state.kind == WeaponKind.AXE && state.leftSwing;
        state.leftSwing = !state.leftSwing;
        swing(player, left);
    }

    public static void swing(ServerPlayer player, boolean left) {
        // 槍・杖・剣・弓は、自分で作った動きを使う。何も決めていない技は、なぎ払い（弓は撃つ形）になる
        WeaponKind kind = WeaponStates.get(player).kind;
        int id = kind == null ? -1 : switch (kind) {
            case SPEAR -> Motions.SPEAR_SWEEP;
            case STAFF -> Motions.STAFF_SWEEP;
            case SWORD -> Motions.SWORD_SWEEP;
            case BOW -> Motions.BOW_SHOT;
            default -> -1;
        };
        if (id >= 0) {
            motion(player, id, kind == WeaponKind.SWORD ? 10 : 8);
            return;
        }
        player.swing(left ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, true);
    }

    // 槍・杖・剣の動き。id は Motions の番号、ticks は動きの長さ
    public static void motion(ServerPlayer player, int id, int ticks) {
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.MOTION, player.position(), 0.0F, id, ticks));
    }

    // 押している間、同じ構えを続ける。毎ティック呼ぶ
    public static void keepMotion(ServerPlayer player, long held, int id) {
        if (held <= 1 || held % 3 == 0) motion(player, id, 6);
    }

    // 斧：両手の斧を同時に振る
    public static void swingBoth(ServerPlayer player) {
        swing(player, false);
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.BOTH_HANDS, player.position(), 0.0F, 0, 0));
    }

    // 斧で跳んで叩きつける技：両手の斧を振り上げて跳び、着地で axeLand を呼ぶ
    public static void axeLeap(ServerPlayer player) {
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.BOTH_HANDS, player.position(), 0.0F, 0, 1));
    }

    public static void axeLand(ServerPlayer player) {
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.BOTH_HANDS, player.position(), 0.0F, 0, 2));
    }

    // ハンマー：叩きつける動きと、玉を撃つ動き。普通の swing なら横振りになる
    public static void slam(ServerPlayer player) {
        swing(player);
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.HAMMER, player.position(), 0.0F, 0, 1));
    }

    // ハンマーで跳んで叩きつける技：右手を振り上げて跳び、diveAt で頭から落ち、着地で hammerLand を呼ぶ
    public static void hammerLeap(ServerPlayer player, int diveAt) {
        hammer(player, 4);
        WeaponStates.State state = WeaponStates.get(player);
        later(player, diveAt - 1, () -> {
            if (state.onLand != null) hammer(player, 5);
        });
    }

    // 体ごと玉を叩きつける
    public static void hammerLand(ServerPlayer player) {
        hammer(player, 6);
    }

    private static void hammer(ServerPlayer player, int style) {
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.HAMMER, player.position(), 0.0F, 0, style));
    }

    public static void shoot(ServerPlayer player) {
        swing(player);
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.HAMMER, player.position(), 0.0F, 0, 2));
    }

    // ハンマーの頭が飛んでいるかを、見た目のために伝える
    public static void headOut(ServerPlayer player, boolean out) {
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.HEAD, player.position(), 0.0F, 0, out ? 1 : 0));
    }

    // ギター：ネックを握って殴る。ticks の間、その持ち方のままにする
    public static void smash(ServerPlayer player, int ticks) {
        swing(player);
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.SMASH, player.position(), 0.0F, 0, ticks));
    }

    // ギター：構えたまま弾く
    public static void strum(ServerPlayer player) {
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.STRUM, player.position(), 0.0F, 0, 0));
    }

    // 体ごと回る。speed は1ティックに回る角度。押している間回る技は、短い ticks で何度も呼ぶ（止まったら正面を向いて終わる）
    public static void spin(ServerPlayer player, float speed, int ticks) {
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.SPIN, player.position(), speed, 0, ticks));
    }

    // ticks の間に、ちょうど turns 周する
    public static void turn(ServerPlayer player, int turns, int ticks) {
        spin(player, 360.0F * turns / ticks, ticks);
    }

    // ticks の間に、体を横向きに寝かせたまま、車輪のように turns 周する（2 を 1 にすると、頭を前にして寝るドリルの形になる）
    public static void wheel(ServerPlayer player, int turns, int ticks) {
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.SPIN, player.position(), 360.0F * turns / ticks, 2, ticks));
    }

    // 押している間回る技で、毎ティック呼ぶ
    public static void keepSpin(ServerPlayer player, long held, float speed) {
        if (held <= 1 || held % 3 == 0) spin(player, speed, 5);
    }

    // 回っている武器がある方向（粒子を出す場所）。右手の武器の位置で、上から見て左回り
    public static Vec3 spinSide(ServerPlayer player, float angle) {
        return Vec3.directionFromRotation(0, player.getYRot() + 90.0F - angle);
    }

    // エリアの色（スキルアイコンの色と同じ）。攻撃のエリアは、見づらくなるので円を出さない
    public static final int BUFF = 0xB060FF, HEAL = 0x40A0FF;

    // バフと回復のエリアの範囲を、まわりの全員に光る円で見せる。ticks はエリアが残る時間
    public static void area(ServerPlayer player, Vec3 center, double radius, int color, int ticks) {
        SkillWait.busy(player, now(player) + ticks);
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.AREA, center, (float) radius, color, ticks));
    }

    public static void clearAreas(ServerPlayer player) {
        fx(player, new SkillFxPacket(player.getId(), SkillFxPacket.CLEAR, player.position(), 0.0F, 0, 0));
    }

    private static void fx(ServerPlayer player, SkillFxPacket packet) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet);
    }

    // 必殺技のカットイン。本人の画面にだけ出す
    public static void cutIn(ServerPlayer player, int color) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SkillFxPacket(player.getId(), SkillFxPacket.CUT_IN, player.position(), 0.0F, color, 0));
    }

    public static void sound(ServerPlayer player, SoundEvent event, float pitch) {
        sound(player, player.position(), event, 1.0F, pitch);
    }

    // 武器の効果音全体の大きさ。うるさい・小さいと感じたら、ここだけ変えればよい（1.0 で元の大きさ）
    public static final float VOLUME = 0.45F;

    public static void sound(ServerPlayer player, Vec3 pos, SoundEvent event, float volume, float pitch) {
        // 1より大きい音は遠くまで届かせるためのもの。大きくする代わりに、遠いときは自分の近くで鳴らす
        Vec3 to = pos.subtract(player.getEyePosition());
        if (volume > 1.0F && to.length() > 8.0D) pos = player.getEyePosition().add(to.normalize().scale(8.0D));
        player.level().playSound(null, pos.x, pos.y, pos.z, event, SoundSource.PLAYERS, Math.min(1.0F, volume) * VOLUME, pitch);
    }

    public static void burst(ServerPlayer player, ParticleOptions particle, Vec3 pos, int count, double spread, double speed) {
        player.serverLevel().sendParticles(particle, pos.x, pos.y, pos.z, count, spread, spread * 0.6D, spread, speed);
    }

    public static void ring(ServerPlayer player, ParticleOptions particle, Vec3 center, double radius, double height) {
        int count = (int) (radius * 8);
        for (int i = 0; i < count; i++) {
            Vec3 p = center.add(Vec3.directionFromRotation(0, i * 360.0F / count).scale(radius)).add(0, height, 0);
            player.serverLevel().sendParticles(particle, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
    }

    // 円の中いっぱいに粒子を散らす
    public static void disc(ServerPlayer player, ParticleOptions particle, Vec3 center, double radius, int count, double speed) {
        for (int i = 0; i < count; i++) {
            double r = Math.sqrt(player.getRandom().nextDouble()) * radius;
            Vec3 p = center.add(Vec3.directionFromRotation(0, player.getRandom().nextFloat() * 360.0F).scale(r));
            // 数を0にすると、粒子が上へまっすぐ昇る
            player.serverLevel().sendParticles(particle, p.x, p.y + 0.1D, p.z, 0, 0.0D, 1.0D, 0.0D, speed);
        }
    }

    // らせんを描きながら昇る光の柱。turn を変えながら何度も呼ぶ
    public static void spiralUp(ServerPlayer player, ParticleOptions particle, Vec3 center, double radius, double height, float turn) {
        for (int i = 0; i < 24; i++) {
            Vec3 p = center.add(Vec3.directionFromRotation(0, turn + i * 30.0F).scale(radius)).add(0, height * i / 24.0D, 0);
            player.serverLevel().sendParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    // アイテムやブロックの見た目だけを置く。途中でゲームを閉じても残らないように印を付ける（WeaponEvents で消す）
    public static Entity display(ServerPlayer player, ItemStack stack, Vec3 pos, float width, float height) {
        return display(player, stack, pos, width, height, 0.0F);
    }

    // yaw は正面の向き
    public static Entity display(ServerPlayer player, ItemStack stack, Vec3 pos, float width, float height, float yaw) {
        return display(player, stack, pos, width, height, yaw, new Quaternionf());
    }

    private static Entity display(ServerPlayer player, ItemStack stack, Vec3 pos, float width, float height, float yaw, Quaternionf turn) {
        Display.ItemDisplay entity = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, player.level());
        CompoundTag tag = new CompoundTag();
        tag.put("item", stack.save(new CompoundTag()));
        CompoundTag shape = new CompoundTag();
        shape.put("translation", floats(0, 0, 0));
        shape.put("left_rotation", floats(turn.x, turn.y, turn.z, turn.w));
        shape.put("scale", floats(width, height, width));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", shape);
        entity.load(tag);
        entity.setPos(pos);
        entity.setYRot(yaw);
        entity.addTag(FX_TAG);
        player.level().addFreshEntity(entity);
        return entity;
    }

    // ブロックの形の光を、壁の向こうからでも見えるように置く。
    // 本体はプレイヤーの場所に置き、見た目だけをブロックの場所へずらす（土の中に置くと、描かれないことがあるため）
    public static Entity glowBlock(ServerPlayer player, BlockPos block) {
        Display.BlockDisplay entity = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, player.level());
        Vec3 pos = player.position();
        CompoundTag tag = new CompoundTag();
        tag.put("block_state", NbtUtils.writeBlockState(player.level().getBlockState(block)));
        CompoundTag shape = new CompoundTag();
        shape.put("translation", floats((float) (block.getX() - pos.x) + 0.02F, (float) (block.getY() - pos.y) + 0.02F, (float) (block.getZ() - pos.z) + 0.02F));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("scale", floats(0.96F, 0.96F, 0.96F));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", shape);
        tag.putInt("glow_color_override", 0xFFE27A);
        entity.load(tag);
        entity.setPos(pos);
        entity.setGlowingTag(true);
        entity.addTag(FX_TAG);
        entity.getPersistentData().putLong("MineProtocolGlow", block.asLong());
        player.level().addFreshEntity(entity);
        return entity;
    }

    public static BlockPos glowPos(Entity glow) {
        return BlockPos.of(glow.getPersistentData().getLong("MineProtocolGlow"));
    }

    // 槍を、穂先が look を向くように置く（絵は左下が柄の端、右上が穂先）
    public static Entity spear(ServerPlayer player, Vec3 pos, Vec3 look, float size) {
        Vector3f tip = look.normalize().toVector3f(), up = new Vector3f(0, 1, 0);
        // 真上や真下に投げるときは、体の向きを上の代わりにする
        if (Math.abs(tip.y) > 0.99F) up = WeaponCombat.flatLook(player).toVector3f();
        up.sub(new Vector3f(tip).mul(up.dot(tip))).normalize();
        float q = 0.70710677F;
        Quaternionf turn = new Quaternionf().setFromNormalized(new Matrix3f(new Vector3f(up).sub(tip).mul(q), new Vector3f(up).add(tip).mul(q), new Vector3f(up).cross(tip)));
        return display(player, player.getMainHandItem().copyWithCount(1), pos, size, size, 0.0F, turn);
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) list.add(FloatTag.valueOf(v));
        return list;
    }
}
