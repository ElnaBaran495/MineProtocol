package com.Baran.MineProtocol.entity;

import com.Baran.MineProtocol.entity.named.NamedCreeper;
import com.Baran.MineProtocol.entity.named.NamedEnderman;
import com.Baran.MineProtocol.entity.named.NamedKind;
import com.Baran.MineProtocol.entity.named.NamedNappo;
import com.Baran.MineProtocol.entity.named.NamedSkeleton;
import com.Baran.MineProtocol.entity.named.NamedSpider;
import com.Baran.MineProtocol.entity.named.NamedUribo;
import com.Baran.MineProtocol.entity.named.NamedZombie;
import com.Baran.MineProtocol.entity.summon.SummonEntity;
import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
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
