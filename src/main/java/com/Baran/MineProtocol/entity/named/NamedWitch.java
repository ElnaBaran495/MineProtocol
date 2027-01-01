package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 大釜の主：3か所に薬を降らせ、毒・鈍足・弱体化をばらまく
public class NamedWitch extends Witch implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.WITCH);
    private static final int WINDUP = 28;
    private static final double RADIUS = 2.6D;
    private final Vec3[] spots = {Vec3.ZERO, Vec3.ZERO, Vec3.ZERO};
    private int brew, wait = 80;

    public NamedWitch(EntityType<? extends NamedWitch> type, Level level) {
        super(type, level);
        this.xpReward = 60;
        setCanJoinRaid(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Witch.createAttributes().add(Attributes.MAX_HEALTH, 500.0D).add(Attributes.ATTACK_DAMAGE, 2.0D).add(Attributes.MOVEMENT_SPEED, 0.26D)
                .add(Attributes.ARMOR, 2.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.5D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) {
            brew = 0;
            return;
        }
        if (brew > 0) {
            core.stand();
            brew--;
            for (Vec3 spot : spots) {
                if (brew % 5 == 0) core.ring(spot, RADIUS, core.dust);
                core.level().sendParticles(ParticleTypes.WITCH, spot.x, spot.y + 6.0D * brew / WINDUP, spot.z, 3, 0.15D, 0.15D, 0.15D, 0.0D);
            }
            if (brew > 0) return;
            wait = core.below(0.5F) ? 100 : 150;
            MobEffect[] effects = {MobEffects.POISON, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.WEAKNESS};
            for (int i = 0; i < spots.length; i++) {
                core.level().sendParticles(ParticleTypes.WITCH, spots[i].x, spots[i].y + 0.5D, spots[i].z, 40, 1.0D, 0.4D, 1.0D, 0.1D);
                core.sound(spots[i], SoundEvents.SPLASH_POTION_BREAK, 0.8F);
                core.blast(spots[i], RADIUS, 7.0F, 0.2D, false);
                core.afflict(spots[i], RADIUS, effects[i], 120, 1);
            }
            return;
        }
        LivingEntity target = getTarget();
        if (--wait > 0 || target == null || distanceTo(target) > 20.0F || !hasLineOfSight(target)) return;
        brew = WINDUP;
        // 1つは相手の足元、残りは左右。まっすぐ横に逃げると、次の薬に当たる
        Vec3 side = target.position().subtract(position()).multiply(1, 0, 1).normalize().yRot(1.5708F).scale(4.5D);
        spots[0] = target.position();
        spots[1] = target.position().add(side);
        spots[2] = target.position().subtract(side);
        core.sound(SoundEvents.WITCH_CELEBRATE, 0.7F);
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
