package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 月影の収集家：背中へワープして3回続けて殴る。HPが半分になると分身を2体出す。逃げ回らず、矢も当たる
public class NamedEnderman extends EnderMan implements NamedEnemy {

    // 1回につき14ティック。ワープしてから7ティック後に殴る
    private static final int STEP = 14, STRIKES = 3, COPY_TICKS = 600;

    private final NamedCore core = new NamedCore(this, NamedKind.ENDERMAN);
    private int strike, wait = 80, life;
    private boolean copy, split;

    public NamedEnderman(EntityType<? extends NamedEnderman> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EnderMan.createAttributes().add(Attributes.MAX_HEALTH, 1000.0D).add(Attributes.ATTACK_DAMAGE, 9.0D).add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, false));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0D, 0.0F));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    public boolean isReal() {
        return !copy;
    }

    // もとの処理（昼になると逃げる）は呼ばない
    @Override
    protected void customServerAiStep() {
        if (copy && ++life > COPY_TICKS) {
            core.burst(ParticleTypes.REVERSE_PORTAL, 30, 0.5D);
            discard();
            return;
        }
        if (!core.tick()) return;
        if (!copy && !split && core.below(0.5F)) {
            split = true;
            split();
        }
        LivingEntity target = getTarget();
        if (strike > 0) {
            strike(target);
            return;
        }
        if (--wait <= 0 && target != null && distanceToSqr(target) < 20.0D * 20.0D) {
            strike = STEP * STRIKES;
            core.sound(SoundEvents.ENDERMAN_STARE, 1.4F);
        }
    }

    private void strike(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive()) {
            strike = 0;
            wait = 60;
            return;
        }
        if (strike % STEP == 0) behind(target);
        if (strike % STEP == STEP / 2) {
            swing(InteractionHand.MAIN_HAND);
            if (distanceToSqr(target) < 3.2D * 3.2D) doHurtTarget(target);
        }
        core.face(target.position());
        if (--strike == 0) wait = copy ? 120 : 140;
    }

    // 相手の背中へワープする。背中に場所がなければ、左右を試す
    private void behind(LivingEntity target) {
        Vec3 back = Vec3.directionFromRotation(0.0F, target.getYRot()).scale(-1.9D);
        Vec3 before = position();
        for (float turn : new float[]{0.0F, 0.9F, -0.9F, 1.6F, -1.6F}) {
            Vec3 to = target.position().add(back.yRot(turn));
            if (!randomTeleport(to.x, to.y + 0.5D, to.z, false)) continue;
            core.level().sendParticles(ParticleTypes.PORTAL, before.x, before.y + 1.5D, before.z, 25, 0.4D, 1.0D, 0.4D, 0.3D);
            core.burst(ParticleTypes.REVERSE_PORTAL, 15, 0.4D);
            core.sound(SoundEvents.ENDERMAN_TELEPORT, 1.0F);
            return;
        }
    }

    private void split() {
        core.sound(SoundEvents.ENDERMAN_SCREAM, 0.7F);
        for (int i = 0; i < 2; i++) {
            NamedEnderman other = (NamedEnderman) getType().create(core.level());
            if (other == null) continue;
            Vec3 at = NamedSpawns.findSpot(core.level(), position(), 3.0D, 6.0D, getType(), null);
            if (at == null) at = position();
            other.moveTo(at.x, at.y, at.z, getYRot(), 0.0F);
            other.copy = true;
            other.xpReward = 0;
            other.wait = 50 + i * 40;
            other.getAttribute(Attributes.MAX_HEALTH).setBaseValue(24.0D);
            other.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(4.0D);
            other.setHealth(24.0F);
            other.setTarget(getTarget());
            core.level().addFreshEntity(other);
            other.core.burst(ParticleTypes.REVERSE_PORTAL, 30, 0.5D);
        }
    }

    // ---------- 普通のエンダーマンと違うところ ----------

    // 矢などを受けると、もとは避けて逃げてしまう。別の種類のダメージに変えて受ける
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof ThrownPotion) {
            return super.hurt(damageSources().indirectMagic(source.getEntity() == null ? this : source.getEntity(), source.getEntity()), amount);
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE) && source.getDirectEntity() != null) {
            return super.hurt(damageSources().indirectMagic(source.getDirectEntity(), source.getEntity()), amount);
        }
        return super.hurt(source, amount);
    }

    @Override
    protected boolean teleport() {
        return false;
    }

    @Override
    public boolean isSensitiveToWater() {
        return false;
    }

    @Override
    protected Component getTypeName() {
        return copy ? Component.translatable("entity.mineprotocol.named_enderman.copy") : super.getTypeName();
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

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Copy", copy);
        tag.putBoolean("Split", split);
        tag.putInt("Life", life);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        copy = tag.getBoolean("Copy");
        split = tag.getBoolean("Split");
        life = tag.getInt("Life");
        if (copy) xpReward = 0;
    }
}
