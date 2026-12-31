package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

// 雷鳴の導火線：爆発しても死なず、何度も爆発する。爆発の前に青く光る。地形は壊さない。HPが半分を切ると3回続けて爆発する
public class NamedCreeper extends Creeper implements NamedEnemy {

    private static final int FUSE = 30;
    private static final double RADIUS = 5.0D;
    // 爆発までの時間（0：点火していない）
    private static final EntityDataAccessor<Integer> LIT = SynchedEntityData.defineId(NamedCreeper.class, EntityDataSerializers.INT);

    private final NamedCore core = new NamedCore(this, NamedKind.CREEPER);
    private int wait = 40, chain;

    public NamedCreeper(EntityType<? extends NamedCreeper> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes().add(Attributes.MAX_HEALTH, 520.0D).add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(LIT, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.1D, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(2, new HurtByTargetGoal(this));
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // スタンさせると、導火線が消える
        if (!core.tick()) {
            entityData.set(LIT, 0);
            chain = 0;
            return;
        }
        int lit = entityData.get(LIT);
        if (lit == 0) {
            LivingEntity target = getTarget();
            if (--wait <= 0 && target != null && distanceToSqr(target) < 3.5D * 3.5D && hasLineOfSight(target)) {
                chain = core.below(0.5F) ? 2 : 0;
                light(1);
            }
            return;
        }
        core.stand();
        if (lit % 6 == 0) {
            core.ring(position(), RADIUS, ParticleTypes.ELECTRIC_SPARK);
            core.burst(ParticleTypes.ELECTRIC_SPARK, 6, 0.6D);
        }
        if (lit < FUSE) {
            entityData.set(LIT, lit + 1);
            return;
        }
        core.level().sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY(0.5D), getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        core.burst(ParticleTypes.ELECTRIC_SPARK, 40, 1.5D);
        core.sound(SoundEvents.GENERIC_EXPLODE, 0.9F);
        core.sound(SoundEvents.TRIDENT_THUNDER, 1.4F);
        core.blast(position(), RADIUS, 15.0F, 0.35D, true);
        // 続けて爆発するときは、導火線が短い
        if (chain-- > 0) {
            light(FUSE / 2);
        } else {
            entityData.set(LIT, 0);
            chain = 0;
            wait = 70;
        }
    }

    private void light(int from) {
        entityData.set(LIT, from);
        core.sound(SoundEvents.CREEPER_PRIMED, 0.6F);
    }

    // ---------- 見た目（ふくらんで光るのは、バニラのクリーパーの描画がこの値を使う） ----------

    @Override
    public float getSwelling(float partialTick) {
        int lit = entityData.get(LIT);
        return lit == 0 ? 0.0F : Mth.clamp((lit + partialTick) / FUSE, 0.0F, 1.0F);
    }

    @Override
    public boolean isPowered() {
        return entityData.get(LIT) > 0;
    }

    // ---------- 普通のクリーパーと違うところ ----------

    // 火打ち石や、もとの爆発のしくみでは爆発しない
    @Override
    public void ignite() {
    }

    @Override
    public void setSwellDir(int dir) {
        super.setSwellDir(-1);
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
