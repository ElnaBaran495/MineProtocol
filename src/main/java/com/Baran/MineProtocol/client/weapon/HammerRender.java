package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.weapon.HammerSkills;
import com.Baran.MineProtocol.weapon.WeaponItem;
import com.Baran.MineProtocol.weapon.WeaponKind;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

// ハンマーの見た目：ゆっくり振る動きと、持ったらすぐ見えるようにする処理
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, value = Dist.CLIENT)
public class HammerRender {

    private static final int SPIN_TICKS = 8;   // ダストボルテックスで回っている間
    private static final Map<Player, Integer> SWINGS = new WeakHashMap<>();
    private static float raised;

    private static boolean isHammer(ItemStack stack) {
        return stack.getItem() instanceof WeaponItem w && w.kind() == WeaponKind.HAMMER;
    }

    // バニラの振る動きは0.3秒で終わるので、ハンマーだけ自分で進める
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || !player.level().isClientSide) return;
        int t = SWINGS.getOrDefault(player, 0);
        if (!isHammer(player.getMainHandItem())) {
            if (t > 0) SWINGS.remove(player);
            return;
        }
        if (t == 0 && !player.swinging) return;
        int length = player == Minecraft.getInstance().player && WeaponClientEvents.isHeld(WeaponKind.HAMMER, 2) ? SPIN_TICKS : HammerSkills.SWING_TICKS;
        t++;
        player.oAttackAnim = Math.min(1.0F, (t - 1) / (float) length);
        if (t >= length) {
            player.attackAnim = 0;
            SWINGS.remove(player);
        } else {
            player.attackAnim = t / (float) length;
            SWINGS.put(player, t);
        }
    }

    // バニラは次に攻撃できるまで武器を下げておくので、攻撃の遅いハンマーは長い間見えない。下げるぶんを打ち消す
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() == InteractionHand.MAIN_HAND) {
            raised = isHammer(event.getItemStack()) ? event.getEquipProgress() * 0.6F : 0;
            event.getPoseStack().translate(0, raised, 0);
        } else {
            // 左手には影響させない
            event.getPoseStack().translate(0, -raised, 0);
            raised = 0;
        }
    }
}
