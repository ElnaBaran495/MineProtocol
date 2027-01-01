package com.Baran.MineProtocol.imagine;

import com.Baran.MineProtocol.entity.summon.SummonEntity;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.network.BImagineStatePacket;
import com.Baran.MineProtocol.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// Bイマジンを呼び出すときの処理とクールタイム（サーバー側）。
// クールタイムは、呼んだMobが全部消えて、付けた効果も切れたときから数える。着け替えても消えないように、種類ごとに覚えておく
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class BImagines {

    private static class Use {
        int alive;
        // 付けた効果が切れる時刻と、次に使える時刻
        long effect, ready;
    }

    private static final Map<UUID, Map<BKind, Use>> USES = new HashMap<>();

    private static Use use(UUID player, BKind kind) {
        return USES.computeIfAbsent(player, id -> new EnumMap<>(BKind.class)).computeIfAbsent(kind, k -> new Use());
    }

    private static ItemStack equipped(ServerPlayer player, int index) {
        return ImagineCapability.get(player).getStackInSlot(ImagineInventory.E_SLOTS + index);
    }

    public static void summon(ServerPlayer player, int index) {
        if (index < 0 || index >= ImagineInventory.B_SLOTS || !player.isAlive() || player.isSpectator()) return;
        ItemStack stack = equipped(player, index);
        if (!(stack.getItem() instanceof BImagineItem imagine)) return;
        Use use = use(player.getUUID(), imagine.kind());
        long now = player.level().getGameTime();
        if (use.alive > 0 || now < use.effect || now < use.ready) return;
        int count = SummonEntity.summon(player, imagine.kind());
        if (count == 0) {
            player.displayClientMessage(Component.translatable("imagine.mineprotocol.b.no_target"), true);
            return;
        }
        use.alive = count;
        sync(player);
    }

    // 呼んだMobが1体消えた。全部消えたらクールタイムを始める
    public static void gone(MinecraftServer server, UUID owner, BKind kind) {
        Use use = use(owner, kind);
        if (use.alive <= 0 || --use.alive > 0) return;
        use.ready = Math.max(server.overworld().getGameTime(), use.effect) + kind.cooldown();
        ServerPlayer player = server.getPlayerList().getPlayer(owner);
        if (player != null) sync(player);
    }

    // 主人に付けた効果が、until まで続く
    public static void effect(ServerPlayer player, BKind kind, long until) {
        use(player.getUUID(), kind).effect = until;
    }

    // 効果が切れた瞬間に、画面の表示をクールタイムに変える
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || !USES.containsKey(player.getUUID())) return;
        long now = player.level().getGameTime();
        for (Use use : USES.get(player.getUUID()).values()) if (use.effect == now) sync(player);
    }

    // 倒れると効果も消えるので、そこからクールタイムを数える
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !USES.containsKey(player.getUUID())) return;
        long now = player.level().getGameTime();
        USES.get(player.getUUID()).forEach((kind, use) -> {
            if (use.effect <= now) return;
            use.effect = now;
            if (use.alive == 0) use.ready = now + kind.cooldown();
        });
        sync(player);
    }

    // 画面のアイコンのために、着けているものと残り時間を送る
    public static void sync(ServerPlayer player) {
        // ログインの途中（通信の準備ができる前）は送れない。ログインが終わったときに改めて送る
        if (player.connection == null) return;
        ItemStack[] items = new ItemStack[ImagineInventory.B_SLOTS];
        int[] left = new int[items.length], total = new int[items.length];
        for (int i = 0; i < items.length; i++) {
            items[i] = equipped(player, i);
            if (!(items[i].getItem() instanceof BImagineItem imagine)) continue;
            Use use = use(player.getUUID(), imagine.kind());
            // 呼び出している間と、効果が続いている間は -1
            long now = player.level().getGameTime();
            left[i] = use.alive > 0 || now < use.effect ? -1 : (int) Math.max(0L, use.ready - now);
            total[i] = imagine.kind().cooldown();
        }
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BImagineStatePacket(items, left, total));
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        USES.clear();
    }
}
