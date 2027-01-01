package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 呪われた司祭：相手を追いかける呪いの輪を付ける。輪が止まったあと爆発する
public class NamedZombieVillager extends ZombieVillager implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.ZOMBIE_VILLAGER);
    private static final int CHASE = 40, LOCK = 14;
    private static final double RADIUS = 3.0D;
    private int curse, wait = 80, called;
    private Vec3 spot = Vec3.ZERO;

    public NamedZombieVillager(EntityType<? extends NamedZombieVillager> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes().add(Attributes.MAX_HEALTH, 500.0D).add(Attributes.ATTACK_DAMAGE, 7.0D).add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ARMOR, 3.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.6D).add(Attributes.FOLLOW_RANGE, 40.0D);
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
            core.sound(SoundEvents.ZOMBIE_VILLAGER_CURE, 1.5F);
            core.call(EntityType.ZOMBIE_VILLAGER, 2);
        }
        LivingEntity target = getTarget();
        if (curse > 0) {
            curse--;
            if (curse > LOCK && target != null) spot = core.floor(target.position());
            // 追いかけている間は紫の輪、止まったら赤い輪
            if (curse % 3 == 0) core.ring(spot, RADIUS, curse > LOCK ? ParticleTypes.WITCH : DustParticleOptions.REDSTONE);
            if (curse == LOCK) core.sound(spot, SoundEvents.BELL_BLOCK, 0.6F);
            if (curse > 0) return;
            core.level().sendParticles(ParticleTypes.SOUL, spot.x, spot.y + 0.5D, spot.z, 40, 1.2D, 0.6D, 1.2D, 0.05D);
            core.blast(spot, RADIUS, 9.0F, 0.4D, false);
            core.afflict(spot, RADIUS, MobEffects.WEAKNESS, 120, 0);
            core.afflict(spot, RADIUS, MobEffects.HUNGER, 200, 2);
            core.sound(spot, SoundEvents.GENERIC_EXPLODE, 0.8F);
            wait = core.below(0.5F) ? 80 : 130;
            return;
        }
        if (--wait > 0 || target == null || distanceTo(target) > 20.0F) return;
        curse = CHASE + LOCK;
        swing(InteractionHand.MAIN_HAND);
        core.sound(SoundEvents.ZOMBIE_VILLAGER_AMBIENT, 0.5F);
    }

    // 金のリンゴで治すことはできない
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        setVillagerData(getVillagerData().setProfession(VillagerProfession.CLERIC));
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
