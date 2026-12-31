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
    public static final RegistryObject<Item> URIBO_SPAWN_EGG = ITEMS.register("uribo_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.URIBO, 0xCBA85E, 0x85502A, new Item.Properties()));
    public static final RegistryObject<Item> NAMED_PINK_URIBO_SPAWN_EGG = ITEMS.register("named_pink_uribo_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NAMED_PINK_URIBO, 0xF1DEDE, 0xF1A8A8, new Item.Properties().rarity(Rarity.RARE)));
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
    public static final RegistryObject<Item> IDEA_CAT = ITEMS.register("idea_cat", ItemIdea::new);
    public static final RegistryObject<Item> IDEA_CHICKEN = ITEMS.register("idea_chicken", ItemIdea::new);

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
