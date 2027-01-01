package com.Baran.MineProtocol.imagine;

import com.Baran.MineProtocol.effect.ModEffects;
import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// B-ストライダー：溶岩の上を歩ける。しゃがむと沈む。
// プレイヤーの動きは自分の画面の側で決まるので、そちらにも届くポーション効果で調べる
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class LavaWalk {

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.START || player.isShiftKeyDown() || player.isSpectator() || player.getAbilities().flying || player.isPassenger()) return;
        Vec3 move = player.getDeltaMovement();
        if (move.y > 0.0D || !player.hasEffect(ModEffects.WEAPON_BUFFS.get("b_strider").get())) return;
        double y = player.getY();
        for (int by = Mth.floor(y + 0.05D); by >= Mth.floor(y + move.y - 0.1D); by--) {
            BlockPos pos = BlockPos.containing(player.getX(), by, player.getZ());
            FluidState fluid = player.level().getFluidState(pos);
            if (!fluid.is(FluidTags.LAVA) || player.level().getFluidState(pos.above()).is(FluidTags.LAVA)) continue;
            double top = by + fluid.getHeight(player.level(), pos);
            if (y < top - 0.3D || y + move.y > top + 0.01D) return;
            player.setDeltaMovement(move.x, top + 0.002D - y, move.z);
            player.setOnGround(true);
            player.fallDistance = 0.0F;
            return;
        }
    }
}
