package com.Baran.MineProtocol.regi.tab;

import com.Baran.MineProtocol.imagine.BKind;
import com.Baran.MineProtocol.regi.MineProtocolBlocks;
import com.Baran.MineProtocol.regi.MineProtocolItems;
import net.minecraft.world.item.Item;

// クリエイティブのタブに並べる順番。新しいアイテムは、合う所に足す
public class MineProMain {

    // アイテムのタブ
    static final Item[] ITEMS = {
            // お金
            MineProtocolItems.GC.get(),
            MineProtocolItems.ROSE.get(),
            MineProtocolItems.BPP.get(),

            // 鉱石とインゴット
            MineProtocolBlocks.BlockItems.ASTERIA_ORE_ITEM.get(),
            MineProtocolItems.ASTERIAINGOT.get(),
            MineProtocolBlocks.BlockItems.ASTERIA_BLOCK_ITEM.get(),
            MineProtocolBlocks.BlockItems.KAIHUKU_ORE_ITEM.get(),
            MineProtocolItems.KAIHUKUINGOT.get(),
            MineProtocolBlocks.BlockItems.KAIHUKU_BLOCK_ITEM.get(),

            // 素材
            MineProtocolItems.TOKOYO.get(),
            MineProtocolItems.GROKENSEED.get(),
            MineProtocolItems.SUISYOU_GENSEKI.get(),
            MineProtocolItems.SAZANAMI.get(),
            MineProtocolItems.KANJYOUSEKI.get(),
            MineProtocolItems.BASECLAY.get(),
            MineProtocolItems.DOUTEKI_KAKERA.get(),
            MineProtocolItems.DOUTEKI_KESSYOU.get(),
            MineProtocolItems.SEWAYAKU_G1.get(),
            MineProtocolItems.SEWAYAKU_G2.get(),
            MineProtocolItems.YAKUZAI_G1.get(),
            MineProtocolItems.YAKUZAI_G2.get(),

            // 回復の薬
            MineProtocolItems.KAIHUKU_G1.get(),
            MineProtocolItems.KAIHUKU_G2.get(),
            MineProtocolItems.KAIHUKU_G3.get(),
            MineProtocolItems.KAIHUKU_G4.get(),
            MineProtocolItems.AROMA_G1.get(),
            MineProtocolItems.AROMA_G2.get(),
            MineProtocolItems.AROMA_G3.get(),
            MineProtocolItems.AROMA_G4.get(),
            MineProtocolItems.MAGUNIA.get(),

            // 強化の薬とお菓子
            MineProtocolItems.KOUGEKI_SEIYU.get(),
            MineProtocolItems.MAMORI_SEIYU.get(),
            MineProtocolItems.DORODORO_G1.get(),
            MineProtocolItems.DORODORO_G2.get(),
            MineProtocolItems.TAIKA.get(),
            MineProtocolItems.TAIHYOU.get(),
            MineProtocolItems.TAIRAI.get(),
            MineProtocolItems.TAIDO.get(),
            MineProtocolItems.TAIAN.get(),
            MineProtocolItems.ASTERIA_CHOCOLATE.get(),
            MineProtocolItems.ASTERIA_CHOCOLATE_ULT.get(),
            MineProtocolItems.ASTERIA_CHOCOLATE_B.get(),

            // 道具と、NPCの召喚ブロック
            MineProtocolItems.YADOTYOU.get(),
            MineProtocolItems.ASTERIA_FISHING_ROD.get(),
            MineProtocolItems.KOAZI_BUCKET.get(),
            MineProtocolItems.UKETSUKE_SUMMON.get(),
            MineProtocolItems.KINENHIN_SUMMON.get(),
            MineProtocolItems.KENKYUJO_SUMMON.get(),

            // 飾りのブロック
            MineProtocolBlocks.BlockItems.ITYAN_BLOCK_ITEM.get(),
            MineProtocolBlocks.BlockItems.GOBU_BLOCK_ITEM.get(),
            MineProtocolBlocks.BlockItems.RED_GOBU_BLOCK_ITEM.get(),
            MineProtocolBlocks.BlockItems.YELLOW_GOBU_BLOCK_ITEM.get(),
            MineProtocolBlocks.BlockItems.NAPPO_BLOCK_ITEM.get(),
            MineProtocolBlocks.BlockItems.GREEN_NAPPO_BLOCK_ITEM.get(),
            MineProtocolBlocks.BlockItems.RED_NAPPO_BLOCK_ITEM.get(),
            MineProtocolBlocks.BlockItems.SILVER_NAPPO_BLOCK_ITEM.get(),
            MineProtocolBlocks.BlockItems.GOLD_NAPPO_BLOCK_ITEM.get(),

            // 魚（アステリアマグロは、見つけたときのお楽しみなので並べない）
            MineProtocolItems.KOAZI.get(),
            MineProtocolItems.MAAZI.get(),
            MineProtocolItems.SUZUME.get(),
            MineProtocolItems.OOSUZUME.get(),
            MineProtocolItems.KUJYAKU.get(),
            MineProtocolItems.OOKUJYAKU.get(),
            MineProtocolItems.HUGU.get(),
            MineProtocolItems.OOHUGU.get(),
            MineProtocolItems.ANKOU.get(),
            MineProtocolItems.OOANKOU.get(),
            MineProtocolItems.KATUO.get(),
            MineProtocolItems.OOKATUO.get(),

            // 焼き魚
            MineProtocolItems.COOKED_KOAZI.get(),
            MineProtocolItems.COOKED_MAAZI.get(),
            MineProtocolItems.COOKED_SUZUME.get(),
            MineProtocolItems.COOKED_OOSUZUME.get(),
            MineProtocolItems.COOKED_KUJYAKU.get(),
            MineProtocolItems.COOKED_OOKUJYAKU.get(),
            MineProtocolItems.COOKED_HUGU.get(),
            MineProtocolItems.COOKED_OOHUGU.get(),
            MineProtocolItems.COOKED_ANKOU.get(),
            MineProtocolItems.COOKED_OOANKOU.get(),
            MineProtocolItems.COOKED_KATUO.get(),
            MineProtocolItems.COOKED_OOKATUO.get(),

            // スポーンエッグ（普通のMob）
            MineProtocolItems.NAPPO_SPAWN_EGG.get(),
            MineProtocolItems.URIBO_SPAWN_EGG.get(),
            MineProtocolItems.LAND_FOX_SPAWN_EGG.get(),
            MineProtocolItems.KOAZI_SPAWN_EGG.get(),
            MineProtocolItems.SUZUME_SPAWN_EGG.get(),
            MineProtocolItems.KUJYAKU_SPAWN_EGG.get(),
            MineProtocolItems.HUGU_SPAWN_EGG.get(),
            MineProtocolItems.ANKOU_SPAWN_EGG.get(),
            MineProtocolItems.KATUO_SPAWN_EGG.get(),
            MineProtocolItems.TUNA_SPAWN_EGG.get(),

            // スポーンエッグ（ネームドエネミー）
            MineProtocolItems.NAMED_ZOMBIE_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_SKELETON_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_SPIDER_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_CREEPER_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_ENDERMAN_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_WITCH_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_SLIME_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_PHANTOM_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_ZOMBIE_VILLAGER_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_HUSK_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_STRAY_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_DROWNED_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_CAVE_SPIDER_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_GUARDIAN_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_IRON_GOLEM_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_PIGLIN_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_ZOMBIFIED_PIGLIN_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_PIGLIN_BRUTE_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_HOGLIN_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_MAGMA_CUBE_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_BLAZE_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_GHAST_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_WITHER_SKELETON_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_SHULKER_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_PINK_URIBO_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_LAND_FOX_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_NAPPO_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_SILVER_NAPPO_SPAWN_EGG.get(),
            MineProtocolItems.NAMED_GOLD_NAPPO_SPAWN_EGG.get(),
    };

    // 武器のタブの、一番上
    static final Item[] CRAFT = {
            // 武器を作るもの、プラグを着けるもの
            MineProtocolBlocks.BlockItems.TENKYU_RENSEIGI_ITEM.get(),
            MineProtocolItems.UNION_PASTE.get(),
            MineProtocolItems.TORANOMAKI_G1.get(),
            MineProtocolItems.TORANOMAKI_G3.get(),
    };

    // 武器のタブの、武器とプラグのあと
    static final Item[] GEAR = {
            // 防具
            MineProtocolItems.KAIHUKU_HELMET.get(),
            MineProtocolItems.KAIHUKU_CHESTPLATE.get(),
            MineProtocolItems.KAIHUKU_LEGGINGS.get(),
            MineProtocolItems.KAIHUKU_BOOTS.get(),

            // 魚の剣
            MineProtocolItems.FISH_STICK.get(),
            MineProtocolItems.MAAZI_EDGE.get(),
            MineProtocolItems.SUZUME_EDGE.get(),
            MineProtocolItems.KUJYAKU_EDGE.get(),
            MineProtocolItems.HUGU_EDGE.get(),
            MineProtocolItems.ANKOU_EDGE.get(),
            MineProtocolItems.KATUO_EDGE.get(),
    };

    // Bイマジンとイデアの順番。ここにないものは、うしろに自動で並ぶ
    static final BKind[] IMAGINES = {
            // オリジナルのMob
            BKind.NAPPO_A,
            BKind.NAPPO_B,
            BKind.PINK_URIBO,
            BKind.LAND_FOX,

            // 地上の敵
            BKind.ZOMBIE,
            BKind.SKELETON,
            BKind.SPIDER,
            BKind.CREEPER,
            BKind.ENDERMAN,
            BKind.WITCH,
            BKind.SLIME,
            BKind.PHANTOM,
            BKind.ZOMBIE_VILLAGER,
            BKind.HUSK,
            BKind.STRAY,
            BKind.DROWNED,
            BKind.CAVE_SPIDER,
            BKind.GUARDIAN,
            BKind.SILVERFISH,
            BKind.ENDERMITE,
            BKind.PILLAGER,
            BKind.VINDICATOR,
            BKind.EVOKER,
            BKind.VEX,
            BKind.RAVAGER,

            // ネザーとエンドの敵
            BKind.PIGLIN,
            BKind.ZOMBIFIED_PIGLIN,
            BKind.PIGLIN_BRUTE,
            BKind.HOGLIN,
            BKind.ZOGLIN,
            BKind.MAGMA_CUBE,
            BKind.BLAZE,
            BKind.GHAST,
            BKind.WITHER_SKELETON,
            BKind.SHULKER,

            // ボス
            BKind.ELDER_GUARDIAN,
            BKind.WITHER,
            BKind.WARDEN,
            BKind.ENDER_DRAGON,

            // おとなしいMobと中立のMob
            BKind.COW,
            BKind.MOOSHROOM,
            BKind.SHEEP,
            BKind.CHICKEN,
            BKind.RABBIT,
            BKind.GOAT,
            BKind.HORSE,
            BKind.CAMEL,
            BKind.LLAMA,
            BKind.CAT,
            BKind.OCELOT,
            BKind.WOLF,
            BKind.FOX,
            BKind.PANDA,
            BKind.POLAR_BEAR,
            BKind.PARROT,
            BKind.BAT,
            BKind.BEE,
            BKind.ALLAY,
            BKind.FROG,
            BKind.TURTLE,
            BKind.AXOLOTL,
            BKind.SQUID,
            BKind.GLOW_SQUID,
            BKind.DOLPHIN,
            BKind.SNIFFER,
            BKind.STRIDER,
            BKind.VILLAGER,
            BKind.SNOW_GOLEM,
            BKind.IRON_GOLEM,

            // 魚
            BKind.AJI,
            BKind.SUZUME,
            BKind.KUJYAKU,
            BKind.HUGU,
            BKind.ANKOU,
            BKind.KATUO,
            BKind.TUNA,

            // NPC（イデアはない）
            BKind.FESTE_A,
            BKind.FESTE_B,
            BKind.EINRAIN_A,
            BKind.EINRAIN_B,
    };
}
