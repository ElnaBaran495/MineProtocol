package com.Baran.MineProtocol.entity.named;

import com.Baran.MineProtocol.entity.ModEntities;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

// 普通のMobも、ごくまれにイデアを落とす（プレイヤーが倒したときだけ）。
// ネコ、NPC、ナッポβのように、決まった手に入れ方しかないものは入れない
@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID)
public class IdeaDrops {

    // 0.3%
    private static final float CHANCE = 0.003F;

    private static Map<EntityType<?>, Supplier<Item>> ideas;

    private static Map<EntityType<?>, Supplier<Item>> ideas() {
        if (ideas == null) {
            ideas = new HashMap<>(Map.of(
                    EntityType.ZOMBIE, MineProtocolItems.IDEA_ZOMBIE,
                    EntityType.SKELETON, MineProtocolItems.IDEA_SKELETON,
                    EntityType.SPIDER, MineProtocolItems.IDEA_SPIDER,
                    EntityType.CREEPER, MineProtocolItems.IDEA_CREEPER,
                    EntityType.ENDERMAN, MineProtocolItems.IDEA_ENDERMAN,
                    EntityType.CHICKEN, MineProtocolItems.IDEA_CHICKEN,
                    ModEntities.NAPPO.get(), MineProtocolItems.IDEA_NAPPO,
                    ModEntities.URIBO.get(), MineProtocolItems.IDEA_PINK_URIBO));
            ideas.put(ModEntities.KOAZI.get(), MineProtocolItems.IDEA_AJI);
            ideas.put(EntityType.COW, MineProtocolItems.IDEA_COW);
            ideas.put(EntityType.SHEEP, MineProtocolItems.IDEA_SHEEP);
            ideas.put(EntityType.RABBIT, MineProtocolItems.IDEA_RABBIT);
            ideas.put(EntityType.MOOSHROOM, MineProtocolItems.IDEA_MOOSHROOM);
            ideas.put(EntityType.HORSE, MineProtocolItems.IDEA_HORSE);
            ideas.put(EntityType.GOAT, MineProtocolItems.IDEA_GOAT);
            ideas.put(EntityType.PIGLIN, MineProtocolItems.IDEA_PIGLIN);
            ideas.put(EntityType.ZOMBIFIED_PIGLIN, MineProtocolItems.IDEA_ZOMBIFIED_PIGLIN);
            ideas.put(EntityType.IRON_GOLEM, MineProtocolItems.IDEA_IRON_GOLEM);
            ideas.put(EntityType.OCELOT, MineProtocolItems.IDEA_OCELOT);
            ideas.put(EntityType.FOX, MineProtocolItems.IDEA_FOX);
            ideas.put(EntityType.PARROT, MineProtocolItems.IDEA_PARROT);
            ideas.put(EntityType.BAT, MineProtocolItems.IDEA_BAT);
            ideas.put(EntityType.TURTLE, MineProtocolItems.IDEA_TURTLE);
            ideas.put(EntityType.AXOLOTL, MineProtocolItems.IDEA_AXOLOTL);
            ideas.put(EntityType.FROG, MineProtocolItems.IDEA_FROG);
            ideas.put(EntityType.SQUID, MineProtocolItems.IDEA_SQUID);
            ideas.put(EntityType.GLOW_SQUID, MineProtocolItems.IDEA_GLOW_SQUID);
            ideas.put(EntityType.CAMEL, MineProtocolItems.IDEA_CAMEL);
            ideas.put(EntityType.SNIFFER, MineProtocolItems.IDEA_SNIFFER);
            ideas.put(EntityType.STRIDER, MineProtocolItems.IDEA_STRIDER);
            ideas.put(EntityType.SNOW_GOLEM, MineProtocolItems.IDEA_SNOW_GOLEM);
            ideas.put(EntityType.ALLAY, MineProtocolItems.IDEA_ALLAY);
            ideas.put(EntityType.VILLAGER, MineProtocolItems.IDEA_VILLAGER);
            ideas.put(EntityType.WOLF, MineProtocolItems.IDEA_WOLF);
            ideas.put(EntityType.POLAR_BEAR, MineProtocolItems.IDEA_POLAR_BEAR);
            ideas.put(EntityType.BEE, MineProtocolItems.IDEA_BEE);
            ideas.put(EntityType.LLAMA, MineProtocolItems.IDEA_LLAMA);
            ideas.put(EntityType.DOLPHIN, MineProtocolItems.IDEA_DOLPHIN);
            ideas.put(EntityType.PANDA, MineProtocolItems.IDEA_PANDA);
            ideas.put(EntityType.HUSK, MineProtocolItems.IDEA_HUSK);
            ideas.put(EntityType.DROWNED, MineProtocolItems.IDEA_DROWNED);
            ideas.put(EntityType.STRAY, MineProtocolItems.IDEA_STRAY);
            ideas.put(EntityType.CAVE_SPIDER, MineProtocolItems.IDEA_CAVE_SPIDER);
            ideas.put(EntityType.WITCH, MineProtocolItems.IDEA_WITCH);
            ideas.put(EntityType.PHANTOM, MineProtocolItems.IDEA_PHANTOM);
            ideas.put(EntityType.SLIME, MineProtocolItems.IDEA_SLIME);
            ideas.put(EntityType.MAGMA_CUBE, MineProtocolItems.IDEA_MAGMA_CUBE);
            ideas.put(EntityType.BLAZE, MineProtocolItems.IDEA_BLAZE);
            ideas.put(EntityType.GHAST, MineProtocolItems.IDEA_GHAST);
            ideas.put(EntityType.WITHER_SKELETON, MineProtocolItems.IDEA_WITHER_SKELETON);
            ideas.put(EntityType.HOGLIN, MineProtocolItems.IDEA_HOGLIN);
            ideas.put(EntityType.PIGLIN_BRUTE, MineProtocolItems.IDEA_PIGLIN_BRUTE);
            ideas.put(EntityType.GUARDIAN, MineProtocolItems.IDEA_GUARDIAN);
            ideas.put(EntityType.SHULKER, MineProtocolItems.IDEA_SHULKER);
            ideas.put(EntityType.ZOMBIE_VILLAGER, MineProtocolItems.IDEA_ZOMBIE_VILLAGER);
            ideas.put(EntityType.PILLAGER, MineProtocolItems.IDEA_PILLAGER);
            ideas.put(EntityType.ZOGLIN, MineProtocolItems.IDEA_ZOGLIN);
            ideas.put(EntityType.VINDICATOR, MineProtocolItems.IDEA_VINDICATOR);
            ideas.put(EntityType.SILVERFISH, MineProtocolItems.IDEA_SILVERFISH);
            ideas.put(EntityType.ENDERMITE, MineProtocolItems.IDEA_ENDERMITE);
            ideas.put(EntityType.VEX, MineProtocolItems.IDEA_VEX);
            ideas.put(EntityType.EVOKER, MineProtocolItems.IDEA_EVOKER);
            ideas.put(EntityType.RAVAGER, MineProtocolItems.IDEA_RAVAGER);
            ideas.put(ModEntities.LAND_FOX.get(), MineProtocolItems.IDEA_LAND_FOX);
            ideas.put(ModEntities.SUZUME.get(), MineProtocolItems.IDEA_SUZUME);
            ideas.put(ModEntities.KUJYAKU.get(), MineProtocolItems.IDEA_KUJYAKU);
            ideas.put(ModEntities.HUGU.get(), MineProtocolItems.IDEA_HUGU);
            ideas.put(ModEntities.ANKOU.get(), MineProtocolItems.IDEA_ANKOU);
            ideas.put(ModEntities.KATUO.get(), MineProtocolItems.IDEA_KATUO);
            ideas.put(ModEntities.TUNA.get(), MineProtocolItems.IDEA_TUNA);
        }
        return ideas;
    }

    // ボスは、本人を倒すと必ず1個。一度でもダメージを与えた人は、全員がもらえる
    private static final Map<EntityType<?>, Supplier<Item>> BOSSES = Map.of(
            EntityType.ELDER_GUARDIAN, MineProtocolItems.IDEA_ELDER_GUARDIAN,
            EntityType.WITHER, MineProtocolItems.IDEA_WITHER,
            EntityType.WARDEN, MineProtocolItems.IDEA_WARDEN,
            EntityType.ENDER_DRAGON, MineProtocolItems.IDEA_ENDER_DRAGON);

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBossDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) return;
        Supplier<Item> idea = BOSSES.get(dead.getType());
        if (idea != null) NamedSpawns.share(level, dead, idea);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide || dead.isBaby() || !event.isRecentlyHit()) return;
        Supplier<Item> idea = ideas().get(dead.getType());
        if (idea == null || dead.getRandom().nextFloat() >= CHANCE) return;
        event.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY(), dead.getZ(), new ItemStack(idea.get())));
    }
}
