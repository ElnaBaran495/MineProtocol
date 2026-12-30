package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static com.Baran.MineProtocol.weapon.GuitarSkills.*;
import static com.Baran.MineProtocol.weapon.SkillTools.*;

// ギターの追加スキル（サーバー側）。数値の調整はこのファイルの上のほうだけでできる
public class GuitarMoreSkills {

    private static final int BIND = 6, MEDICAL = 7, ROUTERS = 8, STUN = 9, HALCYON = 10, SOLID = 11, CHARGE = 12, LULLABY = 13, BREAKING = 14;
    // 配列は {G1, G2, G3, G4} の値
    private static final double WAVE_RANGE = 16.0D, WAVE_AREA = 3.5D;
    // バインドロック：G2で2回、G3で3回まで続けて撃てる
    private static final int BIND_COOLDOWN = 280, BIND_WINDOW = 60, BIND_TICKS = 60;
    private static final int[] BIND_SHOTS = {1, 2, 3, 3};
    private static final double[] BIND_POWER = {0.6D, 0.8D, 1.0D}, BIND_AMP = {0.5D, 0.7D, 0.9D};
    private static final double BIND_UP = 1.2D;
    // メディカルコード
    private static final int[] MEDICAL_COOLDOWN = {800, 700, 700, 700}, MEDICAL_TICKS = {400, 400, 400, 600};
    private static final int MEDICAL_CHARGE = 12, SPIRIT_LONGER = 200;
    private static final float[] MEDICAL_GUARD = {0.10F, 0.15F}, MEDICAL_UP = {0.20F, 0.30F};
    private static final float MEDICAL_HEAL = 4.0F;
    private static final double MEDICAL_RADIUS = 5.0D;
    // ルーターズソング：4回かさねて、最後にいちばん強くなる
    private static final int ROUTERS_COOLDOWN = 800;
    private static final int[] ROUTERS_TICKS = {400, 400, 600, 600};
    private static final float[] ROUTERS_ATTACK = {0.03F, 0.03F, 0.03F, 0.04F}, ROUTERS_GUARD = {0.02F, 0.03F, 0.03F, 0.03F};
    private static final float ROUTERS_PRESS = 0.01F;
    private static final double SONG_RADIUS = 5.0D, SONG_WIDE = 3.0D, SONG_SMALL = 2.5D;
    private static final int ROUTERS_STAY = 6;
    // スタンウェーブ
    private static final int[] STUN_COOLDOWN = {600, 600, 500, 500}, STUN_TICKS = {40, 80, 80, 120};
    private static final int STUN_SHORTER = 40, STUN_SPIRIT = 40, STUN_EXPOSE = 260;
    private static final double STUN_WIDE = 6.0D;
    // ハルシオンノート
    private static final int[] HALCYON_COOLDOWN = {860, 860, 800, 800};
    private static final float[] HALCYON_HEAL = {1.0F, 1.5F, 1.5F, 1.5F}, HALCYON_SLOW = {1.0F, 1.0F, 1.0F, 1.5F};
    private static final int HALCYON_TICKS = 400, HALCYON_GAP = 40;
    private static final float HALCYON_LESS = 0.8F;
    public static final float DRAIN = 0.08F;
    // ソリッドゲイン
    private static final int[] SOLID_COOLDOWN = {800, 700, 700, 700}, SOLID_TICKS = {240, 240, 300, 300};
    private static final double[] SOLID_RADIUS = {5.0D, 5.0D, 5.0D, 7.0D};
    private static final float SOLID_GUARD = 0.10F;
    // スピリットチャージ
    private static final int[] CHARGE_COOLDOWN = {800, 800, 700, 700}, CHARGE_TICKS = {400, 500, 500, 600};
    public static final float CHARGE_RATE = 2.0F;
    private static final double CHARGE_COMBO = 1.25D;
    // カームララバイ
    private static final int[] LULLABY_COOLDOWN = {560, 500, 500, 500}, LULLABY_TICKS = {200, 200, 300, 300};
    private static final int LULLABY_FAST = 400, LULLABY_LONG = 400;
    private static final double[] LULLABY_RADIUS = {5.0D, 5.0D, 5.0D, 7.0D};
    // ブレイキングビート
    private static final int[] BREAKING_COOLDOWN = {600, 500, 500, 500};
    private static final double[] BREAKING_SELF = {0.3D, 0.3D, 0.35D, 0.35D}, BREAKING_AMP = {0.6D, 0.6D, 0.7D, 0.7D}, BREAKING_RADIUS = {5.0D, 5.0D, 5.0D, 6.5D};
    private static final double BREAKING_PRESS = 0.4D, BREAKING_WIDE = 2.5D;

    public static void press(ServerPlayer player, WeaponStates.State state, int skill) {
        switch (skill) {
            case BIND -> {
                cooldown(player, BIND, BIND_COOLDOWN);
                state.bindShots = 0;
                bind(player, state);
            }
            case MEDICAL -> {
                if (grade(player, MEDICAL) >= 3) charge(player, state, MEDICAL);
                else medical(player, state, 0);
            }
            case ROUTERS -> routers(player, state);
            case STUN -> stun(player, state);
            case HALCYON -> halcyon(player, state);
            case SOLID -> solid(player, state);
            case CHARGE -> spiritCharge(player, state);
            case LULLABY -> lullaby(player, state);
            case BREAKING -> breaking(player, state);
            default -> {
            }
        }
    }

    // クールタイム中でも、もう一度押したときに出るもの（演奏の追加入力は GuitarSkills）
    static boolean again(ServerPlayer player, WeaponStates.State state, int skill, long now) {
        if (skill != BIND || now >= state.bindUntil || state.bindShots >= at(player, BIND, BIND_SHOTS)) return false;
        bind(player, state);
        return true;
    }

    static void release(ServerPlayer player, WeaponStates.State state, int skill, int held) {
        if (skill == MEDICAL) medical(player, state, held >= MEDICAL_CHARGE ? 1 : 0);
    }

    // スピリットチャージβ：左クリックのアンプの威力
    static double comboUp(ServerPlayer player, WeaponStates.State state, long now) {
        return now < state.chargeHeatUntil && beta(player, CHARGE) ? CHARGE_COMBO : 1.0D;
    }

    private static double wider(ServerPlayer player, WeaponStates.State state) {
        return spirit(player, state) ? 1.0D : 0.0D;
    }

    // ---------- まっすぐ飛ぶ音の波 ----------

    private record Wave(Vec3 from, Vec3 to, boolean amp, int delay) {
    }

    private static Wave shootWave(ServerPlayer player, WeaponStates.State state, ParticleOptions particle) {
        Vec3 from = player.getEyePosition().add(0, -0.3D, 0), look = player.getLookAngle(), to = clip(player, from, from.add(look.scale(WAVE_RANGE)));
        double length = from.distanceTo(to);
        for (int i = 0; i * 1.6D < length; i++) {
            Vec3 p = from.add(look.scale(i * 1.6D));
            lasting(player, i, () -> {
                notes(player, p, 1, 0.2D);
                burst(player, particle, p, 6, 0.4D, 0.02D);
            });
        }
        strum(player);
        boolean amp = state.amp != null && touches(state.ampPos.add(0, 0.4D, 0), from, to);
        return new Wave(from, to, amp, amp ? (int) (state.ampPos.distanceTo(from) / 1.6D) : 0);
    }

    private static boolean onLine(LivingEntity e, Wave wave) {
        AABB box = e.getBoundingBox().inflate(0.8D);
        return box.contains(wave.from) || box.clip(wave.from, wave.to).isPresent();
    }

    private static List<LivingEntity> enemiesOnLine(ServerPlayer player, Wave wave) {
        return WeaponCombat.targets(player, new AABB(wave.from, wave.to).inflate(1.5D)).stream().filter(e -> onLine(e, wave)).toList();
    }

    private static void bind(ServerPlayer player, WeaponStates.State state) {
        int shot = state.bindShots++;
        state.bindUntil = now(player) + BIND_WINDOW;
        // β：3回目は、自分の前にアンプを置く
        if (shot == 2 && beta(player, BIND)) {
            Vec3 front = clip(player, player.getEyePosition(), player.getEyePosition().add(WeaponCombat.flatLook(player).scale(2.5D)));
            placeAt(player, state, clip(player, front, front.add(0, -6.0D, 0)));
        }
        double up = (grade(player, BIND) >= 4 ? BIND_UP : 1.0D) * boost(player, state);
        Wave wave = shootWave(player, state, ParticleTypes.ENCHANTED_HIT);
        List<LivingEntity> targets = enemiesOnLine(player, wave);
        hitAll(player, targets, power(player, BIND, BIND_POWER[shot] * up), "bind_rock");
        targets.forEach(e -> hold(player, e));
        GuitarMusic.play(player, GuitarMusic.BIND[shot]);
        if (!wave.amp && !(shot == 2 && beta(player, BIND))) return;
        Vec3 center = state.ampPos;
        lasting(player, wave.delay, () -> {
            double radius = WAVE_AREA + wider(player, state);
            List<LivingEntity> near = around(player, center, radius);
            hitAll(player, near, power(player, BIND, BIND_AMP[shot] * up), "bind_rock");
            near.forEach(e -> hold(player, e));
            if (!near.isEmpty()) addHeat(player, state, HEAT_SKILL / 2);
            wave(player, center, radius);
            ring(player, ParticleTypes.CRIT, center, radius, 0.5D);
        });
    }

    private static void hold(ServerPlayer player, LivingEntity target) {
        if (alpha(player, BIND)) CrowdControl.stagger(target);
        if (CrowdControl.isHeld(target) || !CrowdControl.apply(target, CrowdControl.Type.BIND, BIND_TICKS)) return;
        burst(player, ParticleTypes.WITCH, target.position().add(0, 0.4D, 0), 12, 0.4D, 0.02D);
    }

    private static void stun(ServerPlayer player, WeaponStates.State state) {
        cooldown(player, STUN, at(player, STUN, STUN_COOLDOWN));
        boolean wide = alpha(player, STUN), weak = beta(player, STUN);
        int ticks = Math.max(20, at(player, STUN, STUN_TICKS) - (wide ? STUN_SHORTER : 0)) + (spirit(player, state) ? STUN_SPIRIT : 0);
        Wave wave = shootWave(player, state, ParticleTypes.ELECTRIC_SPARK);
        enemiesOnLine(player, wave).forEach(e -> daze(player, e, ticks, weak));
        GuitarMusic.play(player, GuitarMusic.STUN);
        if (!wave.amp) return;
        Vec3 center = state.ampPos;
        lasting(player, wave.delay, () -> {
            double radius = wide ? STUN_WIDE : WAVE_AREA;
            List<LivingEntity> near = around(player, center, radius);
            near.forEach(e -> daze(player, e, ticks, weak));
            if (!near.isEmpty()) addHeat(player, state, HEAT_SKILL);
            wave(player, center, radius);
            ring(player, ParticleTypes.ELECTRIC_SPARK, center, radius, 0.8D);
        });
    }

    private static void daze(ServerPlayer player, LivingEntity target, int ticks, boolean weak) {
        if (weak) WeaponCombat.expose(target, STUN_EXPOSE);
        if (CrowdControl.isStunned(target)) return;
        if (CrowdControl.apply(target, CrowdControl.Type.STUN, ticks)) QuestLogic.onWeapon(player, "stun_wave", 1);
        burst(player, ParticleTypes.ELECTRIC_SPARK, target.position().add(0, target.getBbHeight() + 0.3D, 0), 14, 0.3D, 0.1D);
    }

    // 味方の受けるダメージを減らし、回復を増やす
    private static void medical(ServerPlayer player, WeaponStates.State state, int level) {
        cooldown(player, MEDICAL, at(player, MEDICAL, MEDICAL_COOLDOWN));
        long until = now(player) + at(player, MEDICAL, MEDICAL_TICKS) + (spirit(player, state) ? SPIRIT_LONGER : 0);
        GuitarMusic.play(player, GuitarMusic.MEDICAL);
        cure(player, player, until, level);
        // β：波の代わりに、自分とアンプのまわり
        if (beta(player, MEDICAL)) {
            strum(player);
            area(player, player.position(), MEDICAL_RADIUS, BUFF, 24);
            if (state.amp != null) area(player, state.ampPos, MEDICAL_RADIUS, BUFF, 24);
            audience(player, state, MEDICAL_RADIUS).forEach(e -> cure(player, e, until, level));
            if (state.amp != null) addHeat(player, state, HEAT_SKILL);
            return;
        }
        Wave wave = shootWave(player, state, ParticleTypes.WAX_ON);
        for (LivingEntity e : WeaponCombat.allies(player, wave.from.lerp(wave.to, 0.5D), wave.from.distanceTo(wave.to) / 2 + 1.0D)) if (e != player && onLine(e, wave)) cure(player, e, until, level);
        if (!wave.amp) return;
        Vec3 center = state.ampPos;
        area(player, center, MEDICAL_RADIUS, BUFF, wave.delay + 24);
        lasting(player, wave.delay, () -> {
            for (LivingEntity e : inside(player, center, MEDICAL_RADIUS)) {
                cure(player, e, until, level);
                if (alpha(player, MEDICAL)) heal(player, e, (float) (MEDICAL_HEAL * boost(player, state)));
            }
            addHeat(player, state, HEAT_SKILL);
            wave(player, center, MEDICAL_RADIUS);
        });
    }

    private static void cure(ServerPlayer player, LivingEntity target, long until, int level) {
        WeaponCombat.guard(target, until, MEDICAL_GUARD[level]);
        WeaponCombat.healUp(target, until, MEDICAL_UP[level]);
        WeaponCombat.mark(target, "medical_chord", until);
        burst(player, ParticleTypes.WAX_ON, target.position().add(0, 1, 0), 10, 0.4D, 0.05D);
    }

    // ---------- 演奏 ----------

    private static void circles(ServerPlayer player, WeaponStates.State state, double self, double amp, int color) {
        area(player, player.position(), self, color, BEATS * 12);
        if (state.amp != null) area(player, state.ampPos, amp, color, BEATS * 12);
    }

    // 自分のまわりとアンプのまわりの味方
    private static Set<LivingEntity> listeners(ServerPlayer player, WeaponStates.State state, double self, double amp) {
        Set<LivingEntity> all = new LinkedHashSet<>(inside(player, player.position(), self));
        if (state.amp != null) all.addAll(inside(player, state.ampPos, amp));
        return all;
    }

    private static void routers(ServerPlayer player, WeaponStates.State state) {
        cooldown(player, ROUTERS, ROUTERS_COOLDOWN);
        boolean far = beta(player, ROUTERS);
        double self = (far ? SONG_SMALL : SONG_RADIUS) + wider(player, state), amp = SONG_RADIUS + (far ? SONG_WIDE : 0.0D) + wider(player, state);
        int ticks = at(player, ROUTERS, ROUTERS_TICKS) + (spirit(player, state) ? SPIRIT_LONGER : 0), grade = grade(player, ROUTERS) - 1;
        float up = (float) boost(player, state);
        circles(player, state, self, amp, BUFF);
        // sum[0]：与えるダメージ、sum[1]：受けるダメージ。弾くたびに足されていく
        float[] sum = new float[2];
        Runnable apply = () -> listeners(player, state, self, amp).forEach(e -> cool(player, e, now(player) + ticks, sum));
        song(player, state, ROUTERS, GuitarMusic.ROUTERS, n -> {
            if (n == 0) QuestLogic.onWeapon(player, "routers_song", 1);
            sum[0] += ROUTERS_ATTACK[grade] * up;
            sum[1] += ROUTERS_GUARD[grade] * up;
            apply.run();
            if (state.amp != null) addHeat(player, state, HEAT_BEAT);
            if (n < BEATS - 1 || !alpha(player, ROUTERS)) return;
            // α：最後のエリアがしばらく残り、あとから入った味方にも効く
            Vec3 here = player.position(), there = state.amp == null ? null : state.ampPos;
            long until = now(player) + ticks;
            area(player, here, self, BUFF, ROUTERS_STAY * 20);
            if (there != null) area(player, there, amp, BUFF, ROUTERS_STAY * 20);
            for (int i = 1; i < ROUTERS_STAY * 2; i++) lasting(player, i * 10, () -> {
                inside(player, here, self).forEach(e -> cool(player, e, until, sum));
                if (there != null) inside(player, there, amp).forEach(e -> cool(player, e, until, sum));
            });
        }, () -> {
            sum[1] += ROUTERS_PRESS;
            apply.run();
        });
    }

    private static void cool(ServerPlayer player, LivingEntity target, long until, float[] sum) {
        WeaponCombat.attackUp(target, until, sum[0], true);
        WeaponCombat.guard(target, until, sum[1]);
        WeaponCombat.mark(target, "routers_song", until);
        burst(player, ParticleTypes.WAX_ON, target.position().add(0, 1, 0), 4, 0.4D, 0.05D);
    }

    private static void halcyon(ServerPlayer player, WeaponStates.State state) {
        cooldown(player, HALCYON, at(player, HALCYON, HALCYON_COOLDOWN));
        boolean drain = beta(player, HALCYON);
        double self = SONG_RADIUS + wider(player, state), amp = self + (alpha(player, HALCYON) ? SONG_WIDE : 0.0D);
        float amount = (float) (HALCYON_HEAL[grade(player, HALCYON) - 1] * boost(player, state)) * (drain ? HALCYON_LESS : 1.0F), slow = HALCYON_SLOW[grade(player, HALCYON) - 1];
        circles(player, state, self, amp, HEAL);
        Runnable apply = () -> {
            int count = 0;
            for (LivingEntity e : listeners(player, state, self, amp)) count += heal(player, e, amount);
            QuestLogic.onWeapon(player, "halcyon_note", count);
        };
        song(player, state, HALCYON, GuitarMusic.HALCYON, n -> {
            apply.run();
            if (state.amp != null) addHeat(player, state, HEAT_BEAT);
            if (n < BEATS - 1) return;
            // 最後の1回で、少しずつ回復する効果（βはHP吸収）が付く
            long until = now(player) + HALCYON_TICKS;
            Set<LivingEntity> all = listeners(player, state, self, amp);
            for (LivingEntity e : all) {
                WeaponCombat.mark(e, "halcyon_note", until);
                if (drain) WeaponCombat.drain(e, until);
            }
            if (drain) return;
            for (int i = 1; i <= HALCYON_TICKS / HALCYON_GAP; i++) lasting(player, i * HALCYON_GAP, () -> all.forEach(e -> {
                if (e.isAlive() && e.level() == player.level()) heal(player, e, slow);
            }));
        }, apply);
    }

    private static void breaking(ServerPlayer player, WeaponStates.State state) {
        cooldown(player, BREAKING, at(player, BREAKING, BREAKING_COOLDOWN));
        double self = at(player, BREAKING, BREAKING_RADIUS) + wider(player, state), amp = self + (alpha(player, BREAKING) ? BREAKING_WIDE : 0.0D);
        song(player, state, BREAKING, GuitarMusic.BREAKING, n -> beat(player, state, self, amp, at(player, BREAKING, BREAKING_SELF), at(player, BREAKING, BREAKING_AMP)),
                () -> beat(player, state, self, amp, BREAKING_PRESS / 2, BREAKING_PRESS));
    }

    private static void beat(ServerPlayer player, WeaponStates.State state, double self, double amp, double selfPower, double ampPower) {
        List<LivingEntity> near = around(player, player.position(), self);
        rock(player, near, selfPower * boost(player, state));
        ring(player, ParticleTypes.FLAME, player.position(), self, 0.3D);
        if (state.amp == null) return;
        List<LivingEntity> far = around(player, state.ampPos, amp);
        rock(player, far, ampPower * boost(player, state));
        if (!far.isEmpty()) addHeat(player, state, HEAT_BEAT);
        wave(player, state.ampPos, amp);
        ring(player, ParticleTypes.FLAME, state.ampPos, amp, 0.3D);
        burst(player, ParticleTypes.EXPLOSION, state.ampPos.add(0, 0.6D, 0), 1, 0.4D, 0.0D);
    }

    private static void rock(ServerPlayer player, List<LivingEntity> targets, double power) {
        hitAll(player, targets, power(player, BREAKING, power), "breaking_beat");
        if (beta(player, BREAKING)) targets.forEach(CrowdControl::stagger);
    }

    // ---------- アンプを置くスキル ----------

    private static void solid(ServerPlayer player, WeaponStates.State state) {
        cooldown(player, SOLID, at(player, SOLID, SOLID_COOLDOWN));
        placeAt(player, state, aim(player, AMP_RANGE));
        strum(player);
        Vec3 center = state.ampPos;
        double radius = at(player, SOLID, SOLID_RADIUS) + wider(player, state);
        int ticks = at(player, SOLID, SOLID_TICKS);
        long until = now(player) + ticks;
        area(player, center, radius, BUFF, 30);
        GuitarMusic.play(player, GuitarMusic.SOLID);
        Set<LivingEntity> all = new LinkedHashSet<>(inside(player, center, radius));
        // 自分は、離れていても効く
        all.add(player);
        for (LivingEntity e : all) {
            WeaponCombat.guard(e, until, SOLID_GUARD);
            WeaponCombat.armor(e, until);
            WeaponCombat.mark(e, "solid_gain", until);
            if (alpha(player, SOLID)) WeaponCombat.shelter(e, ticks, 0.0F, true, false);
            if (beta(player, SOLID)) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 0, false, false, true));
            burst(player, ParticleTypes.WAX_ON, e.position().add(0, 1, 0), 14, 0.4D, 0.08D);
            ring(player, ParticleTypes.CRIT, e.position(), 0.8D, 0.2D);
        }
        addHeat(player, state, HEAT_SKILL);
        QuestLogic.onWeapon(player, "solid_gain", all.size());
        sound(player, center, SoundEvents.ANVIL_PLACE, 0.4F, 1.4F);
    }

    private static void lullaby(ServerPlayer player, WeaponStates.State state) {
        boolean longer = alpha(player, LULLABY);
        cooldown(player, LULLABY, beta(player, LULLABY) ? LULLABY_FAST : at(player, LULLABY, LULLABY_COOLDOWN));
        placeAt(player, state, aim(player, AMP_RANGE));
        strum(player);
        Vec3 center = state.ampPos;
        double radius = at(player, LULLABY, LULLABY_RADIUS) + wider(player, state);
        int count = 0;
        for (LivingEntity e : around(player, center, radius)) {
            if (CrowdControl.isStunned(e) || !CrowdControl.apply(e, CrowdControl.Type.SLEEP, longer ? LULLABY_LONG : at(player, LULLABY, LULLABY_TICKS))) continue;
            burst(player, ParticleTypes.WITCH, e.position().add(0, e.getBbHeight(), 0), 10, 0.3D, 0.02D);
            count++;
        }
        QuestLogic.onWeapon(player, "calm_lullaby", count);
        if (count > 0) addHeat(player, state, HEAT_SKILL);
        GuitarMusic.play(player, center, GuitarMusic.LULLABY);
        for (int i = 0; i < 6; i++) {
            int n = i;
            lasting(player, i * 5, () -> {
                ring(player, ParticleTypes.WITCH, center, radius * (n + 1) / 6.0D, 0.2D);
                notes(player, center.add(0, 1.0D, 0), 3, 1.2D);
            });
        }
    }

    private static void spiritCharge(ServerPlayer player, WeaponStates.State state) {
        cooldown(player, CHARGE, at(player, CHARGE, CHARGE_COOLDOWN));
        int ticks = at(player, CHARGE, CHARGE_TICKS) + (spirit(player, state) ? SPIRIT_LONGER : 0);
        state.chargeHeatUntil = now(player) + ticks;
        strum(player);
        GuitarMusic.play(player, GuitarMusic.CHARGE);
        QuestLogic.onWeapon(player, "spirit_charge", 1);
        for (int i = 0; i < 9; i++) {
            int n = i;
            lasting(player, i * 2, () -> spiralUp(player, ParticleTypes.FLAME, player.position(), 1.2D, 2.4D, n * 40.0F));
        }
        // α：少しずつ回復する
        if (alpha(player, CHARGE)) for (int i = 1; i <= ticks / 60; i++) lasting(player, i * 60, () -> heal(player, player, 1.0F));
    }
}
