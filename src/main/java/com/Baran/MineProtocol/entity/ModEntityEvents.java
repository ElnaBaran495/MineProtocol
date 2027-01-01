package com.Baran.MineProtocol.entity;

import com.Baran.MineProtocol.entity.named.NamedCreeper;
import com.Baran.MineProtocol.entity.named.NamedEnderman;
import com.Baran.MineProtocol.entity.named.NamedNappo;
import com.Baran.MineProtocol.entity.named.NamedSkeleton;
import com.Baran.MineProtocol.entity.named.NamedGolem;
import com.Baran.MineProtocol.entity.named.NamedPiglin;
import com.Baran.MineProtocol.entity.named.NamedSpider;
import com.Baran.MineProtocol.entity.named.NamedBlaze;
import com.Baran.MineProtocol.entity.named.NamedGhast;
import com.Baran.MineProtocol.entity.named.NamedWitherSkeleton;
import com.Baran.MineProtocol.entity.named.NamedHoglin;
import com.Baran.MineProtocol.entity.named.NamedBrute;
import com.Baran.MineProtocol.entity.named.NamedGuardian;
import com.Baran.MineProtocol.entity.named.NamedShulker;
import com.Baran.MineProtocol.entity.named.NamedZombieVillager;
import com.Baran.MineProtocol.entity.named.NamedHusk;
import com.Baran.MineProtocol.entity.named.NamedDrowned;
import com.Baran.MineProtocol.entity.named.NamedStray;
import com.Baran.MineProtocol.entity.named.NamedCaveSpider;
import com.Baran.MineProtocol.entity.named.NamedWitch;
import com.Baran.MineProtocol.entity.named.NamedPhantom;
import com.Baran.MineProtocol.entity.named.NamedSlime;
import com.Baran.MineProtocol.entity.named.NamedMagma;
import com.Baran.MineProtocol.entity.named.NamedLandFox;
import com.Baran.MineProtocol.entity.named.NamedUribo;
import com.Baran.MineProtocol.entity.named.NamedZombie;
import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MineProtocol.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModEntityEvents {

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.KOAZI.get(), AbstractFish.createAttributes().build());
        event.put(ModEntities.SUZUME.get(), AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 3.0D).build());
        event.put(ModEntities.KUJYAKU.get(), AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 4.0D).build());
        event.put(ModEntities.HUGU.get(), AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 4.0D).build());
        event.put(ModEntities.ANKOU.get(), AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 10.0D).build());
        event.put(ModEntities.KATUO.get(), AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 10.0D).build());
        event.put(ModEntities.TUNA.get(), AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 40.0D).build());
        event.put(ModEntities.NPC.get(), NpcEntity.createAttributes().build());
        event.put(ModEntities.NAPPO.get(), NappoEntity.createAttributes().build());
        event.put(ModEntities.URIBO.get(), UriboEntity.createAttributes().build());
        event.put(ModEntities.NAMED_PINK_URIBO.get(), NamedUribo.createAttributes().build());
        event.put(ModEntities.LAND_FOX.get(), LandFox.createAttributes().build());
        event.put(ModEntities.NAMED_LAND_FOX.get(), NamedLandFox.createAttributes().build());
        event.put(ModEntities.NAMED_NAPPO.get(), NamedNappo.createAttributes(600.0D, 0.0D).build());
        event.put(ModEntities.NAMED_SILVER_NAPPO.get(), NamedNappo.createAttributes(1000.0D, 12.0D).build());
        event.put(ModEntities.NAMED_GOLD_NAPPO.get(), NamedNappo.createAttributes(1000.0D, 4.0D).build());
        event.put(ModEntities.NAMED_ZOMBIE.get(), NamedZombie.createAttributes().build());
        event.put(ModEntities.NAMED_SKELETON.get(), NamedSkeleton.createAttributes().build());
        event.put(ModEntities.NAMED_SPIDER.get(), NamedSpider.createAttributes().build());
        event.put(ModEntities.NAMED_CREEPER.get(), NamedCreeper.createAttributes().build());
        event.put(ModEntities.NAMED_PIGLIN.get(), NamedPiglin.createAttributes(560.0D).build());
        event.put(ModEntities.NAMED_ZOMBIFIED_PIGLIN.get(), NamedPiglin.createAttributes(640.0D).build());
        event.put(ModEntities.NAMED_IRON_GOLEM.get(), NamedGolem.createAttributes().build());
        event.put(ModEntities.NAMED_BLAZE.get(), NamedBlaze.createAttributes().build());
        event.put(ModEntities.NAMED_GHAST.get(), NamedGhast.createAttributes().build());
        event.put(ModEntities.NAMED_WITHER_SKELETON.get(), NamedWitherSkeleton.createAttributes().build());
        event.put(ModEntities.NAMED_HOGLIN.get(), NamedHoglin.createAttributes().build());
        event.put(ModEntities.NAMED_PIGLIN_BRUTE.get(), NamedBrute.createAttributes().build());
        event.put(ModEntities.NAMED_GUARDIAN.get(), NamedGuardian.createAttributes().build());
        event.put(ModEntities.NAMED_SHULKER.get(), NamedShulker.createAttributes().build());
        event.put(ModEntities.NAMED_ZOMBIE_VILLAGER.get(), NamedZombieVillager.createAttributes().build());
        event.put(ModEntities.NAMED_HUSK.get(), NamedHusk.createAttributes().build());
        event.put(ModEntities.NAMED_DROWNED.get(), NamedDrowned.createAttributes().build());
        event.put(ModEntities.NAMED_STRAY.get(), NamedStray.createAttributes().build());
        event.put(ModEntities.NAMED_CAVE_SPIDER.get(), NamedCaveSpider.createAttributes().build());
        event.put(ModEntities.NAMED_WITCH.get(), NamedWitch.createAttributes().build());
        event.put(ModEntities.NAMED_PHANTOM.get(), NamedPhantom.createAttributes().build());
        event.put(ModEntities.NAMED_SLIME.get(), NamedSlime.createAttributes().build());
        event.put(ModEntities.NAMED_MAGMA_CUBE.get(), NamedMagma.createAttributes().build());
        event.put(ModEntities.NAMED_ENDERMAN.get(), NamedEnderman.createAttributes().build());
    }

    private static void fish(SpawnPlacementRegisterEvent event, EntityType<SeaFish> type) {
        event.register(type, SpawnPlacements.Type.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WaterAnimal::checkSurfaceWaterAnimalSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    @SubscribeEvent
    public static void onSpawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(ModEntities.KOAZI.get(), SpawnPlacements.Type.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WaterAnimal::checkSurfaceWaterAnimalSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        fish(event, ModEntities.SUZUME.get());
        fish(event, ModEntities.KUJYAKU.get());
        fish(event, ModEntities.HUGU.get());
        fish(event, ModEntities.ANKOU.get());
        fish(event, ModEntities.KATUO.get());
        fish(event, ModEntities.TUNA.get());
        // ウリボは、ウシやヒツジと同じ決まりで出る（明るい所の、草の上）
        event.register(ModEntities.URIBO.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        // ランドフォックスは、昼も夜も草の上に出る
        event.register(ModEntities.LAND_FOX.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                LandFox::canSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
        // ナッポは、ほかの敵と同じように暗い所の、草の上に出る
        event.register(ModEntities.NAPPO.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON)
                        && Monster.checkMonsterSpawnRules(type, level, reason, pos, random),
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
