package com.Baran.MineProtocol.entity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

// 海を泳ぐ、追加した魚（スズメダイ、クジャクカサゴ、シマフグ、アンコウ、カツオ、マグロ）。
// 見た目は、同じ名前のアイテムの絵をそのまま使う（SeaFishRenderer）
public class SeaFish extends AbstractSchoolingFish {

    // 水の外でも、泳いでいる姿で描く（Bイマジンで呼び出したとき）
    public boolean swimming;
    // お腹のふくらみ（0〜1。見た目だけ）。シマフグだけが使う
    public float puff;
    private ItemStack look;

    public SeaFish(EntityType<? extends SeaFish> type, Level level) {
        super(type, level);
    }

    // 魚の種類（アイテムのIDと同じ名前）
    public String kind() {
        return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath();
    }

    public ItemStack look() {
        if (look == null) look = new ItemStack(BuiltInRegistries.ITEM.get(BuiltInRegistries.ENTITY_TYPE.getKey(getType())));
        return look;
    }

    // 絵の大きさ（1で、長さがだいたい1ブロック）
    public float size() {
        return switch (kind()) {
            case "suzume" -> 0.5F;
            case "kujyaku" -> 0.6F;
            case "hugu" -> 0.6F;
            case "ankou" -> 0.9F;
            case "katuo" -> 1.0F;
            case "tuna" -> 2.2F;
            default -> 1.0F;
        };
    }

    // マグロとアンコウは、1匹でいる
    @Override
    public int getMaxSchoolSize() {
        return switch (kind()) {
            case "suzume" -> 6;
            case "katuo" -> 5;
            case "tuna", "ankou" -> 1;
            default -> 2;
        };
    }

    // カサゴとフグは、素手や近くからなぐった相手に毒を返す
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && source.getDirectEntity() instanceof LivingEntity enemy && (kind().equals("kujyaku") || kind().equals("hugu"))) {
            enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0), this);
        }
        return hurt;
    }

    // バケツには入らない
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(Items.WATER_BUCKET);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.COD_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.COD_FLOP;
    }
}
