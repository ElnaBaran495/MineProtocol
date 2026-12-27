package com.Baran.MineProtocol.block;

import com.Baran.MineProtocol.regi.MineProtocolBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

// 浮かぶ球体を描くためだけのデータ。保存するものはない
public class TenkyuRenseigiBlockEntity extends BlockEntity {

    public TenkyuRenseigiBlockEntity(BlockPos pos, BlockState state) {
        super(MineProtocolBlocks.BlockEntities.TENKYU_RENSEIGI.get(), pos, state);
    }

    // 球体はブロックの上にはみ出すので、描く範囲を広げておく
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition, worldPosition.offset(1, 2, 1));
    }
}
