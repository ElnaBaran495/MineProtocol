package com.Baran.MineProtocol.entity.named;

import com.Baran.MineProtocol.entity.LandFox;
import com.Baran.MineProtocol.entity.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

// 草原の早駆け（ランドフォックス）：続けて飛びかかる。HPが減ると、遠吠えで仲間を呼ぶ
public class NamedLandFox extends LandFox implements NamedEnemy {

    private static final EntityDataAccessor<Boolean> CROUCH = SynchedEntityData.defineId(NamedLandFox.class, EntityDataSerializers.BOOLEAN);
    private static final int AIM = 12, FLY = 11;
    private static final double RADIUS = 2.4D;

    private final NamedCore core = new NamedCore(this, NamedKind.LAND_FOX);
    // 構えている間は aim、飛んでいる間は fly が進む
    private int aim, fly, left, called, wait = 70;
    private Vec3 goal = Vec3.ZERO;

    public NamedLandFox(EntityType<? extends NamedLandFox> type, Level level) {
        super(type, level);
        this.xpReward = 40;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LandFox.createAttributes().add(Attributes.MAX_HEALTH, 440.0D).add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D).add(Attributes.KNOCKBACK_RESISTANCE, 0.6D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    // 普通の飛びつきは、技とぶつかるのではずす
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(goal -> goal instanceof LeapAtTargetGoal);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CROUCH, false);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    public float size() {
        return 2.25F;
    }

    @Override
    public boolean crouching() {
        return entityData.get(CROUCH);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isRemoved()) return;
        if (!core.tick()) {
            stop(50);
            return;
        }
        if (called < 2 && core.below(called == 0 ? 0.66F : 0.33F)) {
            called++;
            core.sound(SoundEvents.FOX_SCREECH, 0.7F);
            core.call(ModEntities.LAND_FOX.get(), 3);
        }
        LivingEntity target = getTarget();
        if (fly > 0) {
            fly();
            return;
        }
        if (aim > 0) {
            aim(target);
            return;
        }
        if (--wait > 0 || target == null || !onGround() || distanceTo(target) > 12.0F || !hasLineOfSight(target)) return;
        left = core.below(0.5F) ? 5 : 3;
        ready();
        core.sound(SoundEvents.FOX_AGGRO, 0.7F);
    }

    private void ready() {
        aim = AIM;
        entityData.set(CROUCH, true);
    }

    private void stop(int rest) {
        if (aim > 0 || fly > 0) wait = rest;
        aim = fly = 0;
        entityData.set(CROUCH, false);
    }

    // 体を低くして構える。飛ぶ4ティック前に、落ちる場所が決まる
    private void aim(LivingEntity target) {
        core.stand();
        if (target == null) {
            stop(40);
            return;
        }
        if (aim > 4) {
            Vec3 way = target.position().subtract(position());
            goal = way.length() > 9.0D ? core.floor(position().add(way.normalize().scale(9.0D))) : target.position();
        }
        core.face(goal);
        if (aim % 3 == 0) core.ring(goal, RADIUS, core.dust);
        if (--aim > 0) return;
        entityData.set(CROUCH, false);
        fly = 1;
        setDeltaMovement(0.0D, 0.46D + Math.max(0.0D, goal.y - getY()) * 0.12D, 0.0D);
        core.sound(SoundEvents.FOX_BITE, 0.7F);
    }

    private void fly() {
        fly++;
        fallDistance = 0.0F;
        Vec3 way = goal.subtract(position()).multiply(1, 0, 1).scale(1.0D / Math.max(2, FLY - fly));
        setDeltaMovement(way.x, getDeltaMovement().y, way.z);
        core.face(goal);
        // 着地するか、段差などで降りられないまま時間がたったら終わり
        if (fly < 5 || !onGround() && !isInWater() && fly < 30) return;
        fly = 0;
        core.ring(position(), RADIUS, core.dust);
        core.level().sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2D, getZ(), 16, 0.8D, 0.1D, 0.8D, 0.05D);
        core.blast(position(), RADIUS, 7.0F, 0.25D, false);
        core.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F);
        if (--left > 0) ready();
        else wait = 100;
    }

    // ---------- 普通のランドフォックスと違うところ ----------

    @Override
    protected float notice() {
        return 40.0F;
    }

    // 夜になっても、戦っている相手がいる間は消えない
    @Override
    protected boolean busy() {
        return getTarget() != null;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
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

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Called", called);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        called = tag.getInt("Called");
    }
}
