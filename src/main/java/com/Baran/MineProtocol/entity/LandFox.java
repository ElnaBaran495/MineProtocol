package com.Baran.MineProtocol.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

// ランドフォックス。草の上なら、昼も夜も出る敵。体の形はオオカミと同じで、鳴き声や飛びかかる動きはキツネ
public class LandFox extends Monster {

    // 昼はほかの敵が出ないので、そのままだと草原がランドフォックスだらけになる。近くにこの数いたら、自然には出ない
    private static final int NEAR_LIMIT = 4;
    private static final double NEAR = 64.0D;

    public LandFox(EntityType<? extends LandFox> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 14.0D).add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D).add(Attributes.FOLLOW_RANGE, 20.0D);
    }

    // 明るさに関係なく、草の上に出る
    public static boolean canSpawn(EntityType<? extends LandFox> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON) || !Monster.checkAnyLightMonsterSpawnRules(type, level, reason, pos, random)) return false;
        return reason != MobSpawnType.NATURAL || level.getEntitiesOfClass(LandFox.class, new AABB(pos).inflate(NEAR)).size() < NEAR_LIMIT;
    }

    // 描く大きさ（オオカミの何倍か）。当たり判定は ModEntities
    public float size() {
        return 1.5F;
    }

    // 体を低くして、飛びかかる構え
    public boolean crouching() {
        return false;
    }

    // 飛びかかっている途中
    public boolean leaping() {
        return !onGround() && !isInWater() && !onClimbable();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.45F));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2D, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) playSound(SoundEvents.FOX_BITE, getSoundVolume(), getVoicePitch());
        return hit;
    }

    // ---------- 明るい所でも、ほかの敵のように弱らない ----------

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0.0F;
    }

    @Override
    protected void updateNoActionTime() {
    }

    // ---------- キツネと同じところ ----------

    @Override
    protected int calculateFallDamage(float distance, float multiplier) {
        return Mth.ceil((distance - 5.0F) * multiplier);
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return size.height * 0.8F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (getTarget() != null) return SoundEvents.FOX_AGGRO;
        return !level().isDay() && random.nextFloat() < 0.1F ? SoundEvents.FOX_SCREECH : SoundEvents.FOX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.FOX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FOX_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOLF_STEP, 0.1F, 1.2F);
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }
}
