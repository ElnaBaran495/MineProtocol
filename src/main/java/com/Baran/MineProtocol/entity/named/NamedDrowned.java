package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 沈んだ銛撃ち：トライデントを扇の形に投げる。昼でも陸でも襲ってくる
public class NamedDrowned extends Drowned implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.DROWNED);
    private static final int WINDUP = 20;
    private int aim, wait = 70;

    public NamedDrowned(EntityType<? extends NamedDrowned> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes().add(Attributes.MAX_HEALTH, 520.0D).add(Attributes.ATTACK_DAMAGE, 7.0D).add(Attributes.MOVEMENT_SPEED, 0.26D)
                .add(Attributes.ARMOR, 3.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.6D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) {
            aim = 0;
            return;
        }
        LivingEntity target = getTarget();
        if (aim > 0) {
            core.stand();
            if (target != null) core.face(target.position());
            if (aim % 4 == 0) core.burst(ParticleTypes.BUBBLE_POP, 8, 0.6D);
            if (--aim == 0) volley(target);
            return;
        }
        if (--wait > 0 || target == null || distanceTo(target) > 20.0F || !hasLineOfSight(target)) return;
        aim = WINDUP;
        core.sound(SoundEvents.DROWNED_AMBIENT, 0.5F);
    }

    // HPが半分を切ると、3本から5本に増える
    private void volley(@Nullable LivingEntity target) {
        wait = 110;
        if (target == null) return;
        int count = core.below(0.5F) ? 5 : 3;
        Vec3 from = getEyePosition(), way = target.getBoundingBox().getCenter().subtract(from);
        for (int i = 0; i < count; i++) {
            Vec3 side = way.yRot((i - (count - 1) / 2.0F) * 11.0F * Mth.DEG_TO_RAD);
            ThrownTrident trident = new ThrownTrident(level(), this, new ItemStack(Items.TRIDENT));
            trident.pickup = AbstractArrow.Pickup.DISALLOWED;
            trident.shoot(side.x, side.y + side.horizontalDistance() * 0.1D, side.z, 2.0F, 0.0F);
            level().addFreshEntity(trident);
        }
        swing(InteractionHand.MAIN_HAND);
        core.sound(SoundEvents.DROWNED_SHOOT, 0.7F);
    }

    // 普通のドラウンドは、昼の陸にいる相手を襲わない
    @Override
    public boolean okTarget(@Nullable LivingEntity target) {
        return target != null;
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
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
