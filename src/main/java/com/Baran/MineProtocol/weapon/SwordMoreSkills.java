package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.Baran.MineProtocol.weapon.SkillTools.*;

// 剣の追加スキル（サーバー側）。数値の調整はこのファイルの上のほうだけでできる
public class SwordMoreSkills {

    // スキルの番号（WeaponKind の extras の順番）
    private static final int PILLAR = 6, CIRCLE = 7, DASH = 8, SUNRISE = 9, REGEN = 10, BEAT = 11, TAUNT = 12, FORTRESS = 13, COLLECT = 14;

    // 配列は {G1, G2, G3, G4} の値。ただし PILLAR_POWER はためた段階ごと
    private static final double[] PILLAR_POWER = {0.3D, 0.45D, 0.6D};
    private static final int[] PILLAR_LEVELS = {0, 1, 2, 2};
    private static final int PILLAR_COOLDOWN = 300, PILLAR_HITS = 10, PILLAR_LONG = 14, PILLAR_STEP = 10, PILLAR_SLOW_STEP = 16;
    private static final double PILLAR_RADIUS = 3.5D, PILLAR_STRONG = 1.4D;

    private static final int CIRCLE_COOLDOWN = 600;
    private static final int[] CIRCLE_TICKS = {300, 400, 400, 400};
    private static final double[] CIRCLE_RADIUS = {4.0D, 4.0D, 6.0D, 6.0D}, CIRCLE_GUARD = {0.20D, 0.20D, 0.20D, 0.35D};

    private static final int DASH_COOLDOWN = 200, DASH_GAP = 4;
    private static final int[] DASH_TICKS = {60, 80, 80, 80};
    private static final double[] DASH_SPEED = {0.55D, 0.55D, 0.72D, 0.72D}, DASH_WIDTH = {0.9D, 0.9D, 0.9D, 1.7D}, FINISH_RADIUS = {3.0D, 3.0D, 3.0D, 4.0D};
    private static final double DASH_POWER = 0.3D, FINISH_POWER = 1.3D;

    private static final int SUNRISE_COOLDOWN = 160, SUNRISE_WINDOW = 20;
    private static final int[] SUNRISE_TICKS = {6, 10, 10, 10};
    private static final double SUNRISE_POWER = 1.0D, WAVE_POWER = 0.5D, WAVE_RADIUS = 3.0D, BEAM_POWER = 1.1D, BEAM_BONUS = 1.5D;
    private static final double[] SUNRISE_FOLLOW = {0.7D, 1.2D};

    private static final int[] REGEN_COOLDOWN = {800, 700, 700, 700};
    private static final double[] REGEN_RATE = {0.05D, 0.05D, 0.065D, 0.065D};
    private static final double REGEN_MORE = 0.085D;
    private static final int REGEN_TIMES = 6, REGEN_GAP = 60, REGEN_FAST_GAP = 20;

    private static final int[] BEAT_COOLDOWN = {600, 540, 540, 540}, BEAT_TAUNT = {180, 180, 180, 240};
    private static final double[] BEAT_RADIUS = {4.0D, 4.0D, 6.0D, 6.0D};
    private static final double BEAT_POWER = 0.8D;

    private static final int[] TAUNT_COOLDOWN = {460, 400, 400, 360}, TAUNT_TICKS = {200, 200, 260, 300};
    private static final int TAUNT_WAIT = 600, TAUNT_ARMOR = 300;
    private static final float TAUNT_SHIELD = 0.3F;

    private static final int FORTRESS_COOLDOWN = 600;
    private static final int[] FORTRESS_TICKS = {400, 460, 460, 460};
    private static final double SLASH_POWER = 1.2D, BLAST_POWER = 0.6D;

    private static final int COLLECT_COOLDOWN = 440, COLLECT_TAUNT = 240, COLLECT_LONG = 360, COLLECT_BUFF = 600;
    private static final double[] COLLECT_RADIUS = {3.0D, 4.2D, 4.2D, 4.2D};
    private static final double COLLECT_POWER = 0.8D;

    static void press(ServerPlayer player, WeaponStates.State state, int skill, long now) {
        // 盾を使うスキルは、割れている間は出せない（フォートレスはG4なら出せる）
        if (state.broken() && (skill == DASH || skill == SUNRISE || skill == FORTRESS && grade(player, FORTRESS) < 4)) return;
        player.stopUsingItem();
        switch (skill) {
            case PILLAR -> {
                if (at(player, PILLAR, PILLAR_LEVELS) == 0) {
                    pillar(player, 0);
                } else {
                    state.holding = PILLAR;
                    state.holdStart = now;
                }
            }
            case CIRCLE -> circle(player);
            case DASH -> {
                cooldown(player, DASH, DASH_COOLDOWN);
                state.holding = DASH;
                state.holdStart = now;
                sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.7F);
            }
            case SUNRISE -> {
                cooldown(player, SUNRISE, SUNRISE_COOLDOWN);
                state.chargeHit.clear();
                state.sunWave = false;
                state.sunStep = 0;
                state.sunUntil = now + at(player, SUNRISE, SUNRISE_TICKS);
                state.sunFollowUntil = grade(player, SUNRISE) >= 3 ? state.sunUntil + SUNRISE_WINDOW : 0;
                sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F);
            }
            case REGEN -> regen(player, state, now);
            case BEAT -> beat(player);
            case TAUNT -> {
                cooldown(player, TAUNT, at(player, TAUNT, TAUNT_COOLDOWN));
                state.tauntUntil = now + TAUNT_WAIT;
                state.tauntEnd = 0;
                if (alpha(player, TAUNT)) state.armorUntil = Math.max(state.armorUntil, now + TAUNT_ARMOR);
                ring(player, ParticleTypes.ANGRY_VILLAGER, player.position(), 1.1D, 1.5D);
                sound(player, SoundEvents.RAID_HORN.value(), 1.4F);
                motion(player, Motions.SWORD_LIFT, 16);
            }
            case FORTRESS -> {
                cooldown(player, FORTRESS, FORTRESS_COOLDOWN);
                state.fortressUntil = now + at(player, FORTRESS, FORTRESS_TICKS);
                if (grade(player, FORTRESS) >= 4) {
                    float max = WeaponStates.maxShield(player);
                    state.breakUntil = 0;
                    state.shield = Math.min(max, state.shield + max * 0.5F);
                    state.dirty = true;
                }
                for (int i = 0; i < 3; i++) ring(player, ParticleTypes.ENCHANTED_HIT, player.position(), 1.2D, 0.3D + i * 0.7D);
                motion(player, Motions.SWORD_LIFT, 16);
                sound(player, SoundEvents.ARMOR_EQUIP_NETHERITE, 0.6F);
                sound(player, SoundEvents.BEACON_ACTIVATE, 1.4F);
                QuestLogic.onWeapon(player, "fortress", 1);
            }
            case COLLECT -> collect(player, state, now);
        }
    }

    static void release(ServerPlayer player, WeaponStates.State state, int skill) {
        if (state.holding != skill) return;
        if (skill == PILLAR) {
            int level = AxeSkills.chargeLevel(now(player) - state.holdStart, at(player, PILLAR, PILLAR_LEVELS), pillarStep(player));
            state.holding = -1;
            pillar(player, level);
        } else if (skill == DASH) {
            finish(player, state);
        }
    }

    static void tick(ServerPlayer player, WeaponStates.State state, long now) {
        if (state.holding == PILLAR) {
            int max = at(player, PILLAR, PILLAR_LEVELS), step = pillarStep(player);
            AxeSkills.charging(player, now - state.holdStart, max, step);
            keepMotion(player, now - state.holdStart, Motions.SWORD_LIFT);
            if (now - state.holdStart >= step * max + AxeSkills.CHARGE_WAIT) release(player, state, PILLAR);
        }
        if (state.holding == DASH) dashTick(player, state, now - state.holdStart);
        if (now < state.sunUntil) sunriseTick(player, state);
        // タウント：何かに当てたか、時間が切れたら終わる
        if (state.tauntUntil != 0 && (state.tauntEnd != 0 && now > state.tauntEnd || now >= state.tauntUntil)) {
            state.tauntUntil = state.tauntEnd = 0;
            if (beta(player, TAUNT)) {
                float max = WeaponStates.maxShield(player);
                // 割れているときは、直るまでの時間を縮める
                if (state.broken()) state.breakUntil = Math.max(now + 1, state.breakUntil - (long) (WeaponStates.BREAK_TICKS * TAUNT_SHIELD));
                else state.shield = Math.min(max, state.shield + max * TAUNT_SHIELD);
                state.dirty = true;
                ring(player, ParticleTypes.ENCHANTED_HIT, player.position(), 1.0D, 1.0D);
            }
        }
        if (now < state.fortressUntil && now % 10 == 0) ring(player, ParticleTypes.ENCHANTED_HIT, player.position(), 0.9D, 1.0D);
    }

    // ---------- セレストピラー：足元に光の柱を立てる ----------

    private static int pillarStep(ServerPlayer player) {
        return beta(player, PILLAR) ? PILLAR_SLOW_STEP : PILLAR_STEP;
    }

    private static void pillar(ServerPlayer player, int level) {
        cooldown(player, PILLAR, PILLAR_COOLDOWN);
        Vec3 center = player.position();
        double power = PILLAR_POWER[level] * (beta(player, PILLAR) ? PILLAR_STRONG : 1.0D);
        int hits = alpha(player, PILLAR) ? PILLAR_LONG : PILLAR_HITS;
        for (int i = 0; i < hits; i++) {
            lasting(player, 5 + i * 20, () -> {
                List<LivingEntity> targets = around(player, center, PILLAR_RADIUS);
                hitAll(player, targets, power(player, PILLAR, power), "celest_pillar");
                if (grade(player, PILLAR) >= 4) targets.forEach(e -> WeaponCombat.expose(e, 60));
                targets.forEach(e -> burst(player, ParticleTypes.END_ROD, e.position().add(0, e.getBbHeight() / 2, 0), 6, 0.3D, 0.05D));
            });
        }
        for (int i = 0; i < hits * 4; i++) {
            int n = i;
            lasting(player, i * 5, () -> {
                ring(player, ParticleTypes.END_ROD, center, PILLAR_RADIUS, 0.1D);
                disc(player, ParticleTypes.END_ROD, center, PILLAR_RADIUS - 0.4D, 5 + level * 3, 0.15D);
                if (n % 4 == 0) spiralUp(player, ParticleTypes.WAX_ON, center, PILLAR_RADIUS - 0.8D, 4.0D, n * 25.0F);
            });
        }
        motion(player, Motions.SWORD_PLANT, 14);
        sound(player, SoundEvents.BEACON_ACTIVATE, 1.5F + level * 0.15F);
    }

    // ---------- エンハンスサークル：中の味方が受けるダメージを減らす ----------

    private static void circle(ServerPlayer player) {
        cooldown(player, CIRCLE, CIRCLE_COOLDOWN);
        Vec3 center = player.position();
        double radius = at(player, CIRCLE, CIRCLE_RADIUS);
        float guard = (float) at(player, CIRCLE, CIRCLE_GUARD);
        boolean element = alpha(player, CIRCLE), attack = beta(player, CIRCLE);
        area(player, center, radius, BUFF, at(player, CIRCLE, CIRCLE_TICKS));
        for (int t = 0; t < at(player, CIRCLE, CIRCLE_TICKS); t += 10) {
            int n = t;
            lasting(player, t, () -> {
                for (LivingEntity e : WeaponCombat.allies(player, center, radius)) {
                    if (e.position().subtract(center).horizontalDistance() > radius + 0.5D) continue;
                    WeaponCombat.shelter(e, 15, guard, element, attack);
                    if (n % 20 == 0) burst(player, ParticleTypes.ENCHANTED_HIT, e.position().add(0, 1, 0), 3, 0.3D, 0.0D);
                }
                ring(player, attack ? ParticleTypes.WAX_ON : element ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.ENCHANTED_HIT, center, radius, 0.15D);
                disc(player, attack ? ParticleTypes.WAX_ON : ParticleTypes.END_ROD, center, radius, 8, 0.06D);
                spiralUp(player, ParticleTypes.ENCHANTED_HIT, center, radius, 1.6D, n * 3.0F);
            });
        }
        QuestLogic.onWeapon(player, "enhance_circle", 1);
        motion(player, Motions.SWORD_PLANT, 14);
        sound(player, SoundEvents.TRIDENT_HIT_GROUND, 0.8F);
        sound(player, SoundEvents.BEACON_POWER_SELECT, 1.2F);
    }

    // ---------- 突進：シールドダッシュとサンライズチャージ ----------

    static boolean dashing(WeaponStates.State state, long now) {
        return state.holding == DASH && state.kind == WeaponKind.SWORD || now < state.sunUntil;
    }

    // シールドダッシュβ：突進中に防いでも、ゲージが減らない
    static boolean freeDash(ServerPlayer player, WeaponStates.State state) {
        return state.holding == DASH && beta(player, DASH);
    }

    private static List<LivingEntity> ahead(ServerPlayer player, double width) {
        return WeaponCombat.targets(player, player.getBoundingBox().expandTowards(WeaponCombat.flatLook(player).scale(1.2D)).inflate(width, 0.3D, width));
    }

    private static void rush(ServerPlayer player, double speed) {
        Vec3 look = WeaponCombat.flatLook(player);
        keepMotion(player, now(player), Motions.SWORD_RUSH);
        push(player, new Vec3(look.x * speed, player.onGround() ? 0.0D : -0.35D, look.z * speed));
        burst(player, ParticleTypes.CLOUD, player.position().add(0, 0.2D, 0), 2, 0.2D, 0.02D);
    }

    private static void dashTick(ServerPlayer player, WeaponStates.State state, long held) {
        if (state.broken()) {
            state.holding = -1;
            return;
        }
        if (held >= at(player, DASH, DASH_TICKS)) {
            finish(player, state);
            return;
        }
        rush(player, at(player, DASH, DASH_SPEED));
        if (held % DASH_GAP != 0) return;
        Vec3 look = WeaponCombat.flatLook(player);
        List<LivingEntity> targets = ahead(player, at(player, DASH, DASH_WIDTH));
        hitAll(player, targets, power(player, DASH, DASH_POWER), "shield_dash");
        // 当たった敵を、前に運ぶ
        for (LivingEntity e : targets) {
            if (CrowdControl.isBoss(e) || CrowdControl.isHeld(e)) continue;
            e.setDeltaMovement(look.x * 0.7D, 0.1D, look.z * 0.7D);
            e.hurtMarked = true;
        }
        if (!targets.isEmpty()) sound(player, SoundEvents.SHIELD_BLOCK, 0.9F);
    }

    private static void finish(ServerPlayer player, WeaponStates.State state) {
        long held = now(player) - state.holdStart;
        state.holding = -1;
        // α：1秒以上走ると1.5倍、2秒以上で2倍
        double more = !alpha(player, DASH) ? 1.0D : held >= 40 ? 2.0D : held >= 20 ? 1.5D : 1.0D;
        double radius = at(player, DASH, FINISH_RADIUS);
        push(player, Vec3.ZERO);
        Vec3 center = player.position().add(WeaponCombat.flatLook(player).scale(1.5D));
        hitAll(player, around(player, center, radius), power(player, DASH, FINISH_POWER * more), "shield_dash");
        ring(player, ParticleTypes.SWEEP_ATTACK, center, radius * 0.6D, 1.0D);
        burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.8D, 0), more > 1.0D ? 4 : 2, 0.8D, 0.0D);
        // まわりをなぎ払うので、体ごと1周する
        turn(player, 1, 8);
        sound(player, SoundEvents.PLAYER_ATTACK_CRIT, more > 1.0D ? 0.6F : 0.9F);
    }

    private static void sunriseTick(ServerPlayer player, WeaponStates.State state) {
        rush(player, 1.0D);
        for (LivingEntity e : ahead(player, 0.8D)) {
            if (!state.chargeHit.add(e.getId())) continue;
            hitAll(player, List.of(e), power(player, SUNRISE, SUNRISE_POWER), "sunrise_charge");
            sound(player, SoundEvents.SHIELD_BLOCK, 0.8F);
            if (!state.sunWave) {
                state.sunWave = true;
                wave(player);
            }
        }
    }

    // サンライズチャージG3：突進のあと、続けて2回まで攻撃できる
    static boolean follow(ServerPlayer player, WeaponStates.State state, int skill, long now) {
        if (skill != SUNRISE || now >= state.sunFollowUntil || now < state.sunUntil) return false;
        boolean last = state.sunStep == 1;
        double power = power(player, SUNRISE, SUNRISE_FOLLOW[state.sunStep++] * (beta(player, SUNRISE) ? 1.1D : 1.0D));
        state.sunFollowUntil = last ? 0 : now + SUNRISE_WINDOW;
        push(player, WeaponCombat.flatLook(player).scale(0.4D));
        hitAll(player, WeaponCombat.targetsInFront(player, 3.6D, 0.1D), power, "sunrise_charge");
        wave(player);
        if (last && grade(player, SUNRISE) >= 4) beam(player, state);
        motion(player, last ? Motions.SWORD_CLEAVE : Motions.SWORD_SWEEP, 10);
        sound(player, last ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_SWEEP, last ? 0.8F : 1.1F);
        return true;
    }

    private static void wave(ServerPlayer player) {
        boolean wide = beta(player, SUNRISE);
        double radius = WAVE_RADIUS * (wide ? 1.5D : 1.0D);
        Vec3 center = player.position().add(WeaponCombat.flatLook(player));
        List<LivingEntity> targets = around(player, center, radius);
        hitAll(player, targets, power(player, SUNRISE, WAVE_POWER * (wide ? 1.1D : 1.0D)), null);
        if (alpha(player, SUNRISE)) targets.forEach(e -> pull(e, center, 1.0D));
        ring(player, ParticleTypes.END_ROD, center, radius * 0.6D, 0.4D);
        later(player, 2, () -> ring(player, ParticleTypes.END_ROD, center, radius, 0.4D));
        sound(player, SoundEvents.FIREWORK_ROCKET_BLAST, 1.2F);
    }

    // G4：3回目に、正面へ光の波を飛ばす。弱っている敵には1.5倍
    private static void beam(ServerPlayer player, WeaponStates.State state) {
        Vec3 look = player.getLookAngle();
        state.shots.add(new WeaponShot(player.getEyePosition().add(0, -0.4D, 0), look.scale(1.6D), 11.0D).radius(1.2D).pierce().particle(ParticleTypes.END_ROD).onHit(e -> {
            hitAll(player, List.of(e), power(player, SUNRISE, BEAM_POWER * (CrowdControl.isIll(e) ? BEAM_BONUS : 1.0D)), "sunrise_charge");
        }));
    }

    // ---------- リジェネレーション ----------

    private static void regen(ServerPlayer player, WeaponStates.State state, long now) {
        cooldown(player, REGEN, at(player, REGEN, REGEN_COOLDOWN));
        int gap = beta(player, REGEN) ? REGEN_FAST_GAP : REGEN_GAP;
        double rate = alpha(player, REGEN) ? REGEN_MORE : at(player, REGEN, REGEN_RATE);
        state.regenUntil = now + (REGEN_TIMES - 1) * gap;
        if (grade(player, REGEN) >= 4) soft(state, now, 0.85F);
        for (int i = 0; i < REGEN_TIMES; i++) {
            Runnable heal = () -> {
                player.heal((float) (player.getMaxHealth() * rate));
                burst(player, ParticleTypes.HEART, player.position().add(0, 1.8D, 0), 2, 0.3D, 0.0D);
                ring(player, ParticleTypes.HAPPY_VILLAGER, player.position(), 0.8D, 0.4D);
            };
            if (i == 0) heal.run(); else lasting(player, i * gap, heal);
        }
        sound(player, SoundEvents.BEACON_POWER_SELECT, 1.7F);
        motion(player, Motions.SWORD_LIFT, 16);
        QuestLogic.onWeapon(player, "regeneration", 1);
    }

    // 30秒間、受けるダメージを減らす
    private static void soft(WeaponStates.State state, long now, float rate) {
        state.softRate = now < state.softUntil ? Math.min(state.softRate, rate) : rate;
        state.softUntil = now + COLLECT_BUFF;
    }

    // ---------- 挑発：ブロウビート、タウント、ヘイトコレクト ----------

    private static void beat(ServerPlayer player) {
        cooldown(player, BEAT, at(player, BEAT, BEAT_COOLDOWN));
        double radius = at(player, BEAT, BEAT_RADIUS);
        int ticks = at(player, BEAT, BEAT_TAUNT) + (alpha(player, BEAT) ? 100 : 0);
        List<LivingEntity> targets = around(player, player.position(), radius);
        hitAll(player, targets, power(player, BEAT, BEAT_POWER), "brow_beat");
        for (LivingEntity e : targets) {
            CrowdControl.taunt(player, e, ticks);
            pull(e, player.position(), 1.2D);
            if (beta(player, BEAT)) WeaponCombat.dull(e, 300);
        }
        for (int i = 1; i <= 3; i++) {
            double r = radius * i / 3.0D;
            later(player, i * 2, () -> ring(player, ParticleTypes.CRIT, player.position(), r, 0.5D));
        }
        burst(player, ParticleTypes.EXPLOSION, player.position().add(0, 1, 0), 2, 0.6D, 0.0D);
        motion(player, Motions.SWORD_BASH, 10);
        sound(player, SoundEvents.RAVAGER_ROAR, 1.1F);
        sound(player, SoundEvents.SHIELD_BLOCK, 0.6F);
    }

    // 剣で当てたとき（WeaponEvents から呼ぶ）。タウント中なら、同じ攻撃で当たった敵を全部挑発する
    static void onHit(ServerPlayer player, WeaponStates.State state, LivingEntity target, long now) {
        if (now >= state.tauntUntil || !WeaponCombat.canHit(player, target)) return;
        CrowdControl.taunt(player, target, at(player, TAUNT, TAUNT_TICKS));
        if (state.tauntEnd == 0) state.tauntEnd = now;
        QuestLogic.onWeapon(player, "taunt", 1);
    }

    // 狙った場所に、エングラムの塊を落とす
    private static void collect(ServerPlayer player, WeaponStates.State state, long now) {
        cooldown(player, COLLECT, COLLECT_COOLDOWN);
        if (grade(player, COLLECT) >= 3) state.steadyUntil = now + COLLECT_BUFF;
        if (grade(player, COLLECT) >= 4) {
            if (player.getHealth() >= player.getMaxHealth()) soft(state, now, 0.8F);
            else player.heal(player.getMaxHealth() * 0.2F);
        }
        Vec3 center = aim(player, 20.0D), from = center.add(0, 7.0D, 0);
        double radius = at(player, COLLECT, COLLECT_RADIUS);
        state.shots.add(new WeaponShot(from, new Vec3(0, -0.9D, 0), 7.0D).ghost().particle(ParticleTypes.ENCHANTED_HIT)
                .display(display(player, new ItemStack(Items.AMETHYST_BLOCK), from, 1.8F, 1.8F)).onEnd(p -> {
                    List<LivingEntity> targets = around(player, center, radius);
                    hitAll(player, targets, power(player, COLLECT, COLLECT_POWER), "hate_collect");
                    targets.forEach(e -> CrowdControl.taunt(player, e, alpha(player, COLLECT) ? COLLECT_LONG : COLLECT_TAUNT));
                    if (beta(player, COLLECT) && targets.size() >= 3) player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, COLLECT_BUFF, 0, false, false, true));
                    ring(player, ParticleTypes.ENCHANTED_HIT, center, radius, 0.3D);
                    burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.5D, 0), 3, 1.0D, 0.0D);
                    sound(player, center, SoundEvents.AMETHYST_BLOCK_BREAK, 1.0F, 0.6F);
                    sound(player, center, SoundEvents.GENERIC_EXPLODE, 0.8F, 1.3F);
                }));
        ring(player, ParticleTypes.ENCHANTED_HIT, center, radius, 0.2D);
        motion(player, Motions.SWORD_CLEAVE, 12);
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F);
    }

    // ---------- フォートレス ----------

    // 防いだときに減るシールドゲージの倍率
    static float guardCost(ServerPlayer player, WeaponStates.State state, long now) {
        return now >= state.fortressUntil ? 1.0F : grade(player, FORTRESS) >= 3 ? 0.4F : 0.5F;
    }

    static double counterRange(ServerPlayer player, WeaponStates.State state) {
        if (now(player) >= state.fortressUntil) return 3.0D;
        // α：カウンターと一緒に、斬撃を飛ばす
        if (alpha(player, FORTRESS) && now(player) - state.fortressBlast >= 5) {
            state.fortressBlast = now(player);
            Vec3 look = player.getLookAngle();
            state.shots.add(new WeaponShot(player.getEyePosition().add(0, -0.4D, 0), look.scale(1.5D), 12.0D).radius(1.3D).pierce().particle(ParticleTypes.SWEEP_ATTACK)
                    .onHit(e -> hitAll(player, List.of(e), power(player, FORTRESS, SLASH_POWER), null)));
        }
        return 4.5D;
    }

    // 盾で防いだとき。β：まわりに光の爆発を起こす（0.5秒に1回まで）
    static void guarded(ServerPlayer player, WeaponStates.State state, long now) {
        if (now >= state.fortressUntil || !beta(player, FORTRESS) || now - state.fortressBlast < 10) return;
        state.fortressBlast = now;
        hitAll(player, around(player, player.position(), 3.0D), power(player, FORTRESS, BLAST_POWER), null);
        ring(player, ParticleTypes.END_ROD, player.position(), 2.6D, 0.8D);
        burst(player, ParticleTypes.FLASH, player.position().add(0, 1, 0), 1, 0.0D, 0.0D);
        sound(player, SoundEvents.FIREWORK_ROCKET_BLAST, 1.0F);
    }
}
