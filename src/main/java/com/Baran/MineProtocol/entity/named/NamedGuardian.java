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
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 海淵の監視者：ビームのほかに、まわりに水の衝撃を広げ、採掘を遅くする
public class NamedGuardian extends Guardian implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.GUARDIAN);
    private static final int WINDUP = 32;
    private int pulse, wait = 100;

    public NamedGuardian(EntityType<? extends NamedGuardian> type, Level level) {
        super(type, level);
        this.xpReward = 70;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Guardian.createAttributes().add(Attributes.MAX_HEALTH, 520.0D).add(Attributes.ATTACK_DAMAGE, 7.0D).add(Attributes.MOVEMENT_SPEED, 0.5D)
                .add(Attributes.ARMOR, 4.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.6D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) {
            pulse = 0;
            return;
        }
        double radius = core.below(0.5F) ? 7.0D : 5.5D;
        if (pulse > 0) {
            pulse--;
            // 水の中なので、球の形に泡を出す
            for (int i = 0; i < 16; i++) {
                Vec3 at = Vec3.directionFromRotation(random.nextFloat() * 180.0F - 90.0F, random.nextFloat() * 360.0F).scale(radius).add(getX(), getY(0.5D), getZ());
                core.level().sendParticles(i % 4 == 0 ? core.dust : ParticleTypes.BUBBLE, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            if (pulse % 8 == 0) core.sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F + (WINDUP - pulse) * 0.03F);
            if (pulse > 0) return;
            Vec3 center = position().add(0, getBbHeight() * 0.5D, 0);
            core.level().sendParticles(ParticleTypes.BUBBLE, center.x, center.y, center.z, 250, radius * 0.4D, radius * 0.4D, radius * 0.4D, 0.5D);
            core.blast(center, radius, 9.0F, 0.2D, false);
            core.afflict(center, radius, MobEffects.DIG_SLOWDOWN, 200, 1);
            core.sound(SoundEvents.GUARDIAN_ATTACK, 0.5F);
            core.sound(SoundEvents.GENERIC_EXPLODE, 0.7F);
            wait = 130;
            return;
        }
        LivingEntity target = getTarget();
        if (--wait > 0 || target == null || distanceTo(target) > radius + 2.0D) return;
        pulse = WINDUP;
        core.sound(SoundEvents.GUARDIAN_AMBIENT, 0.4F);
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
