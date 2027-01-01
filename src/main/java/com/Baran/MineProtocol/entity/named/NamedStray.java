package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 凍える狙撃手：氷の矢をまとめて撃つ。近づかれると、まわりを凍らせて動きを遅くする
public class NamedStray extends Stray implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.STRAY);
    private static final int WINDUP = 22, FREEZE = 20;
    private static final double RADIUS = 4.0D;
    private int aim, freeze, wait = 90, freezeWait = 60;

    public NamedStray(EntityType<? extends NamedStray> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractSkeleton.createAttributes().add(Attributes.MAX_HEALTH, 460.0D).add(Attributes.ATTACK_DAMAGE, 4.0D).add(Attributes.MOVEMENT_SPEED, 0.27D)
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
            aim = freeze = 0;
            return;
        }
        LivingEntity target = getTarget();
        if (freeze > 0) {
            core.stand();
            if (freeze % 4 == 0) core.ring(position(), RADIUS, ParticleTypes.SNOWFLAKE);
            if (--freeze > 0) return;
            freezeWait = 160;
            core.burst(ParticleTypes.SNOWFLAKE, 80, 1.6D);
            core.sound(SoundEvents.GLASS_BREAK, 0.7F);
            core.blast(position(), RADIUS, 7.0F, 0.3D, false);
            core.afflict(position(), RADIUS, MobEffects.MOVEMENT_SLOWDOWN, 80, 2);
            return;
        }
        if (aim > 0) {
            core.stand();
            if (target != null) {
                core.face(target.position());
                // 狙っている向きを、雪の粒で見せる
                Vec3 from = getEyePosition(), line = target.getBoundingBox().getCenter().subtract(from).normalize();
                if (aim % 3 == 0) for (double d = 1.0D; d < 8.0D; d += 0.7D) core.level().sendParticles(ParticleTypes.SNOWFLAKE, from.x + line.x * d, from.y + line.y * d, from.z + line.z * d, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            if (--aim == 0) volley(target);
            return;
        }
        wait--;
        freezeWait--;
        if (target == null) return;
        if (freezeWait <= 0 && distanceTo(target) < 4.0F) {
            freeze = FREEZE;
            core.sound(SoundEvents.STRAY_AMBIENT, 0.5F);
        } else if (wait <= 0 && distanceTo(target) < 24.0F && hasLineOfSight(target)) {
            aim = WINDUP;
            core.sound(SoundEvents.STRAY_AMBIENT, 0.8F);
        }
    }

    private void volley(@Nullable LivingEntity target) {
        wait = 130;
        if (target == null) return;
        Vec3 way = target.getBoundingBox().getCenter().subtract(getEyePosition());
        for (int i = -2; i <= 2; i++) {
            Vec3 side = way.yRot(i * 6.0F * Mth.DEG_TO_RAD);
            AbstractArrow arrow = getArrow(new ItemStack(Items.ARROW), 1.0F);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.setBaseDamage(2.5D);
            arrow.shoot(side.x, side.y + side.horizontalDistance() * 0.06D, side.z, 2.4F, 0.0F);
            level().addFreshEntity(arrow);
        }
        core.sound(SoundEvents.SKELETON_SHOOT, 0.6F);
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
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
