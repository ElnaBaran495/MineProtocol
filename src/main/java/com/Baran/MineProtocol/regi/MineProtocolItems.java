package com.Baran.MineProtocol.regi;

import com.Baran.MineProtocol.item.*;
import com.Baran.MineProtocol.item.armor.ArmorKaihukuBoots;
import com.Baran.MineProtocol.item.armor.ArmorKaihukuChestPlate;
import com.Baran.MineProtocol.item.armor.ArmorKaihukuHelmet;
import com.Baran.MineProtocol.item.armor.ArmorKaihukuLeggings;
import com.Baran.MineProtocol.item.fish.*;
import com.Baran.MineProtocol.main.MineProtocol;
import com.Baran.MineProtocol.weapon.SwordWeaponItem;
import com.Baran.MineProtocol.weapon.WeaponDefs;
import com.Baran.MineProtocol.weapon.WeaponKind;
import com.Baran.MineProtocol.weapon.WeaponSeries;
import net.minecraft.world.item.ArmorItem;
import com.Baran.MineProtocol.entity.ModEntities;
import net.minecraft.world.item.Rarity;
import com.Baran.MineProtocol.entity.NpcEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class MineProtocolItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MineProtocol.MOD_ID);

    public static final RegistryObject<Item> TOKOYO = ITEMS.register("tokoyo", ItemTokoyo::new);
    public static final RegistryObject<Item> SUISYOU_GENSEKI = ITEMS.register("suisyou_genseki", ItemSuisyou_Genseki::new);
    public static final RegistryObject<Item> GROKENSEED = ITEMS.register("grokenseed", ItemGrokenSeed::new);
    public static final RegistryObject<Item> KANJYOUSEKI = ITEMS.register("kanjyouseki", ItemKanjyouseki::new);
    public static final RegistryObject<Item> ASTERIAINGOT = ITEMS.register("asteriaingot", ItemAsteriaIngot::new);
    public static final RegistryObject<Item> KAIHUKUINGOT = ITEMS.register("kaihukuingot", ItemKaihukuIngot::new);
    public static final RegistryObject<Item> SEWAYAKU_G1 = ITEMS.register("sewayaku_g1", ItemSewayakuG1::new);
    public static final RegistryObject<Item> SEWAYAKU_G2 = ITEMS.register("sewayaku_g2", ItemSewayakuG2::new);
    public static final RegistryObject<Item> SAZANAMI = ITEMS.register("sazanami", ItemSazanami::new);
    public static final RegistryObject<Item> BASECLAY = ITEMS.register("baseclay", ItemBaseClay::new);
    public static final RegistryObject<Item> DOUTEKI_KAKERA = ITEMS.register("douteki_kakera", ItemDoutekiKakera::new);
    public static final RegistryObject<Item> DOUTEKI_KESSYOU = ITEMS.register("douteki_kessyou", ItemDoutekiKessyou::new);
    public static final RegistryObject<Item> YAKUZAI_G1 = ITEMS.register("yakuzai_g1", ItemYakuzaiG1::new);
    public static final RegistryObject<Item> YAKUZAI_G2 = ITEMS.register("yakuzai_g2", ItemYakuzaiG2::new);
    public static final RegistryObject<Item> DORODORO_G1 = ITEMS.register("dorodoro_g1", ItemDorodoroG1::new);
    public static final RegistryObject<Item> DORODORO_G2 = ITEMS.register("dorodoro_g2", ItemDorodoroG2::new);
    public static final RegistryObject<Item> KAIHUKU_G1 = ITEMS.register("kaihuku_g1", ItemKaihuku_G1::new);
    public static final RegistryObject<Item> KAIHUKU_G2 = ITEMS.register("kaihuku_g2", ItemKaihuku_G2::new);
    public static final RegistryObject<Item> KAIHUKU_G3 = ITEMS.register("kaihuku_g3", ItemKaihuku_G3::new);
    public static final RegistryObject<Item> KAIHUKU_G4 = ITEMS.register("kaihuku_g4", ItemKaihuku_G4::new);
    public static final RegistryObject<Item> DRAGON_EDGE = ITEMS.register("doragon_edge", () -> new SwordWeaponItem(WeaponSeries.DRAGON_NAIL));
    public static final RegistryObject<Item> DRAGON_AXE = ITEMS.register("dragon_axe", () -> WeaponDefs.create(WeaponKind.AXE, WeaponSeries.DRAGON_NAIL));
    public static final RegistryObject<Item> DRAGON_PICKAXE = ITEMS.register("dragon_pickaxe", () -> WeaponDefs.create(WeaponKind.STAFF, WeaponSeries.DRAGON_NAIL));
    public static final RegistryObject<Item> DRAGON_SHOVEL = ITEMS.register("dragon_shovel", () -> WeaponDefs.create(WeaponKind.HAMMER, WeaponSeries.DRAGON_NAIL));
    public static final RegistryObject<Item> DRAGON_HOE = ITEMS.register("dragon_hoe", () -> WeaponDefs.create(WeaponKind.SPEAR, WeaponSeries.DRAGON_NAIL));
    public static final RegistryObject<Item> DRAGON_BOW = ITEMS.register("dragon_bow", () -> WeaponDefs.create(WeaponKind.BOW, WeaponSeries.DRAGON_NAIL));
    public static final RegistryObject<Item> DRAGON_GUITAR = ITEMS.register("guitar_dragon_nail", () -> WeaponDefs.create(WeaponKind.GUITAR, WeaponSeries.DRAGON_NAIL));
    // 地面に置くアンプ。見た目だけに使い、手に入れることはできない
    public static final RegistryObject<Item> GUITAR_AMP = ITEMS.register("guitar_amp", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<ArmorItem> KAIHUKU_HELMET = ITEMS.register("kaihuku_helmet", ArmorKaihukuHelmet::new);
    public static final RegistryObject<ArmorItem> KAIHUKU_CHESTPLATE = ITEMS.register("kaihuku_chestplate", ArmorKaihukuChestPlate::new);
    public static final RegistryObject<ArmorItem> KAIHUKU_LEGGINGS = ITEMS.register("kaihuku_leggings", ArmorKaihukuLeggings::new);
    public static final RegistryObject<ArmorItem> KAIHUKU_BOOTS = ITEMS.register("kaihuku_boots", ArmorKaihukuBoots::new);
    public static final RegistryObject<Item> AROMA_G1 = ITEMS.register("aroma_g1", ItemAroma_G1::new);
    public static final RegistryObject<Item> AROMA_G2 = ITEMS.register("aroma_g2", ItemAroma_G2::new);
    public static final RegistryObject<Item> AROMA_G3 = ITEMS.register("aroma_g3", ItemAroma_G3::new);
    public static final RegistryObject<Item> AROMA_G4 = ITEMS.register("aroma_g4", ItemAroma_G4::new);
    public static final RegistryObject<Item> KOUGEKI_SEIYU = ITEMS.register("kougeki_seiyu", ItemKougeki::new);
    public static final RegistryObject<Item> MAMORI_SEIYU = ITEMS.register("mamori_seiyu", ItemMamori::new);
    public static final RegistryObject<Item> ASTERIA_CHOCOLATE = ITEMS.register("asteria_chocolate", ItemAsteriaChocolate::new);
    public static final RegistryObject<Item> ASTERIA_CHOCOLATE_ULT = ITEMS.register("asteria_chocolate_ult", ItemAsteriaChocolateULT::new);
    public static final RegistryObject<Item> ASTERIA_CHOCOLATE_B = ITEMS.register("asteria_chocolate_b", ItemAsteriaChocolateB::new);
    public static final RegistryObject<Item> KOAZI = ITEMS.register("koazi", FishKoAzi::new);
    public static final RegistryObject<Item> MAAZI = ITEMS.register("maazi", FishMaAzi::new);
    public static final RegistryObject<Item> SUZUME = ITEMS.register("suzume", FishSuzume::new);
    public static final RegistryObject<Item> OOSUZUME = ITEMS.register("oosuzume", FishOoSuzume::new);
    public static final RegistryObject<Item> KUJYAKU = ITEMS.register("kujyaku", FishKujyaku::new);
    public static final RegistryObject<Item> OOKUJYAKU = ITEMS.register("ookujyaku", FishOoKujyaku::new);
    public static final RegistryObject<Item> HUGU = ITEMS.register("hugu", FishHugu::new);
    public static final RegistryObject<Item> OOHUGU = ITEMS.register("oohugu", FishOoHugu::new);
    public static final RegistryObject<Item> ANKOU = ITEMS.register("ankou", FishAnkou::new);
    public static final RegistryObject<Item> OOANKOU = ITEMS.register("ooankou", FishOoAnkou::new);
    public static final RegistryObject<Item> KATUO = ITEMS.register("katuo", FishKatuo::new);
    public static final RegistryObject<Item> OOKATUO = ITEMS.register("ookatuo", FishOoKatuo::new);
    public static final RegistryObject<Item> TUNA = ITEMS.register("tuna", FishTuna::new);
    public static final RegistryObject<Item> OOTUNA = ITEMS.register("ootuna", FishOoTuna::new);
    public static final RegistryObject<Item> COOKED_KOAZI = ITEMS.register("cooked_koazi", CookedKoAzi::new);
    public static final RegistryObject<Item> COOKED_MAAZI = ITEMS.register("cooked_maazi", CookedMaAzi::new);
    public static final RegistryObject<Item> COOKED_SUZUME = ITEMS.register("cooked_suzume", CookedSuzume::new);
    public static final RegistryObject<Item> COOKED_OOSUZUME = ITEMS.register("cooked_oosuzume", CookedOoSuzume::new);
    public static final RegistryObject<Item> COOKED_KUJYAKU = ITEMS.register("cooked_kujyaku", CookedKujyaku::new);
    public static final RegistryObject<Item> COOKED_OOKUJYAKU = ITEMS.register("cooked_ookujyaku", CookedOoKujyaku::new);
    public static final RegistryObject<Item> COOKED_HUGU = ITEMS.register("cooked_hugu", CookedHugu::new);
    public static final RegistryObject<Item> COOKED_OOHUGU = ITEMS.register("cooked_oohugu", CookedOoHugu::new);
    public static final RegistryObject<Item> COOKED_ANKOU = ITEMS.register("cooked_ankou", CookedAnkou::new);
    public static final RegistryObject<Item> COOKED_OOANKOU = ITEMS.register("cooked_ooankou", CookedOoAnkou::new);
    public static final RegistryObject<Item> COOKED_KATUO = ITEMS.register("cooked_katuo", CookedKatuo::new);
    public static final RegistryObject<Item> COOKED_OOKATUO = ITEMS.register("cooked_ookatuo", CookedOoKatuo::new);
    public static final RegistryObject<Item> COOKED_TUNA = ITEMS.register("cooked_tuna", CookedTuna::new);
    public static final RegistryObject<Item> COOKED_OOTUNA = ITEMS.register("cooked_ootuna", CookedOoTuna::new);
    public static final RegistryObject<Item> GC = ITEMS.register("gc", ItemGC::new);
    public static final RegistryObject<Item> UNION_PASTE = ITEMS.register("union_paste", ItemUnionPaste::new);
    public static final RegistryObject<Item> YADOTYOU = ITEMS.register("yadotyou", ItemYadotyou::new);
    public static final RegistryObject<Item> ROSE = ITEMS.register("rose", ItemRose::new);
    public static final RegistryObject<Item> BPP = ITEMS.register("bpp", ItemBPP::new);
    public static final RegistryObject<Item> KOAZI_BUCKET = ITEMS.register("koazi_bucket",
            () -> new MobBucketItem(ModEntities.KOAZI, () -> Fluids.WATER, () -> SoundEvents.BUCKET_EMPTY_FISH,
                    new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> KOAZI_SPAWN_EGG = ITEMS.register("koazi_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.KOAZI, 0xBEBCB1, 0xFFF86B, new Item.Properties()));
    // ナッポとネームドエネミーのスポーンエッグ、ネームドが落とすイデア
    public static final RegistryObject<Item> NAPPO_SPAWN_EGG = ITEMS.register("nappo_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAPPO, 0xA236D8, 0x42E15F, new Item.Properties()));
    public static final RegistryObject<Item> SUZUME_SPAWN_EGG = ITEMS.register("suzume_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SUZUME, 0x2E8CFF, 0xFF5A1F, new Item.Properties()));
    public static final RegistryObject<Item> KUJYAKU_SPAWN_EGG = ITEMS.register("kujyaku_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.KUJYAKU, 0x8B1A10, 0xFFB03A, new Item.Properties()));
    public static final RegistryObject<Item> HUGU_SPAWN_EGG = ITEMS.register("hugu_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.HUGU, 0xA0A0A0, 0xE79CFF, new Item.Properties()));
    public static final RegistryObject<Item> ANKOU_SPAWN_EGG = ITEMS.register("ankou_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ANKOU, 0xFF4048, 0xD800FF, new Item.Properties()));
    public static final RegistryObject<Item> KATUO_SPAWN_EGG = ITEMS.register("katuo_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.KATUO, 0x7A5050, 0xFFF0D0, new Item.Properties()));
    public static final RegistryObject<Item> TUNA_SPAWN_EGG = ITEMS.register("tuna_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.TUNA, 0x0F1C30, 0xB8B8C0, new Item.Properties()));
    public static final RegistryObject<Item> URIBO_SPAWN_EGG = ITEMS.register("uribo_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.URIBO, 0xCBA85E, 0x85502A, new Item.Properties()));
    public static final RegistryObject<Item> LAND_FOX_SPAWN_EGG = ITEMS.register("land_fox_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.LAND_FOX, 0xCFC16D, 0x5B392F, new Item.Properties()));
    public static final RegistryObject<Item> NAMED_LAND_FOX_SPAWN_EGG = ITEMS.register("named_land_fox_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_LAND_FOX, 0xCFC16D, 0xD5D0BA, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_PINK_URIBO_SPAWN_EGG = ITEMS.register("named_pink_uribo_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_PINK_URIBO, 0xF1DEDE, 0xF1A8A8, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_PIGLIN_SPAWN_EGG = ITEMS.register("named_piglin_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_PIGLIN, 0x995F40, 0xF9F3A4, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_ZOMBIFIED_PIGLIN_SPAWN_EGG = ITEMS.register("named_zombified_piglin_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_ZOMBIFIED_PIGLIN, 0xEA9393, 0x4C7129, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_IRON_GOLEM_SPAWN_EGG = ITEMS.register("named_iron_golem_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_IRON_GOLEM, 0xDBCDC2, 0x74A332, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_NAPPO_SPAWN_EGG = ITEMS.register("named_nappo_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_NAPPO, 0x682E75, 0x42E15F, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_SILVER_NAPPO_SPAWN_EGG = ITEMS.register("named_silver_nappo_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_SILVER_NAPPO, 0x93BCC1, 0x558FC1, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_GOLD_NAPPO_SPAWN_EGG = ITEMS.register("named_gold_nappo_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_GOLD_NAPPO, 0xFFF01E, 0xFF9D1E, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_ZOMBIE_SPAWN_EGG = ITEMS.register("named_zombie_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_ZOMBIE, 0x00AFAF, 0x799C65, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_SKELETON_SPAWN_EGG = ITEMS.register("named_skeleton_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_SKELETON, 0xC1C1C1, 0x494949, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_HUSK_SPAWN_EGG = ITEMS.register("named_husk_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_HUSK, 0x797061, 0xE6CC94, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_DROWNED_SPAWN_EGG = ITEMS.register("named_drowned_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_DROWNED, 0x8FF1D7, 0x799C65, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_STRAY_SPAWN_EGG = ITEMS.register("named_stray_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_STRAY, 0x617677, 0xDDEAEA, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_CAVE_SPIDER_SPAWN_EGG = ITEMS.register("named_cave_spider_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_CAVE_SPIDER, 0x0C424E, 0xA80E0E, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_WITCH_SPAWN_EGG = ITEMS.register("named_witch_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_WITCH, 0x340000, 0x51A03E, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_PHANTOM_SPAWN_EGG = ITEMS.register("named_phantom_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_PHANTOM, 0x43518A, 0x88FF00, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_SLIME_SPAWN_EGG = ITEMS.register("named_slime_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_SLIME, 0x51A03E, 0x7EBF6E, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_MAGMA_CUBE_SPAWN_EGG = ITEMS.register("named_magma_cube_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_MAGMA_CUBE, 0x340000, 0xFCFC00, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_BLAZE_SPAWN_EGG = ITEMS.register("named_blaze_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_BLAZE, 0xF6B201, 0xFFF87E, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_GHAST_SPAWN_EGG = ITEMS.register("named_ghast_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_GHAST, 0xF9F9F9, 0xBCBCBC, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_WITHER_SKELETON_SPAWN_EGG = ITEMS.register("named_wither_skeleton_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_WITHER_SKELETON, 0x141414, 0x474D4D, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_HOGLIN_SPAWN_EGG = ITEMS.register("named_hoglin_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_HOGLIN, 0xC66E55, 0x5F6464, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_PIGLIN_BRUTE_SPAWN_EGG = ITEMS.register("named_piglin_brute_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_PIGLIN_BRUTE, 0x592A10, 0xF9F3A4, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_GUARDIAN_SPAWN_EGG = ITEMS.register("named_guardian_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_GUARDIAN, 0x5A8272, 0xF17D30, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_SHULKER_SPAWN_EGG = ITEMS.register("named_shulker_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_SHULKER, 0x946794, 0x4D3852, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_ZOMBIE_VILLAGER_SPAWN_EGG = ITEMS.register("named_zombie_villager_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_ZOMBIE_VILLAGER, 0x563C33, 0x799C65, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_SPIDER_SPAWN_EGG = ITEMS.register("named_spider_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_SPIDER, 0x342D27, 0xA80E0E, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_CREEPER_SPAWN_EGG = ITEMS.register("named_creeper_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_CREEPER, 0x0DA70B, 0x000000, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NAMED_ENDERMAN_SPAWN_EGG = ITEMS.register("named_enderman_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_ENDERMAN, 0x161616, 0xCC00FA, new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> IDEA_ZOMBIE = ITEMS.register("idea_zombie", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_SKELETON = ITEMS.register("idea_skeleton", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_SPIDER = ITEMS.register("idea_spider", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_CREEPER = ITEMS.register("idea_creeper", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_ENDERMAN = ITEMS.register("idea_enderman", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_NAPPO = ITEMS.register("idea_nappo", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_NAPPO_B = ITEMS.register("idea_nappo_b", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_PINK_URIBO = ITEMS.register("idea_pink_uribo", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_LAND_FOX = ITEMS.register("idea_land_fox", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_CAT = ITEMS.register("idea_cat", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_CHICKEN = ITEMS.register("idea_chicken", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_AJI = ITEMS.register("idea_aji", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_COW = ITEMS.register("idea_cow", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_SHEEP = ITEMS.register("idea_sheep", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_RABBIT = ITEMS.register("idea_rabbit", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_MOOSHROOM = ITEMS.register("idea_mooshroom", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_HORSE = ITEMS.register("idea_horse", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_GOAT = ITEMS.register("idea_goat", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_PIGLIN = ITEMS.register("idea_piglin", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_ZOMBIFIED_PIGLIN = ITEMS.register("idea_zombified_piglin", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_IRON_GOLEM = ITEMS.register("idea_iron_golem", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_OCELOT = ITEMS.register("idea_ocelot", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_FOX = ITEMS.register("idea_fox", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_PARROT = ITEMS.register("idea_parrot", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_BAT = ITEMS.register("idea_bat", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_TURTLE = ITEMS.register("idea_turtle", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_AXOLOTL = ITEMS.register("idea_axolotl", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_FROG = ITEMS.register("idea_frog", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_SQUID = ITEMS.register("idea_squid", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_GLOW_SQUID = ITEMS.register("idea_glow_squid", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_CAMEL = ITEMS.register("idea_camel", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_SNIFFER = ITEMS.register("idea_sniffer", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_STRIDER = ITEMS.register("idea_strider", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_SNOW_GOLEM = ITEMS.register("idea_snow_golem", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_ALLAY = ITEMS.register("idea_allay", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_VILLAGER = ITEMS.register("idea_villager", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_WOLF = ITEMS.register("idea_wolf", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_POLAR_BEAR = ITEMS.register("idea_polar_bear", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_BEE = ITEMS.register("idea_bee", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_LLAMA = ITEMS.register("idea_llama", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_DOLPHIN = ITEMS.register("idea_dolphin", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_PANDA = ITEMS.register("idea_panda", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_SUZUME = ITEMS.register("idea_suzume", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_KUJYAKU = ITEMS.register("idea_kujyaku", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_HUGU = ITEMS.register("idea_hugu", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_ANKOU = ITEMS.register("idea_ankou", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_KATUO = ITEMS.register("idea_katuo", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_TUNA = ITEMS.register("idea_tuna", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_HUSK = ITEMS.register("idea_husk", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_DROWNED = ITEMS.register("idea_drowned", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_STRAY = ITEMS.register("idea_stray", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_CAVE_SPIDER = ITEMS.register("idea_cave_spider", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_WITCH = ITEMS.register("idea_witch", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_PHANTOM = ITEMS.register("idea_phantom", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_SLIME = ITEMS.register("idea_slime", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_MAGMA_CUBE = ITEMS.register("idea_magma_cube", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_BLAZE = ITEMS.register("idea_blaze", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_GHAST = ITEMS.register("idea_ghast", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_WITHER_SKELETON = ITEMS.register("idea_wither_skeleton", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_HOGLIN = ITEMS.register("idea_hoglin", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_PIGLIN_BRUTE = ITEMS.register("idea_piglin_brute", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_GUARDIAN = ITEMS.register("idea_guardian", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_SHULKER = ITEMS.register("idea_shulker", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_ZOMBIE_VILLAGER = ITEMS.register("idea_zombie_villager", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_PILLAGER = ITEMS.register("idea_pillager", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_ZOGLIN = ITEMS.register("idea_zoglin", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_VINDICATOR = ITEMS.register("idea_vindicator", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_SILVERFISH = ITEMS.register("idea_silverfish", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_ENDERMITE = ITEMS.register("idea_endermite", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_VEX = ITEMS.register("idea_vex", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_EVOKER = ITEMS.register("idea_evoker", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_RAVAGER = ITEMS.register("idea_ravager", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_ELDER_GUARDIAN = ITEMS.register("idea_elder_guardian", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_WITHER = ITEMS.register("idea_wither", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_WARDEN = ITEMS.register("idea_warden", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_ENDER_DRAGON = ITEMS.register("idea_ender_dragon", ItemIdea::new);

    public static final RegistryObject<Item> ASTERIA_FISHING_ROD = ITEMS.register("asteria_fishing_rod", ItemAsteriaFishingRod::new);
    public static final RegistryObject<Item> FISH_STICK = ITEMS.register("fish_stick", FishStick::new);
    public static final RegistryObject<Item> MAAZI_EDGE = ITEMS.register("maazi_edge", FishMaAziEdge::new);
    public static final RegistryObject<Item> SUZUME_EDGE = ITEMS.register("suzume_edge", FishSuzumeEdge::new);
    public static final RegistryObject<Item> KUJYAKU_EDGE = ITEMS.register("kujyaku_edge", FishKujyakuEdge::new);
    public static final RegistryObject<Item> HUGU_EDGE = ITEMS.register("hugu_edge", FishHuguEdge::new);
    public static final RegistryObject<Item> ANKOU_EDGE = ITEMS.register("ankou_edge", FishAnkouEdge::new);
    public static final RegistryObject<Item> KATUO_EDGE = ITEMS.register("katuo_edge", FishKatuoEdge::new);
    public static final RegistryObject<Item> TUNA_EDGE = ITEMS.register("tuna_edge", FishTunaEdge::new);
    public static final RegistryObject<Item> TORANOMAKI_G1 = ITEMS.register("toranomaki_g1", () -> new ItemToranomakiG1(new Item.Properties()));
    public static final RegistryObject<Item> TORANOMAKI_G3 = ITEMS.register("toranomaki_g3", () -> new ItemToranomakiG3(new Item.Properties()));
    public static final RegistryObject<Item> MAGUNIA = ITEMS.register("magunia", ItemMagunia::new);
    public static final RegistryObject<Item> TAIRAI = ITEMS.register("tairai", ItemTairai::new);
    public static final RegistryObject<Item> TAIHYOU = ITEMS.register("taihyou", ItemTaihyou::new);
    public static final RegistryObject<Item> TAIDO = ITEMS.register("taido", ItemTaido::new);
    public static final RegistryObject<Item> TAIAN = ITEMS.register("taian", ItemTaian::new);
    public static final RegistryObject<Item> TAIKA = ITEMS.register("taika", ItemTaika::new);


    public static final RegistryObject<Item> KINENHIN_SUMMON = ITEMS.register("kinenhin_summon",
            () -> new ItemNpcSummon(NpcEntity.Type.SHOP));
    public static final RegistryObject<Item> UKETSUKE_SUMMON = ITEMS.register("uketsuke_summon",
            () -> new ItemNpcSummon(NpcEntity.Type.RECEPTION));
    public static final RegistryObject<Item> KENKYUJO_SUMMON = ITEMS.register("kenkyujo_summon",
            () -> new ItemNpcSummon(NpcEntity.Type.LAB));

}
