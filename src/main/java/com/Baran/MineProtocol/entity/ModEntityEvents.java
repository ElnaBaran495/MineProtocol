package com.Baran.MineProtocol.entity;

import com.Baran.MineProtocol.entity.named.NamedCreeper;
import com.Baran.MineProtocol.entity.named.NamedEnderman;
import com.Baran.MineProtocol.entity.named.NamedNappo;
import com.Baran.MineProtocol.entity.named.NamedSkeleton;
import com.Baran.MineProtocol.entity.named.NamedSpider;
import com.Baran.MineProtocol.entity.named.NamedUribo;
import com.Baran.MineProtocol.entity.named.NamedZombie;
import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.SpawnPlacements;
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
        event.put(ModEntities.NPC.get(), NpcEntity.createAttributes().build());
        event.put(ModEntities.NAPPO.get(), NappoEntity.createAttributes().build());
        event.put(ModEntities.URIBO.get(), UriboEntity.createAttributes().build());
        event.put(ModEntities.NAMED_PINK_URIBO.get(), NamedUribo.createAttributes().build());
        event.put(ModEntities.NAMED_NAPPO.get(), NamedNappo.createAttributes(600.0D, 0.0D).build());
        event.put(ModEntities.NAMED_SILVER_NAPPO.get(), NamedNappo.createAttributes(1000.0D, 12.0D).build());
        event.put(ModEntities.NAMED_GOLD_NAPPO.get(), NamedNappo.createAttributes(1000.0D, 4.0D).build());
        event.put(ModEntities.NAMED_ZOMBIE.get(), NamedZombie.createAttributes().build());
        event.put(ModEntities.NAMED_SKELETON.get(), NamedSkeleton.createAttributes().build());
        event.put(ModEntities.NAMED_SPIDER.get(), NamedSpider.createAttributes().build());
        event.put(ModEntities.NAMED_CREEPER.get(), NamedCreeper.createAttributes().build());
        event.put(ModEntities.NAMED_ENDERMAN.get(), NamedEnderman.createAttributes().build());
    }

    @SubscribeEvent
    public static void onSpawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(ModEntities.KOAZI.get(), SpawnPlacements.Type.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WaterAnimal::checkSurfaceWaterAnimalSpawnRules,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        // ウリボは、ウシやヒツジと同じ決まりで出る（明るい所の、草の上）
        event.register(ModEntities.URIBO.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        // ナッポは、ほかの敵と同じように暗い所の、草の上に出る
        event.register(ModEntities.NAPPO.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON)
                        && Monster.checkMonsterSpawnRules(type, level, reason, pos, random),
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
