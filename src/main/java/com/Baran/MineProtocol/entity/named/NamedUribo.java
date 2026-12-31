package com.Baran.MineProtocol.entity.named;

import com.Baran.MineProtocol.entity.UriboEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

// ピンクウリボ。昼の草地に出るネームド。まっすぐ突進し、HPが減ると横たわって自分と仲間を回復する。
// 横たわっている間に攻撃すると、回復を止められる
public class NamedUribo extends UriboEntity implements NamedEnemy, Enemy {

    private static final int AIM = 14, DASH = 16, REST_TIME = 80;
    private static final double REST_RADIUS = 5.0D;
    private static final float HEAL = 8.0F, STOP_DAMAGE = 12.0F;

    private enum Skill { NONE, AIM, DASH, REST }

    private final NamedCore core;
    private Skill skill = Skill.NONE;
    private int time, wait = 60, restWait = 60, dashes;
    private boolean hit;
    // 横たわっている間に受けたダメージ
    private float hurt;
    private Vec3 way = Vec3.ZERO;

    public NamedUribo(EntityType<? extends NamedUribo> type, Level level) {
        super(type, level);
        this.core = new NamedCore(this, NamedKind.PINK_URIBO);
        this.xpReward = 30;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return UriboEntity.createAttributes().add(Attributes.MAX_HEALTH, 400.0D).add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D).add(Attributes.KNOCKBACK_RESISTANCE, 0.6D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // 普通のウリボと違い、近くのプレイヤーを自分から狙う
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    public String skin() {
        return "pink";
    }

    @Override
    public float size() {
        return 1.5F;
    }

    // ---------- 技 ----------

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // スタンなどで止められたら、技をやめる
        if (!core.tick()) {
            if (skill != Skill.NONE) end(50);
            return;
        }
        LivingEntity target = getTarget();
        if (skill != Skill.NONE) {
            time++;
            switch (skill) {
                case AIM -> aim(target);
                case DASH -> dash();
                default -> rest();
            }
            return;
        }
        wait--;
        restWait--;
        if (target == null || wait > 0 || !onGround()) return;
        if (core.below(0.6F) && restWait <= 0) {
            start(Skill.REST);
            hurt = 0.0F;
            setResting(true);
            core.sound(SoundEvents.PIG_AMBIENT, 0.7F);
        } else if (distanceTo(target) < 14.0D && hasLineOfSight(target)) {
            dashes = core.below(0.5F) ? 2 : 1;
            start(Skill.AIM);
        }
    }

    private void start(Skill next) {
        skill = next;
        time = 0;
        getNavigation().stop();
    }

    private void end(int rest) {
        skill = Skill.NONE;
        setResting(false);
        wait = rest;
    }

    // 突進の構え。最後の4ティックで向きが決まる
    private void aim(LivingEntity target) {
        core.stand();
        if (target != null && time < AIM - 4) {
            way = target.position().subtract(position()).multiply(1, 0, 1);
            way = way.lengthSqr() < 1.0E-4D ? getLookAngle().multiply(1, 0, 1).normalize() : way.normalize();
        }
        core.face(position().add(way));
        if (time % 4 == 0) {
            core.level().sendParticles(ParticleTypes.CLOUD, getX() - way.x * 0.7D, getY() + 0.1D, getZ() - way.z * 0.7D, 3, 0.15D, 0.05D, 0.15D, 0.03D);
            core.sound(SoundEvents.PIG_STEP, 0.8F);
        }
        if (time < AIM) return;
        start(Skill.DASH);
        hit = false;
        core.sound(SoundEvents.PIG_HURT, 0.8F);
    }

    private void dash() {
        setDeltaMovement(way.x * 0.6D, getDeltaMovement().y, way.z * 0.6D);
        core.face(position().add(way));
        if (!hit) {
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.4D), e -> e instanceof Player || e == getTarget())) {
                if (!e.hurt(damageSources().mobAttack(this), 6.0F)) continue;
                hit = true;
                e.push(way.x * 0.7D, 0.35D, way.z * 0.7D);
                e.hurtMarked = true;
            }
        }
        if (time < DASH && !(horizontalCollision && time > 4)) return;
        if (--dashes > 0) start(Skill.AIM);
        else end(70);
    }

    // 横たわって、1秒に1回、自分とまわりのウリボを回復する
    private void rest() {
        core.stand();
        if (hurt >= STOP_DAMAGE) {
            core.burst(ParticleTypes.SMOKE, 15, 0.4D);
            core.sound(SoundEvents.PIG_HURT, 0.6F);
            restWait = 400;
            end(50);
            return;
        }
        if (time % 10 == 0) core.ring(position(), REST_RADIUS, core.dust);
        if (time % 20 == 0) {
            for (UriboEntity friend : level().getEntitiesOfClass(UriboEntity.class, getBoundingBox().inflate(REST_RADIUS))) {
                friend.heal(HEAL);
                core.level().sendParticles(ParticleTypes.HEART, friend.getX(), friend.getY(1.0D) + 0.3D, friend.getZ(), 2, 0.3D, 0.1D, 0.3D, 0.0D);
            }
            core.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F);
        }
        if (time < REST_TIME) return;
        restWait = 500;
        end(30);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(source, amount);
        hurt += Math.max(0.0F, before - getHealth());
    }

    // ---------- 普通のウリボと違うところ ----------

    // イデアは全員に渡すので、豚肉などは落とさない
    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    // ワールドを読み込み直したときに、横たわったままにならないようにする
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setResting(false);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    // ほかのネームドと同じく、ピースフルでは消える
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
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
