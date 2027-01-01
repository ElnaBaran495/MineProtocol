package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 毒牙の姫君：足元に毒の沼を作り、すばやく飛びかかる
public class NamedCaveSpider extends CaveSpider implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.CAVE_SPIDER);
    private static final int WINDUP = 18, POOL = 100;
    private static final double RADIUS = 3.0D;
    private int pool, wait = 80, leapWait = 50, air;
    private Vec3 spot = Vec3.ZERO;

    public NamedCaveSpider(EntityType<? extends NamedCaveSpider> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return CaveSpider.createCaveSpider().add(Attributes.MAX_HEALTH, 480.0D).add(Attributes.ATTACK_DAMAGE, 5.0D).add(Attributes.MOVEMENT_SPEED, 0.35D)
                .add(Attributes.ARMOR, 2.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.5D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) return;
        if (pool > 0) {
            pool--;
            if (pool % 5 == 0) core.ring(spot, RADIUS, pool >= POOL ? core.dust : ParticleTypes.ITEM_SLIME);
            if (pool < POOL) {
                Vec3 at = spot.add(new Vec3(RADIUS * Math.sqrt(random.nextDouble()), 0.2D, 0.0D).yRot(random.nextFloat() * 6.283F));
                core.level().sendParticles(core.dust, at.x, at.y, at.z, 2, 0.2D, 0.1D, 0.2D, 0.0D);
                if (pool % 10 == 0) core.afflict(spot, RADIUS, MobEffects.POISON, 70, 1);
            }
            if (pool == POOL) core.sound(spot, SoundEvents.SLIME_BLOCK_BREAK, 0.6F);
        }
        LivingEntity target = getTarget();
        if (air > 0) {
            air++;
            if (air < 6 || !onGround() && !isInWater() && air < 60) return;
            air = 0;
            core.burst(ParticleTypes.CLOUD, 12, 0.8D);
            core.blast(position(), 2.5D, 7.0F, 0.25D, false);
            core.afflict(position(), 2.5D, MobEffects.POISON, 60, 1);
            return;
        }
        wait--;
        leapWait--;
        if (target == null) return;
        double distance = distanceTo(target);
        if (wait <= 0 && pool <= 0 && distance < 16.0D && hasLineOfSight(target)) {
            pool = WINDUP + POOL;
            wait = 200;
            spot = target.position();
            core.sound(SoundEvents.SPIDER_AMBIENT, 1.6F);
        } else if (leapWait <= 0 && onGround() && distance > 3.0D && distance < 11.0D && hasLineOfSight(target)) {
            Vec3 to = target.position().subtract(position());
            setDeltaMovement(to.x * 0.15D, 0.45D + Math.max(0.0D, to.y) * 0.08D, to.z * 0.15D);
            core.face(target.position());
            air = 1;
            leapWait = core.below(0.5F) ? 50 : 90;
            core.sound(SoundEvents.SPIDER_HURT, 1.3F);
        }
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
