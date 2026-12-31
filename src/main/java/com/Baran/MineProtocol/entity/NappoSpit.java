package com.Baran.MineProtocol.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Vector3f;

// ナッポが飛ばす紫色の毒。プレイヤーに当たると毒を付ける
public class NappoSpit extends ThrowableProjectile {

    private static final float DAMAGE = 2.0F;
    private static final int POISON_TICKS = 80;
    private static final DustParticleOptions PURPLE = new DustParticleOptions(new Vector3f(0.62F, 0.2F, 0.85F), 1.0F);

    public NappoSpit(EntityType<? extends NappoSpit> type, Level level) {
        super(type, level);
    }

    public NappoSpit(Level level, LivingEntity owner) {
        super(ModEntities.NAPPO_SPIT.get(), owner, level);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected float getGravity() {
        return 0.03F;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            for (int i = 0; i < 2; i++) level().addParticle(PURPLE, getRandomX(0.6D), getRandomY(), getRandomZ(0.6D), 0.0D, 0.0D, 0.0D);
        } else if (tickCount > 80) {
            discard();
        }
    }

    // ナッポ同士では当たらない
    @Override
    protected boolean canHitEntity(Entity target) {
        return !(target instanceof NappoEntity) && super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        // 盾で防げば、毒も受けない
        if (level().isClientSide || !result.getEntity().hurt(damageSources().mobProjectile(this, getOwner() instanceof LivingEntity owner ? owner : null), DAMAGE)) return;
        if (result.getEntity() instanceof Player player) player.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS, 0), getOwner());
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide) return;
        playSound(SoundEvents.SLIME_SQUISH_SMALL, 0.4F, 1.4F);
        level().broadcastEntityEvent(this, (byte) 3);
        discard();
    }

    // 当たった場所で、毒のしぶきが散る
    @Override
    public void handleEntityEvent(byte id) {
        if (id != 3) {
            super.handleEntityEvent(id);
            return;
        }
        for (int i = 0; i < 12; i++) level().addParticle(PURPLE, getRandomX(1.6D), getRandomY(), getRandomZ(1.6D), 0.0D, 0.0D, 0.0D);
    }
}
