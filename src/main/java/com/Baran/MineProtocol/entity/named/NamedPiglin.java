package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// ネザーのネームド2体。どちらも、HPが2/3と1/3になったときに仲間を2体ずつ呼ぶ。
// 黄金郷の番人（ピグリン）：金塊を3か所に落として爆発させる。朽ちた剣の軍団長（ゾンビピグリン）：踏み込んで、前を大きく斬る
public class NamedPiglin extends Monster implements NamedEnemy {

    private static final int GOLD_WINDUP = 26, SLASH_WINDUP = 16, SLASH_DASH = 7;
    private static final double GOLD_RADIUS = 2.8D, SLASH_RADIUS = 3.6D;

    private final NamedCore core;
    private final boolean undead;
    private int time = -1, wait = 80, called;
    private Vec3 way = Vec3.ZERO;
    private final List<Vec3> spots = new ArrayList<>();

    public NamedPiglin(EntityType<? extends NamedPiglin> type, Level level, NamedKind kind) {
        super(type, level);
        this.core = new NamedCore(this, kind);
        this.undead = kind == NamedKind.ZOMBIFIED_PIGLIN;
        this.xpReward = 60;
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes(double health) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ATTACK_DAMAGE, 7.0D).add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ARMOR, 4.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.7D).add(Attributes.FOLLOW_RANGE, 40.0D);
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
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) {
            // スタンなどで止められたら、技をやめる
            if (time >= 0) {
                time = -1;
                wait = 60;
            }
            return;
        }
        if (called < 2 && core.below(called == 0 ? 0.66F : 0.33F)) {
            called++;
            callFriends();
        }
        LivingEntity target = getTarget();
        if (time >= 0) {
            time++;
            if (undead) slash(target);
            else gold();
            return;
        }
        if (--wait > 0 || target == null || !onGround() || !hasLineOfSight(target)) return;
        double distance = distanceTo(target);
        if (undead ? distance > 8.0D : distance > 16.0D) return;
        time = 0;
        core.sound(getAmbientSound(), 0.6F);
        if (undead) return;
        // 1つは狙った相手の足元、残りはそのまわり
        spots.clear();
        for (int i = 0; i < 3; i++) {
            Vec3 at = target.position();
            if (i > 0) at = at.add(new Vec3(3.0D + random.nextDouble() * 1.5D, 0, 0).yRot(random.nextFloat() * 6.283F));
            spots.add(at);
        }
    }

    // 金塊を投げ上げ、印を付けた場所に落とす
    private void gold() {
        core.stand();
        if (time == 2) {
            swing(getUsedItemHand());
            core.sound(SoundEvents.ARMOR_EQUIP_GOLD, 0.8F);
        }
        for (Vec3 at : spots) {
            if (time % 5 == 0) core.ring(at, GOLD_RADIUS, core.dust);
            double high = (GOLD_WINDUP - time) * 0.35D;
            core.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GOLD_BLOCK.defaultBlockState()), at.x, at.y + high, at.z, 3, 0.15D, 0.1D, 0.15D, 0.0D);
        }
        if (time < GOLD_WINDUP) return;
        for (Vec3 at : spots) {
            core.blast(at, GOLD_RADIUS, 8.0F, 0.35D, false);
            core.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GOLD_BLOCK.defaultBlockState()), at.x, at.y + 0.4D, at.z, 30, 0.9D, 0.2D, 0.9D, 0.2D);
            core.level().sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.6D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            core.sound(at, SoundEvents.METAL_BREAK, 0.6F);
        }
        core.sound(spots.get(0), SoundEvents.GENERIC_EXPLODE, 1.2F);
        time = -1;
        wait = 110;
    }

    // 構えてから踏み込み、前の半円を斬る
    private void slash(@Nullable LivingEntity target) {
        if (time <= SLASH_WINDUP) {
            core.stand();
            if (target != null && time < SLASH_WINDUP - 4) {
                way = target.position().subtract(position()).multiply(1, 0, 1);
                way = way.lengthSqr() < 1.0E-4D ? getLookAngle().multiply(1, 0, 1).normalize() : way.normalize();
            }
            core.face(position().add(way));
            if (time % 4 == 0) core.burst(ParticleTypes.CRIT, 6, 0.4D);
            return;
        }
        core.face(position().add(way));
        if (time <= SLASH_WINDUP + SLASH_DASH) {
            setDeltaMovement(way.x * 0.6D, getDeltaMovement().y, way.z * 0.6D);
            return;
        }
        swing(getUsedItemHand());
        Vec3 center = position().add(way.scale(1.6D));
        for (int i = -2; i <= 2; i++) {
            Vec3 at = position().add(way.yRot(i * 0.45F).scale(2.4D)).add(0, 1.2D, 0);
            core.level().sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        core.blast(center, SLASH_RADIUS, 10.0F, 0.3D, false);
        core.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F);
        core.sound(SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 0.8F);
        time = -1;
        wait = 90;
    }

    private void callFriends() {
        core.sound(getAngrySound(), 0.8F);
        EntityType<? extends Mob> type = undead ? EntityType.ZOMBIFIED_PIGLIN : EntityType.PIGLIN;
        for (int i = 0; i < 2; i++) {
            Vec3 at = NamedSpawns.findSpot(core.level(), position(), 2.0D, 4.0D, type, null);
            Mob friend = type.spawn(core.level(), BlockPos.containing(at == null ? position() : at), MobSpawnType.MOB_SUMMONED);
            if (friend == null) continue;
            friend.getPersistentData().putBoolean(NamedSpawns.SUMMONED, true);
            if (getTarget() != null) NamedSpawns.anger(friend, getTarget());
            core.level().sendParticles(ParticleTypes.POOF, friend.getX(), friend.getY() + 0.8D, friend.getZ(), 10, 0.3D, 0.5D, 0.3D, 0.02D);
        }
    }

    // ---------- 音 ----------

    private SoundEvent getAngrySound() {
        return undead ? SoundEvents.ZOMBIFIED_PIGLIN_ANGRY : SoundEvents.PIGLIN_ANGRY;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return undead ? SoundEvents.ZOMBIFIED_PIGLIN_AMBIENT : SoundEvents.PIGLIN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return undead ? SoundEvents.ZOMBIFIED_PIGLIN_HURT : SoundEvents.PIGLIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return undead ? SoundEvents.ZOMBIFIED_PIGLIN_DEATH : SoundEvents.PIGLIN_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.75F;
    }

    // ---------- 共通 ----------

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
        tag.putInt("Called", called);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        called = tag.getInt("Called");
    }
}
