package com.Baran.MineProtocol.entity;

import com.Baran.MineProtocol.entity.named.NamedCreeper;
import com.Baran.MineProtocol.entity.named.NamedEnderman;
import com.Baran.MineProtocol.entity.named.NamedKind;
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
import com.Baran.MineProtocol.entity.summon.SummonEntity;
import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MineProtocol.MOD_ID);

    public static final RegistryObject<EntityType<KoaziEntity>> KOAZI = ENTITY_TYPES.register("koazi",
            () -> EntityType.Builder.of(KoaziEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.5F, 0.3F)
                    .clientTrackingRange(4)
                    .build("koazi"));

    // 追加した魚。IDは、釣れるアイテムと同じ
    public static final RegistryObject<EntityType<SeaFish>> SUZUME = fish("suzume", 0.5F, 0.4F);
    public static final RegistryObject<EntityType<SeaFish>> KUJYAKU = fish("kujyaku", 0.55F, 0.45F);
    public static final RegistryObject<EntityType<SeaFish>> HUGU = fish("hugu", 0.55F, 0.5F);
    public static final RegistryObject<EntityType<SeaFish>> ANKOU = fish("ankou", 0.8F, 0.6F);
    public static final RegistryObject<EntityType<SeaFish>> KATUO = fish("katuo", 0.9F, 0.6F);
    public static final RegistryObject<EntityType<SeaFish>> TUNA = fish("tuna", 1.6F, 1.2F);

    private static RegistryObject<EntityType<SeaFish>> fish(String id, float width, float height) {
        return ENTITY_TYPES.register(id, () -> EntityType.Builder.of(SeaFish::new, MobCategory.WATER_AMBIENT).sized(width, height).clientTrackingRange(5).build(id));
    }

    public static final RegistryObject<EntityType<NpcEntity>> NPC = ENTITY_TYPES.register("npc",
            () -> EntityType.Builder.of(NpcEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("npc"));

    public static final RegistryObject<EntityType<NappoEntity>> NAPPO = ENTITY_TYPES.register("nappo",
            () -> EntityType.Builder.of(NappoEntity::new, MobCategory.MONSTER)
                    .sized(0.5F, 0.85F)
                    .clientTrackingRange(8)
                    .build("nappo"));

    // ウリボ（昼の草地にいる中立の生き物）
    public static final RegistryObject<EntityType<UriboEntity>> URIBO = ENTITY_TYPES.register("uribo",
            () -> EntityType.Builder.of(UriboEntity::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.8F)
                    .clientTrackingRange(10)
                    .build("uribo"));

    public static final RegistryObject<EntityType<LandFox>> LAND_FOX = ENTITY_TYPES.register("land_fox",
            () -> EntityType.Builder.of(LandFox::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.28F)
                    .immuneTo(Blocks.SWEET_BERRY_BUSH)
                    .clientTrackingRange(8)
                    .build("land_fox"));

    public static final RegistryObject<EntityType<NamedLandFox>> NAMED_LAND_FOX = ENTITY_TYPES.register("named_land_fox",
            () -> EntityType.Builder.of(NamedLandFox::new, MobCategory.MONSTER)
                    .sized(1.35F, 1.92F)
                    .immuneTo(Blocks.SWEET_BERRY_BUSH)
                    .clientTrackingRange(8)
                    .build("named_land_fox"));

    public static final RegistryObject<EntityType<NamedUribo>> NAMED_PINK_URIBO = ENTITY_TYPES.register("named_pink_uribo",
            () -> EntityType.Builder.of(NamedUribo::new, MobCategory.MONSTER)
                    .sized(1.05F, 1.2F)
                    .clientTrackingRange(8)
                    .build("named_pink_uribo"));

    // ナッポが飛ばす毒
    public static final RegistryObject<EntityType<NappoSpit>> NAPPO_SPIT = ENTITY_TYPES.register("nappo_spit",
            () -> EntityType.Builder.<NappoSpit>of(NappoSpit::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("nappo_spit"));

    // Bイマジンで呼び出したMob（保存しない）
    public static final RegistryObject<EntityType<SummonEntity>> SUMMON = ENTITY_TYPES.register("summon",
            () -> EntityType.Builder.<SummonEntity>of(SummonEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .noSave()
                    .noSummon()
                    .fireImmune()
                    .clientTrackingRange(6)
                    .updateInterval(1)
                    .build("summon"));

    // ネームドエネミー（普通の約1.5倍の大きさ）
    public static final RegistryObject<EntityType<NamedZombie>> NAMED_ZOMBIE = ENTITY_TYPES.register("named_zombie",
            () -> EntityType.Builder.of(NamedZombie::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.92F)
                    .clientTrackingRange(8)
                    .build("named_zombie"));

    public static final RegistryObject<EntityType<NamedPiglin>> NAMED_PIGLIN = ENTITY_TYPES.register("named_piglin",
            () -> EntityType.Builder.<NamedPiglin>of((type, level) -> new NamedPiglin(type, level, NamedKind.PIGLIN), MobCategory.MONSTER)
                    .sized(0.9F, 2.92F)
                    .clientTrackingRange(8)
                    .build("named_piglin"));

    public static final RegistryObject<EntityType<NamedPiglin>> NAMED_ZOMBIFIED_PIGLIN = ENTITY_TYPES.register("named_zombified_piglin",
            () -> EntityType.Builder.<NamedPiglin>of((type, level) -> new NamedPiglin(type, level, NamedKind.ZOMBIFIED_PIGLIN), MobCategory.MONSTER)
                    .sized(0.9F, 2.92F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("named_zombified_piglin"));

    public static final RegistryObject<EntityType<NamedGolem>> NAMED_IRON_GOLEM = ENTITY_TYPES.register("named_iron_golem",
            () -> EntityType.Builder.of(NamedGolem::new, MobCategory.MONSTER)
                    .sized(1.8F, 3.5F)
                    .clientTrackingRange(10)
                    .build("named_iron_golem"));

    public static final RegistryObject<EntityType<NamedHusk>> NAMED_HUSK = ENTITY_TYPES.register("named_husk",
            () -> EntityType.Builder.of(NamedHusk::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.92F)
                    .clientTrackingRange(8)
                    .build("named_husk"));

    public static final RegistryObject<EntityType<NamedDrowned>> NAMED_DROWNED = ENTITY_TYPES.register("named_drowned",
            () -> EntityType.Builder.of(NamedDrowned::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.92F)
                    .clientTrackingRange(8)
                    .build("named_drowned"));

    public static final RegistryObject<EntityType<NamedStray>> NAMED_STRAY = ENTITY_TYPES.register("named_stray",
            () -> EntityType.Builder.of(NamedStray::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.98F)
                    .clientTrackingRange(8)
                    .build("named_stray"));

    public static final RegistryObject<EntityType<NamedCaveSpider>> NAMED_CAVE_SPIDER = ENTITY_TYPES.register("named_cave_spider",
            () -> EntityType.Builder.of(NamedCaveSpider::new, MobCategory.MONSTER)
                    .sized(1.4F, 1.0F)
                    .clientTrackingRange(8)
                    .build("named_cave_spider"));

    public static final RegistryObject<EntityType<NamedWitch>> NAMED_WITCH = ENTITY_TYPES.register("named_witch",
            () -> EntityType.Builder.of(NamedWitch::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.9F)
                    .clientTrackingRange(8)
                    .build("named_witch"));

    public static final RegistryObject<EntityType<NamedPhantom>> NAMED_PHANTOM = ENTITY_TYPES.register("named_phantom",
            () -> EntityType.Builder.of(NamedPhantom::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.5F)
                    .clientTrackingRange(10)
                    .build("named_phantom"));

    public static final RegistryObject<EntityType<NamedSlime>> NAMED_SLIME = ENTITY_TYPES.register("named_slime",
            () -> EntityType.Builder.of(NamedSlime::new, MobCategory.MONSTER)
                    .sized(2.04F, 2.04F)
                    .clientTrackingRange(8)
                    .build("named_slime"));

    public static final RegistryObject<EntityType<NamedMagma>> NAMED_MAGMA_CUBE = ENTITY_TYPES.register("named_magma_cube",
            () -> EntityType.Builder.of(NamedMagma::new, MobCategory.MONSTER)
                    .sized(2.04F, 2.04F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("named_magma_cube"));

    public static final RegistryObject<EntityType<NamedBlaze>> NAMED_BLAZE = ENTITY_TYPES.register("named_blaze",
            () -> EntityType.Builder.of(NamedBlaze::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.7F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("named_blaze"));

    public static final RegistryObject<EntityType<NamedGhast>> NAMED_GHAST = ENTITY_TYPES.register("named_ghast",
            () -> EntityType.Builder.of(NamedGhast::new, MobCategory.MONSTER)
                    .sized(5.0F, 5.0F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("named_ghast"));

    public static final RegistryObject<EntityType<NamedWitherSkeleton>> NAMED_WITHER_SKELETON = ENTITY_TYPES.register("named_wither_skeleton",
            () -> EntityType.Builder.of(NamedWitherSkeleton::new, MobCategory.MONSTER)
                    .sized(1.05F, 3.5F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("named_wither_skeleton"));

    public static final RegistryObject<EntityType<NamedHoglin>> NAMED_HOGLIN = ENTITY_TYPES.register("named_hoglin",
            () -> EntityType.Builder.of(NamedHoglin::new, MobCategory.MONSTER)
                    .sized(1.9F, 1.96F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("named_hoglin"));

    public static final RegistryObject<EntityType<NamedBrute>> NAMED_PIGLIN_BRUTE = ENTITY_TYPES.register("named_piglin_brute",
            () -> EntityType.Builder.of(NamedBrute::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.92F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("named_piglin_brute"));

    public static final RegistryObject<EntityType<NamedGuardian>> NAMED_GUARDIAN = ENTITY_TYPES.register("named_guardian",
            () -> EntityType.Builder.of(NamedGuardian::new, MobCategory.MONSTER)
                    .sized(1.28F, 1.28F)
                    .clientTrackingRange(8)
                    .build("named_guardian"));

    public static final RegistryObject<EntityType<NamedShulker>> NAMED_SHULKER = ENTITY_TYPES.register("named_shulker",
            () -> EntityType.Builder.of(NamedShulker::new, MobCategory.MONSTER)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(8)
                    .build("named_shulker"));

    public static final RegistryObject<EntityType<NamedZombieVillager>> NAMED_ZOMBIE_VILLAGER = ENTITY_TYPES.register("named_zombie_villager",
            () -> EntityType.Builder.of(NamedZombieVillager::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.92F)
                    .clientTrackingRange(8)
                    .build("named_zombie_villager"));

    public static final RegistryObject<EntityType<NamedSkeleton>> NAMED_SKELETON = ENTITY_TYPES.register("named_skeleton",
            () -> EntityType.Builder.of(NamedSkeleton::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.98F)
                    .clientTrackingRange(8)
                    .build("named_skeleton"));

    public static final RegistryObject<EntityType<NamedSpider>> NAMED_SPIDER = ENTITY_TYPES.register("named_spider",
            () -> EntityType.Builder.of(NamedSpider::new, MobCategory.MONSTER)
                    .sized(2.1F, 1.35F)
                    .clientTrackingRange(8)
                    .build("named_spider"));

    public static final RegistryObject<EntityType<NamedCreeper>> NAMED_CREEPER = ENTITY_TYPES.register("named_creeper",
            () -> EntityType.Builder.of(NamedCreeper::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.55F)
                    .clientTrackingRange(8)
                    .build("named_creeper"));

    public static final RegistryObject<EntityType<NamedEnderman>> NAMED_ENDERMAN = ENTITY_TYPES.register("named_enderman",
            () -> EntityType.Builder.of(NamedEnderman::new, MobCategory.MONSTER)
                    .sized(0.9F, 4.35F)
                    .clientTrackingRange(8)
                    .build("named_enderman"));

    public static final RegistryObject<EntityType<NamedNappo>> NAMED_NAPPO = ENTITY_TYPES.register("named_nappo",
            () -> EntityType.Builder.<NamedNappo>of((type, level) -> new NamedNappo(type, level, NamedKind.NAPPO), MobCategory.MONSTER)
                    .sized(0.75F, 1.3F)
                    .clientTrackingRange(8)
                    .build("named_nappo"));

    public static final RegistryObject<EntityType<NamedNappo>> NAMED_SILVER_NAPPO = ENTITY_TYPES.register("named_silver_nappo",
            () -> EntityType.Builder.<NamedNappo>of((type, level) -> new NamedNappo(type, level, NamedKind.SILVER_NAPPO), MobCategory.MONSTER)
                    .sized(0.75F, 1.3F)
                    .clientTrackingRange(8)
                    .build("named_silver_nappo"));

    public static final RegistryObject<EntityType<NamedNappo>> NAMED_GOLD_NAPPO = ENTITY_TYPES.register("named_gold_nappo",
            () -> EntityType.Builder.<NamedNappo>of((type, level) -> new NamedNappo(type, level, NamedKind.GOLD_NAPPO), MobCategory.MONSTER)
                    .sized(0.75F, 1.3F)
                    .clientTrackingRange(8)
                    .build("named_gold_nappo"));
}
