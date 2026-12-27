package com.Baran.MineProtocol.event;

import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.regi.ModEnchantments;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class ModEventEnchantment {

    private static boolean isAlly(LivingEntity entity) {
        return !(entity instanceof Enemy);
    }

    @SubscribeEvent
    public static void onUseHorn(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        Level level = player.level();
        ItemStack horn = event.getItemStack();
        if (level.isClientSide || !horn.is(Items.GOAT_HORN)) return;

        AABB area = new AABB(player.blockPosition()).inflate(16);

        int brave = horn.getEnchantmentLevel(ModEnchantments.BRAVE_NOTE.get());
        if (brave > 0) {
            int duration = 20 * (20 + (brave - 1) * 5);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, ModEventEnchantment::isAlly)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration, e == player ? 1 : 0));
            }
        }

        int halcyon = horn.getEnchantmentLevel(ModEnchantments.HALCYON_NOTE.get());
        if (halcyon > 0) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, ModEventEnchantment::isAlly)) {
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 3, halcyon - 1));
            }
        }

        int solid = horn.getEnchantmentLevel(ModEnchantments.SOLID_GAIN.get());
        if (solid > 0) {
            int duration = 20 * (10 + (solid - 1) * 10);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, ModEventEnchantment::isAlly)) {
                e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, duration, 0));
            }
        }

        int beat = horn.getEnchantmentLevel(ModEnchantments.BREAKING_BEAT.get());
        if (beat > 0) {
            for (Mob mob : level.getEntitiesOfClass(Mob.class, area)) {
                if (mob instanceof Enemy && mob.getTarget() != null) {
                    mob.hurt(level.damageSources().indirectMagic(player, player), beat * 2.0f);
                }
            }
        }

        if (brave + halcyon + solid + beat > 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.2f, 1.0f);
        }
    }
}
