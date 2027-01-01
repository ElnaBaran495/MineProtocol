package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 眠らずの凶鳥：急降下のほかに、空から衝撃波を落とす。朝になっても燃えない
public class NamedPhantom extends Phantom implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.PHANTOM);
    private static final int WINDUP = 26, SIZE = 5;
    private static final double RADIUS = 3.5D;
    private int scream, wait = 120;
    private Vec3 spot = Vec3.ZERO;

    public NamedPhantom(EntityType<? extends NamedPhantom> type, Level level) {
        super(type, level);
        this.xpReward = 60;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 440.0D).add(Attributes.ATTACK_DAMAGE, 8.0D).add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.ARMOR, 2.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.6D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) {
            scream = 0;
            return;
        }
        if (scream > 0) {
            scream--;
            if (scream % 5 == 0) core.ring(spot, RADIUS, core.dust);
            if (scream > 0) return;
            wait = core.below(0.5F) ? 90 : 140;
            core.level().sendParticles(ParticleTypes.SONIC_BOOM, spot.x, spot.y + 1.0D, spot.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            core.level().sendParticles(ParticleTypes.CLOUD, spot.x, spot.y + 0.3D, spot.z, 30, 1.4D, 0.2D, 1.4D, 0.1D);
            core.sound(spot, SoundEvents.PHANTOM_BITE, 0.5F);
            core.sound(spot, SoundEvents.GENERIC_EXPLODE, 1.2F);
            core.blast(spot, RADIUS, 8.0F, 0.6D, false);
            return;
        }
        LivingEntity target = getTarget();
        if (--wait > 0 || target == null || distanceTo(target) > 40.0F) return;
        scream = WINDUP;
        spot = target.position();
        core.sound(SoundEvents.PHANTOM_AMBIENT, 0.5F);
        core.sound(spot, SoundEvents.PHANTOM_SWOOP, 0.6F);
    }

    // 大きさを変えると攻撃力も変わってしまうので、元に戻す
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (getAttribute(Attributes.ATTACK_DAMAGE) != null) getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(8.0D);
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        super.finalizeSpawn(level, difficulty, reason, data, tag);
        setPhantomSize(SIZE);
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
