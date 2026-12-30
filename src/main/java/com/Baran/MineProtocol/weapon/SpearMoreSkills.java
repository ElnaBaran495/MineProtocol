package com.Baran.MineProtocol.weapon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.Baran.MineProtocol.weapon.SkillTools.*;

// 槍の追加スキル（サーバー側）。数値の調整はこのファイルの上のほうだけでできる
public class SpearMoreSkills {

    // スキルの番号（WeaponKind の extras の順番）
    private static final int ZONE = 6, TRIGGER = 7, PREPARE = 8, BOLT = 9, CRUEL = 10, SPARK = 11, RAPID = 12, TORNADO = 13, RESONANCE = 14;

    // 配列は {G1, G2, G3, G4} の値。BOLT_POWER はためた段階、PREPARE_RATE は爆発させた刻印の数ごと
    private static final int[] ZONE_COOLDOWN = {900, 900, 800, 800}, ZONE_TICKS = {300, 400, 400, 400};
    private static final int ZONE_LONG = 500;
    private static final double ZONE_POWER = 0.6D, ZONE_RADIUS = 4.0D, ZONE_WIDE = 5.5D;

    private static final int[] TRIGGER_COOLDOWN = {1100, 1100, 1000, 1000}, TRIGGER_TICKS = {400, 500, 500, 500};
    private static final double TRIGGER_POWER = 1.3D, TRIGGER_CUT = 0.3D;
    private static final float TRIGGER_HEAL = 0.04F;

    private static final int[] PREPARE_COOLDOWN = {1300, 1300, 1200, 1200}, PREPARE_TICKS = {200, 300, 300, 300};
    private static final int PREPARE_FAST_COOLDOWN = 1100, PREPARE_LONG = 400, PREPARE_KEEP = 1200, PREPARE_MAX = 3;
    private static final double[] PREPARE_RATE = {0.2D, 0.35D, 0.5D, 0.7D};
    private static final double PREPARE_G4 = 0.2D, PREPARE_MORE = 0.25D;

    private static final int BOLT_COOLDOWN = 300, BOLT_STEP = 14, BOLT_FAST_STEP = 9;
    private static final double[] BOLT_POWER = {1.1D, 1.5D, 2.1D}, BOLT_WIDTH = {0.7D, 1.0D, 1.3D};
    private static final double BOLT_RANGE = 9.0D, BOLT_LONG = 12.0D, BOLT_WIDER = 0.4D;

    private static final int[] CRUEL_COOLDOWN = {500, 440, 440, 440};
    private static final int CRUEL_SLOW_COOLDOWN = 540, CRUEL_FAST_COOLDOWN = 340;
    private static final double[] CRUEL_POWER = {1.5D, 1.5D, 1.7D, 1.9D};
    private static final double CRUEL_NEXT = 0.5D;

    private static final int[] SPARK_COOLDOWN = {260, 260, 260, 200}, SPARK_SECONDS = {5, 5, 7, 7};
    private static final double SPARK_POWER = 1.2D, SPARK_STRONG = 1.5D, SPARK_AREA = 0.2D, SPARK_RADIUS = 3.4D, SPARK_WIDER = 1.2D, SPARK_NARROW = 0.8D;

    private static final int RAPID_COOLDOWN = 200, RAPID_HITS = 4, RAPID_LONG = 8;
    private static final double RAPID_POWER = 0.25D, RAPID_FINISH = 1.5D, RAPID_THUNDER = 0.4D, RAPID_THUNDER_MORE = 0.8D;

    private static final int[] TORNADO_COOLDOWN = {400, 400, 400, 300}, TORNADO_HITS = {2, 3, 4, 4};
    private static final int TORNADO_LONG = 6, TORNADO_GAP = 12;
    private static final double TORNADO_POWER = 0.5D, TORNADO_FINISH = 1.3D, TORNADO_WIDER = 1.0D;
    private static final double[] TORNADO_RADIUS = {3.2D, 3.2D, 3.2D, 4.2D};

    private static final int[] RESONANCE_COOLDOWN = {300, 300, 300, 260}, RESONANCE_TICKS = {300, 300, 400, 400};
    private static final double RESONANCE_POWER = 1.3D, RESONANCE_WAVE = 0.5D, RESONANCE_WIDER = 2.0D;
    private static final double[] RESONANCE_RADIUS = {4.0D, 6.0D, 6.0D, 6.0D};

    // ---------- 押す・離す ----------

    static void press(ServerPlayer player, WeaponStates.State state, int skill) {
        long now = now(player);
        switch (skill) {
            case ZONE -> {
                cooldown(player, ZONE, at(player, ZONE, ZONE_COOLDOWN));
                state.zoneUntil = now + (beta(player, ZONE) ? ZONE_LONG : at(player, ZONE, ZONE_TICKS));
                state.setCooldown(WeaponKind.SPEAR, 4, 0);
                buff(player, ParticleTypes.ELECTRIC_SPARK, SoundEvents.TRIDENT_RETURN, 1.2F);
            }
            case TRIGGER -> {
                cooldown(player, TRIGGER, at(player, TRIGGER, TRIGGER_COOLDOWN));
                state.triggerUntil = now + at(player, TRIGGER, TRIGGER_TICKS);
                buff(player, ParticleTypes.END_ROD, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F);
            }
            case PREPARE -> {
                cooldown(player, PREPARE, alpha(player, PREPARE) ? PREPARE_FAST_COOLDOWN : at(player, PREPARE, PREPARE_COOLDOWN));
                state.countUntil = now + (alpha(player, PREPARE) ? PREPARE_LONG : at(player, PREPARE, PREPARE_TICKS));
                state.countMarks = 0;
                state.readyUntil = 0;
                buff(player, ParticleTypes.ENCHANT, SoundEvents.BEACON_POWER_SELECT, 1.3F);
            }
            case BOLT -> {
                state.holding = BOLT;
                state.holdStart = now;
                sound(player, SoundEvents.TRIDENT_THUNDER, 2.0F);
            }
            case CRUEL -> cruel(player);
            case SPARK -> spark(player);
            case RAPID -> {
                cooldown(player, RAPID, RAPID_COOLDOWN);
                // G3から：押し続けている間、突きが増える
                if (grade(player, RAPID) >= 3) state.holding = RAPID;
                rapid(player, state, 0);
            }
            case TORNADO -> {
                cooldown(player, TORNADO, at(player, TORNADO, TORNADO_COOLDOWN));
                state.holding = TORNADO;
                state.holdStart = now;
            }
            case RESONANCE -> resonance(player);
        }
    }

    private static void buff(ServerPlayer player, net.minecraft.core.particles.ParticleOptions particle, net.minecraft.sounds.SoundEvent event, float pitch) {
        for (int i = 0; i < 3; i++) ring(player, particle, player.position(), 1.0D, 0.3D + i * 0.7D);
        motion(player, Motions.SPEAR_RAISE, 14);
        sound(player, event, pitch);
    }

    static void release(ServerPlayer player, WeaponStates.State state, int skill) {
        if (skill < WeaponKind.EXTRA || state.holding != skill) return;
        if (skill == RAPID) state.holding = -1;
        if (skill == BOLT) {
            int level = AxeSkills.chargeLevel(now(player) - state.holdStart, boltLevels(player), boltStep(player));
            state.holding = -1;
            bolt(player, level);
        }
        // トルネードスピンは、離したらすぐになぎ払う
        if (skill == TORNADO) state.holdStart = Math.min(state.holdStart, now(player) - TORNADO_GAP * (long) tornadoHits(player));
    }

    static void tick(ServerPlayer player, WeaponStates.State state, long now) {
        if (state.holding == BOLT) {
            int max = boltLevels(player), step = boltStep(player);
            long held = now - state.holdStart;
            AxeSkills.charging(player, held, max, step);
            keepMotion(player, held, Motions.SPEAR_CHARGE);
            if (now % 3 == 0) burst(player, ParticleTypes.ELECTRIC_SPARK, player.getEyePosition().add(player.getLookAngle()).add(0, -0.4D, 0), 2, 0.15D, 0.05D);
            if (held >= step * max + AxeSkills.CHARGE_WAIT) release(player, state, BOLT);
        }
        if (state.holding == TORNADO) tornado(player, state, now, now - state.holdStart);
        if (now < state.zoneUntil && now % 6 == 0) burst(player, ParticleTypes.ELECTRIC_SPARK, player.position().add(0, 0.8D, 0), 2, 0.4D, 0.05D);
        if (now < state.triggerUntil && now % 6 == 0) burst(player, ParticleTypes.END_ROD, player.position().add(0, 1.2D, 0), 1, 0.4D, 0.02D);
        if (state.countUntil != 0) counting(player, state, now);
    }

    // ---------- 自分を強くするスキル ----------

    static boolean zone(ServerPlayer player, WeaponStates.State state) {
        return now(player) < state.zoneUntil;
    }

    // ハンティングゾーンG4：投げる槍が3方向に増える
    static int throwCount(ServerPlayer player, WeaponStates.State state) {
        return zone(player, state) && grade(player, ZONE) >= 4 ? 3 : 1;
    }

    // ハンティングゾーン：投げた槍が当たった場所で、敵を引き寄せる衝撃波を出す。直接当たった敵には、引き寄せと刻印の爆発だけ
    static void zoneWave(ServerPlayer player, Vec3 center, List<LivingEntity> direct) {
        double radius = alpha(player, ZONE) ? ZONE_WIDE : ZONE_RADIUS;
        List<LivingEntity> targets = around(player, center, radius);
        hitAll(player, targets.stream().filter(e -> !direct.contains(e)).toList(), ZONE_POWER, null);
        for (LivingEntity e : targets) {
            SpearSkills.explode(player, e);
            pull(e, center, 1.2D);
            if (beta(player, ZONE)) CrowdControl.stagger(e);
        }
        for (int i = 3; i >= 1; i--) {
            double r = radius * i / 3.0D;
            later(player, (3 - i) * 2, () -> ring(player, ParticleTypes.ELECTRIC_SPARK, center, r, 0.5D));
        }
        sound(player, center, SoundEvents.TRIDENT_RIPTIDE_1, 0.8F, 1.4F);
    }

    // プリペアモード：爆発させた刻印を数え、時間がたつか3つになったら、攻撃スキルが1回ずつ強くなる
    private static void counting(ServerPlayer player, WeaponStates.State state, long now) {
        for (int i = 0; i <= state.countMarks && now % 4 == 0; i++) {
            burst(player, ParticleTypes.WAX_ON, player.position().add(Vec3.directionFromRotation(0, now * 6 + i * 90).scale(0.9D)).add(0, 1.6D, 0), 1, 0.0D, 0.0D);
        }
        if (now < state.countUntil && state.countMarks < PREPARE_MAX) return;
        state.countUntil = 0;
        state.readyRate = 1.0D + PREPARE_RATE[Math.min(PREPARE_MAX, state.countMarks)] + (grade(player, PREPARE) >= 4 ? PREPARE_G4 : 0.0D) + (beta(player, PREPARE) ? PREPARE_MORE : 0.0D);
        state.readyUntil = now + PREPARE_KEEP;
        state.readyUsed.clear();
        burst(player, ParticleTypes.TOTEM_OF_UNDYING, player.position().add(0, 1, 0), 25, 0.4D, 0.3D);
        sound(player, SoundEvents.PLAYER_LEVELUP, 1.4F);
    }

    // 槍のスキルを使うとき（WeaponSkills から呼ぶ）
    static void begin(ServerPlayer player, WeaponStates.State state, int skill) {
        double[] boost = state.boost(WeaponKind.SPEAR);
        state.spearSkill = WeaponKind.SPEAR.support(skill) ? -1 : skill;
        state.spearCut = false;
        boost[skill] = 1.0D;
        if (WeaponKind.SPEAR.support(skill) || now(player) >= state.readyUntil || !state.readyUsed.add(skill)) return;
        boost[skill] = state.readyRate;
        burst(player, ParticleTypes.WAX_ON, player.position().add(0, 1, 0), 12, 0.4D, 0.1D);
    }

    // 刻印を爆発させたとき（SpearSkills から呼ぶ）。返り値は、爆発の威力の倍率
    static double exploded(ServerPlayer player, WeaponStates.State state, LivingEntity target, int count) {
        long now = now(player);
        if (state.countUntil != 0) state.countMarks = Math.min(PREPARE_MAX, state.countMarks + count);
        if (now >= state.triggerUntil) return 1.0D;
        WeaponCombat.dull(target, 100);
        if (alpha(player, TRIGGER)) {
            player.heal(player.getMaxHealth() * TRIGGER_HEAL);
            burst(player, ParticleTypes.HEART, player.position().add(0, 1.8D, 0), 1, 0.3D, 0.0D);
        }
        if (beta(player, TRIGGER)) state.armorUntil = Math.max(state.armorUntil, now + 200);
        // G4：刻印を爆発させたスキルの、残りのクールタイムを減らす（1回使うごとに1度だけ）
        if (grade(player, TRIGGER) >= 4 && state.spearSkill >= 0 && !state.spearCut) {
            state.spearCut = true;
            long left = state.cooldowns(WeaponKind.SPEAR)[state.spearSkill] - now;
            if (left > 0) state.setCooldown(WeaponKind.SPEAR, state.spearSkill, now + Math.round(left * (1.0D - TRIGGER_CUT)));
        }
        return TRIGGER_POWER;
    }

    // ---------- 突くスキル ----------

    private static int boltLevels(ServerPlayer player) {
        return grade(player, BOLT) >= 3 ? 2 : 1;
    }

    private static int boltStep(ServerPlayer player) {
        return grade(player, BOLT) >= 4 ? BOLT_FAST_STEP : BOLT_STEP;
    }

    // スラストボルト：突いた先に、敵を貫通する雷を走らせる
    private static void bolt(ServerPlayer player, int level) {
        cooldown(player, BOLT, BOLT_COOLDOWN);
        double width = BOLT_WIDTH[level] + (grade(player, BOLT) >= 4 ? BOLT_WIDER : 0.0D);
        Vec3 from = player.getEyePosition().add(0, -0.4D, 0), look = player.getLookAngle();
        Vec3 to = clip(player, from, from.add(look.scale(alpha(player, BOLT) ? BOLT_LONG : BOLT_RANGE)));
        List<LivingEntity> targets = WeaponCombat.targets(player, new AABB(from, to).inflate(width + 0.7D)).stream().filter(e -> {
            AABB box = e.getBoundingBox().inflate(width);
            return box.contains(from) || box.clip(from, to).isPresent();
        }).toList();
        hitAll(player, targets, power(player, BOLT, BOLT_POWER[level]), null);
        for (LivingEntity e : targets) {
            if (grade(player, BOLT) >= 2) WeaponCombat.expose(e, 100);
            if (beta(player, BOLT) && level == boltLevels(player)) {
                SpearSkills.addMark(player, e);
                SpearSkills.addMark(player, e);
            }
            burst(player, ParticleTypes.ELECTRIC_SPARK, e.position().add(0, e.getBbHeight() / 2, 0), 15, 0.3D, 0.4D);
        }
        // 太いほど、たくさんの雷を描く
        for (int i = 0; i <= level * 2 + 1; i++) StaffSkills.bolt(player, from, to);
        burst(player, ParticleTypes.FLASH, from.add(look), 1, 0.0D, 0.0D);
        motion(player, Motions.SPEAR_THRUST, 11);
        sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.8F - level * 0.2F);
        sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 0.8F);
    }

    // クルーエルスラスト：強い突きで刻印を爆発させ、柄で追い打ちする
    private static void cruel(ServerPlayer player) {
        boolean marks = alpha(player, CRUEL), bind = beta(player, CRUEL);
        cooldown(player, CRUEL, marks ? CRUEL_SLOW_COOLDOWN : bind ? CRUEL_FAST_COOLDOWN : at(player, CRUEL, CRUEL_COOLDOWN));
        push(player, WeaponCombat.flatLook(player).scale(0.6D));
        later(player, 3, () -> {
            List<LivingEntity> targets = WeaponCombat.targetsInFront(player, 4.5D, 0.8D);
            hitAll(player, targets, power(player, CRUEL, at(player, CRUEL, CRUEL_POWER)), null);
            targets.forEach(e -> SpearSkills.explode(player, e));
            if (grade(player, CRUEL) >= 4) targets.forEach(CrowdControl::stagger);
            SpearSkills.thrust(player, 4.5D, 0.6F);
            sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.6F);
        });
        later(player, 13, () -> {
            List<LivingEntity> targets = WeaponCombat.targetsInFront(player, 4.0D, 0.4D);
            hitAll(player, targets, power(player, CRUEL, CRUEL_NEXT), null);
            for (LivingEntity e : targets) {
                if (marks) SpearSkills.fillMarks(player, e);
                else SpearSkills.addMark(player, e);
                if (bind) CrowdControl.apply(e, CrowdControl.Type.BIND, 60);
            }
            burst(player, ParticleTypes.SWEEP_ATTACK, player.position().add(WeaponCombat.flatLook(player).scale(2.0D)).add(0, 1, 0), 2, 0.4D, 0.0D);
            motion(player, Motions.SPEAR_BUTT, 11);
            sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F);
        });
    }

    // ラピッドスパーク：雷をまとった連続突き。最後の突きで刻印が爆発する
    private static void rapid(ServerPlayer player, WeaponStates.State state, int step) {
        hitAll(player, WeaponCombat.targetsInFront(player, 4.5D, 0.6D), power(player, RAPID, RAPID_POWER), null);
        SpearSkills.thrust(player, 4.0D, 1.3F + step * 0.07F);
        burst(player, ParticleTypes.ELECTRIC_SPARK, player.getEyePosition().add(player.getLookAngle().scale(2.5D)).add(0, -0.4D, 0), 8, 0.4D, 0.3D);
        int next = step + 1;
        if (next < RAPID_HITS || next < RAPID_LONG && state.holding == RAPID) {
            later(player, 3, () -> rapid(player, state, next));
            return;
        }
        if (state.holding == RAPID) state.holding = -1;
        later(player, 7, () -> {
            List<LivingEntity> targets = WeaponCombat.targetsInFront(player, 5.0D, 0.6D);
            push(player, WeaponCombat.flatLook(player).scale(0.5D));
            hitAll(player, targets, power(player, RAPID, RAPID_FINISH), null);
            for (LivingEntity e : targets) {
                SpearSkills.explode(player, e);
                if (grade(player, RAPID) >= 4) WeaponCombat.expose(e, 300);
                if (beta(player, RAPID)) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 0));
            }
            // G2から：いちばん近い敵のまわりにも雷が落ちる
            LivingEntity first = targets.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
            if (first != null && grade(player, RAPID) >= 2) {
                Vec3 center = first.position();
                hitAll(player, around(player, center, 3.0D), power(player, RAPID, alpha(player, RAPID) ? RAPID_THUNDER_MORE : RAPID_THUNDER), null);
                StaffSkills.bolt(player, center.add(0, 6, 0), center);
                sound(player, center, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8F, 1.7F);
            }
            SpearSkills.thrust(player, 5.0D, 0.7F);
            sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.8F);
        });
    }

    // レゾナンススピア：当てた敵の刻印を、まわりの敵にも付ける
    private static void resonance(ServerPlayer player) {
        boolean wide = alpha(player, RESONANCE), wave = beta(player, RESONANCE);
        cooldown(player, RESONANCE, at(player, RESONANCE, RESONANCE_COOLDOWN));
        SpearSkills.thrust(player, 4.5D, 0.9F);
        LivingEntity target = WeaponCombat.targetsInFront(player, 4.5D, 0.6D).stream().max(Comparator.comparingInt(SpearSkills::marks)).orElse(null);
        if (target == null) return;
        hitAll(player, List.of(target), power(player, RESONANCE, RESONANCE_POWER), null);
        int count = SpearSkills.marks(target);
        Vec3 center = target.position();
        double radius = at(player, RESONANCE, RESONANCE_RADIUS) + (wide ? RESONANCE_WIDER : 0.0D);
        ring(player, ParticleTypes.END_ROD, center, radius * 0.5D, 0.8D);
        later(player, 2, () -> ring(player, ParticleTypes.END_ROD, center, radius, 0.8D));
        sound(player, center, SoundEvents.BELL_RESONATE, 1.0F, 1.5F);
        if (count == 0) return;
        around(player, center, radius).stream().filter(e -> e != target).sorted(Comparator.comparingDouble(e -> e.distanceToSqr(target))).limit(wide ? 7 : wave ? 4 : 5).forEach(e -> {
            if (wave) hitAll(player, List.of(e), power(player, RESONANCE, RESONANCE_WAVE * count), null);
            SpearSkills.giveMarks(e, count, at(player, RESONANCE, RESONANCE_TICKS));
            burst(player, ParticleTypes.END_ROD, e.position().add(0, e.getBbHeight() / 2, 0), 8, 0.3D, 0.05D);
        });
    }

    // ---------- まわりに当たるスキル ----------

    // グランドスパーク：跳び上がって急降下し、雷の走るエリアを残す
    private static void spark(ServerPlayer player) {
        cooldown(player, SPARK, at(player, SPARK, SPARK_COOLDOWN));
        leap(player, WeaponCombat.flatLook(player).scale(0.35D).add(0, 0.95D, 0), 10, () -> {
            boolean bind = beta(player, SPARK);
            double radius = SPARK_RADIUS + (alpha(player, SPARK) ? SPARK_WIDER : bind ? -SPARK_NARROW : 0.0D);
            Vec3 center = player.position();
            List<LivingEntity> targets = around(player, center, radius);
            hitAll(player, targets, power(player, SPARK, SPARK_POWER * (bind ? SPARK_STRONG : 1.0D)), null);
            targets.forEach(e -> SpearSkills.explode(player, e));
            int seconds = at(player, SPARK, SPARK_SECONDS);
            boolean expose = grade(player, SPARK) >= 2;
            // エリアにあとから入った敵も、1回だけ拘束する
            Set<Integer> bound = new HashSet<>();
            for (int i = 0; i <= seconds; i++) {
                int n = i;
                lasting(player, i * 20, () -> {
                    List<LivingEntity> zone = around(player, center, radius);
                    if (n > 0) hitAll(player, zone, power(player, SPARK, SPARK_AREA), null);
                    if (expose) zone.forEach(e -> WeaponCombat.expose(e, 40));
                    if (bind) zone.stream().filter(e -> bound.add(e.getId())).forEach(e -> CrowdControl.apply(e, CrowdControl.Type.BIND, 60));
                    if (n % 2 == 0) sound(player, center, SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.4F, 1.8F);
                });
            }
            for (int i = 0; i < seconds * 5; i++) {
                lasting(player, i * 4, () -> {
                    disc(player, ParticleTypes.ELECTRIC_SPARK, center, radius, 10, 0.1D);
                    Vec3 a = center.add(Vec3.directionFromRotation(0, player.getRandom().nextFloat() * 360.0F).scale(radius)), b = center.add(Vec3.directionFromRotation(0, player.getRandom().nextFloat() * 360.0F).scale(radius));
                    StaffSkills.bolt(player, a.add(0, 0.4D, 0), b.add(0, 0.4D, 0));
                });
            }
            burst(player, ParticleTypes.EXPLOSION, center.add(0, 0.4D, 0), 3, 1.0D, 0.0D);
            StaffSkills.bolt(player, center.add(0, 8, 0), center);
            motion(player, Motions.SPEAR_SLAM, 14);
            sound(player, SoundEvents.TRIDENT_HIT_GROUND, 0.6F);
            sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.3F);
        });
        SpearSkills.diving(player);
        sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.9F);
    }

    private static int tornadoHits(ServerPlayer player) {
        return beta(player, TORNADO) ? TORNADO_LONG : at(player, TORNADO, TORNADO_HITS);
    }

    // トルネードスピン：頭の上で槍を回して竜巻を起こし、最後にまわりをなぎ払う
    private static void tornado(ServerPlayer player, WeaponStates.State state, long now, long held) {
        double radius = at(player, TORNADO, TORNADO_RADIUS) + (alpha(player, TORNADO) ? TORNADO_WIDER : 0.0D);
        state.armorUntil = Math.max(state.armorUntil, now + 5);
        if (now % 4 == 0) player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 8, 1, false, false));
        for (int i = 0; i < 8; i++) {
            Vec3 p = player.position().add(spinSide(player, held * 45 + i * 45).scale(radius * (0.4D + i * 0.075D))).add(0, i * 0.35D, 0);
            burst(player, i % 2 == 0 ? ParticleTypes.CLOUD : ParticleTypes.CRIT, p, 1, 0.05D, 0.0D);
        }
        keepSpin(player, held, 45.0F);
        if (held % 6 == 0) sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F);
        int hits = tornadoHits(player);
        if (held < TORNADO_GAP * (long) hits) {
            if (held % TORNADO_GAP != 0) return;
            List<LivingEntity> targets = around(player, player.position(), radius);
            hitAll(player, targets, power(player, TORNADO, TORNADO_POWER), null);
            targets.forEach(e -> pull(e, player.position(), 0.7D));
            if (grade(player, TORNADO) >= 4) targets.forEach(e -> SpearSkills.addMark(player, e));
            return;
        }
        state.holding = -1;
        later(player, 3, () -> {
            List<LivingEntity> targets = around(player, player.position(), radius);
            hitAll(player, targets, power(player, TORNADO, TORNADO_FINISH), null);
            targets.forEach(e -> SpearSkills.explode(player, e));
            for (int a = 0; a < 8; a++) burst(player, ParticleTypes.SWEEP_ATTACK, player.position().add(Vec3.directionFromRotation(0, a * 45).scale(radius * 0.75D)).add(0, 1, 0), 1, 0.0D, 0.0D);
            ring(player, ParticleTypes.CLOUD, player.position(), radius, 0.4D);
            turn(player, 1, 8);
            sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.7F);
        });
    }
}
