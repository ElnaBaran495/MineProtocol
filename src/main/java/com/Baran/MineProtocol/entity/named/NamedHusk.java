package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

// 砂塵の墓守：自分のまわりに砂嵐を起こす。中にいると続けてダメージを受け、力が弱くなる
public class NamedHusk extends Husk implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.HUSK);
    private static final int WINDUP = 26, STORM = 48;
    private static final double RADIUS = 6.0D;
    private int storm, wait = 80;

    public NamedHusk(EntityType<? extends NamedHusk> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes().add(Attributes.MAX_HEALTH, 520.0D).add(Attributes.ATTACK_DAMAGE, 7.0D).add(Attributes.MOVEMENT_SPEED, 0.26D)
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
        if (storm > 0) {
            storm--;
            if (storm >= STORM) {
                core.stand();
                if (storm % 5 == 0) core.ring(position(), RADIUS, core.dust);
                return;
            }
            // 砂嵐の間も歩いてくるので、離れ続けないといけない
            for (int i = 0; i < 14; i++) {
                double a = storm * 0.5D + i * Math.PI / 7, r = RADIUS * (0.25D + random.nextDouble() * 0.75D);
                core.level().sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), getX() + Math.cos(a) * r, getY() + random.nextDouble() * 3.0D, getZ() + Math.sin(a) * r, 2, 0.2D, 0.2D, 0.2D, 0.0D);
            }
            if (storm % 12 == 0) {
                core.ring(position(), RADIUS, core.dust);
                core.sound(SoundEvents.SAND_BREAK, 0.5F);
                core.blast(position(), RADIUS, 4.5F, 0.1D, false);
                core.afflict(position(), RADIUS, MobEffects.WEAKNESS, 100, 0);
            }
            return;
        }
        LivingEntity target = getTarget();
        if (--wait > 0 || target == null || distanceTo(target) > 7.0F) return;
        storm = WINDUP + STORM;
        wait = core.below(0.5F) ? 190 : 250;
        core.sound(SoundEvents.HUSK_AMBIENT, 0.5F);
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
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
