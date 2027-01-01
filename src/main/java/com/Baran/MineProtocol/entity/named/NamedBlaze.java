package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 煉獄の火守：地面を走る炎の柱を放つ。HPが半分を切ると3方向に増える
public class NamedBlaze extends Blaze implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.BLAZE);
    private static final int WINDUP = 22, STEPS = 10;
    private static final double RADIUS = 1.8D;
    private int time = -1, wait = 90;
    private Vec3 from = Vec3.ZERO, way = Vec3.ZERO;

    public NamedBlaze(EntityType<? extends NamedBlaze> type, Level level) {
        super(type, level);
        this.xpReward = 70;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Blaze.createAttributes().add(Attributes.MAX_HEALTH, 500.0D).add(Attributes.ATTACK_DAMAGE, 7.0D).add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.ARMOR, 3.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.6D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) {
            time = -1;
            return;
        }
        LivingEntity target = getTarget();
        if (time >= 0) {
            pillars();
            return;
        }
        if (--wait > 0 || target == null || distanceTo(target) > 18.0F || !hasLineOfSight(target)) return;
        time = 0;
        // 足元から、相手の高さの地面に沿って走る
        from = core.floor(new Vec3(getX(), target.getY(), getZ()));
        way = target.position().subtract(position()).multiply(1, 0, 1);
        way = way.lengthSqr() < 1.0E-4D ? getLookAngle().multiply(1, 0, 1).normalize() : way.normalize();
        core.sound(SoundEvents.BLAZE_AMBIENT, 0.5F);
    }

    private void pillars() {
        int lines = core.below(0.5F) ? 3 : 1;
        if (time < WINDUP) {
            // 走る道すじを、先に見せる
            if (time % 4 == 0) for (int line = 0; line < lines; line++) for (int i = 0; i < STEPS; i++) {
                Vec3 at = spot(line, lines, i);
                core.level().sendParticles(ParticleTypes.SMALL_FLAME, at.x, at.y + 0.1D, at.z, 2, 0.5D, 0.0D, 0.5D, 0.0D);
            }
        } else if ((time - WINDUP) % 2 == 0) {
            int step = (time - WINDUP) / 2;
            if (step >= STEPS) {
                time = -1;
                wait = 110;
                return;
            }
            for (int line = 0; line < lines; line++) {
                Vec3 at = spot(line, lines, step);
                core.level().sendParticles(ParticleTypes.FLAME, at.x, at.y + 1.0D, at.z, 30, 0.35D, 1.0D, 0.35D, 0.04D);
                core.level().sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.3D, at.z, 3, 0.3D, 0.1D, 0.3D, 0.0D);
                core.blast(at, RADIUS, 7.0F, 0.35D, false);
                core.burn(at, RADIUS, 4);
            }
            core.sound(spot(0, lines, step), SoundEvents.FIRECHARGE_USE, 0.6F + step * 0.05F);
        }
        time++;
    }

    private Vec3 spot(int line, int lines, int step) {
        return core.floor(from.add(way.yRot((line - (lines - 1) / 2.0F) * 0.5F).scale(1.5D + step * 1.7D)));
    }


    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        return data;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
        core.close();
    }
}
