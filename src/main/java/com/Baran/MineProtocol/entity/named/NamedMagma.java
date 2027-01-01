package com.Baran.MineProtocol.entity.named;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

// 灼熱の心臓（マグマキューブ）：高く跳んで踏みつぶし、まわりを燃やす（ブロックは燃えない）
public class NamedMagma extends MagmaCube implements NamedEnemy {

    private final NamedCore core = new NamedCore(this, NamedKind.MAGMA_CUBE);
    private static final int SIZE = 6;
    private final Stomp stomp = new Stomp(core, 4.5D, 10.0F, 5);
    private int split;

    public NamedMagma(EntityType<? extends NamedMagma> type, Level level) {
        super(type, level);
        this.xpReward = 60;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return MagmaCube.createAttributes().add(Attributes.MAX_HEALTH, 620.0D).add(Attributes.ATTACK_DAMAGE, 5.0D).add(Attributes.MOVEMENT_SPEED, 0.45D)
                .add(Attributes.ARMOR, 5.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.6D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public NamedCore core() {
        return core;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!core.tick()) {
            stomp.stop();
            return;
        }
        if (split < 2 && core.below(split == 0 ? 0.66F : 0.33F)) {
            split++;
            divide();
        }
        stomp.tick(getTarget());
    }

    // 体の一部がちぎれて、小さい仲間になる
    private void divide() {
        core.sound(SoundEvents.MAGMA_CUBE_SQUISH, 0.6F);
        for (int i = 0; i < 3; i++) {
            Vec3 at = NamedSpawns.findSpot(core.level(), position(), 2.0D, 5.0D, EntityType.ZOMBIE, null);
            MagmaCube small = at == null ? null : EntityType.MAGMA_CUBE.spawn(core.level(), BlockPos.containing(at), MobSpawnType.EVENT);
            if (small == null) continue;
            small.setSize(2, true);
            small.getPersistentData().putBoolean(NamedSpawns.SUMMONED, true);
            small.setTarget(getTarget());
        }
    }

    // 大きさを変えるとHPや攻撃力も変わってしまうので、元に戻す
    @Override
    public void setSize(int size, boolean heal) {
        super.setSize(size, heal);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(620.0D);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.45D);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(5.0D);
        getAttribute(Attributes.ARMOR).setBaseValue(5.0D);
        xpReward = 60;
        if (heal) setHealth(getMaxHealth());
    }

    // 倒されたときに、同じネームドへ分かれないようにする
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && isDeadOrDying()) super.setSize(1, false);
        super.remove(reason);
    }


    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        setSize(SIZE, true);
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
