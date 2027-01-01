package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// 嘆きの白鯨：涙をたくさん落として爆発させる。火の玉を打ち返すと大ダメージになるが、1発では倒れない
public class NamedGhast extends Ghast implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.GHAST);
    private static final int WINDUP = 32;
    private static final double RADIUS = 2.6D;
    private static final float REFLECT = 70.0F;
    private final List<Vec3> spots = new ArrayList<>();
    private int cry, wait = 110;

    public NamedGhast(EntityType<? extends NamedGhast> type, Level level) {
        super(type, level);
        this.xpReward = 80;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Ghast.createAttributes().add(Attributes.MAX_HEALTH, 560.0D).add(Attributes.ARMOR, 2.0D);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) {
            cry = 0;
            setCharging(false);
            return;
        }
        // 普通のガストは、同じ高さの相手しか見つけられない。ネームドは、高さが違っても見つける
        if (getTarget() == null && tickCount % 20 == 0) setTarget(level().getNearestPlayer(getX(), getY(), getZ(), 64.0D, true));
        LivingEntity target = getTarget();
        if (cry > 0) {
            cry--;
            for (Vec3 at : spots) {
                if (cry % 5 == 0) core.ring(at, RADIUS, core.dust);
                core.level().sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y + cry * 0.35D, at.z, 3, 0.15D, 0.2D, 0.15D, 0.0D);
            }
            if (cry > 0) return;
            for (Vec3 at : spots) {
                core.level().sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                core.level().sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.3D, at.z, 40, 1.0D, 0.2D, 1.0D, 0.1D);
                core.blast(at, RADIUS, 9.0F, 0.4D, false);
            }
            core.sound(spots.get(0), SoundEvents.GENERIC_EXPLODE, 1.1F);
            wait = 130;
            return;
        }
        if (--wait > 0 || target == null || distanceTo(target) > 60.0F) return;
        cry = WINDUP;
        spots.clear();
        int count = core.below(0.5F) ? 8 : 5;
        for (int i = 0; i < count; i++) {
            Vec3 at = target.position();
            if (i > 0) at = at.add(new Vec3(3.0D + random.nextDouble() * 4.0D, 0, 0).yRot(random.nextFloat() * 6.283F));
            spots.add(core.floor(at));
        }
        core.sound(target.position(), SoundEvents.GHAST_SCREAM, 0.7F);
    }

    // 普通のガストは、打ち返された火の玉が当たると必ず倒れる。ネームドは、大ダメージにとどめる
    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, source.getDirectEntity() instanceof LargeFireball && amount >= 400.0F ? REFLECT : amount);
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
