package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 金砦の番兵長（ピグリンブルート）：斧を叩きつけ、地面の割れ目をまっすぐ走らせる
public class NamedBrute extends Monster implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.PIGLIN_BRUTE);
    private static final int WINDUP = 24, STEPS = 7;
    private static final double RADIUS = 2.0D;
    private int time = -1, wait = 70;
    private Vec3 from = Vec3.ZERO, way = Vec3.ZERO;

    public NamedBrute(EntityType<? extends NamedBrute> type, Level level) {
        super(type, level);
        this.xpReward = 80;
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_AXE));
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 640.0D).add(Attributes.ATTACK_DAMAGE, 11.0D).add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ARMOR, 6.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.8D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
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
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) {
            time = -1;
            return;
        }
        LivingEntity target = getTarget();
        if (time < 0) {
            if (--wait > 0 || target == null || !onGround() || distanceTo(target) > 12.0F || !hasLineOfSight(target)) return;
            time = 0;
            core.sound(SoundEvents.PIGLIN_BRUTE_ANGRY, 0.6F);
            return;
        }
        time++;
        if (time <= WINDUP) {
            core.stand();
            if (target != null && time < WINDUP - 8) {
                from = position();
            way = target.position().subtract(position()).multiply(1, 0, 1);
            way = way.lengthSqr() < 1.0E-4D ? getLookAngle().multiply(1, 0, 1).normalize() : way.normalize();
            }
            core.face(position().add(way));
            if (time % 4 == 0) for (int i = 0; i < STEPS; i++) core.ring(spot(i), RADIUS * 0.6D, core.dust);
            if (time == WINDUP) {
                swing(InteractionHand.MAIN_HAND);
                core.sound(SoundEvents.ANVIL_LAND, 0.5F);
            }
            return;
        }
        int step = time - WINDUP - 1;
        // HPが半分を切ると、割れ目がもう一度、足元から走る
        int all = core.below(0.5F) ? STEPS * 2 : STEPS;
        if (step >= all) {
            time = -1;
            wait = 100;
            return;
        }
        core.stand();
        Vec3 at = spot(step % STEPS);
        BlockState ground = level().getBlockState(BlockPos.containing(at.x, at.y - 0.5D, at.z));
        core.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground.isAir() ? Blocks.BLACKSTONE.defaultBlockState() : ground), at.x, at.y + 0.3D, at.z, 30, 0.8D, 0.3D, 0.8D, 0.2D);
        core.level().sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.2D, at.z, 3, 0.4D, 0.1D, 0.4D, 0.0D);
        core.blast(at, RADIUS, 11.0F, 0.55D, false);
        core.sound(at, SoundEvents.GENERIC_EXPLODE, 1.3F);
    }

    private Vec3 spot(int step) {
        return core.floor(from.add(way.scale(1.8D + step * 1.8D)));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PIGLIN_BRUTE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PIGLIN_BRUTE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PIGLIN_BRUTE_DEATH;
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
