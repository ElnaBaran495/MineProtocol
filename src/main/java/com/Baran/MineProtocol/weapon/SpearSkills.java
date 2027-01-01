package com.Baran.MineProtocol.weapon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.Baran.MineProtocol.weapon.SkillTools.*;

// 槍のスキルと刻印（サーバー側）。数値の調整はこのファイルの上のほうだけでできる
public class SpearSkills {

    static final double[] CHAIN_POWER = {0.8D, 0.4D, 1.2D, 1.8D};
    private static final double[] EXPLODE_POWER = {0.6D, 1.4D, 2.5D};
    private static final int MAX_MARKS = 3, MARK_TICKS = 400;
    private static final double LEAP_POWER = 0.5D, THROW_POWER = 2.0D, DIVE_POWER = 1.5D;
    private static final int LEAP_COOLDOWN = 120;
    // ベーススキルの強化。左クリックは、刻印の付いた敵の攻撃力ダウン（G2）と移動速度ダウン（G3）。右クリックは、投げ槍の範囲（G2）と威力（G3）
    private static final int SIGIL_TICKS = 80;
    private static final double THROW_WIDER = 1.2D, THROW_POWER_G3 = 2.6D;
    // 配列は {G1, G2, G3, G4} の値
    private static final double[] RAPID_POWER = {0.3D, 0.3D, 0.3D, 0.36D}, RAPID_FINISH = {2.5D, 2.5D, 2.5D, 3.0D}, RAPID_RANGE = {4.5D, 4.5D, 4.5D, 5.5D};
    private static final int[] RAPID_HITS = {6, 10, 10, 10};
    private static final int RAPID_COOLDOWN = 160;
    private static final double[][] UPPER_POWER = {{0.7D, 1.0D, 2.5D}, {0.7D, 1.0D, 2.5D}, {0.7D, 1.0D, 3.25D}, {0.9D, 1.3D, 4.0D}};
    private static final double[] UPPER_LIFT = {0.85D, 1.1D, 1.1D, 1.1D};
    private static final int UPPER_COOLDOWN = 300;
    private static final double PILE_POWER = 2.5D;
    private static final int[] PILE_COOLDOWN = {260, 200, 200, 160};
    private static final double[] PILE_RADIUS = {3.6D, 3.6D, 4.6D, 4.6D};
    private static final double[] STAB_POWER = {1.7D, 2.1D, 2.1D, 2.1D}, STAB_SPEED = {1.8D, 1.8D, 2.6D, 2.6D}, STAB_RANGE = {15.0D, 15.0D, 22.0D, 22.0D};
    private static final int[] STAB_COOLDOWN = {200, 200, 200, 140};

    // α・β
    private static final double RAPID_MORE_FINISH = 1.4D, UPPER_MARK_POWER = 1.4D, PILE_CORE_POWER = 1.0D, PILE_CORE_RADIUS = 2.0D, PILE_WIDER = 2.0D, STAB_WIDE = 1.7D;

    private record Mark(int count, long until) {
    }

    private static final Map<UUID, Mark> MARKS = new HashMap<>();

    public static void press(ServerPlayer player, WeaponStates.State state, int skill) {
        switch (skill) {
            case 0 -> rapid(player);
            case 1 -> upper(player);
            case 2 -> pile(player);
            case 3 -> stab(player);
        }
    }

    // ---------- 刻印 ----------

    public static int marks(Entity target) {
        Mark mark = MARKS.get(target.getUUID());
        return mark == null || target.level().getGameTime() >= mark.until ? 0 : mark.count;
    }

    public static void addMark(ServerPlayer player, LivingEntity target) {
        if (!target.isAlive()) return;
        int count = Math.min(MAX_MARKS, marks(target) + 1);
        long until = now(player) + MARK_TICKS;
        MARKS.put(target.getUUID(), new Mark(count, until));
        WeaponStates.State state = WeaponStates.get(player);
        state.marks = count;
        state.marksUntil = until;
        state.dirty = true;
        sound(player, target.position(), SoundEvents.AMETHYST_BLOCK_HIT, 0.8F, 0.8F + count * 0.3F);
    }

    // 左クリックで当てたとき。もう刻印が付いている敵には、G2とG3の効果も出る
    static void normalHit(ServerPlayer player, LivingEntity target) {
        int grade = base(player, 0);
        if (grade >= 2 && marks(target) > 0) {
            WeaponCombat.dull(target, SIGIL_TICKS);
            burst(player, ParticleTypes.WITCH, target.position().add(0, target.getBbHeight() * 0.7D, 0), 5, 0.3D, 0.02D);
            if (grade >= 3) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SIGIL_TICKS, 0));
        }
        addMark(player, target);
    }

    // 刻印を count 個にする（もう多く付いていれば、そのまま）。レゾナンススピアで使う
    static void giveMarks(LivingEntity target, int count, int ticks) {
        if (target.isAlive()) MARKS.put(target.getUUID(), new Mark(Math.min(MAX_MARKS, Math.max(count, marks(target))), target.level().getGameTime() + ticks));
    }

    // 刻印を最大まで付ける
    static void fillMarks(ServerPlayer player, LivingEntity target) {
        for (int i = 0; i < MAX_MARKS; i++) addMark(player, target);
    }

    // 敵の頭の上に、刻印の数だけ光の粒を出す
    public static void tickMarks(LivingEntity target) {
        if (MARKS.isEmpty()) return;
        Mark mark = MARKS.get(target.getUUID());
        if (mark == null) return;
        long now = target.level().getGameTime();
        if (now >= mark.until || !target.isAlive()) {
            MARKS.remove(target.getUUID());
            return;
        }
        if (now % 5 != 0 || !(target.level() instanceof ServerLevel level)) return;
        for (int i = 0; i < mark.count; i++) {
            Vec3 p = Vec3.directionFromRotation(0, now * 6 + i * 120).scale(0.35D);
            level.sendParticles(ParticleTypes.END_ROD, target.getX() + p.x, target.getY() + target.getBbHeight() + 0.5D, target.getZ() + p.z, 1, 0, 0, 0, 0);
        }
    }

    public static void forget(Entity entity) {
        if (!MARKS.isEmpty()) MARKS.remove(entity.getUUID());
    }

    // 刻印を爆発させる。まわりの敵にも当たる
    static void explode(ServerPlayer player, LivingEntity target) {
        int count = marks(target);
        if (count == 0) return;
        MARKS.remove(target.getUUID());
        Vec3 center = target.position();
        hitAll(player, around(player, center, 2.6D), EXPLODE_POWER[count - 1] * SpearMoreSkills.exploded(player, WeaponStates.get(player), target, count), null);
        burst(player, ParticleTypes.EXPLOSION, center.add(0, target.getBbHeight() / 2, 0), 1 + count, 0.5D, 0.0D);
        ring(player, ParticleTypes.END_ROD, center, 2.2D, 0.8D);
        sound(player, center, SoundEvents.GENERIC_EXPLODE, 0.8F, 1.7F - count * 0.2F);
        WeaponStates.State state = WeaponStates.get(player);
        state.marksUntil = 0;
        state.dirty = true;
    }

    // ---------- 右クリック ----------

    public static void right(ServerPlayer player, WeaponStates.State state) {
        long now = now(player);
        // 押しっぱなしだと約4ティックごとに呼ばれるので、押し直したときだけ動く
        boolean held = now - state.lastUse <= 6;
        state.lastUse = now;
        if (held) return;
        if (player.onGround()) {
            if (!state.ready(WeaponKind.SPEAR, 4, now)) return;
            // ハンティングゾーンの間は、続けて跳べる
            if (SpearMoreSkills.zone(player, state)) state.setCooldown(WeaponKind.SPEAR, 4, now + 5);
            else state.holdCooldown(WeaponKind.SPEAR, 4, LEAP_COOLDOWN, now, false);
            escape(player);
        } else if (state.link != null && now < state.linkUntil) {
            dive(player, state);
        } else if (!state.thrown && state.onLand != null) {
            // 普通のジャンプからは投げられない（エスケープリープかグランドパイルで跳んだときだけ）
            state.thrown = true;
            leapShot(player, state);
        }
    }

    public static void tick(ServerPlayer player, WeaponStates.State state, long now) {
        if (player.onGround() || player.isInWater()) state.thrown = false;
        if (state.link != null && (now >= state.linkUntil || !state.link.isAlive())) state.link = null;
    }

    // エスケープリープ：蹴りながら真上に跳ぶ。後ろに動いていれば後ろに跳ぶ
    private static void escape(ServerPlayer player) {
        List<LivingEntity> kicked = front(player, 3.0D, 0.2D);
        hitAll(player, kicked, LEAP_POWER, null);
        if (SpearMoreSkills.zone(player, WeaponStates.get(player))) kicked.forEach(e -> addMark(player, e));
        Vec3 back = forward(player) < -0.03D ? WeaponCombat.flatLook(player).scale(-0.9D) : Vec3.ZERO;
        leap(player, back.add(0, back == Vec3.ZERO ? 0.95D : 0.6D, 0), 0, () -> {
        });
        burst(player, ParticleTypes.CLOUD, player.position(), 12, 0.4D, 0.08D);
        motion(player, Motions.SPEAR_BACK, 8);
        sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.3F);
    }

    // リープショット：空中から槍を投げる
    private static void leapShot(ServerPlayer player, WeaponStates.State state) {
        // 少しの間ふわっと止まって、狙いやすくする
        push(player, new Vec3(0, 0.25D, 0));
        state.noFallUntil = Math.max(state.noFallUntil, now(player) + 60);
        int grade = base(player, 1);
        double wider = grade >= 2 ? THROW_WIDER : 0.0D;
        boolean zone = SpearMoreSkills.zone(player, state);
        int count = SpearMoreSkills.throwCount(player, state);
        state.spearSkill = -1;
        // 何本投げても、同じ敵に当たるのは1回だけ
        Set<Integer> done = new HashSet<>();
        for (int i = 0; i < count; i++) {
            Vec3 look = Vec3.directionFromRotation(player.getXRot(), player.getYRot() + (i - (count - 1) / 2) * 16.0F), from = player.getEyePosition().add(look.scale(0.6D));
            state.shots.add(new WeaponShot(from, look.scale(2.2D), 26.0D).radius(0.7D + wider * 0.5D).particle(zone ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CRIT)
                .display(spear(player, from, look, 1.4F)).onEnd(p -> {
                    // 当たった場所に、少しの間だけ刺さったまま残る
                    Entity stuck = spear(player, p.subtract(look.scale(0.5D)), look, 1.4F);
                    state.fx.add(stuck);
                    lasting(player, 8, () -> {
                        stuck.discard();
                        state.fx.remove(stuck);
                    });
                    List<LivingEntity> targets = around(player, p, 2.4D + wider).stream().filter(e -> done.add(e.getId())).toList();
                    hitAll(player, targets, grade >= 3 ? THROW_POWER_G3 : THROW_POWER, null);
                    if (wider > 0) ring(player, ParticleTypes.CRIT, p, 2.0D + wider, 0.2D);
                    if (!targets.isEmpty()) {
                        state.link = targets.stream().min((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p))).get();
                        state.linkUntil = now(player) + 40;
                    }
                    if (zone && !targets.isEmpty()) SpearMoreSkills.zoneWave(player, p, targets);
                    burst(player, ParticleTypes.EXPLOSION, p, 2, 0.4D, 0.0D);
                    sound(player, p, SoundEvents.TRIDENT_HIT_GROUND, 1.0F, 0.9F);
                }));
        }
        motion(player, Motions.SPEAR_THROW, 9);
        sound(player, SoundEvents.TRIDENT_THROW, 1.0F);
    }

    // もう一度押すと、当てた敵に向かって急降下する
    private static void dive(ServerPlayer player, WeaponStates.State state) {
        Vec3 to = state.link.position().subtract(player.position());
        state.link = null;
        leap(player, to.normalize().scale(Math.min(2.2D, 0.6D + to.length() * 0.2D)), 0, () -> {
            hitAll(player, around(player, player.position(), 2.8D), DIVE_POWER, null);
            ring(player, ParticleTypes.CLOUD, player.position(), 2.4D, 0.2D);
            burst(player, ParticleTypes.EXPLOSION, player.position().add(0, 0.4D, 0), 2, 0.6D, 0.0D);
            motion(player, Motions.SPEAR_SLAM, 12);
            sound(player, SoundEvents.GENERIC_EXPLODE, 1.4F);
        });
        motion(player, Motions.SPEAR_DIVE, 60);
        sound(player, SoundEvents.TRIDENT_RIPTIDE_1, 1.4F);
    }

    // ---------- スキル ----------

    private static List<LivingEntity> front(ServerPlayer player, double range, double angle) {
        return WeaponCombat.targetsInFront(player, range, angle);
    }

    static void thrust(ServerPlayer player, double range, float pitch) {
        Vec3 look = player.getLookAngle(), from = player.getEyePosition().add(0, -0.4D, 0);
        for (double d = 1.0D; d <= range; d += 0.5D) {
            Vec3 p = from.add(look.scale(d));
            player.serverLevel().sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.0);
        }
        // 低い音の突きは、両手で引いてから突く強い一撃
        motion(player, pitch < 1.0F ? Motions.SPEAR_THRUST : Motions.SPEAR_JAB, pitch < 1.0F ? 11 : 3);
        sound(player, SoundEvents.PLAYER_ATTACK_STRONG, pitch);
    }

    private static void rapid(ServerPlayer player) {
        cooldown(player, 0, RAPID_COOLDOWN);
        int hits = at(player, 0, RAPID_HITS);
        double range = at(player, 0, RAPID_RANGE);
        for (int i = 0; i < hits; i++) {
            int n = i;
            later(player, i * 3, () -> {
                List<LivingEntity> targets = front(player, range, 0.6D);
                hitAll(player, targets, power(player, 0, at(player, 0, RAPID_POWER)), "rapid_spear");
                // β：1回目と5回目の突きで、刻印を1つずつ付ける
                if (beta(player, 0) && (n == 0 || n == 4)) targets.forEach(e -> addMark(player, e));
                thrust(player, range - 0.5D, 1.2F + n * 0.08F);
            });
        }
        later(player, hits * 3 + 6, () -> {
            List<LivingEntity> targets = front(player, range + 0.5D, 0.6D);
            push(player, WeaponCombat.flatLook(player).scale(0.5D));
            hitAll(player, targets, power(player, 0, at(player, 0, RAPID_FINISH) * (alpha(player, 0) ? RAPID_MORE_FINISH : 1.0D)), "rapid_spear");
            targets.forEach(e -> explode(player, e));
            if (grade(player, 0) >= 3) targets.forEach(CrowdControl::stagger);
            thrust(player, range + 0.5D, 0.7F);
            sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.7F);
        });
    }

    private static void upper(ServerPlayer player) {
        cooldown(player, 1, UPPER_COOLDOWN);
        for (int i = 0; i < 3; i++) {
            int n = i;
            later(player, i * 9, () -> {
                // 3ティック後の当たる瞬間に、穂先が前を通る
                motion(player, Motions.SPEAR_UPPER, n == 2 ? 13 : 9);
                push(player, WeaponCombat.flatLook(player).scale(n == 2 ? 0.3D : 0.7D));
                later(player, 3, () -> {
                    List<LivingEntity> targets = front(player, 4.0D, 0.3D);
                    double power = power(player, 1, UPPER_POWER[grade(player, 1) - 1][n]);
                    // α：刻印の付いた敵には、最後の一撃が1.4倍
                    boolean marked = n == 2 && alpha(player, 1);
                    hitAll(player, targets.stream().filter(e -> !marked || marks(e) == 0).toList(), power, "upper_dance");
                    if (marked) hitAll(player, targets.stream().filter(e -> marks(e) > 0).toList(), power * UPPER_MARK_POWER, "upper_dance");
                    // β：最後に自分も高く跳ぶ。空中から槍を投げられる
                    if (n == 2 && beta(player, 1)) leap(player, WeaponCombat.flatLook(player).scale(0.15D).add(0, 1.05D, 0), 0, () -> {
                    });
                    for (LivingEntity e : targets) {
                        if (CrowdControl.isBoss(e)) continue;
                        e.setDeltaMovement(0, n == 2 ? at(player, 1, UPPER_LIFT) : 0.25D, 0);
                        e.hurtMarked = true;
                    }
                    Vec3 p = player.position().add(WeaponCombat.flatLook(player).scale(2.0D));
                    for (int k = 0; k < 6; k++) burst(player, ParticleTypes.CRIT, p.add(0, k * 0.5D, 0), 2, 0.2D, 0.05D);
                    burst(player, ParticleTypes.SWEEP_ATTACK, p.add(0, 1.0D + n * 0.3D, 0), 1, 0.0D, 0.0D);
                    sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F + n * 0.2F);
                });
            });
        }
    }

    private static void pile(ServerPlayer player) {
        cooldown(player, 2, at(player, 2, PILE_COOLDOWN));
        leap(player, WeaponCombat.flatLook(player).scale(0.45D).add(0, 0.85D, 0), 10, () -> {
            boolean wide = beta(player, 2);
            double radius = at(player, 2, PILE_RADIUS) + (wide ? PILE_WIDER : 0.0D);
            List<LivingEntity> targets = around(player, player.position(), radius);
            hitAll(player, targets, power(player, 2, PILE_POWER), "grand_pile");
            // α：真ん中の敵にはもう1回当たる
            if (alpha(player, 2)) hitAll(player, around(player, player.position(), PILE_CORE_RADIUS), power(player, 2, PILE_CORE_POWER), null);
            // β：刻印を爆発させず、2つ付ける
            targets.forEach(e -> {
                if (wide) {
                    addMark(player, e);
                    addMark(player, e);
                } else {
                    explode(player, e);
                }
            });
            if (grade(player, 2) >= 4) targets.forEach(CrowdControl::stagger);
            for (int i = 0; i < 8; i++) {
                Vec3 p = player.position().add(Vec3.directionFromRotation(0, i * 45).scale((1.0D + i % 2) * radius / 3.0D));
                for (int k = 0; k < 4; k++) burst(player, ParticleTypes.CRIT, p.add(0, k * 0.5D, 0), 2, 0.1D, 0.02D);
            }
            burst(player, ParticleTypes.EXPLOSION, player.position().add(0, 0.4D, 0), 3, 1.2D, 0.0D);
            motion(player, Motions.SPEAR_SLAM, 14);
            sound(player, SoundEvents.TRIDENT_HIT_GROUND, 0.6F);
            sound(player, SoundEvents.GENERIC_EXPLODE, 1.3F);
        });
        diving(player);
        sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.8F);
    }

    // 跳び上がってから急降下する技の動き。落ち始めるところで、頭から突っ込む形になる
    static void diving(ServerPlayer player) {
        motion(player, Motions.SPEAR_LEAP, 12);
        WeaponStates.State state = WeaponStates.get(player);
        later(player, 9, () -> {
            if (state.onLand != null) motion(player, Motions.SPEAR_DIVE, 60);
        });
    }

    private static void stab(ServerPlayer player) {
        cooldown(player, 3, at(player, 3, STAB_COOLDOWN));
        Vec3 look = player.getLookAngle();
        double power = power(player, 3, at(player, 3, STAB_POWER));
        WeaponStates.get(player).shots.add(new WeaponShot(player.getEyePosition().add(0, -0.3D, 0), look.scale(at(player, 3, STAB_SPEED)), at(player, 3, STAB_RANGE))
                .radius(alpha(player, 3) ? STAB_WIDE : 0.8D).pierce().particle(alpha(player, 3) ? ParticleTypes.SWEEP_ATTACK : ParticleTypes.CLOUD).onHit(e -> {
                    if (hitAll(player, List.of(e), power, "stab_impact") <= 0) return;
                    addMark(player, e);
                    if (beta(player, 3)) addMark(player, e);
                }));
        thrust(player, 3.0D, 0.8F);
        sound(player, SoundEvents.TRIDENT_RIPTIDE_1, 1.6F);
    }
}
