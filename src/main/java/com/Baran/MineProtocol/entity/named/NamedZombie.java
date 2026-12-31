package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 墓場の大食い：跳び上がって地面を叩く。HPが2/3と1/3になったとき、ゾンビを2体ずつ呼ぶ
public class NamedZombie extends Zombie implements NamedEnemy {

    private static final int WINDUP = 24;
    private static final double RADIUS = 4.5D;

    private final NamedCore core = new NamedCore(this, NamedKind.ZOMBIE);
    private int slam, wait = 80, called;

    public NamedZombie(EntityType<? extends NamedZombie> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes().add(Attributes.MAX_HEALTH, 480.0D).add(Attributes.ATTACK_DAMAGE, 7.0D).add(Attributes.MOVEMENT_SPEED, 0.26D)
                .add(Attributes.ARMOR, 4.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.7D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) return;
        if (called < 2 && core.below(called == 0 ? 0.66F : 0.33F)) {
            called++;
            callZombies();
        }
        if (slam > 0) {
            windup();
            return;
        }
        LivingEntity target = getTarget();
        if (--wait <= 0 && target != null && onGround() && distanceToSqr(target) < 4.0D * 4.0D) {
            slam = WINDUP;
            core.sound(SoundEvents.ZOMBIE_AMBIENT, 0.5F);
        }
    }

    private void windup() {
        core.stand();
        if (slam % 5 == 0) core.ring(position(), RADIUS, core.dust);
        // 最後に小さく跳び、着地と同時に叩く
        if (slam == 11) setDeltaMovement(0.0D, 0.45D, 0.0D);
        if (--slam > 0) return;
        wait = 160;
        swing(getUsedItemHand());
        BlockState ground = level().getBlockState(blockPosition().below());
        if (ground.isAir()) ground = Blocks.DIRT.defaultBlockState();
        for (int i = 0; i < 24; i++) {
            Vec3 at = position().add(new Vec3(RADIUS * Math.sqrt(random.nextDouble()), 0.2D, 0.0D).yRot(random.nextFloat() * 6.283F));
            core.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y, at.z, 6, 0.2D, 0.1D, 0.2D, 0.1D);
        }
        core.sound(SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 0.5F);
        core.sound(SoundEvents.GENERIC_EXPLODE, 0.7F);
        core.blast(position(), RADIUS, 9.0F, 0.45D, false);
    }

    private void callZombies() {
        core.sound(SoundEvents.ZOMBIE_VILLAGER_CURE, 1.5F);
        for (int i = 0; i < 2; i++) {
            Vec3 at = NamedSpawns.findSpot(core.level(), position(), 2.0D, 4.0D, EntityType.ZOMBIE, null);
            Zombie zombie = EntityType.ZOMBIE.spawn(core.level(), BlockPos.containing(at == null ? position() : at), MobSpawnType.MOB_SUMMONED);
            if (zombie == null) continue;
            zombie.getPersistentData().putBoolean(NamedSpawns.SUMMONED, true);
            zombie.setTarget(getTarget());
            core.level().sendParticles(ParticleTypes.SOUL, zombie.getX(), zombie.getY() + 0.3D, zombie.getZ(), 12, 0.3D, 0.3D, 0.3D, 0.03D);
        }
    }

    // ---------- 普通のゾンビと違うところ ----------

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        return data;
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    protected boolean convertsInWater() {
        return false;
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
