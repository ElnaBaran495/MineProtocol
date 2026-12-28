package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.quest.QuestLogic;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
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

    public static void press(ServerPlayer player, int skill) {
        WeaponStates.State state = WeaponStates.get(player);
        long now = player.level().getGameTime();
        if (skill == 1 && now < state.crescentUntil) {
            state.crescentUntil = 0;
            crescent(player, true);
            return;
        }
        if (!state.ready(WeaponKind.SWORD, skill, now) || now < state.rampartUntil) return;
        // シールドチャージとランパートは盾を使うので、割れている間は出せない
        if ((skill == 0 || skill == 2) && state.broken()) return;
        switch (skill) {
            case 0 -> {
                player.stopUsingItem();
                state.chargeHit.clear();
                state.chargeUntil = now + SkillTools.at(player, 0, CHARGE_TICKS);
                startCooldown(player, state, 0, now, SkillTools.at(player, 0, CHARGE_COOLDOWN));
                sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.7F);
            }
            case 1 -> {
                state.crescentUntil = now + CRESCENT_WINDOW;
                startCooldown(player, state, 1, now, CRESCENT_COOLDOWN);
                crescent(player, false);
            }
            case 2 -> {
                state.rampartUntil = now + SkillTools.at(player, 2, RAMPART_TICKS);
                startCooldown(player, state, 2, now, SkillTools.at(player, 2, RAMPART_COOLDOWN));
                sound(player, SoundEvents.ARMOR_EQUIP_NETHERITE, 0.7F);
            }
            case 3 -> {
                startCooldown(player, state, 3, now, BIND_COOLDOWN);
                bindSlash(player);
            }
        }
    }

    // スキル系のプラグ：強撃は威力を上げ、短縮はクールタイムを減らす
    private static double power(ServerPlayer player, int skill, double base) {
        return base * (1.0D + WeaponData.skillBonus(player.getMainHandItem(), skill, true));
    }

    private static void startCooldown(ServerPlayer player, WeaponStates.State state, int skill, long now, int ticks) {
        state.setCooldown(WeaponKind.SWORD, skill, now + Math.round(ticks * (1.0D - WeaponData.skillBonus(player.getMainHandItem(), skill, false))));
    }

    // ランパートはキーを離すと終わる
    public static void release(ServerPlayer player, int skill) {
        if (skill != 2) return;
        WeaponStates.State state = WeaponStates.get(player);
        if (state.rampartUntil != 0) {
            state.rampartUntil = 0;
            state.dirty = true;
        }
    }

    public static void tick(ServerPlayer player, WeaponStates.State state) {
        long now = player.level().getGameTime();
        if (now < state.chargeUntil) chargeTick(player, state);
        if (now < state.rampartUntil) rampartTick(player, now);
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
        for (LivingEntity e : WeaponCombat.targets(player, player.getBoundingBox().inflate(3.0D, 1.0D, 3.0D))) {
            if (!WeaponCombat.skillHit(player, e, COUNTER_POWER)) continue;
            hits++;
            e.knockback(0.6D, player.getX() - e.getX(), player.getZ() - e.getZ());
        }
        QuestLogic.onWeapon(player, "counter_slash", hits);
        ring(player, 2.2D);
        player.swing(InteractionHand.MAIN_HAND, true);
        sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.8F);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F);
    }

    private static void crescent(ServerPlayer player, boolean second) {
        int hits = 0;
        for (LivingEntity e : WeaponCombat.targetsInFront(player, 4.0D, 0.3D)) {
            if (!WeaponCombat.skillHit(player, e, power(player, 1, SkillTools.at(player, 1, CRESCENT_POWER)))) continue;
            hits++;
            // G2から：光が残り、武器で受けるダメージが増える
            if (SkillTools.grade(player, 1) >= 2) {
                e.getPersistentData().putLong(WeaponCombat.EXPOSED, player.level().getGameTime() + CRESCENT_EXPOSE);
                SkillTools.burst(player, ParticleTypes.END_ROD, e.position().add(0, e.getBbHeight() / 2, 0), 8, 0.3D, 0.05D);
            }
        }
        QuestLogic.onWeapon(player, "crescent_light", hits);
        ServerLevel level = player.serverLevel();
        // 2段目は左右逆に、少し高く描く
        for (int i = -5; i <= 5; i++) {
            Vec3 dir = Vec3.directionFromRotation(0, player.getYRot() + i * 13);
            double height = 1.0D + (second ? -i : i) * 0.08D;
            Vec3 p = player.position().add(dir.scale(2.8D)).add(0, height, 0);
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.01);
            if (i % 5 == 0) level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        player.swing(InteractionHand.MAIN_HAND, true);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, second ? 1.2F : 0.9F);
    }

    private static void chargeTick(ServerPlayer player, WeaponStates.State state) {
        Vec3 look = WeaponCombat.flatLook(player);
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
    private static void bindSlash(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.getEyePosition().add(0, -0.3D, 0);
        Vec3 look = player.getLookAngle();
        Vec3 to = level.clip(new ClipContext(from, from.add(look.scale(SkillTools.at(player, 3, BIND_RANGE))), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        int hits = 0;
        double width = SkillTools.at(player, 3, BIND_WIDTH);
        for (LivingEntity e : WeaponCombat.targets(player, new AABB(from, to).inflate(width + 0.7D))) {
            if (e.getBoundingBox().inflate(width).clip(from, to).isEmpty() && !e.getBoundingBox().inflate(width).contains(from)) continue;
            if (WeaponCombat.skillHit(player, e, power(player, 3, SkillTools.at(player, 3, BIND_POWER)))) hits++;
            CrowdControl.apply(e, CrowdControl.Type.BIND, SkillTools.at(player, 3, BIND_TICKS));
        }
        QuestLogic.onWeapon(player, "bind_slash", hits);
        double length = from.distanceTo(to);
        for (double d = 1.0D; d < length; d += 1.0D) {
            Vec3 p = from.add(look.scale(d));
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, p.x, p.y, p.z, 3, 0.4 * width, 0.2, 0.4 * width, 0.0);
        }
        player.swing(InteractionHand.MAIN_HAND, true);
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
