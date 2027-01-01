package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 黒骨の処刑人：踏み込んで、前を大きくなぎ払う。HPが半分を切ると、続けて2回斬る
public class NamedWitherSkeleton extends WitherSkeleton implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.WITHER_SKELETON);
    private static final int WINDUP = 18, DASH = 7;
    private static final double RADIUS = 3.8D;
    private int time = -1, wait = 70;
    private boolean again;
    private Vec3 way = Vec3.ZERO;

    public NamedWitherSkeleton(EntityType<? extends NamedWitherSkeleton> type, Level level) {
        super(type, level);
        this.xpReward = 70;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractSkeleton.createAttributes().add(Attributes.MAX_HEALTH, 580.0D).add(Attributes.ATTACK_DAMAGE, 8.0D).add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ARMOR, 4.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.7D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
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
            if (--wait > 0 || target == null || !onGround() || distanceTo(target) > 8.0F || !hasLineOfSight(target)) return;
            time = 0;
            again = core.below(0.5F);
            core.sound(SoundEvents.WITHER_SKELETON_AMBIENT, 0.5F);
            return;
        }
        time++;
        if (time <= WINDUP) {
            core.stand();
            if (target != null && time < WINDUP - 4) {
            way = target.position().subtract(position()).multiply(1, 0, 1);
            way = way.lengthSqr() < 1.0E-4D ? getLookAngle().multiply(1, 0, 1).normalize() : way.normalize();
            }
            core.face(position().add(way));
            if (time % 4 == 0) core.burst(ParticleTypes.SMOKE, 10, 0.5D);
            return;
        }
        core.face(position().add(way));
        if (time <= WINDUP + DASH) {
            setDeltaMovement(way.x * 0.65D, getDeltaMovement().y, way.z * 0.65D);
            return;
        }
        swing(InteractionHand.MAIN_HAND);
        Vec3 center = position().add(way.scale(1.7D));
        for (int i = -3; i <= 3; i++) {
            Vec3 at = position().add(way.yRot(i * 0.4F).scale(2.6D)).add(0, 1.3D, 0);
            core.level().sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            core.level().sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 3, 0.2D, 0.3D, 0.2D, 0.01D);
        }
        core.blast(center, RADIUS, 10.0F, 0.3D, false);
        core.afflict(center, RADIUS, MobEffects.WITHER, 100, 1);
        core.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F);
        // 2回目は、構えが短い
        time = again ? WINDUP / 2 : -1;
        again = false;
        wait = 100;
    }


    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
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
