package com.Baran.MineProtocol.item;

import com.Baran.MineProtocol.weapon.PlugItem;
import com.Baran.MineProtocol.weapon.PlugType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// 使うと、複合ステータス系のアビリティプラグが1つ出る。G1が80%、G2が20%
public class ItemToranomakiG1 extends Item {

    public ItemToranomakiG1(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player instanceof ServerPlayer) {
            ItemStack plug = PlugItem.random(player.getRandom(), PlugType.of(PlugType.Group.COMPOSITE), player.getRandom().nextInt(100) < 80 ? 1 : 2);
            player.displayClientMessage(Component.translatable("weapon.mineprotocol.plug.got", plug.getHoverName()), true);
            if (!player.addItem(plug)) player.drop(plug, false);

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.0f);

            if (!player.isCreative()) stack.shrink(1);
        }

        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> list, TooltipFlag flag) {
        list.add(Component.translatable(this.getDescriptionId() + ".text1").withStyle(ChatFormatting.AQUA));
    }
}
