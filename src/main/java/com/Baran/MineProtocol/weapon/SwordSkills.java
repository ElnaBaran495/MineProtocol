package com.Baran.MineProtocol.weapon;

import net.minecraft.world.level.Level;
import java.util.UUID;
import java.util.List;
import java.util.ArrayList;
import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

// 剣のスキル（サーバー側）。数値の調整はこのファイルの上のほうだけでできる
public class SwordSkills {

    public static final int COUNTER_WINDOW = 10;      // ガード成功から0.5秒
    private static final double COUNTER_POWER = 2.0D;
    // 配列は {G1, G2, G3, G4} の値
    private static final double CHARGE_POWER = 1.5D;
    private static final int[] CHARGE_TICKS = {8, 8, 12, 12}, CHARGE_COOLDOWN = {200, 200, 200, 140}, CHARGE_STUN = {30, 50, 50, 50};
    private static final double[] CRESCENT_POWER = {1.5D, 1.5D, 1.8D, 2.1D};
    private static final int CRESCENT_COOLDOWN = 120, CRESCENT_WINDOW = 25, CRESCENT_EXPOSE = 100;
    private static final int[] RAMPART_TICKS = {100, 100, 200, 200}, RAMPART_COOLDOWN = {500, 400, 400, 400};
    private static final int RAMPART_POWER_TICKS = 200;
    private static final double[] BIND_POWER = {1.2D, 1.2D, 1.2D, 1.6D}, BIND_RANGE = {12.0D, 12.0D, 12.0D, 18.0D}, BIND_WIDTH = {0.8D, 0.8D, 1.6D, 1.6D};
    private static final int BIND_COOLDOWN = 240;
    private static final int[] BIND_TICKS = {60, 90, 90, 90};
    // ブレイクスラッシュの強化：G2は3回目ごとに突き、G3は当てるとゲージの減りが小さくなる
    private static final double THRUST_POWER = 1.5D, THRUST_RANGE = 4.5D;
    private static final int STEADY_TICKS = 100;
    // α・β
    private static final double[] FOLLOW_POWER = {1.0D, 1.5D};
    private static final int FOLLOW_WINDOW = 20;
    private static final double CHARGE_BETA_COOLDOWN = 0.8D;
    private static final double CRESCENT_WIDE = 5.5D, CRESCENT_STAY_POWER = 0.3D;
    private static final int CRESCENT_STAY_HITS = 4;
    private static final double WARD_RADIUS = 3.0D, RAMPART_WAVE_POWER = 0.6D, RAMPART_WAVE_RADIUS = 4.5D;
    private static final int RAMPART_WAVE_MAX = 6;
    private static final double BIND_MORE_POWER = 0.6D, BIND_STAY_POWER = 0.25D;
    private static final int BIND_STAY_HITS = 6;

    // ランパートα：地面に置いた盾。中にいる味方は、敵の攻撃を受けない
    private record Ward(UUID owner, Level level, Vec3 pos, long until) {
    }

    private static final List<Ward> WARDS = new ArrayList<>();

    public static void press(ServerPlayer player, int skill) {
        WeaponStates.State state = WeaponStates.get(player);
        long now = player.level().getGameTime();
        if (skill == 1 && now < state.crescentUntil) {
            state.crescentUntil = 0;
            crescent(player, true);
            return;
        }
        // シールドチャージα：突進のあと、続けて2回まで斬れる
        if (skill == 0 && now < state.followUntil && now >= state.chargeUntil) {
            follow(player, state, now);
            return;
        }
        if (SwordMoreSkills.follow(player, state, skill, now)) return;
        if (!state.ready(WeaponKind.SWORD, skill, now) || now < state.rampartUntil || state.holding != -1) return;
        if (skill >= WeaponKind.EXTRA) {
            SwordMoreSkills.press(player, state, skill, now);
            return;
        }
        // シールドチャージとランパートは盾を使うので、割れている間は出せない
        if ((skill == 0 || skill == 2) && state.broken()) return;
        switch (skill) {
            case 0 -> {
                player.stopUsingItem();
                state.chargeHit.clear();
                state.chargeUntil = now + SkillTools.at(player, 0, CHARGE_TICKS);
                startCooldown(player, state, 0, now, (int) (SkillTools.at(player, 0, CHARGE_COOLDOWN) * (SkillTools.beta(player, 0) ? CHARGE_BETA_COOLDOWN : 1.0D)));
                state.followStep = 0;
                state.followUntil = SkillTools.alpha(player, 0) ? state.chargeUntil + FOLLOW_WINDOW : 0;
                sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.7F);
            }
            case 1 -> {
                state.crescentUntil = now + CRESCENT_WINDOW;
                startCooldown(player, state, 1, now, CRESCENT_COOLDOWN);
                crescent(player, false);
            }
            case 2 -> {
                if (SkillTools.alpha(player, 2)) {
                    WARDS.removeIf(w -> w.owner.equals(player.getUUID()));
                    WARDS.add(new Ward(player.getUUID(), player.level(), player.position(), now + SkillTools.at(player, 2, RAMPART_TICKS)));
                    SkillTools.area(player, player.position(), WARD_RADIUS, SkillTools.BUFF, SkillTools.at(player, 2, RAMPART_TICKS));
                } else {
                    state.rampartUntil = now + SkillTools.at(player, 2, RAMPART_TICKS);
                    state.rampartCount = 0;
                }
                startCooldown(player, state, 2, now, SkillTools.at(player, 2, RAMPART_COOLDOWN));
                sound(player, SoundEvents.ARMOR_EQUIP_NETHERITE, 0.7F);
            }
            case 3 -> {
                startCooldown(player, state, 3, now, BIND_COOLDOWN);
                bindSlash(player, true);
                // α：続けて2回、斬撃を飛ばす
                if (SkillTools.alpha(player, 3)) for (int i = 1; i <= 2; i++) SkillTools.later(player, i * 6, () -> bindSlash(player, false));
            }
        }
    }

    // スキル系のプラグ：強撃は威力を上げ、短縮はクールタイムを減らす
    private static double power(ServerPlayer player, int skill, double base) {
        return base * (1.0D + WeaponData.skillBonus(SkillTools.gear(player), skill, true));
    }

    private static void startCooldown(ServerPlayer player, WeaponStates.State state, int skill, long now, int ticks) {
        state.setCooldown(WeaponKind.SWORD, skill, now + Math.round(ticks * (1.0D - WeaponData.skillBonus(SkillTools.gear(player), skill, false))));
    }

    // ランパートはキーを離すと終わる
    public static void release(ServerPlayer player, int skill) {
        WeaponStates.State state = WeaponStates.get(player);
        SwordMoreSkills.release(player, state, skill);
        if (skill != 2) return;
        if (state.rampartUntil != 0) {
            state.rampartUntil = 0;
            state.dirty = true;
        }
    }

    public static void tick(ServerPlayer player, WeaponStates.State state) {
        long now = player.level().getGameTime();
        SwordMoreSkills.tick(player, state, now);
        if (now < state.chargeUntil) chargeTick(player, state);
        if (now < state.rampartUntil) rampartTick(player, now);
        else if (state.rampartCount > 0) rampartWave(player, state);
    }

    // ガードに成功した直後の反撃。踏み込みながら、まわりをなぎ払う
    public static void counter(ServerPlayer player) {
        WeaponStates.State state = WeaponStates.get(player);
        // 通信の遅れの分だけ、少し長めに待つ
        if (state.counterUntil == 0 || player.level().getGameTime() > state.counterUntil + 6 || state.broken()) return;
        state.counterUntil = 0;
        state.dirty = true;
        player.stopUsingItem();
        Vec3 look = WeaponCombat.flatLook(player);
        push(player, look.scale(0.6D));
        int hits = 0;
        for (LivingEntity e : WeaponCombat.targets(player, player.getBoundingBox().inflate(SwordMoreSkills.counterRange(player, state), 1.0D, SwordMoreSkills.counterRange(player, state)))) {
            if (!WeaponCombat.skillHit(player, e, COUNTER_POWER)) continue;
            hits++;
            e.knockback(0.6D, player.getX() - e.getX(), player.getZ() - e.getZ());
        }
        QuestLogic.onWeapon(player, "counter_slash", hits);
        ring(player, 2.2D);
        // まわり全部に当たるので、体ごと1周してなぎ払う
        SkillTools.turn(player, 1, 8);
        sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.8F);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F);
    }

    // 左クリックで当てたとき。G2からは3回目ごとに、奥の敵まで届く突きになる
    static void normal(ServerPlayer player, WeaponStates.State state, Entity target) {
        if (SkillTools.base(player, 0) < 2) return;
        int step = WeaponSkills.nextStep(player, state);
        state.chain = (step + 1) % 3;
        if (step != 2) return;
        state.meleeMult = (float) THRUST_POWER;
        SkillTools.motion(player, Motions.SWORD_THRUST, 10);
        SkillTools.later(player, 1, () -> {
            SkillTools.hitAll(player, WeaponCombat.targetsInFront(player, THRUST_RANGE, 0.9D).stream().filter(e -> e != target).toList(), THRUST_POWER, null);
            Vec3 look = player.getLookAngle(), from = player.getEyePosition().add(0, -0.4D, 0);
            for (double d = 1.0D; d <= THRUST_RANGE; d += 0.4D) SkillTools.burst(player, ParticleTypes.END_ROD, from.add(look.scale(d)), 2, 0.05D, 0.01D);
            sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 1.3F);
        });
    }

    static void normalHit(ServerPlayer player, WeaponStates.State state, long now) {
        if (SkillTools.base(player, 0) >= 3) state.steadyUntil = now + STEADY_TICKS;
    }

    // シールドチャージαの続き。1回目は横なぎ、2回目は強い斬り下ろし
    private static void follow(ServerPlayer player, WeaponStates.State state, long now) {
        boolean last = state.followStep == 1;
        state.followUntil = last ? 0 : now + FOLLOW_WINDOW;
        double power = power(player, 0, FOLLOW_POWER[state.followStep++]);
        push(player, WeaponCombat.flatLook(player).scale(0.4D));
        int hits = 0;
        for (LivingEntity e : WeaponCombat.targetsInFront(player, 3.8D, 0.1D)) if (WeaponCombat.skillHit(player, e, power)) hits++;
        QuestLogic.onWeapon(player, "shield_charge", hits);
        ring(player, last ? 2.6D : 2.0D);
        if (last) SkillTools.burst(player, ParticleTypes.EXPLOSION, player.position().add(WeaponCombat.flatLook(player).scale(2.0D)).add(0, 1, 0), 2, 0.5D, 0.0D);
        SkillTools.motion(player, last ? Motions.SWORD_CLEAVE : Motions.SWORD_SWEEP, 10);
        sound(player, last ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_SWEEP, last ? 0.7F : 1.1F);
    }

    // ランパートα：置いた盾の見た目と、時間切れ。どの武器を持っていても呼ばれる
    public static void wardTick(ServerPlayer player, long now) {
        if (WARDS.isEmpty()) return;
        WARDS.removeIf(w -> w.owner.equals(player.getUUID()) && (now >= w.until || w.level != player.level()));
        if (now % 5 != 0) return;
        for (Ward w : WARDS) {
            if (!w.owner.equals(player.getUUID())) continue;
            SkillTools.ring(player, ParticleTypes.ENCHANTED_HIT, w.pos, WARD_RADIUS, 0.2D);
            SkillTools.ring(player, ParticleTypes.ENCHANTED_HIT, w.pos, WARD_RADIUS, 1.2D);
            SkillTools.ring(player, ParticleTypes.END_ROD, w.pos, WARD_RADIUS * 0.7D, 2.4D);
        }
    }

    // 置いた盾の中にいるか
    public static boolean warded(LivingEntity entity) {
        long now = entity.level().getGameTime();
        for (Ward w : WARDS) if (w.level == entity.level() && now < w.until && entity.distanceToSqr(w.pos) <= WARD_RADIUS * WARD_RADIUS + 1.0D) return true;
        return false;
    }

    public static void forgetWards(ServerPlayer player) {
        WARDS.removeIf(w -> w.owner.equals(player.getUUID()));
    }

    // ランパートβ：終わったとき、防いだ回数だけ強い衝撃波を出す
    private static void rampartWave(ServerPlayer player, WeaponStates.State state) {
        int count = Math.min(RAMPART_WAVE_MAX, state.rampartCount);
        state.rampartCount = 0;
        for (LivingEntity e : SkillTools.around(player, player.position(), RAMPART_WAVE_RADIUS)) {
            WeaponCombat.skillHit(player, e, power(player, 2, RAMPART_WAVE_POWER * count));
        }
        for (int i = 1; i <= 3; i++) {
            double r = i * 1.5D;
            SkillTools.later(player, i, () -> SkillTools.ring(player, ParticleTypes.END_ROD, player.position(), r, 0.6D));
        }
        SkillTools.burst(player, ParticleTypes.EXPLOSION, player.position().add(0, 1, 0), 1 + count / 2, 1.0D, 0.0D);
        SkillTools.motion(player, Motions.SWORD_BASH, 8);
        SkillTools.sound(player, player.position(), SoundEvents.GENERIC_EXPLODE, 0.8F, 1.5F);
    }

    private static void crescent(ServerPlayer player, boolean second) {
        int hits = 0;
        boolean wide = SkillTools.alpha(player, 1);
        // β：斬った場所に光の刃が残る
        if (SkillTools.beta(player, 1)) {
            Vec3 center = player.position().add(WeaponCombat.flatLook(player).scale(2.4D));
            for (int i = 1; i <= CRESCENT_STAY_HITS; i++) {
                int n = i;
                SkillTools.lasting(player, i * 8, () -> {
                    SkillTools.hitAll(player, SkillTools.around(player, center, 2.4D), power(player, 1, CRESCENT_STAY_POWER), null);
                    SkillTools.ring(player, ParticleTypes.END_ROD, center, 1.8D, 0.6D + n % 2 * 0.6D);
                    SkillTools.burst(player, ParticleTypes.SWEEP_ATTACK, center.add(0, 1, 0), 2, 0.8D, 0.0D);
                });
            }
        }
        for (LivingEntity e : WeaponCombat.targetsInFront(player, wide ? CRESCENT_WIDE : 4.0D, wide ? 0.0D : 0.3D)) {
            if (!WeaponCombat.skillHit(player, e, power(player, 1, SkillTools.at(player, 1, CRESCENT_POWER)))) continue;
            hits++;
            // G2から：光が残り、武器で受けるダメージが増える
            if (SkillTools.grade(player, 1) >= 2) {
                WeaponCombat.expose(e, CRESCENT_EXPOSE);
                SkillTools.burst(player, ParticleTypes.END_ROD, e.position().add(0, e.getBbHeight() / 2, 0), 8, 0.3D, 0.05D);
            }
        }
        QuestLogic.onWeapon(player, "crescent_light", hits);
        ServerLevel level = player.serverLevel();
        // 2段目は左右逆に、少し高く描く
        for (int i = -5; i <= 5; i++) {
            Vec3 dir = Vec3.directionFromRotation(0, player.getYRot() + i * (wide ? 18 : 13));
            double height = 1.0D + (second ? -i : i) * 0.08D;
            Vec3 p = player.position().add(dir.scale(wide ? 4.0D : 2.8D)).add(0, height, 0);
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.01);
            if (i % 5 == 0) level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        SkillTools.motion(player, second ? Motions.SWORD_SWEEP_BACK : Motions.SWORD_SWEEP, 11);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, second ? 1.2F : 0.9F);
    }

    private static void chargeTick(ServerPlayer player, WeaponStates.State state) {
        Vec3 look = WeaponCombat.flatLook(player);
        SkillTools.keepMotion(player, player.level().getGameTime(), Motions.SWORD_RUSH);
        push(player, new Vec3(look.x * 1.1D, Math.min(0.0D, player.getDeltaMovement().y), look.z * 1.1D));
        for (LivingEntity e : WeaponCombat.targets(player, player.getBoundingBox().expandTowards(look).inflate(0.7D, 0.3D, 0.7D))) {
            if (!state.chargeHit.add(e.getId())) continue;
            if (WeaponCombat.skillHit(player, e, power(player, 0, CHARGE_POWER))) QuestLogic.onWeapon(player, "shield_charge", 1);
            CrowdControl.apply(e, CrowdControl.Type.STUN, SkillTools.at(player, 0, CHARGE_STUN));
            sound(player, SoundEvents.SHIELD_BLOCK, 0.7F);
        }
        player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.3D, player.getZ(), 3, 0.2, 0.1, 0.2, 0.02);
    }

    // ランパートで防いだとき。G4なら10秒間、与えるダメージが1.2倍になる
    public static void rampartBlocked(ServerPlayer player, WeaponStates.State state, long now) {
        if (SkillTools.grade(player, 2) < 4) return;
        if (now >= state.guardPowerUntil) SkillTools.ring(player, ParticleTypes.WAX_ON, player.position(), 1.2D, 1.0D);
        state.guardPowerUntil = now + RAMPART_POWER_TICKS;
    }

    private static void rampartTick(ServerPlayer player, long now) {
        player.fallDistance = 0;
        if (now % 3 != 0) return;
        Vec3 look = WeaponCombat.flatLook(player), side = new Vec3(-look.z, 0, look.x);
        Vec3 center = player.position().add(look.scale(1.3D));
        for (int w = -3; w <= 3; w++) {
            for (int h = 0; h <= 5; h++) {
                if (Math.abs(w) < 3 && h > 0 && h < 5 && (w + h) % 2 != 0) continue;
                Vec3 p = center.add(side.scale(w * 0.42D)).add(0, 0.1D + h * 0.5D, 0);
                player.serverLevel().sendParticles(ParticleTypes.ENCHANTED_HIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
        }
    }

    // 敵を貫通する斬撃。ブロックに当たったところで止まる
    // first でないほう（αの2回目と3回目）は、弱いかわりに拘束の回数を使わない
    private static void bindSlash(ServerPlayer player, boolean first) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.getEyePosition().add(0, -0.3D, 0);
        Vec3 look = player.getLookAngle();
        Vec3 to = level.clip(new ClipContext(from, from.add(look.scale(SkillTools.at(player, 3, BIND_RANGE))), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        int hits = 0;
        double width = SkillTools.at(player, 3, BIND_WIDTH);
        for (LivingEntity e : WeaponCombat.targets(player, new AABB(from, to).inflate(width + 0.7D))) {
            if (e.getBoundingBox().inflate(width).clip(from, to).isEmpty() && !e.getBoundingBox().inflate(width).contains(from)) continue;
            if (WeaponCombat.skillHit(player, e, power(player, 3, SkillTools.at(player, 3, BIND_POWER) * (first ? 1.0D : BIND_MORE_POWER)))) hits++;
            if (first) CrowdControl.apply(e, CrowdControl.Type.BIND, SkillTools.at(player, 3, BIND_TICKS));
        }
        QuestLogic.onWeapon(player, "bind_slash", hits);
        double length = from.distanceTo(to);
        // β：通り道に斬撃が残り、しばらく当たり続ける
        if (SkillTools.beta(player, 3)) {
            for (int i = 1; i <= BIND_STAY_HITS; i++) {
                SkillTools.lasting(player, i * 10, () -> {
                    List<LivingEntity> line = WeaponCombat.targets(player, new AABB(from, to).inflate(width + 0.7D)).stream()
                            .filter(e -> e.getBoundingBox().inflate(width).contains(from) || e.getBoundingBox().inflate(width).clip(from, to).isPresent()).toList();
                    SkillTools.hitAll(player, line, power(player, 3, BIND_STAY_POWER), null);
                    for (double d = 1.0D; d < length; d += 1.5D) SkillTools.burst(player, ParticleTypes.ENCHANTED_HIT, from.add(look.scale(d)), 3, 0.4D * width, 0.0D);
                });
            }
        }
        for (double d = 1.0D; d < length; d += 1.0D) {
            Vec3 p = from.add(look.scale(d));
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, p.x, p.y, p.z, 3, 0.4 * width, 0.2, 0.4 * width, 0.0);
        }
        SkillTools.motion(player, first ? Motions.SWORD_SLASH : Motions.SWORD_RETURN, first ? 10 : 7);
        sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 0.7F);
        sound(player, SoundEvents.CHAIN_PLACE, 0.8F);
    }

    private static void ring(ServerPlayer player, double radius) {
        for (int i = 0; i < 12; i++) {
            Vec3 p = player.position().add(Vec3.directionFromRotation(0, i * 30).scale(radius)).add(0, 1.0D, 0);
            player.serverLevel().sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0.1);
            if (i % 3 == 0) player.serverLevel().sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    // サーバーからプレイヤーを動かす
    private static void push(ServerPlayer player, Vec3 motion) {
        player.setDeltaMovement(motion);
        player.hurtMarked = true;
    }

    private static void sound(ServerPlayer player, SoundEvent event, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), event, SoundSource.PLAYERS, SkillTools.VOLUME, pitch);
    }
}
