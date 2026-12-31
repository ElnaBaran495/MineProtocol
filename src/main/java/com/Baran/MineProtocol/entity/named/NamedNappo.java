package com.Baran.MineProtocol.entity.named;

import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.entity.NappoEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

// ナッポのネームド3種類。普通のナッポの1.5倍の大きさ
// 紫：転がる突進と踊り、銀：硬くて、突進と踏みつけ、金：突進、踊り、踏みつけのすべて
public class NamedNappo extends NappoEntity implements NamedEnemy {

    private static final int AIM = 14, DANCE_TIME = 60;
    private static final double STOMP_RADIUS = 4.0D;
    // 踊っている間にこれだけダメージを受けると、踊りが止まる
    private static final float STOP_DAMAGE = 12.0F;

    private enum Skill { NONE, AIM, ROLL, DANCE, JUMP }

    private final NamedCore core;
    private Skill skill = Skill.NONE;
    private int time, wait = 60, danceWait = 160, stompWait = 120, rolls;
    private boolean hit;
    private float before;
    private Vec3 way = Vec3.ZERO;

    public NamedNappo(EntityType<? extends NamedNappo> type, Level level, NamedKind kind) {
        super(type, level);
        this.core = new NamedCore(this, kind);
        this.xpReward = kind == NamedKind.GOLD_NAPPO ? 200 : 50;
    }

    public static AttributeSupplier.Builder createAttributes(double health, double armor) {
        return NappoEntity.createAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ARMOR, armor).add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D).add(Attributes.KNOCKBACK_RESISTANCE, 0.6D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    public String skin() {
        return switch (core.kind) {
            case SILVER_NAPPO -> "silver";
            case GOLD_NAPPO -> "gold";
            default -> "purple";
        };
    }

    @Override
    public float size() {
        return 1.5F;
    }

    // マイクラの最大HPは1024までなので、銀と金は受けるダメージを割って、HP2000と2500の硬さにする
    private float tough() {
        return switch (core.kind) {
            case SILVER_NAPPO -> 2.0F;
            case GOLD_NAPPO -> 2.5F;
            default -> 1.0F;
        };
    }

    @Override
    protected float getDamageAfterMagicAbsorb(DamageSource source, float amount) {
        return super.getDamageAfterMagicAbsorb(source, amount) / tough();
    }

    // ---------- 技 ----------

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // スタンなどで止められたら、技をやめる
        if (!core.tick()) {
            if (skill != Skill.NONE) end(60);
            return;
        }
        LivingEntity target = getTarget();
        if (skill != Skill.NONE) {
            time++;
            switch (skill) {
                case AIM -> aim(target);
                case ROLL -> roll();
                case DANCE -> dance();
                default -> jump();
            }
            return;
        }
        wait--;
        danceWait--;
        stompWait--;
        if (target == null || wait > 0 || !onGround()) return;
        double distance = distanceTo(target);
        if (core.kind != NamedKind.SILVER_NAPPO && danceWait <= 0) {
            start(Skill.DANCE);
            before = getHealth();
            setAct(DANCE);
            core.sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2F);
        } else if (core.kind != NamedKind.NAPPO && stompWait <= 0 && distance < 9.0D && hasLineOfSight(target)) {
            start(Skill.JUMP);
            Vec3 to = target.position().subtract(position());
            setDeltaMovement(to.x * 0.075D, 0.85D, to.z * 0.075D);
            core.face(target.position());
            core.sound(SoundEvents.SLIME_JUMP, 0.7F);
        } else if (distance < 14.0D && hasLineOfSight(target)) {
            rolls = core.below(0.5F) ? 3 : 1;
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
        setAct(IDLE);
        wait = rest;
    }

    // 突進の構え。最後の4ティックで向きが決まる
    private void aim(LivingEntity target) {
        core.stand();
        if (target != null && time < AIM - 4) {
            way = target.position().subtract(position()).multiply(1, 0, 1);
            way = way.lengthSqr() < 1.0E-4D ? getLookAngle() : way.normalize();
        }
        core.face(position().add(way));
        if (time % 3 == 0) core.burst(core.dust, 6, 0.4D);
        if (time < AIM) return;
        start(Skill.ROLL);
        hit = false;
        setAct(ROLL);
        core.sound(SoundEvents.SLIME_SQUISH, 0.6F);
    }

    private void roll() {
        double speed = core.kind == NamedKind.NAPPO ? 0.5D : 0.6D;
        setDeltaMovement(way.x * speed, getDeltaMovement().y, way.z * speed);
        core.face(position().add(way));
        if (!hit) {
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.4D), e -> e instanceof Player || e == getTarget())) {
                if (!e.hurt(damageSources().mobAttack(this), 8.0F)) continue;
                hit = true;
                e.push(way.x * 0.7D, 0.35D, way.z * 0.7D);
                e.hurtMarked = true;
            }
        }
        if (time < ROLL_TICKS && !(horizontalCollision && time > 4)) return;
        if (--rolls > 0) {
            setAct(IDLE);
            start(Skill.AIM);
        } else {
            end(70);
        }
    }

    // 踊り：最後まで踊ると仲間を2匹呼び、自分とまわりのナッポが強くなる。その間に攻撃すれば止められる
    private void dance() {
        core.stand();
        if (time % 8 == 0) {
            core.level().sendParticles(ParticleTypes.NOTE, getX(), getY() + 1.8D, getZ(), 2, 0.5D, 0.2D, 0.5D, 1.0D);
            core.sound(SoundEvents.NOTE_BLOCK_BIT.value(), new float[]{1.0F, 1.26F, 1.5F, 1.26F}[time / 8 % 4]);
        }
        if ((before - getHealth()) * tough() >= STOP_DAMAGE) {
            core.burst(ParticleTypes.SMOKE, 15, 0.4D);
            core.sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5F);
            danceWait = 300;
            end(60);
            return;
        }
        if (time < DANCE_TIME) return;
        List<NappoEntity> friends = level().getEntitiesOfClass(NappoEntity.class, getBoundingBox().inflate(16.0D));
        for (int i = 0; i < 2 && friends.size() + i < 6; i++) {
            Vec3 at = NamedSpawns.findSpot(core.level(), position(), 2.0D, 4.0D, ModEntities.NAPPO.get(), null);
            NappoEntity nappo = ModEntities.NAPPO.get().spawn(core.level(), BlockPos.containing(at == null ? position() : at), MobSpawnType.MOB_SUMMONED);
            if (nappo == null) continue;
            nappo.getPersistentData().putBoolean(NamedSpawns.SUMMONED, true);
            nappo.setTarget(getTarget());
            core.level().sendParticles(ParticleTypes.POOF, nappo.getX(), nappo.getY() + 0.4D, nappo.getZ(), 8, 0.2D, 0.2D, 0.2D, 0.02D);
        }
        for (NappoEntity friend : friends) {
            friend.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
            friend.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0));
        }
        core.sound(SoundEvents.PLAYER_LEVELUP, 1.4F);
        danceWait = 400;
        end(30);
    }

    // 踏みつけ：跳んでいる間、落ちる場所のまわりに輪が出る
    private void jump() {
        if (time % 4 == 0) core.ring(NamedSpawns.below(core.level(), this), STOMP_RADIUS, core.dust);
        if (time < 6 || !onGround() && !isInWater() && time < 70) return;
        core.level().sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2D, getZ(), 25, 1.6D, 0.1D, 1.6D, 0.05D);
        core.sound(SoundEvents.GENERIC_EXPLODE, 1.0F);
        core.blast(position(), STOMP_RADIUS, 10.0F, 0.4D, false);
        stompWait = 160;
        end(40);
    }

    // ---------- 普通のナッポと違うところ ----------

    // ネームドは毒を飛ばさず、近づいて頭突きと技を使う
    @Override
    protected Goal attackGoal() {
        return new MeleeAttackGoal(this, 1.3D, false);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // ナッポブロックは、報酬として全員に渡すので落とさない
    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean byPlayer) {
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
