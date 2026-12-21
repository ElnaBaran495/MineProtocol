package com.Baran.MineProtocol.event;

import com.Baran.MineProtocol.effect.ModEffects;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.regi.ModEnchantments;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class ModEventHandler {

    // クレセントライト用：リーチ増加のモディファイアに付ける固定ID
    private static final UUID CRESCENT_REACH_UUID = UUID.fromString("7d2f3c41-9a8e-4b6c-a1d0-5e6f7a8b9c10");

    // 旧バージョンの回復役防具が付けていた「永続」のHP増加（ログイン時に掃除する）
    private static final UUID[] LEGACY_ARMOR_UUIDS = {
            UUID.fromString("3fa70c21-9f0b-4df8-8b07-7e57f8dcf1d5"),
            UUID.fromString("6d35b116-58f8-4f89-9203-2b7281e4d76d"),
            UUID.fromString("f84a6b3c-0a94-4a5e-9d4c-234b1e7e4b5b"),
            UUID.fromString("b1a5a7f3-6c74-4bdf-9b6e-7b3c6e8e4a4d")
    };

    // ドロドロ：プレイヤーが倒したMobのドロップを2倍にする
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof Player) return; // プレイヤーの持ち物は増やさない
        if (!(event.getSource().getEntity() instanceof Player player)) return;
        if (!player.hasEffect(ModEffects.DOUBLE_DROPS.get())) return;

        // Mobが装備していた（拾った）アイテムは増やさない
        List<ItemStack> equipment = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack worn = victim.getItemBySlot(slot);
            if (!worn.isEmpty()) equipment.add(worn);
        }

        List<ItemEntity> extraDrops = new ArrayList<>();
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            boolean isEquipment = equipment.stream().anyMatch(e -> ItemStack.isSameItemSameTags(e, stack));
            if (isEquipment) continue;
            extraDrops.add(new ItemEntity(drop.level(), drop.getX(), drop.getY(), drop.getZ(), stack.copy()));
        }
        event.getDrops().addAll(extraDrops);
    }

    // 耐雷：雷に打たれる処理そのものを取り消す（ダメージも炎上も防ぐ）
    @SubscribeEvent
    public static void onStruckByLightning(EntityStruckByLightningEvent event) {
        if (event.getEntity() instanceof LivingEntity living
                && living.hasEffect(ModEffects.THUNDER_IMMUNITY.get())) {
            event.setCanceled(true);
        }
    }

    // 耐土・耐闇
    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity entity = event.getEntity();
        DamageSource source = event.getSource();

        if (source.is(DamageTypes.IN_WALL) && entity.hasEffect(ModEffects.NO_SUFFOCATION.get())) {
            event.setCanceled(true);
            return;
        }

        if (entity.hasEffect(ModEffects.DRAGON_BREATH_IMMUNITY.get()) && isDragonBreath(source)) {
            event.setCanceled(true);
        }
    }

    // ドラゴンブレスかどうか：ドラゴンが原因の間接魔法、またはドラゴンブレスの雲
    private static boolean isDragonBreath(DamageSource source) {
        if (!source.is(DamageTypes.INDIRECT_MAGIC)) return false;
        if (source.getEntity() instanceof EnderDragon) return true;
        return source.getDirectEntity() instanceof AreaEffectCloud cloud
                && cloud.getParticle().getType() == ParticleTypes.DRAGON_BREATH;
    }

    // クレセントライト：メインハンドの武器に付いていれば攻撃のリーチを伸ばす
    @SubscribeEvent
    public static void onItemAttributes(ItemAttributeModifierEvent event) {
        if (event.getSlotType() != EquipmentSlot.MAINHAND) return;
        int level = event.getItemStack().getEnchantmentLevel(ModEnchantments.CRESCENT_LIGHT.get());
        if (level <= 0) return;
        event.addModifier(ForgeMod.ENTITY_REACH.get(),
                new AttributeModifier(CRESCENT_REACH_UUID, "Crescent light reach", level, AttributeModifier.Operation.ADDITION));
    }

    // 旧バージョンの防具が残したHP増加を取り除く
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        AttributeInstance maxHealth = event.getEntity().getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) return;
        for (UUID uuid : LEGACY_ARMOR_UUIDS) {
            maxHealth.removePermanentModifier(uuid);
        }
    }
}
