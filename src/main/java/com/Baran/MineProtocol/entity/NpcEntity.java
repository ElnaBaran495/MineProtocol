package com.Baran.MineProtocol.entity;

import com.Baran.MineProtocol.client.ClientHooks;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

// 召喚ブロックから出てくるNPC。歩かず、ダメージを受けず、しゃがみ殴りで召喚ブロックに戻る
public class NpcEntity extends PathfinderMob {

    public enum Type {
        SHOP("kinenhin"),
        RECEPTION("uketsuke"),
        LAB("kenkyujo");

        public final String id;

        Type(String id) {
            this.id = id;
        }

        public Item summonItem() {
            return switch (this) {
                case SHOP -> MineProtocolItems.KINENHIN_SUMMON.get();
                case RECEPTION -> MineProtocolItems.UKETSUKE_SUMMON.get();
                case LAB -> MineProtocolItems.KENKYUJO_SUMMON.get();
            };
        }

        public static Type byIndex(int index) {
            Type[] all = values();
            return index >= 0 && index < all.length ? all[index] : SHOP;
        }
    }

    // NPCの種類はクライアントにも送る（スキンの切り替えに使う）
    private static final EntityDataAccessor<Integer> NPC_TYPE =
            SynchedEntityData.defineId(NpcEntity.class, EntityDataSerializers.INT);

    public NpcEntity(EntityType<? extends NpcEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(NPC_TYPE, 0);
    }

    public Type getNpcType() {
        return Type.byIndex(entityData.get(NPC_TYPE));
    }

    public void setNpcType(Type type) {
        entityData.set(NPC_TYPE, type.ordinal());
        setCustomName(Component.translatable("entity.mineprotocol.npc." + type.id));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("NpcType", entityData.get(NPC_TYPE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(NPC_TYPE, tag.getInt("NpcType"));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // /kill や奈落だけは通す
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (level().isClientSide) return false;

        if (source.getEntity() instanceof Player player && source.getDirectEntity() == player) {
            if (player.isShiftKeyDown()) {
                pickUp(player);
            } else {
                player.displayClientMessage(Component.translatable("npc.mineprotocol.pickup_hint"), true);
            }
        }
        return false;
    }

    private void pickUp(Player player) {
        if (!player.getAbilities().instabuild) {
            spawnAtLocation(new ItemStack(getNpcType().summonItem()));
        }
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.ARMOR_STAND_BREAK, SoundSource.NEUTRAL, 1.0F, 1.0F);
        discard();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;

        switch (getNpcType()) {
            case SHOP -> {
                if (level().isClientSide) {
                    int npcId = getId();
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openShop(npcId));
                }
            }
            case RECEPTION -> {
                if (level().isClientSide) {
                    int npcId = getId();
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openReception(npcId));
                }
            }
            case LAB -> {
                if (level().isClientSide) {
                    int npcId = getId();
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openLab(npcId));
                }
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(getNpcType().summonItem());
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
