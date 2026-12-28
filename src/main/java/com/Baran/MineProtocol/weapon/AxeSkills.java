package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.Baran.MineProtocol.weapon.SkillTools.*;

// 斧のスキル（サーバー側）。数値の調整はこのファイルの上のほうだけでできる
public class AxeSkills {

    static final double SWING_POWER = 1.0D, FINISH_POWER = 1.5D, SWING_RANGE = 3.2D, SPIN_RANGE = 2.8D;
    private static final int SWING_GAP = 6;
    private static final double TORNADO_POWER = 0.8D, TORNADO_HEAL = 0.1D;
    private static final int TORNADO_COOLDOWN = 80;
    // 配列は {G1, G2, G3, G4} の値
    private static final double STORM_POWER = 0.6D;
    private static final int STORM_COOLDOWN = 160;
    private static final int[] STORM_HITS = {6, 8, 10, 10}, STORM_GAP = {5, 5, 5, 4};
    private static final double SPIRAL_POWER = 0.6D, SPIRAL_HEAL = 0.2D;
    private static final int SPIRAL_COOLDOWN = 300, SPIRAL_GAP = 10;
    private static final int[] SPIRAL_TICKS = {100, 140, 200, 200};
    private static final double[] SPIRAL_RANGE = {3.2D, 3.2D, 3.2D, 4.2D};
    private static final int[] CRY_TICKS = {200, 200, 300, 300}, CRY_COOLDOWN = {500, 400, 400, 400};
    // こちらはためた段階ごとの値。G2で4段階目、G3で5段階目までためられる
    private static final double[] DESPERADO_POWER = {3.0D, 4.0D, 5.5D, 7.0D, 8.5D}, DESPERADO_COST = {0.20D, 0.25D, 0.30D, 0.35D, 0.40D};
    static final int[] CHARGE_LEVELS = {2, 3, 4, 4};
    private static final int[] DESPERADO_COOLDOWN = {280, 280, 280, 220};
    static final int CHARGE_STEP = 15, CHARGE_WAIT = 40;

    public static void press(ServerPlayer player, WeaponStates.State state, int skill) {
        switch (skill) {
            case 0 -> {
                cooldown(player, 0, STORM_COOLDOWN);
                for (int i = 0; i < at(player, 0, STORM_HITS); i++) {
                    int n = i;
                    later(player, i * at(player, 0, STORM_GAP), () -> {
                        // コンボゲージが2倍溜まる
                        state.comboGain = 10.0F;
                        hitAll(player, around(player, player.position(), 3.2D), power(player, 0, STORM_POWER), "storm_rush");
                        state.comboGain = 5.0F;
                        ring(player, ParticleTypes.CRIT, player.position(), 1.6D + n % 6 * 0.25D, 0.6D + n % 3 * 0.4D);
                        // 右、左、右、左…と交互に振る
                        boolean left = n % 2 == 1;
                        for (int a = 0; a < 3; a++) slash(player, (left ? -1 : 1) * (70 - a * 35), 1.8D);
                        swing(player, left);
                        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F + n * 0.08F);
                    });
                }
            }
            case 1 -> {
                cooldown(player, 1, SPIRAL_COOLDOWN);
                // 押している間、最大5秒まわり続ける（続きは tick で行う）
                state.holding = 1;
                state.holdStart = now(player);
                spiral(player);
            }
            case 2 -> {
                cooldown(player, 2, at(player, 2, CRY_COOLDOWN));
                state.warCryUntil = now(player) + at(player, 2, CRY_TICKS);
                state.armorUntil = Math.max(state.armorUntil, state.warCryUntil);
                ring(player, ParticleTypes.ANGRY_VILLAGER, player.position(), 1.2D, 1.4D);
                burst(player, ParticleTypes.FLAME, player.position().add(0, 1, 0), 30, 0.5D, 0.08D);
                sound(player, SoundEvents.RAVAGER_ROAR, 1.3F);
                QuestLogic.onWeapon(player, "war_cry", 1);
                // G4：かかっている悪い効果も消す
                if (immune(player, state)) {
                    player.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(e -> e.getCategory() == MobEffectCategory.HARMFUL)
                            .toList().forEach(player::removeEffect);
                }
            }
            case 3 -> {
                state.holding = 3;
                state.holdStart = now(player);
                sound(player, SoundEvents.ARMOR_EQUIP_NETHERITE, 0.6F);
            }
        }
    }

    public static void release(ServerPlayer player, WeaponStates.State state, int skill) {
        if (skill == 1 && state.holding == 1) state.holding = -1;
        if (skill == 3 && state.holding == 3) desperado(player, state);
    }

    public static void tick(ServerPlayer player, WeaponStates.State state, long now) {
        if (state.holding == 1) {
            long held = now - state.holdStart;
            spin(player, held);
            if (held > 0 && held % SPIRAL_GAP == 0) spiral(player);
            if (held >= at(player, 1, SPIRAL_TICKS)) state.holding = -1;
        }
        if (state.holding == 3) {
            int max = at(player, 3, CHARGE_LEVELS);
            charging(player, now - state.holdStart, max);
            // G4：ためている間は押されない
            if (grade(player, 3) >= 4) state.armorUntil = Math.max(state.armorUntil, now + 5);
            if (now - state.holdStart >= CHARGE_STEP * max + CHARGE_WAIT) desperado(player, state);
        }
        if (now < state.warCryUntil && now % 8 == 0) burst(player, ParticleTypes.FLAME, player.position().add(0, 0.3D, 0), 2, 0.3D, 0.02D);
        // HPが3割以下になるか、20秒当てないと、コンボが消える
        if (state.combo > 0 && (weak(player) || now - state.comboAt > 400)) {
            state.combo = 0;
            state.dirty = true;
        }
    }

    // ウォークライG4の間は、悪い効果を受けない
    public static boolean immune(ServerPlayer player, WeaponStates.State state) {
        return now(player) < state.warCryUntil && SkillGrades.get(player, "war_cry") >= 4;
    }

    public static boolean weak(ServerPlayer player) {
        return player.getHealth() <= player.getMaxHealth() * 0.3F;
    }

    // コンボによる、与えるダメージと受けるダメージの倍率（最大1.3倍）
    public static float comboMult(ServerPlayer player, WeaponStates.State state) {
        return weak(player) ? 1.0F : 1.0F + 0.3F * state.combo / 100.0F;
    }

    public static void addCombo(WeaponStates.State state, long now) {
        state.combo = Math.min(100.0F, state.combo + state.comboGain);
        state.comboAt = now;
        state.dirty = true;
    }

    // 右クリック：アクストルネード
    public static void right(ServerPlayer player, WeaponStates.State state) {
        if (!startRight(player, TORNADO_COOLDOWN)) return;
        state.armorUntil = Math.max(state.armorUntil, now(player) + 15);
        for (int i = 0; i < 3; i++) {
            int n = i;
            later(player, i * 5, () -> {
                player.heal((float) (hitAll(player, around(player, player.position(), 3.0D), TORNADO_POWER, null) * TORNADO_HEAL));
                ring(player, ParticleTypes.SWEEP_ATTACK, player.position(), 1.4D, 0.9D);
                swing(player);
                sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F + n * 0.15F);
            });
        }
    }

    // 左クリックの1段分。target 以外の敵にもまとめて当て、target に掛ける倍率を返す（空振りなら target は null）
    static float normal(ServerPlayer player, WeaponStates.State state, Entity target, int step) {
        state.chain = (step + 1) % 4;
        // 左右に動きながらの2段目は、まわり全部を斬る
        boolean spin = step == 1 && sideways(player) > 0.06D;
        double power = step == 3 ? FINISH_POWER : SWING_POWER;
        List<LivingEntity> targets = spin ? around(player, player.position(), SPIN_RANGE) : WeaponCombat.targetsInFront(player, SWING_RANGE, 0.2D);
        hitAll(player, targets.stream().filter(e -> e != target).toList(), power, null);
        if (spin) {
            ring(player, ParticleTypes.SWEEP_ATTACK, player.position(), 1.5D, 1.0D);
            sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F);
        } else {
            for (int a = -1; a <= 1; a++) slash(player, a * 40, 1.8D);
        }
        // 4段目は、両方の斧を続けて振る
        if (step == 3) later(player, 3, () -> swing(player));
        return (float) power;
    }

    // 照準が敵に合っていなくても、正面にいれば当たる
    static void airSwing(ServerPlayer player, WeaponStates.State state) {
        if (now(player) - state.chainAt < SWING_GAP || WeaponCombat.targetsInFront(player, SWING_RANGE, 0.2D).isEmpty()) return;
        normal(player, state, null, WeaponSkills.nextStep(player, state));
    }

    private static void spiral(ServerPlayer player) {
        player.heal((float) (hitAll(player, around(player, player.position(), at(player, 1, SPIRAL_RANGE)), power(player, 1, SPIRAL_POWER), "drain_spiral") * SPIRAL_HEAL));
        ring(player, ParticleTypes.CRIMSON_SPORE, player.position(), at(player, 1, SPIRAL_RANGE) - 0.6D, 1.0D);
        burst(player, ParticleTypes.HEART, player.position().add(0, 1.6D, 0), 2, 0.4D, 0.0D);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F);
    }

    // まわっている間の見た目。両手の斧の軌跡が、反対側どうしで回る
    private static void spin(ServerPlayer player, long held) {
        for (int side = 0; side < 2; side++) {
            Vec3 p = player.position().add(Vec3.directionFromRotation(0, held * 45 + side * 180).scale(2.0D)).add(0, 0.9D, 0);
            player.serverLevel().sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            burst(player, ParticleTypes.DAMAGE_INDICATOR, p, 1, 0.1D, 0.02D);
        }
        if (held % 4 == 0) swing(player);
    }

    private static void desperado(ServerPlayer player, WeaponStates.State state) {
        int level = chargeLevel(now(player) - state.holdStart, at(player, 3, CHARGE_LEVELS));
        state.holding = -1;
        cooldown(player, 3, at(player, 3, DESPERADO_COOLDOWN));
        // 最大HPの一部を使う。これで倒れることはない
        player.setHealth(Math.max(1.0F, player.getHealth() - (float) (player.getMaxHealth() * DESPERADO_COST[level])));
        burst(player, ParticleTypes.DAMAGE_INDICATOR, player.position().add(0, 1, 0), 6, 0.4D, 0.1D);
        double power = power(player, 3, DESPERADO_POWER[level]);
        leap(player, WeaponCombat.flatLook(player).scale(0.8D).add(0, 0.62D, 0), 12, () -> {
            Vec3 center = player.position().add(WeaponCombat.flatLook(player).scale(1.2D));
            hitAll(player, around(player, center, 3.0D + level * 0.4D), power, "desperado");
            burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.4D, 0), 3 + level * 2, 1.0D, 0.0D);
            ring(player, ParticleTypes.LAVA, center, 2.0D, 0.2D);
            swing(player);
            later(player, 3, () -> swing(player));
            sound(player, SoundEvents.GENERIC_EXPLODE, 1.1F - level * 0.12F);
        });
        sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.6F);
    }

    // ため攻撃の段階（0〜max）。段階が上がるたびに、音が鳴る
    static int chargeLevel(long held, int max) {
        return (int) Math.min(max, held / CHARGE_STEP);
    }

    static void charging(ServerPlayer player, long held, int max) {
        if (held > 0 && held <= CHARGE_STEP * max && held % CHARGE_STEP == 0) {
            sound(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F + 0.3F * held / CHARGE_STEP);
            ring(player, ParticleTypes.ENCHANTED_HIT, player.position(), 0.8D, 1.0D);
        }
        if (held % 3 == 0) burst(player, ParticleTypes.ENCHANTED_HIT, player.position().add(0, 1, 0), 1 + chargeLevel(held, max) * 2, 0.4D, 0.0D);
    }

    private static void slash(ServerPlayer player, int angle, double radius) {
        Vec3 p = player.position().add(Vec3.directionFromRotation(0, player.getYRot() + angle).scale(radius)).add(0, 1.0D, 0);
        player.serverLevel().sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
    }
}
