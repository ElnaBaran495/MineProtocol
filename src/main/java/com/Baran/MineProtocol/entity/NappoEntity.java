package com.Baran.MineProtocol.entity;

import com.Baran.MineProtocol.regi.MineProtocolBlocks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

// ナッポ。夜の草地に出る普通の敵で、紫色の毒を飛ばしてくる。昼になっても燃えない。ひまなときは踊ったり転がったりする
public class NappoEntity extends Monster implements RangedAttackMob {

    public static final int IDLE = 0, DANCE = 1, ROLL = 2;
    public static final int DANCE_TICKS = 80, ROLL_TICKS = 24;

    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(NappoEntity.class, EntityDataSerializers.INT);

    // クライアントで、今の動きが始まった時刻を覚えておく
    private int lastAct, actStart;

    public NappoEntity(EntityType<? extends NappoEntity> type, Level level) {
        super(type, level);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 16.0D).add(Attributes.MOVEMENT_SPEED, 0.23D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D).add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACT, IDLE);
    }

    // 使う絵（textures/entity/nappo/ の名前）と、描く大きさ
    public String skin() {
        return "purple";
    }

    public float size() {
        return 1.0F;
    }

    public int act() {
        return entityData.get(ACT);
    }

    protected void setAct(int act) {
        entityData.set(ACT, act);
    }

    // 今の動きが始まってからの時間（ティック）。age は描画のときの時刻
    public float actTime(float age) {
        return Math.max(0.0F, age - actStart);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && act() != lastAct) {
            lastAct = act();
            actStart = tickCount;
        }
    }

    // ---------- 行動 ----------

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, attackGoal());
        goalSelector.addGoal(4, new ActGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // 普通のナッポは、2〜3秒に1回、離れたところから毒を飛ばす
    protected Goal attackGoal() {
        return new RangedAttackGoal(this, 1.2D, 40, 60, 12.0F);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        NappoSpit spit = new NappoSpit(level(), this);
        double x = target.getX() - getX(), z = target.getZ() - getZ();
        double y = target.getY(0.4D) - spit.getY() + Math.sqrt(x * x + z * z) * 0.12D;
        spit.shoot(x, y, z, 1.1F, 4.0F);
        level().addFreshEntity(spit);
        // 頭を前に振る動き
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.LLAMA_SPIT, getSoundVolume(), getVoicePitch());
    }

    // ひまなときに、踊るか転がる
    private class ActGoal extends Goal {

        private int time;

        ActGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && onGround() && !isInWater() && random.nextInt(reducedTickDelay(300)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return time < (act() == DANCE ? DANCE_TICKS : ROLL_TICKS) && getTarget() == null && hurtTime == 0 && !isInWater();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            time = 0;
            getNavigation().stop();
            setAct(random.nextInt(3) == 0 ? ROLL : DANCE);
        }

        @Override
        public void stop() {
            setAct(IDLE);
        }

        @Override
        public void tick() {
            time++;
            if (act() == ROLL) {
                float yaw = yBodyRot * Mth.DEG_TO_RAD;
                setDeltaMovement(-Mth.sin(yaw) * 0.17D, getDeltaMovement().y, Mth.cos(yaw) * 0.17D);
            } else if (time % 16 == 4 && level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.NOTE, getX(), getY() + 1.2D, getZ(), 1, 0.25D, 0.1D, 0.25D, 1.0D);
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean byPlayer) {
        super.dropCustomDeathLoot(source, looting, byPlayer);
        if (byPlayer && random.nextFloat() < 0.2F + looting * 0.05F) spawnAtLocation(MineProtocolBlocks.BlockItems.NAPPO_BLOCK_ITEM.get());
    }

    // ---------- 音 ----------

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT_SMALL;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH_SMALL;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    public float getVoicePitch() {
        return 1.3F + (random.nextFloat() - random.nextFloat()) * 0.15F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }
}
