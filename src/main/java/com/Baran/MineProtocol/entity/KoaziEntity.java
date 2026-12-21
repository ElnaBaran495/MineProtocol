package com.Baran.MineProtocol.entity;

import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

// アステルコアジ：バニラのタラと同じ「群れで泳ぐ魚」。泳ぎ方・群れ・陸でのピチピチは親クラスがやってくれる
public class KoaziEntity extends AbstractSchoolingFish {

    public KoaziEntity(EntityType<? extends KoaziEntity> type, Level level) {
        super(type, level);
    }

    // バケツで捕まえたときに渡すアイテム
    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(MineProtocolItems.KOAZI_BUCKET.get());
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
