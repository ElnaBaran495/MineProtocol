package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 骨鳴りの射手長：狙った場所に矢の雨を降らせる。近づかれるとうしろへ跳ぶ
public class NamedSkeleton extends Skeleton implements NamedEnemy {

    private static final int WARNING = 30, RAIN = 40;
    private static final double RADIUS = 3.0D;

    private final NamedCore core = new NamedCore(this, NamedKind.SKELETON);
    private int rain, wait = 100, leapWait;
    private Vec3 spot = Vec3.ZERO;
    private double height;

    public NamedSkeleton(EntityType<? extends NamedSkeleton> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Skeleton.createAttributes().add(Attributes.MAX_HEALTH, 440.0D).add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ARMOR, 2.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.5D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) return;
        if (rain > 0) rain();
        LivingEntity target = getTarget();
        if (target == null) return;

        if (--leapWait <= 0 && onGround() && distanceToSqr(target) < 3.5D * 3.5D) {
            leapWait = 80;
            Vec3 away = position().subtract(target.position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 1.0E-4D ? getLookAngle().scale(-1) : away.normalize();
            setDeltaMovement(away.x * 0.95D, 0.42D, away.z * 0.95D);
            core.burst(ParticleTypes.CLOUD, 8, 0.3D);
            core.sound(SoundEvents.SKELETON_STEP, 0.6F);
        }
        if (--wait <= 0 && rain <= 0 && hasLineOfSight(target) && distanceToSqr(target) < 24.0D * 24.0D) {
            rain = WARNING + RAIN;
            wait = 200;
            spot = ground(target.position());
            // 天井がある所では、天井のすぐ下から降らせる
            Vec3 top = spot.add(0, 9.0D, 0);
            height = level().clip(new ClipContext(spot.add(0, 1.0D, 0), top, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation().y - 0.4D;
            core.sound(SoundEvents.SKELETON_AMBIENT, 0.5F);
            core.sound(spot, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 0.6F);
        }
    }

    private Vec3 ground(Vec3 from) {
        return level().clip(new ClipContext(from.add(0, 0.5D, 0), from.add(0, -6.0D, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
    }

    private void rain() {
        rain--;
        if (rain % 5 == 0) core.ring(spot, RADIUS, core.dust);
        if (rain >= RAIN || rain % 2 != 0) return;
        Vec3 at = spot.add(new Vec3(RADIUS * Math.sqrt(random.nextDouble()), 0.0D, 0.0D).yRot(random.nextFloat() * 6.283F));
        Arrow arrow = new Arrow(level(), this);
        arrow.setPos(at.x, height, at.z);
        arrow.setBaseDamage(2.5D);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.shoot(0.0D, -1.0D, 0.0D, 1.8F, 0.0F);
        level().addFreshEntity(arrow);
        if (rain % 6 == 0) core.sound(spot, SoundEvents.ARROW_SHOOT, 0.8F + random.nextFloat() * 0.3F);
    }

    // ---------- 普通のスケルトンと違うところ ----------

    @Override
    protected AbstractArrow getArrow(ItemStack stack, float power) {
        AbstractArrow arrow = super.getArrow(stack, power);
        arrow.setBaseDamage(arrow.getBaseDamage() + 1.0D);
        return arrow;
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
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    protected void doFreezeConversion() {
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
