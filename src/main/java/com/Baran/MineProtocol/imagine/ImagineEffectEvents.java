package com.Baran.MineProtocol.imagine;

import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

// MOD独自の属性（回復量・落下ダメージ軽減・採掘速度・空腹軽減・経験値・火炎ダメージ軽減）の効き目
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class ImagineEffectEvents {

    private static double value(Player player, RegistryObject<Attribute> attribute) {
        var instance = player.getAttribute(attribute.get());
        return instance == null ? 0.0D : instance.getValue();
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof Player player) {
            event.setAmount((float) (event.getAmount() * (1.0D + value(player, ImagineAttributes.HEAL_BONUS))));
        }
    }

    // 軽減は最大90%まで
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        double reduction = 0.0D;
        if (event.getSource().is(DamageTypeTags.IS_FALL)) reduction = value(player, ImagineAttributes.FALL_REDUCTION);
        else if (event.getSource().is(DamageTypeTags.IS_FIRE)) reduction = value(player, ImagineAttributes.FIRE_REDUCTION);
        if (reduction > 0) event.setAmount((float) (event.getAmount() * (1.0D - Math.min(reduction, 0.9D))));
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        double bonus = value(event.getEntity(), ImagineAttributes.MINING_SPEED);
        if (bonus > 0) event.setNewSpeed((float) (event.getNewSpeed() * (1.0D + bonus)));
    }

    // 経験値オーブを拾うときに増やす（端数は確率で1増える）
    @SubscribeEvent
    public static void onPickupXp(PlayerXpEvent.PickupXp event) {
        double bonus = value(event.getEntity(), ImagineAttributes.XP_BONUS);
        if (bonus <= 0) return;
        double raw = event.getOrb().value * (1.0D + bonus);
        int amount = (int) raw;
        if (event.getEntity().getRandom().nextDouble() < raw - amount) amount++;
        event.getOrb().value = amount;
    }

    // お腹が減る量を減らす。前のティックからの増え分を割合で小さくする（4を超えて戻った瞬間は何もしない）
    private static final Map<UUID, Float> LAST_EXHAUSTION = new WeakHashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        float now = player.getFoodData().getExhaustionLevel();
        Float last = LAST_EXHAUSTION.get(player.getUUID());
        double reduction = Math.min(value(player, ImagineAttributes.HUNGER_REDUCTION), 0.9D);
        if (last != null && reduction > 0 && now > last) {
            now = (float) (last + (now - last) * (1.0D - reduction));
            player.getFoodData().setExhaustion(now);
        }
        LAST_EXHAUSTION.put(player.getUUID(), now);
    }
}
