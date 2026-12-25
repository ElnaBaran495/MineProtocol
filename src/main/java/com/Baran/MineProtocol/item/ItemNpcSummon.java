package com.Baran.MineProtocol.item;

import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.entity.NpcEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// 地面に使うと、その場所にNPCを出す召喚ブロック
public class ItemNpcSummon extends Item {

    private final NpcEntity.Type type;

    public ItemNpcSummon(NpcEntity.Type type) {
        super(new Item.Properties().stacksTo(16));
        this.type = type;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;

        // 草などすり抜けるブロックならその場所に、そうでなければ叩いた面の隣に出す
        BlockPos clicked = context.getClickedPos();
        BlockPos pos = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty()
                ? clicked : clicked.relative(context.getClickedFace());

        NpcEntity npc = ModEntities.NPC.get().create(server);
        if (npc == null) return InteractionResult.FAIL;

        Player player = context.getPlayer();
        float yaw = player == null ? 0.0F : player.getYRot() + 180.0F;
        npc.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, yaw, 0.0F);
        npc.setYHeadRot(yaw);
        npc.yBodyRot = yaw;
        npc.setNpcType(type);

        if (!level.noCollision(npc)) {
            if (player != null) player.displayClientMessage(Component.translatable("npc.mineprotocol.no_space"), true);
            return InteractionResult.FAIL;
        }

        server.addFreshEntity(npc);
        level.playSound(null, pos, SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (player == null || !player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".text1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("npc.mineprotocol.summon_tooltip").withStyle(ChatFormatting.DARK_GRAY));
    }
}
