package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

// 錆びない守護者（アイアンゴーレム）：両腕で地面を叩く。HPが半分を切ると、離れた相手には跳んで踏みつけてくる
public class NamedGolem extends IronGolem implements NamedEnemy, Enemy {

    private static final int WINDUP = 24, FLY = 18;
    private static final double RADIUS = 5.0D;

    private final NamedCore core = new NamedCore(this, NamedKind.IRON_GOLEM);
    private int slam, leap, wait = 80;
    private Vec3 goal = Vec3.ZERO;

    public NamedGolem(EntityType<? extends NamedGolem> type, Level level) {
        super(type, level);
        this.xpReward = 70;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return IronGolem.createAttributes().add(Attributes.MAX_HEALTH, 900.0D).add(Attributes.ATTACK_DAMAGE, 11.0D).add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ARMOR, 6.0D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    // 普通のゴーレムと違い、プレイヤーを狙う
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) {
            if (slam > 0 || leap > 0) wait = 60;
            slam = leap = 0;
            return;
        }
        if (leap > 0) {
            fly();
            return;
        }
        if (slam > 0) {
            core.stand();
            if (slam % 5 == 0) core.ring(position(), RADIUS, core.dust);
            if (--slam == 0) hitGround(10.0F);
            return;
        }
        LivingEntity target = getTarget();
        if (--wait > 0 || target == null || !onGround()) return;
        double distance = distanceTo(target);
        if (distance < 4.5D) {
            slam = WINDUP;
            core.sound(SoundEvents.IRON_GOLEM_REPAIR, 0.5F);
        } else if (core.below(0.5F) && distance < 14.0D && hasLineOfSight(target)) {
            leap = FLY;
            goal = target.position();
            core.face(goal);
            Vec3 way = goal.subtract(position()).multiply(1, 0, 1).scale(1.0D / FLY);
            setDeltaMovement(way.x, 0.75D, way.z);
            core.sound(SoundEvents.IRON_GOLEM_HURT, 0.6F);
        }
    }

    // 跳んでいる間は、落ちる場所に印を出す
    private void fly() {
        Vec3 way = goal.subtract(position()).multiply(1, 0, 1);
        setDeltaMovement(way.x / Math.max(3, leap), getDeltaMovement().y, way.z / Math.max(3, leap));
        if (leap % 4 == 0) core.ring(goal, RADIUS, core.dust);
        if (leap > 1) leap--;
        if (leap > FLY - 5 || !onGround()) return;
        leap = 0;
        hitGround(12.0F);
    }

    private void hitGround(float damage) {
        wait = 130;
        // 両腕を振り上げる動き
        level().broadcastEntityEvent(this, (byte) 4);
        BlockState ground = level().getBlockState(blockPosition().below());
        if (ground.isAir()) ground = Blocks.STONE.defaultBlockState();
        for (int i = 0; i < 28; i++) {
            Vec3 at = position().add(new Vec3(RADIUS * Math.sqrt(random.nextDouble()), 0.2D, 0.0D).yRot(random.nextFloat() * 6.283F));
            core.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y, at.z, 6, 0.2D, 0.1D, 0.2D, 0.1D);
        }
        core.sound(SoundEvents.IRON_GOLEM_ATTACK, 0.5F);
        core.sound(SoundEvents.GENERIC_EXPLODE, 0.6F);
        core.blast(position(), RADIUS, damage, 0.7D, false);
    }

    // ---------- 普通のゴーレムと違うところ ----------

    // 鉄で直すことはできない
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public boolean canAttackType(EntityType<?> type) {
        return type == EntityType.PLAYER || super.canAttackType(type);
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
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
