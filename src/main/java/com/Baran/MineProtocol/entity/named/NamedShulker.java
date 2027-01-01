package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

// 匣の主：追いかける弾を続けて撃つ。近くにいると、体を閉じて弾き飛ばす
public class NamedShulker extends Shulker implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.SHULKER);
    private static final int SHOTS = 4, GAP = 7, WINDUP = 24;
    private static final double RADIUS = 4.0D;
    private int shots, slam, wait = 80, slamWait = 60;

    public NamedShulker(EntityType<? extends NamedShulker> type, Level level) {
        super(type, level);
        this.xpReward = 80;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Shulker.createAttributes().add(Attributes.MAX_HEALTH, 480.0D).add(Attributes.ARMOR, 4.0D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) {
            shots = slam = 0;
            return;
        }
        LivingEntity target = getTarget();
        if (shots > 0) {
            if (--shots % GAP == 0 && target != null) {
                level().addFreshEntity(new ShulkerBullet(level(), this, target, Direction.Axis.getRandom(random)));
                core.sound(SoundEvents.SHULKER_SHOOT, 0.7F + random.nextFloat() * 0.3F);
            }
            return;
        }
        if (slam > 0) {
            if (slam % 4 == 0) core.ring(position(), RADIUS, core.dust);
            if (--slam > 0) return;
            slamWait = 100;
            core.level().sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.6D, getZ(), 60, 0.5D, 0.5D, 0.5D, 0.3D);
            core.blast(position(), RADIUS, 9.0F, 0.8D, false);
            core.sound(SoundEvents.SHULKER_CLOSE, 0.5F);
            core.sound(SoundEvents.GENERIC_EXPLODE, 1.3F);
            return;
        }
        wait--;
        slamWait--;
        if (target == null) return;
        if (slamWait <= 0 && distanceTo(target) < 4.0F) {
            slam = WINDUP;
            core.sound(SoundEvents.SHULKER_OPEN, 0.5F);
        } else if (wait <= 0 && distanceTo(target) < 24.0F) {
            shots = SHOTS * GAP;
            wait = core.below(0.5F) ? 110 : 160;
            core.sound(SoundEvents.SHULKER_AMBIENT, 0.5F);
        }
    }

    // 見た目が大きい分、当たる所も少し広げる
    @Override
    protected AABB makeBoundingBox() {
        return super.makeBoundingBox().inflate(0.15D);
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
