package com.Baran.MineProtocol.event;

import com.Baran.MineProtocol.client.ClientHooks;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.shop.ShopLogic;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class ShopEvents {

    // 記念品交換所の村人を右クリックしたら、バニラの取引画面の代わりに専用画面を開く
    @SubscribeEvent
    public static void onInteractVillager(PlayerInteractEvent.EntityInteract event) {
        if (!ShopLogic.isShopVillager(event.getTarget())) return;
        // 名札やリードを使うときは邪魔しない
        if (event.getItemStack().is(Items.NAME_TAG) || event.getItemStack().is(Items.LEAD)) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        if (event.getLevel().isClientSide) {
            int villagerId = event.getTarget().getId();
            // 画面のクラスはクライアントにしかないので、クライアントのときだけ読み込む
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openShop(villagerId));
        }
    }
}
