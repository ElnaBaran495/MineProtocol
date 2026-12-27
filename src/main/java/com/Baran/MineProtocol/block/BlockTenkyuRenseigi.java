package com.Baran.MineProtocol.block;

import com.Baran.MineProtocol.quest.QuestLogic;
import com.Baran.MineProtocol.weapon.WeaponForge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// 転球練成儀。右クリックで、武器の作成とプラグの付け外しの画面を開く
public class BlockTenkyuRenseigi extends BaseEntityBlock {

    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 3, 15), box(4, 3, 4, 12, 10, 12), box(2, 10, 2, 14, 13, 14));

    public BlockTenkyuRenseigi() {
        super(Properties.of().strength(3.0F, 1200.0F).sound(SoundType.METAL).lightLevel(state -> 10).noOcclusion());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TenkyuRenseigiBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            WeaponForge.open(serverPlayer, pos);
            // チュートリアル「新たな可能性を開け！」用
            QuestLogic.onWeapon(serverPlayer, "renseigi_open", 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> list, TooltipFlag flag) {
        list.add(Component.translatable(getDescriptionId() + ".text1").withStyle(ChatFormatting.AQUA));
    }
}
