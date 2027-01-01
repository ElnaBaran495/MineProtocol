package com.Baran.MineProtocol.entity.named;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

// 沼地の大王と灼熱の心臓で共通の技：高く跳んで、狙った場所を踏みつぶす
class Stomp {

    private static final int FLY = 24;

    private final NamedCore core;
    private final double radius;
    private final float damage;
    private final int fire;
    private int leap, wait = 100;
    private Vec3 goal = Vec3.ZERO;

    // fire：踏みつけた相手が燃える秒数
    Stomp(NamedCore core, double radius, float damage, int fire) {
        this.core = core;
        this.radius = radius;
        this.damage = damage;
        this.fire = fire;
    }

    void stop() {
        if (leap > 0) wait = 60;
        leap = 0;
    }

    void tick(LivingEntity target) {
        if (leap > 0) {
            Vec3 way = goal.subtract(core.mob.position()).multiply(1, 0, 1);
            core.mob.setDeltaMovement(way.x / Math.max(3, leap), core.mob.getDeltaMovement().y, way.z / Math.max(3, leap));
            core.mob.fallDistance = 0.0F;
            if (leap % 4 == 0) core.ring(goal, radius, core.dust);
            if (leap > 1) leap--;
            if (leap > FLY - 6 || !core.mob.onGround() && !core.mob.isInWater() && !core.mob.isInLava()) return;
            leap = 0;
            wait = core.below(0.5F) ? 90 : 140;
            core.ring(core.mob.position(), radius, core.dust);
            core.burst(core.dust, 60, radius * 0.4D);
            core.sound(SoundEvents.SLIME_ATTACK, 0.5F);
            core.sound(SoundEvents.GENERIC_EXPLODE, 0.6F);
            core.blast(core.mob.position(), radius, damage, 0.55D, false);
            if (fire > 0) for (Player player : core.level().getEntitiesOfClass(Player.class, new AABB(core.mob.position(), core.mob.position()).inflate(radius), e -> e.distanceTo(core.mob) <= radius)) player.setSecondsOnFire(fire);
            return;
        }
        if (--wait > 0 || target == null || !core.mob.onGround() || core.mob.distanceTo(target) > 18.0F) return;
        leap = FLY;
        goal = target.position();
        core.face(goal);
        core.mob.setDeltaMovement(0.0D, 1.0D, 0.0D);
        core.sound(SoundEvents.SLIME_JUMP, 0.5F);
    }
}
