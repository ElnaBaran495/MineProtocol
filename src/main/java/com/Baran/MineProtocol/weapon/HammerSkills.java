package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.Baran.MineProtocol.weapon.SkillTools.*;

// ハンマーのスキル（サーバー側）。数値の調整はこのファイルの上のほうだけでできる
public class HammerSkills {

    // 通常攻撃は約1.25秒に1回（間隔は WeaponKind の speed）。範囲攻撃で、範囲の中の敵すべてに同じ威力で当たる
    static final double[] SWING_POWER = {1.1D, 1.3D, 1.5D};   // 右から左、左から右、上から叩きつけ
    private static final double SWING_RADIUS = 2.8D, SWING_REACH = 2.2D;
    // 振る動きの長さと、振り下ろして地面に響くまでの時間
    public static final int SWING_TICKS = 12;
    private static final int IMPACT_TICKS = 3;
    // ベーススキルの強化。左クリックの2発目は、G2で範囲アップ、G3で打ち上げ。右クリックは最後の一撃が強くなり、G3で引き寄せも強くなる
    private static final double SWING_WIDER = 1.0D, SWING_LIFT = 0.6D;
    private static final double[] ROUND_LAST = {0.25D, 0.75D, 1.0D}, ROUND_PULL = {1.3D, 1.3D, 1.9D};
    private static final double ROUND_POWER = 0.25D;
    private static final int ROUND_HITS = 6;
    private static final int TAP_TICKS = 7, RELOAD_TICKS = 30, QUICK_TICKS = 14;
    static final int QUICK_CARTRIDGE = 12;
    // 配列は {G1, G2, G3, G4} の値
    private static final double[] FALL_POWER = {4.0D, 4.8D, 4.8D, 4.8D}, FALL_RADIUS = {4.0D, 4.8D, 4.8D, 4.8D};
    private static final int[] FALL_COOLDOWN = {340, 340, 340, 260};
    private static final int[] ROCK_TICKS = {420, 600, 600, 600}, ROCK_COOLDOWN = {900, 900, 900, 720};
    private static final double[] ROCK_LIMIT = {0.5D, 0.5D, 0.8D, 0.8D};
    private static final double[] VORTEX_RADIUS = {3.6D, 4.4D, 5.2D, 5.2D};   // G4は使う弾が2になる（WeaponKind の cost）
    private static final double VORTEX_POWER = 0.4D;
    private static final int VORTEX_TICKS = 100, VORTEX_COOLDOWN = 200;
    private static final double GRAVITY_POWER = 1.2D;
    private static final double[] SMASH_POWER = {3.0D, 3.8D, 3.8D, 3.8D}, GRAVITY_RANGE = {16.0D, 16.0D, 24.0D, 24.0D};
    private static final int[] GRAVITY_COOLDOWN = {400, 400, 400, 300};
    private static final int GRAVITY_STUN = 60;
    // α・β
    private static final double FALL_WIDER = 1.6D, FALL_HELD_POWER = 1.5D, ROCK_MORE_LIMIT = 0.4D, ROCK_BETA_COOLDOWN = 0.75D, VORTEX_MORE_POWER = 1.4D;
    private static final int VORTEX_LONG_TICKS = 140, GRAVITY_EXPOSE = 200, TOUGH_TICKS = 160;
    public static final float TOUGH_GUARD = 0.7F;    // グラビティドライブβのあと、受けるダメージの倍率

    public static void press(ServerPlayer player, WeaponStates.State state, int skill) {
        player.stopUsingItem();
        switch (skill) {
            case 0 -> strikeFall(player);
            case 1 -> {
                cooldown(player, 1, (int) (at(player, 1, ROCK_COOLDOWN) * (beta(player, 1) ? ROCK_BETA_COOLDOWN : 1.0D)));
                state.rockUntil = now(player) + at(player, 1, ROCK_TICKS);
                state.rockLeft = (float) (player.getMaxHealth() * (at(player, 1, ROCK_LIMIT) + (alpha(player, 1) ? ROCK_MORE_LIMIT : 0.0D)));
                state.armorUntil = Math.max(state.armorUntil, state.rockUntil);
                ring(player, ParticleTypes.CRIT, player.position(), 1.0D, 1.0D);
                burst(player, ParticleTypes.CLOUD, player.position().add(0, 0.5D, 0), 20, 0.6D, 0.05D);
                sound(player, SoundEvents.ANVIL_LAND, 0.7F);
            }
            case 2 -> {
                cooldown(player, 2, VORTEX_COOLDOWN);
                state.holding = 2;
                state.holdStart = now(player);
            }
            case 3 -> gravity(player, state);
        }
    }

    public static void release(ServerPlayer player, WeaponStates.State state, int skill) {
        if (skill == 2 && state.holding == 2) state.holding = -1;
    }

    public static void tick(ServerPlayer player, WeaponStates.State state, long now) {
        if (state.holding == 2) vortex(player, state, now - state.holdStart);
        if (state.rockUntil != 0) {
            if (now >= state.rockUntil) endRock(player, state);
            else if (now % 10 == 0) ring(player, ParticleTypes.CRIT, player.position(), 0.8D, 1.0D);
        }
        if (state.link != null && (now >= state.linkUntil || !state.link.isAlive())) state.link = null;
    }

    // 次に振れる時刻を決める。まだ振れないときは false。通信の遅れの分だけ、少し短くする
    static boolean startSwing(ServerPlayer player, WeaponStates.State state) {
        if (now(player) < state.swingReady) return false;
        state.swingReady = now(player) + (int) player.getCurrentItemAttackStrengthDelay() - 5;
        return true;
    }

    // 照準が敵に合っていなくても、目の前を横に振り回して、範囲の中の敵に当たる
    static void airSwing(ServerPlayer player, WeaponStates.State state) {
        if (state.holding != -1 || state.onLand != null || !startSwing(player, state)) return;
        int step = WeaponSkills.nextStep(player, state);
        state.chain = (step + 1) % SWING_POWER.length;
        later(player, IMPACT_TICKS, () -> impact(player, null, player.position().add(WeaponCombat.flatLook(player).scale(SWING_REACH)), step));
    }

    // 左クリックで当てたとき。まわりの敵にも同じ威力で当たる
    static void smashAround(ServerPlayer player, Entity target, int step) {
        Vec3 center = target.position();
        later(player, IMPACT_TICKS, () -> impact(player, target, center, step));
    }

    private static void impact(ServerPlayer player, Entity target, Vec3 center, int step) {
        int grade = base(player, 0);
        boolean last = step == SWING_POWER.length - 1;
        double radius = SWING_RADIUS + (last && grade >= 2 ? SWING_WIDER : 0.0D);
        List<LivingEntity> targets = around(player, center, radius);
        if (last && grade >= 3) for (LivingEntity e : targets) {
            if (CrowdControl.isBoss(e)) continue;
            // 当てたときの押す力が消えてから打ち上げる
            later(player, 1, () -> {
                e.setDeltaMovement(0, SWING_LIFT, 0);
                e.hurtMarked = true;
            });
        }
        hitAll(player, targets.stream().filter(e -> e != target).toList(), SWING_POWER[step], null);
        if (last) {
            // 叩きつけ：当たった場所の地面が砕ける
            Vec3 floor = clip(player, center.add(0, 1.0D, 0), center.add(0, -3.0D, 0));
            burst(player, new BlockParticleOption(ParticleTypes.BLOCK, player.level().getBlockState(BlockPos.containing(floor.add(0, -0.2D, 0)))), floor.add(0, 0.2D, 0), 40, radius * 0.4D, 0.15D);
            burst(player, ParticleTypes.EXPLOSION, floor.add(0, 0.3D, 0), 2, 0.6D, 0.0D);
            ring(player, ParticleTypes.CLOUD, floor, radius - 0.3D, 0.2D);
            sound(player, center, SoundEvents.GENERIC_EXPLODE, 0.5F, 1.3F);
        }
        // 横になぎ払う跡。1発目は右から左、2発目は左から右
        else for (int i = 0; i < 5; i++) {
            Vec3 p = player.position().add(Vec3.directionFromRotation(0, player.getYRot() + (step == 0 ? 60 - i * 30 : i * 30 - 60)).scale(2.0D)).add(0, 1.0D + step * i * 0.12D, 0);
            later(player, i / 2, () -> burst(player, ParticleTypes.SWEEP_ATTACK, p, 1, 0.0D, 0.0D));
        }
        if (!last) ring(player, ParticleTypes.CLOUD, center, radius - 0.6D + step * 0.4D, 0.8D);
        sound(player, center, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, step == 0 ? 0.7F : 0.55F);
        if (!targets.isEmpty()) {
            burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.9D, 0), 1 + step, 0.4D, 0.0D);
            sound(player, center, SoundEvents.ANVIL_LAND, 0.5F, step == 0 ? 0.8F : 0.6F);
        }
    }

    // ---------- 右クリック：短く押すとラウンドショット、長く押すとリロード ----------

    public static void using(ServerPlayer player, WeaponStates.State state, int used) {
        if (used == 1) state.reloaded = false;
        if (state.reloaded || state.cartridge >= WeaponStates.MAX_CARTRIDGE) return;
        boolean quick = state.cartridge == 0;
        if (used == TAP_TICKS) sound(player, SoundEvents.CROSSBOW_LOADING_MIDDLE, 0.8F);
        if (used < (quick ? QUICK_TICKS : RELOAD_TICKS)) return;
        state.cartridge = quick ? QUICK_CARTRIDGE : WeaponStates.MAX_CARTRIDGE;
        // キュアカートリッジαは、リロードでも1発多く入る
        if (now(player) < state.cureUntil && SkillGrades.branch(player, "cure_cartridge") == 1) state.cartridge++;
        HammerMoreSkills.ended(state);
        state.reloaded = true;
        state.dirty = true;
        sound(player, SoundEvents.CROSSBOW_LOADING_END, quick ? 1.3F : 1.0F);
        burst(player, quick ? ParticleTypes.WAX_ON : ParticleTypes.CRIT, player.position().add(0, 1.2D, 0), 12, 0.4D, 0.1D);
    }

    public static void released(ServerPlayer player, WeaponStates.State state, int used) {
        if (state.reloaded || used >= TAP_TICKS) return;
        // 前の玉が消えるまで、次は撃てない
        if (state.ballOut) {
            player.playNotifySound(SoundEvents.DISPENSER_FAIL, player.getSoundSource(), 0.6F, 1.2F);
            return;
        }
        if (!spend(player, state, 4, 1)) return;
        state.ballOut = true;
        roundShot(player, state);
    }

    // カートリッジを使う。足りなければ何もしない
    // skill は使うスキルの番号（右クリックは4）
    public static boolean spend(ServerPlayer player, WeaponStates.State state, int skill, int count) {
        if (count == 0) return true;
        if (state.cartridge < count) {
            player.displayClientMessage(Component.translatable("weapon.mineprotocol.no_cartridge"), true);
            player.playNotifySound(SoundEvents.DISPENSER_FAIL, player.getSoundSource(), 0.8F, 1.2F);
            return false;
        }
        state.cartridge -= count;
        state.dirty = true;
        HammerMoreSkills.spent(player, state, skill, count);
        return true;
    }

    static WeaponShot ball(ServerPlayer player, double speed, double range) {
        Vec3 look = player.getLookAngle(), from = player.getEyePosition().add(0, -0.3D, 0).add(look.scale(0.8D));
        shoot(player);
        sound(player, SoundEvents.PISTON_EXTEND, 1.4F);
        return new WeaponShot(from, look.scale(speed), range).radius(0.6D).particle(ParticleTypes.SMOKE)
                .display(head(player, from, 1.6F));
    }

    // 飛んでいく玉は、持っているハンマーの頭。どれかが飛んでいる間、手元のハンマーは頭がなくなる
    public static final String BALL = "HammerBall";

    private static Entity head(ServerPlayer player, Vec3 pos, float size) {
        ItemStack stack = gear(player).copyWithCount(1);
        stack.getOrCreateTag().putBoolean(BALL, true);
        Entity ball = display(player, stack, pos, size, size, player.getYRot());
        WeaponStates.get(player).balls.add(ball);
        return ball;
    }

    // 玉が飛び出したときと、戻ったとき
    static void balls(ServerPlayer player, WeaponStates.State state) {
        state.balls.removeIf(Entity::isRemoved);
        boolean out = !state.balls.isEmpty();
        if (out == state.headOut) return;
        state.headOut = out;
        headOut(player, out);
        if (!out && WeaponSkills.held(player) == WeaponKind.HAMMER) sound(player, player.position(), SoundEvents.CHAIN_PLACE, 0.7F, 0.8F);
    }

    // 玉が当たった場所で6回ぶつかり、最後に敵を引き寄せる
    private static void roundShot(ServerPlayer player, WeaponStates.State state) {
        WeaponStates.get(player).shots.add(ball(player, 1.2D, 12.0D).onEnd(p -> {
            var ball = head(player, p, 2.0F);
            WeaponStates.get(player).fx.add(ball);
            for (int i = 0; i < ROUND_HITS; i++) {
                int n = i;
                lasting(player, i * 3, () -> {
                    int grade = base(player, 1);
                    boolean last = n == ROUND_HITS - 1;
                    List<LivingEntity> targets = around(player, p, last && grade >= 3 ? 3.0D : 1.8D);
                    hitAll(player, targets, (last ? ROUND_LAST[grade - 1] : ROUND_POWER) * state.boost(WeaponKind.HAMMER)[4], null);
                    if (last && grade >= 2) burst(player, ParticleTypes.EXPLOSION, p, grade - 1, 0.3D, 0.0D);
                    burst(player, ParticleTypes.CRIT, p, 8, 0.5D, 0.2D);
                    sound(player, p, SoundEvents.ANVIL_PLACE, 0.35F, 1.6F);
                    if (!last) return;
                    targets.forEach(e -> pull(e, player.position(), ROUND_PULL[grade - 1]));
                    ball.discard();
                    state.ballOut = false;
                });
            }
        }));
    }

    // ---------- スキル ----------

    private static void strikeFall(ServerPlayer player) {
        cooldown(player, 0, at(player, 0, FALL_COOLDOWN));
        double power = power(player, 0, at(player, 0, FALL_POWER)), radius = at(player, 0, FALL_RADIUS) + (alpha(player, 0) ? FALL_WIDER : 0.0D);
        leap(player, WeaponCombat.flatLook(player).scale(0.35D).add(0, 1.15D, 0), 14, () -> {
            List<LivingEntity> targets = around(player, player.position(), radius);
            // β：止まっている敵や、遅くなっている敵には1.5倍
            boolean chase = beta(player, 0);
            hitAll(player, targets.stream().filter(e -> !chase || !slowed(e)).toList(), power, "strike_fall");
            if (chase) hitAll(player, targets.stream().filter(HammerSkills::slowed).toList(), power * FALL_HELD_POWER, "strike_fall");
            if (grade(player, 0) >= 3) targets.forEach(CrowdControl::stagger);
            burst(player, ParticleTypes.EXPLOSION, player.position().add(0, 0.4D, 0), 6, 1.6D, 0.0D);
            ring(player, ParticleTypes.CLOUD, player.position(), radius - 0.4D, 0.2D);
            hammerLand(player);
            sound(player, SoundEvents.GENERIC_EXPLODE, 0.8F);
            sound(player, SoundEvents.ANVIL_LAND, 0.6F);
        });
        hammerLeap(player, 14);
        burst(player, ParticleTypes.CLOUD, player.position(), 15, 0.5D, 0.1D);
        sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.5F);
    }

    static boolean slowed(LivingEntity target) {
        return CrowdControl.isHeld(target) || target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
    }

    // ロックボディ：防ぐぶんを使い切るまで、ダメージを0にする。返り値は防いだか
    public static boolean rockBlock(ServerPlayer player, WeaponStates.State state, float amount) {
        if (now(player) >= state.rockUntil) return false;
        state.rockLeft -= amount;
        burst(player, ParticleTypes.CRIT, player.position().add(0, 1, 0), 10, 0.4D, 0.2D);
        sound(player, SoundEvents.STONE_HIT, 0.7F);
        QuestLogic.onWeapon(player, "rock_body", 1);
        if (state.rockLeft <= 0) endRock(player, state);
        return true;
    }

    private static void endRock(ServerPlayer player, WeaponStates.State state) {
        state.rockUntil = 0;
        state.armorUntil = 0;
        burst(player, ParticleTypes.CLOUD, player.position().add(0, 1, 0), 15, 0.5D, 0.05D);
        sound(player, SoundEvents.STONE_BREAK, 0.6F);
    }

    private static void vortex(ServerPlayer player, WeaponStates.State state, long held) {
        boolean light = alpha(player, 2), rough = beta(player, 2);
        if (held >= (light ? VORTEX_LONG_TICKS : VORTEX_TICKS)) {
            state.holding = -1;
            return;
        }
        if (held % 4 == 0) player.addEffect(new MobEffectInstance(light ? MobEffects.MOVEMENT_SPEED : MobEffects.MOVEMENT_SLOWDOWN, 8, 0, false, false));
        Vec3 p = player.position().add(spinSide(player, held * 40).scale(at(player, 2, VORTEX_RADIUS) - 1.2D)).add(0, 0.9D, 0);
        burst(player, ParticleTypes.CLOUD, p, 3, 0.2D, 0.02D);
        burst(player, ParticleTypes.SWEEP_ATTACK, p, 1, 0.0D, 0.0D);
        keepSpin(player, held, 40.0F);
        if (held % 5 == 0) sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F);
        if (held % 10 != 0) return;
        List<LivingEntity> targets = around(player, player.position(), at(player, 2, VORTEX_RADIUS));
        hitAll(player, targets, power(player, 2, VORTEX_POWER * (rough ? VORTEX_MORE_POWER : 1.0D)), "dust_vortex");
        // β：強くなるかわりに、当たった敵の狙いが自分に向く
        if (rough) targets.forEach(e -> {
            if (e instanceof Mob mob) mob.setTarget(player);
        });
        targets.forEach(e -> pull(e, player.position(), 0.5D));
    }

    // 玉を当てた敵を引き寄せてスタンさせる。もう一度押すと叩きつける
    private static void gravity(ServerPlayer player, WeaponStates.State state) {
        cooldown(player, 3, at(player, 3, GRAVITY_COOLDOWN));
        state.shots.add(ball(player, 1.6D, at(player, 3, GRAVITY_RANGE)).onHit(e -> {
            hitAll(player, List.of(e), power(player, 3, GRAVITY_POWER), "gravity_drive");
            if (alpha(player, 3)) WeaponCombat.expose(e, GRAVITY_EXPOSE);
            state.link = e;
            state.linkUntil = now(player) + GRAVITY_STUN + 10;
            // スタン中は動かせないので、引き寄せ終わってからスタンさせる
            for (int i = 0; i < 6; i++) later(player, i, () -> pull(e, player.position().add(WeaponCombat.flatLook(player).scale(1.6D)), 1.4D));
            later(player, 7, () -> CrowdControl.apply(e, CrowdControl.Type.STUN, GRAVITY_STUN));
            sound(player, e.position(), SoundEvents.CHAIN_PLACE, 1.2F, 0.7F);
        }));
    }

    // グラビティドライブの2回目。クールタイム中でも出せる
    public static boolean smash(ServerPlayer player, WeaponStates.State state) {
        if (state.link == null) return false;
        LivingEntity target = state.link;
        state.link = null;
        Vec3 center = target.distanceToSqr(player) < 25.0D ? target.position() : player.position().add(WeaponCombat.flatLook(player).scale(1.6D));
        List<LivingEntity> targets = around(player, center, 2.8D);
        hitAll(player, targets, power(player, 3, at(player, 3, SMASH_POWER)), "gravity_drive");
        if (beta(player, 3) && !targets.isEmpty()) {
            state.toughUntil = now(player) + TOUGH_TICKS;
            ring(player, ParticleTypes.WAX_ON, player.position(), 1.2D, 1.0D);
        }
        burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.5D, 0), 4, 0.8D, 0.0D);
        ring(player, ParticleTypes.CLOUD, center, 2.4D, 0.2D);
        slam(player);
        sound(player, center, SoundEvents.ANVIL_LAND, 1.0F, 0.5F);
        sound(player, center, SoundEvents.GENERIC_EXPLODE, 0.8F, 1.2F);
        return true;
    }
}
