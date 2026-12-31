package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 千糸の女王：糸を吐いて動きを止め、飛びかかる。明るくても襲ってくる
public class NamedSpider extends Spider implements NamedEnemy {

    private static final int WEB_WINDUP = 18, AIM_AT = 9;

    private final NamedCore core = new NamedCore(this, NamedKind.SPIDER);
    private int web, webWait = 80, leapWait = 60, air;
    private Vec3 aim = Vec3.ZERO;

    public NamedSpider(EntityType<? extends NamedSpider> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Spider.createAttributes().add(Attributes.MAX_HEALTH, 560.0D).add(Attributes.ATTACK_DAMAGE, 6.0D).add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) return;
        LivingEntity target = getTarget();
        if (air > 0) {
            fly();
            return;
        }
        if (web > 0) {
            spit(target);
            return;
        }
        webWait--;
        leapWait--;
        if (target == null) return;
        double distance = distanceTo(target);
        if (webWait <= 0 && distance < 14.0D && hasLineOfSight(target)) {
            web = WEB_WINDUP;
            core.sound(SoundEvents.SPIDER_AMBIENT, 1.5F);
        } else if (leapWait <= 0 && onGround() && distance > 4.0D && distance < 13.0D && hasLineOfSight(target)) {
            Vec3 to = target.position().subtract(position());
            setDeltaMovement(to.x * 0.13D, 0.55D + Math.max(0.0D, to.y) * 0.08D, to.z * 0.13D);
            core.face(target.position());
            air = 1;
            core.sound(SoundEvents.SPIDER_HURT, 0.6F);
        }
    }

    // 糸：構えの途中で狙う場所を決めるので、動けば避けられる
    private void spit(@Nullable LivingEntity target) {
        core.stand();
        web--;
        if (target != null && web >= AIM_AT) aim = target.getBoundingBox().getCenter();
        core.face(aim);
        Vec3 mouth = getEyePosition();
        if (web % 3 == 0) core.level().sendParticles(ParticleTypes.ITEM_SNOWBALL, mouth.x, mouth.y, mouth.z, 4, 0.2D, 0.2D, 0.2D, 0.02D);
        if (web > 0) return;
        webWait = 150;
        core.sound(SoundEvents.LLAMA_SPIT, 0.7F);
        Vec3 line = aim.subtract(mouth);
        for (double d = 0.5D; d < line.length(); d += 0.35D) {
            Vec3 at = mouth.add(line.normalize().scale(d));
            core.level().sendParticles(ParticleTypes.ITEM_SNOWBALL, at.x, at.y, at.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
        }
        core.level().sendParticles(ParticleTypes.CLOUD, aim.x, aim.y, aim.z, 15, 0.6D, 0.4D, 0.6D, 0.02D);
        if (target == null || !target.isAlive() || !hasLineOfSight(target)) return;
        if (target.getBoundingBox().getCenter().distanceTo(aim) > 1.6D) return;
        if (target.hurt(damageSources().mobAttack(this), 3.0F)) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 6), this);
            // 動けない間に、続けて飛びかかる
            leapWait = Math.min(leapWait, 5);
        }
    }

    // 飛びかかっている間
    private void fly() {
        air++;
        if (air < 6 || !onGround() && !isInWater() && air < 60) return;
        air = 0;
        leapWait = 120;
        core.level().sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2D, getZ(), 20, 1.2D, 0.1D, 1.2D, 0.05D);
        core.sound(SoundEvents.GENERIC_BIG_FALL, 0.7F);
        core.blast(position(), 3.0D, 8.0F, 0.25D, false);
    }

    // ---------- 普通のクモと違うところ ----------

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
