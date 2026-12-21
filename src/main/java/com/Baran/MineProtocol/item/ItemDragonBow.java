package com.Baran.MineProtocol.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ItemDragonBow extends BowItem {

    private static final int SKILL_DURATION_TICKS = 600;   // 効果時間 30秒
    private static final int SKILL_COOLDOWN_TICKS = 1800;  // クールダウン 90秒
    private static final String KEY = "mineprotocol_dragon_bow_skill"; // 保存データの名前

    public ItemDragonBow() {
        super(new Properties().durability(500));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!player.isShiftKeyDown()) {
            return super.use(level, player, hand);
        }

        if (!level.isClientSide) {
            CompoundTag data = player.getPersistentData();
            long now = level.getGameTime();
            long last = data.getLong(KEY);
            long elapsed = now - last;

            if (last != 0 && elapsed < SKILL_COOLDOWN_TICKS) {
                long remainSec = (SKILL_COOLDOWN_TICKS - elapsed + 19) / 20;
                player.displayClientMessage(
                        Component.literal("ハンタースピリット：あと" + remainSec + "秒")
                                .withStyle(ChatFormatting.GRAY),
                        true);
            } else {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SKILL_DURATION_TICKS, 0));
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.0F);
                data.putLong(KEY, now);
            }
        }

        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> list, TooltipFlag flag) {
        list.add(Component.translatable(this.getDescriptionId() + ".text1").withStyle(ChatFormatting.AQUA));
        list.add(Component.translatable(this.getDescriptionId() + ".text2").withStyle(ChatFormatting.GREEN));
    }
}
