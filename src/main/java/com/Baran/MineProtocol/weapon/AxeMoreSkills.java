package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

import static com.Baran.MineProtocol.weapon.SkillTools.*;

// 斧の追加スキル（サーバー側）。数値の調整はこのファイルの上のほうだけでできる
public class AxeMoreSkills {

    // スキルの番号（WeaponKind の extras の順番）。CRY は最初から使えるウォークライ
    private static final int CRY = 2, FALL = 6, CROSS = 7, BRUTAL = 8, BURNING = 9, RIPPER = 10, CRIMSON = 11, BLOOD = 12, LAVA = 13, IGNITION = 14;

    // 配列は {G1, G2, G3, G4} の値
    private static final int FALL_COOLDOWN = 120;
    private static final double[] FALL_POWER = {1.4D, 1.4D, 1.4D, 1.6D}, FALL_RADIUS = {2.8D, 3.8D, 3.8D, 3.8D};

    private static final int CROSS_COOLDOWN = 360, CROSS_STEP = 10;
    private static final double[] CROSS_POWER = {1.8D, 1.8D, 2.0D, 2.0D}, CROSS_HEAL = {0.15D, 0.2D, 0.2D, 0.2D};
    private static final double CROSS_CHARGED = 2.4D, CROSS_CHARGED_HEAL = 0.25D;

    private static final int BRUTAL_COOLDOWN = 200, BRUTAL_STEP = 12, BRUTAL_SLOW_STEP = 20;
    private static final double[] BRUTAL_POWER = {1.6D, 1.8D, 1.8D, 1.8D}, BRUTAL_CHARGED = {1.6D, 1.8D, 2.4D, 2.8D};
    private static final double BRUTAL_MORE = 1.3D;

    private static final int BURNING_COOLDOWN = 300, BURNING_GAP = 5;
    private static final int[] BURNING_HITS = {2, 4, 6, 6};
    private static final double[] BURNING_POWER = {0.4D, 0.4D, 0.6D, 0.6D, 1.0D, 1.0D};   // 何発目か
    private static final int BURN_TICKS = 300, BURN_LONG = 400, BURN_SHORT = 200, BURN_MAX = 3;
    private static final float BURN_RATE = 0.05F, BURN_STRONG = 0.08F;

    private static final int[] RIPPER_COOLDOWN = {240, 200, 200, 200};
    private static final int RIPPER_FAST_COOLDOWN = 120;
    private static final double RIPPER_POWER = 1.5D;
    private static final double[] RIPPER_HEAL = {0.3D, 0.3D, 0.4D, 0.4D}, RIPPER_RANGE = {14.0D, 14.0D, 14.0D, 22.0D};

    private static final int CRIMSON_COOLDOWN = 200;
    private static final int[] CRIMSON_HITS = {4, 6, 6, 6}, CRIMSON_LEVELS = {0, 0, 1, 2}, CRIMSON_STEP = {10, 10, 10, 6};
    private static final double[] CRIMSON_POWER = {0.5D, 0.65D, 0.75D}, CRIMSON_RADIUS = {2.8D, 3.6D, 4.6D};   // ためた段階ごと

    private static final int[] BLOOD_COOLDOWN = {700, 600, 600, 600}, BLOOD_TICKS = {400, 400, 500, 500};
    private static final float BLOOD_HEAL = 0.1F, BLOOD_MORE = 0.16F, BLOOD_FULL = 1.1F;

    private static final int LAVA_COOLDOWN = 280, LAVA_WINDOW = 30, LAVA_GAP = 20, LAVA_FAST_GAP = 14;
    private static final int[] LAVA_TICKS = {100, 160, 160, 160};
    private static final double[] LAVA_POWER = {1.2D, 1.3D, 1.5D}, LAVA_RADIUS = {3.2D, 3.2D, 4.2D, 4.2D};
    private static final double LAVA_AREA = 0.2D, LAVA_AREA_MORE = 0.3D;

    private static final int IGNITE_COOLDOWN = 500, IGNITE_TICKS = 300;
    private static final int[] IGNITE_COST = {40, 30, 30, 30};
    private static final int IGNITE_CHEAP = 15;
    private static final double[] IGNITE_POWER = {1.2D, 1.2D, 1.3D, 1.3D};

    static void press(ServerPlayer player, WeaponStates.State state, int skill) {
        long now = now(player);
        switch (skill) {
            case FALL -> fall(player, state, now);
            case CROSS, BRUTAL, CRIMSON -> {
                state.holding = skill;
                state.holdStart = now;
                // まだためられない段階なら、すぐに出す
                if (levels(player, skill) == 0) release(player, state, skill);
            }
            case BURNING -> burning(player, state, now);
            case RIPPER -> ripper(player, state);
            case BLOOD -> {
                cooldown(player, BLOOD, at(player, BLOOD, BLOOD_COOLDOWN));
                state.bloodUntil = now + at(player, BLOOD, BLOOD_TICKS);
                if (grade(player, BLOOD) >= 4) player.heal(player.getMaxHealth() * 0.1F);
                for (int i = 0; i < 3; i++) ring(player, ParticleTypes.CRIMSON_SPORE, player.position(), 1.0D, 0.3D + i * 0.7D);
                burst(player, ParticleTypes.DAMAGE_INDICATOR, player.position().add(0, 1.2D, 0), 10, 0.4D, 0.1D);
                swing(player);
                sound(player, SoundEvents.WITHER_AMBIENT, 1.6F);
                QuestLogic.onWeapon(player, "blood_axe", 1);
            }
            case LAVA -> {
                cooldown(player, LAVA, LAVA_COOLDOWN);
                state.lavaStep = 0;
                lavaLeap(player, state, WeaponCombat.flatLook(player).scale(0.6D).add(0, 0.75D, 0));
            }
            case IGNITION -> {
                cooldown(player, IGNITION, IGNITE_COOLDOWN);
                state.igniteUntil = now + IGNITE_TICKS;
                for (int i = 0; i < 3; i++) ring(player, ParticleTypes.FLAME, player.position(), 0.9D, 0.2D + i * 0.7D);
                burst(player, ParticleTypes.LAVA, player.position().add(0, 1, 0), 8, 0.4D, 0.0D);
                swing(player);
                sound(player, SoundEvents.FIRECHARGE_USE, 0.7F);
                sound(player, SoundEvents.BLAZE_SHOOT, 0.8F);
                QuestLogic.onWeapon(player, "ignition", 1);
            }
        }
    }

    // ---------- ためるスキル ----------

    // ためられる段階の数（0 なら、ためずにすぐ出る）
    private static int levels(ServerPlayer player, int skill) {
        int grade = grade(player, skill);
        return switch (skill) {
            case CROSS -> grade >= 4 ? 1 : 0;
            case BRUTAL -> grade >= 3 ? 1 : 0;
            default -> at(player, skill, CRIMSON_LEVELS);
        };
    }

    private static int step(ServerPlayer player, int skill) {
        return switch (skill) {
            case CROSS -> CROSS_STEP;
            case BRUTAL -> alpha(player, BRUTAL) ? BRUTAL_SLOW_STEP : BRUTAL_STEP;
            default -> at(player, skill, CRIMSON_STEP);
        };
    }

    static void release(ServerPlayer player, WeaponStates.State state, int skill) {
        if (skill < WeaponKind.EXTRA || state.holding != skill) return;
        int level = AxeSkills.chargeLevel(now(player) - state.holdStart, levels(player, skill), step(player, skill));
        state.holding = -1;
        switch (skill) {
            case CROSS -> cross(player, level);
            case BRUTAL -> brutal(player, level);
            case CRIMSON -> crimson(player, state, level);
        }
    }

    static void tick(ServerPlayer player, WeaponStates.State state, long now) {
        int skill = state.holding;
        if (skill >= WeaponKind.EXTRA) {
            int max = levels(player, skill), step = step(player, skill);
            long held = now - state.holdStart;
            AxeSkills.charging(player, held, max, step);
            // ブルータルブロウβ：ためている間は押されず、受けるダメージも減る
            if (skill == BRUTAL && beta(player, BRUTAL)) {
                state.armorUntil = Math.max(state.armorUntil, now + 3);
                if (now >= state.softUntil) state.softRate = 0.9F;
                state.softUntil = Math.max(state.softUntil, now + 3);
            }
            if (held >= step * max + AxeSkills.CHARGE_WAIT) release(player, state, skill);
        }
        if (now < state.bloodUntil && now % 8 == 0) burst(player, ParticleTypes.CRIMSON_SPORE, player.position().add(0, 1, 0), 4, 0.4D, 0.0D);
        if (now < state.igniteUntil && now % 5 == 0) burst(player, ParticleTypes.FLAME, player.position().add(0, 0.2D, 0), 3, 0.3D, 0.03D);
    }

    // クロスブラッド：斧を交差させて斬り、与えたダメージの一部を回復
    private static void cross(ServerPlayer player, int level) {
        cooldown(player, CROSS, CROSS_COOLDOWN);
        boolean wide = beta(player, CROSS);
        double range = wide ? 5.0D : 3.6D;
        push(player, WeaponCombat.flatLook(player).scale(0.5D));
        List<LivingEntity> targets = WeaponCombat.targetsInFront(player, range, wide ? 0.0D : 0.4D);
        double power = level > 0 ? CROSS_CHARGED : at(player, CROSS, CROSS_POWER), heal = level > 0 ? CROSS_CHARGED_HEAL : at(player, CROSS, CROSS_HEAL);
        player.heal((float) (hitAll(player, targets, power(player, CROSS, power), "cross_blood") * heal));
        if (alpha(player, CROSS)) targets.forEach(e -> CrowdControl.apply(e, CrowdControl.Type.STUN, 30));
        else if (grade(player, CROSS) >= 3) targets.forEach(CrowdControl::stagger);
        // 目の前に「×」を描く
        Vec3 look = WeaponCombat.flatLook(player), side = new Vec3(-look.z, 0, look.x), center = player.position().add(look.scale(range * 0.55D)).add(0, 1.1D, 0);
        for (double t = -1.0D; t <= 1.0D; t += 0.1D) {
            for (int s = -1; s <= 1; s += 2) burst(player, t * s > 0 ? ParticleTypes.DAMAGE_INDICATOR : ParticleTypes.CRIT, center.add(side.scale(t * s * range * 0.4D)).add(0, t * 1.1D, 0), 1, 0.0D, 0.0D);
        }
        if (!targets.isEmpty()) burst(player, ParticleTypes.HEART, player.position().add(0, 1.8D, 0), 3, 0.3D, 0.0D);
        swingBoth(player);
        sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.8F);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F);
    }

    // ブルータルブロウ：ためて放つ、重い横なぎ
    private static void brutal(ServerPlayer player, int level) {
        cooldown(player, BRUTAL, BRUTAL_COOLDOWN);
        double power = at(player, BRUTAL, level > 0 ? BRUTAL_CHARGED : BRUTAL_POWER) * (alpha(player, BRUTAL) ? BRUTAL_MORE : 1.0D);
        push(player, WeaponCombat.flatLook(player).scale(0.5D));
        hitAll(player, WeaponCombat.targetsInFront(player, 3.6D, 0.35D), power(player, BRUTAL, power), "brutal_blow");
        for (int a = -2; a <= 2; a++) AxeSkills.slash(player, a * 28, 2.4D);
        if (level > 0) burst(player, ParticleTypes.EXPLOSION, player.position().add(WeaponCombat.flatLook(player).scale(2.2D)).add(0, 1, 0), 2, 0.6D, 0.0D);
        swingBoth(player);
        sound(player, SoundEvents.PLAYER_ATTACK_CRIT, level > 0 ? 0.5F : 0.7F);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F);
    }

    // クリムゾンブロウ：まわりを斬り、火の斬撃がしばらく残る
    private static void crimson(ServerPlayer player, WeaponStates.State state, int level) {
        cooldown(player, CRIMSON, CRIMSON_COOLDOWN);
        boolean narrow = alpha(player, CRIMSON);
        double radius = CRIMSON_RADIUS[level] - (narrow ? 0.6D : 0.0D), power = power(player, CRIMSON, CRIMSON_POWER[level]);
        int hits = at(player, CRIMSON, CRIMSON_HITS) + (narrow ? 3 : 0);
        swingBoth(player);
        sound(player, SoundEvents.FIRECHARGE_USE, 1.0F);
        if (beta(player, CRIMSON)) {
            // β：正面に飛ばし、当たった場所で広がる
            Vec3 look = player.getLookAngle();
            state.shots.add(new WeaponShot(player.getEyePosition().add(0, -0.4D, 0), look.scale(1.4D), 18.0D).radius(0.6D).particle(ParticleTypes.FLAME)
                    .onEnd(p -> flames(player, p.add(0, -0.8D, 0), radius, power, hits)));
        } else {
            flames(player, player.position(), radius, power, hits);
        }
    }

    private static void flames(ServerPlayer player, Vec3 center, double radius, double power, int hits) {
        area(player, center, radius, ATTACK, hits * 4 + 6);
        for (int i = 0; i < hits; i++) {
            int n = i;
            lasting(player, i * 4, () -> {
                List<LivingEntity> targets = around(player, center, radius);
                hitAll(player, targets, power, "crimson_blow");
                targets.forEach(e -> e.setSecondsOnFire(2));
                ring(player, ParticleTypes.FLAME, center, radius * (0.6D + n % 3 * 0.18D), 0.5D + n % 2 * 0.6D);
                ring(player, ParticleTypes.SWEEP_ATTACK, center, radius * 0.5D, 0.9D);
                sound(player, center, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 0.9F + n * 0.08F);
            });
        }
    }

    // ---------- すぐに出るスキル ----------

    // フォールインパクト：前に跳んで叩きつける
    private static void fall(ServerPlayer player, WeaponStates.State state, long now) {
        cooldown(player, FALL, FALL_COOLDOWN);
        boolean narrow = alpha(player, FALL), far = beta(player, FALL);
        double radius = at(player, FALL, FALL_RADIUS) - (narrow ? 0.6D : 0.0D), power = power(player, FALL, at(player, FALL, FALL_POWER) * (narrow ? 1.25D : 1.0D));
        if (grade(player, FALL) >= 4) state.armorUntil = Math.max(state.armorUntil, now + 30);
        leap(player, WeaponCombat.flatLook(player).scale(far ? 1.25D : 0.75D).add(0, far ? 0.7D : 0.6D, 0), far ? 13 : 9, () -> {
            Vec3 center = player.position().add(WeaponCombat.flatLook(player));
            slam(player, center, radius, power, "fall_impact");
            if (grade(player, FALL) >= 3) around(player, center, radius).forEach(CrowdControl::stagger);
        });
        sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.9F);
    }

    private static void slam(ServerPlayer player, Vec3 center, double radius, double power, String quest) {
        area(player, center, radius, ATTACK, 12);
        hitAll(player, around(player, center, radius), power, quest);
        burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.4D, 0), 2, 0.8D, 0.0D);
        ring(player, ParticleTypes.CLOUD, center, radius - 0.4D, 0.2D);
        swingBoth(player);
        sound(player, SoundEvents.GENERIC_EXPLODE, 1.3F);
    }

    // バーニングラッシュ：火の連撃。偶数回目を当てるたびに、与えるダメージが上がる（3回分まで）
    private static void burning(ServerPlayer player, WeaponStates.State state, long now) {
        cooldown(player, BURNING, BURNING_COOLDOWN);
        int hits = at(player, BURNING, BURNING_HITS);
        if (grade(player, BURNING) >= 4) state.armorUntil = Math.max(state.armorUntil, now + hits * BURNING_GAP + 5);
        for (int i = 0; i < hits; i++) {
            int n = i;
            later(player, i * BURNING_GAP, () -> {
                List<LivingEntity> targets = WeaponCombat.targetsInFront(player, 3.4D, 0.1D);
                float dealt = hitAll(player, targets, power(player, BURNING, BURNING_POWER[n]), "burning_rush");
                targets.forEach(e -> e.setSecondsOnFire(3));
                if (n % 2 == 1 && dealt > 0) burn(player, state);
                boolean left = n % 2 == 1;
                for (int a = 0; a < 3; a++) {
                    int angle = (left ? -1 : 1) * (60 - a * 35);
                    AxeSkills.slash(player, angle, 2.0D);
                    burst(player, ParticleTypes.FLAME, player.position().add(Vec3.directionFromRotation(0, player.getYRot() + angle).scale(2.4D)).add(0, 1, 0), 6, 0.25D, 0.03D);
                }
                swing(player, left);
                sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F + n * 0.08F);
                sound(player, SoundEvents.FIRECHARGE_USE, 1.3F + n * 0.05F);
            });
        }
    }

    private static void burn(ServerPlayer player, WeaponStates.State state) {
        long now = now(player);
        boolean strong = beta(player, BURNING);
        state.burnStacks = now < state.burnUntil ? Math.min(BURN_MAX, state.burnStacks + 1) : 1;
        state.burnRate = strong ? BURN_STRONG : BURN_RATE;
        state.burnUntil = now + (strong ? BURN_SHORT : alpha(player, BURNING) ? BURN_LONG : BURN_TICKS);
        burst(player, ParticleTypes.LAVA, player.position().add(0, 1.2D, 0), 3, 0.3D, 0.0D);
    }

    // ソウルリッパー：近くの敵に向かって飛ぶ斬撃。当てると大きく回復
    private static void ripper(ServerPlayer player, WeaponStates.State state) {
        boolean pierce = beta(player, RIPPER);
        cooldown(player, RIPPER, alpha(player, RIPPER) ? RIPPER_FAST_COOLDOWN : at(player, RIPPER, RIPPER_COOLDOWN));
        double range = at(player, RIPPER, RIPPER_RANGE), heal = at(player, RIPPER, RIPPER_HEAL) - (pierce ? 0.1D : 0.0D), power = power(player, RIPPER, RIPPER_POWER);
        Vec3 from = player.getEyePosition().add(0, -0.4D, 0), look = player.getLookAngle();
        // 正面にいる、いちばん照準に近い敵を狙う
        Vec3 to = WeaponCombat.targets(player, player.getBoundingBox().inflate(range)).stream()
                .map(e -> e.position().add(0, e.getBbHeight() * 0.6D, 0).subtract(from)).filter(v -> v.length() <= range && v.normalize().dot(look) > 0.85D)
                .max(Comparator.comparingDouble(v -> v.normalize().dot(look))).map(Vec3::normalize).orElse(look);
        WeaponShot shot = new WeaponShot(from, to.scale(1.5D), range).radius(pierce ? 1.3D : 0.7D).particle(ParticleTypes.SWEEP_ATTACK).onHit(e -> {
            player.heal((float) (hitAll(player, List.of(e), power, "soul_ripper") * heal));
            burst(player, ParticleTypes.SOUL, e.position().add(0, e.getBbHeight() / 2, 0), 10, 0.3D, 0.05D);
            burst(player, ParticleTypes.HEART, player.position().add(0, 1.8D, 0), 3, 0.3D, 0.0D);
        });
        state.shots.add(pierce ? shot.pierce() : shot);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0, false, false, true));
        swing(player);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F);
        sound(player, SoundEvents.SOUL_ESCAPE, 1.2F);
    }

    // ---------- ラーヴァインパクト：続けて押すと2回目（G3からは3回目）。最後の叩きつけで溶岩が残る ----------

    private static void lavaLeap(ServerPlayer player, WeaponStates.State state, Vec3 motion) {
        int step = state.lavaStep++;
        boolean last = step == (grade(player, LAVA) >= 3 ? 2 : 1);
        state.lavaUntil = 0;
        leap(player, motion, 9, () -> {
            Vec3 center = player.position().add(WeaponCombat.flatLook(player));
            double radius = at(player, LAVA, LAVA_RADIUS);
            boolean hit = !around(player, center, radius).isEmpty();
            slam(player, center, radius, power(player, LAVA, LAVA_POWER[step]), "lava_impact");
            around(player, center, radius).forEach(e -> e.setSecondsOnFire(3));
            burst(player, ParticleTypes.LAVA, center.add(0, 0.3D, 0), 12, radius * 0.4D, 0.0D);
            if (step == 1 && hit && grade(player, LAVA) >= 4) burn(player, state);
            if (last) lavaArea(player, center, radius);
            else state.lavaUntil = now(player) + LAVA_WINDOW;
        });
        sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.8F + step * 0.1F);
    }

    static boolean again(ServerPlayer player, WeaponStates.State state, int skill) {
        if (skill != LAVA || now(player) >= state.lavaUntil || state.holding != -1 || state.onLand != null) return false;
        lavaLeap(player, state, WeaponCombat.flatLook(player).scale(0.25D).add(0, 0.6D, 0));
        return true;
    }

    private static void lavaArea(ServerPlayer player, Vec3 center, double full) {
        boolean narrow = beta(player, LAVA);
        double radius = full - (narrow ? 0.9D : 0.0D), power = power(player, LAVA, alpha(player, LAVA) ? LAVA_AREA_MORE : LAVA_AREA);
        int gap = narrow ? LAVA_FAST_GAP : LAVA_GAP, ticks = at(player, LAVA, LAVA_TICKS);
        area(player, center, radius, ATTACK, ticks);
        for (int t = gap; t <= ticks; t += gap) {
            lasting(player, t, () -> {
                List<LivingEntity> targets = around(player, center, radius);
                hitAll(player, targets, power, null);
                targets.forEach(e -> e.setSecondsOnFire(2));
            });
        }
        for (int t = 0; t < ticks; t += 5) {
            lasting(player, t, () -> {
                disc(player, ParticleTypes.FLAME, center, radius, 8, 0.03D);
                disc(player, ParticleTypes.LAVA, center, radius, 1, 0.0D);
                ring(player, ParticleTypes.SMALL_FLAME, center, radius, 0.1D);
            });
        }
    }

    // ---------- 強化：イグニッションとブラッドアックス ----------

    // 攻撃スキルを使うとき（WeaponSkills から呼ぶ）。コンボゲージを使って、そのスキルを強くする
    static void ignite(ServerPlayer player, WeaponStates.State state, int skill) {
        if (skill == CRY || skill == BLOOD || skill == IGNITION) return;
        state.igniteSkill = skill;
        state.igniteMult = 1.0D;
        if (now(player) >= state.igniteUntil || state.combo <= 0) return;
        if (beta(player, IGNITION)) {
            // β：溜まっているぶんを全部使い、多いほど強くなる（最大3倍）。1回で終わる
            state.igniteMult = 1.0D + 2.0D * state.combo / 100.0D;
            state.combo = 0;
            state.igniteUntil = 0;
        } else {
            int cost = alpha(player, IGNITION) ? IGNITE_CHEAP : at(player, IGNITION, IGNITE_COST);
            if (state.combo < cost) return;
            state.combo -= cost;
            state.igniteMult = at(player, IGNITION, IGNITE_POWER);
        }
        state.dirty = true;
        burst(player, ParticleTypes.LAVA, player.position().add(0, 1, 0), 6, 0.4D, 0.0D);
        sound(player, SoundEvents.BLAZE_SHOOT, 1.2F);
    }

    // G4：イグニッションの間は、HPが減ってもコンボゲージが消えない
    static boolean keepCombo(ServerPlayer player, WeaponStates.State state, long now) {
        return now < state.igniteUntil && grade(player, IGNITION) >= 4;
    }

    // 与えるダメージの倍率（バーニングラッシュと、ブラッドアックスβ）
    static float damage(ServerPlayer player, WeaponStates.State state, long now) {
        float mult = now < state.burnUntil ? 1.0F + state.burnRate * state.burnStacks : 1.0F;
        if (now < state.bloodUntil && beta(player, BLOOD) && player.getHealth() >= player.getMaxHealth()) mult *= BLOOD_FULL;
        return mult;
    }

    // 斧で当てたとき（WeaponEvents から呼ぶ）
    static void onHit(ServerPlayer player, WeaponStates.State state, LivingEntity target, float amount, long now) {
        if (now < state.bloodUntil) player.heal(Math.max(player.getMaxHealth() * 0.01F, Math.min(amount, target.getHealth()) * (alpha(player, BLOOD) ? BLOOD_MORE : BLOOD_HEAL)));
        // イグニッションα：コンボゲージが2倍溜まる
        if (!AxeSkills.weak(player) || keepCombo(player, state, now)) {
            AxeSkills.addCombo(state, now);
            if (now < state.igniteUntil && alpha(player, IGNITION)) AxeSkills.addCombo(state, now);
        }
    }
}
