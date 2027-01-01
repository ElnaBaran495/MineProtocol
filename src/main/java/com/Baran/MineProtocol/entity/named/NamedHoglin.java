package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.hoglin.HoglinBase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 紅森の暴君（ホグリン）：まっすぐ突進して、高くはね上げる。HPが半分を切ると2回続ける
public class NamedHoglin extends Monster implements NamedEnemy, HoglinBase {

    private final NamedCore core = new NamedCore(this, NamedKind.HOGLIN);
    private static final int WINDUP = 20, RUN = 24;
    private int time = -1, wait = 70, tusk;
    private boolean again;
    private Vec3 way = Vec3.ZERO;

    public NamedHoglin(EntityType<? extends NamedHoglin> type, Level level) {
        super(type, level);
        this.xpReward = 70;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 620.0D).add(Attributes.ATTACK_DAMAGE, 8.0D).add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ARMOR, 4.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.8D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1D, false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) {
            time = -1;
            return;
        }
        LivingEntity target = getTarget();
        if (time < 0) {
            if (--wait > 0 || target == null || !onGround() || distanceTo(target) > 15.0F || !hasLineOfSight(target)) return;
            time = 0;
            again = core.below(0.5F);
            core.sound(SoundEvents.HOGLIN_ANGRY, 0.6F);
            return;
        }
        time++;
        if (time <= WINDUP) {
            core.stand();
            if (target != null && time < WINDUP - 5) {
            way = target.position().subtract(position()).multiply(1, 0, 1);
            way = way.lengthSqr() < 1.0E-4D ? getLookAngle().multiply(1, 0, 1).normalize() : way.normalize();
            }
            core.face(position().add(way));
            if (time % 3 == 0) core.level().sendParticles(ParticleTypes.CLOUD, getX() - way.x * 1.5D, getY() + 0.2D, getZ() - way.z * 1.5D, 4, 0.3D, 0.1D, 0.3D, 0.02D);
            return;
        }
        core.face(position().add(way));
        setDeltaMovement(way.x * 0.85D, getDeltaMovement().y, way.z * 0.85D);
        if (time % 3 == 0) core.sound(SoundEvents.HOGLIN_STEP, 0.6F);
        boolean hit = target != null && target.distanceTo(this) < 2.6F;
        if (!hit && !horizontalCollision && time < WINDUP + RUN) return;
        if (hit) {
            level().broadcastEntityEvent(this, (byte) 4);
            core.blast(position().add(way), 2.8D, 11.0F, 0.95D, false);
            core.sound(SoundEvents.HOGLIN_ATTACK, 0.6F);
        }
        time = again ? WINDUP / 2 : -1;
        again = false;
        wait = 100;
    }

    // ---------- きばを振り上げる動き ----------

    @Override
    public boolean doHurtTarget(Entity target) {
        level().broadcastEntityEvent(this, (byte) 4);
        core.sound(SoundEvents.HOGLIN_ATTACK, 0.8F);
        return super.doHurtTarget(target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) tusk = 10;
        else super.handleEntityEvent(id);
    }

    @Override
    public void aiStep() {
        if (tusk > 0) tusk--;
        super.aiStep();
    }

    @Override
    public int getAttackAnimationRemainingTicks() {
        return tusk;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.HOGLIN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.HOGLIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HOGLIN_DEATH;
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
