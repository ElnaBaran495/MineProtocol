package com.Baran.MineProtocol.imagine;

import com.Baran.MineProtocol.weapon.PlugType;

// Bイマジンの種類、系統、クールタイム、アビリティ。★はなく、作れば必ず同じ強さ。
// アビリティは着けている間ずっと効く。効果の大きさは、同じ名前のアビリティプラグと同じ
public enum BKind {
    ZOMBIE("b_zombie", Role.ATTACK, 60, PlugType.SEIMEI, 1),
    SKELETON("b_skeleton", Role.ATTACK, 60, PlugType.YUMO, 1),
    SPIDER("b_spider", Role.ATTACK, 75, PlugType.KIAI, 1),
    CREEPER("b_creeper", Role.ATTACK, 90, PlugType.YUMO, 2),
    ENDERMAN("b_enderman", Role.ATTACK, 80, PlugType.SHISHI, 2),
    NAPPO_A("b_nappo_a", Role.SUPPORT, 65, PlugType.KIAI, 1),
    NAPPO_B("b_nappo_b", Role.HEAL, 75, PlugType.KIAI, 2),
    PINK_URIBO("b_pink_uribo", Role.HEAL, 50, PlugType.SEIMEI, 1),
    CAT("b_cat", Role.SUPPORT, 65, PlugType.SEIMEI, 1),
    CHICKEN("b_chicken", Role.SUPPORT, 120, PlugType.FUKUTSU, 1),
    // NPC。研究所では作れず、記念品交換所で交換する
    FESTE_A("b_feste_a", Role.ATTACK, 90, PlugType.SHISHI, 2),
    FESTE_B("b_feste_b", Role.SUPPORT, 90, PlugType.SEIMEI, 3),
    EINRAIN_A("b_einrain_a", Role.SUPPORT, 65, PlugType.SHUGOSHA, 2),
    EINRAIN_B("b_einrain_b", Role.ATTACK, 70, PlugType.KIAI, 3),
    // 家畜（エサ）、ピグリンの仲間とゴーレム（ネームド）、魚（交換所）
    AJI("b_aji", Role.SUPPORT, 60, PlugType.KIAI, 1),
    COW("b_cow", Role.SUPPORT, 75, PlugType.SEIMEI, 1),
    SHEEP("b_sheep", Role.SUPPORT, 80, PlugType.FUKUTSU, 1),
    RABBIT("b_rabbit", Role.SUPPORT, 60, PlugType.KIAI, 1),
    MOOSHROOM("b_mooshroom", Role.HEAL, 90, PlugType.KIAI, 2),
    HORSE("b_horse", Role.SUPPORT, 80, PlugType.SEIMEI, 2),
    GOAT("b_goat", Role.ATTACK, 60, PlugType.YUMO, 1),
    PIGLIN("b_piglin", Role.SUPPORT, 120, PlugType.KIAI, 2),
    ZOMBIFIED_PIGLIN("b_zombified_piglin", Role.ATTACK, 70, PlugType.YUMO, 2),
    IRON_GOLEM("b_iron_golem", Role.SUPPORT, 120, PlugType.HAGANE, 2),
    // 依頼の報酬でイデアをもらう、友好的なMob
    OCELOT("b_ocelot", Role.SUPPORT, 90, PlugType.KIAI, 1),
    FOX("b_fox", Role.SUPPORT, 45, PlugType.KIAI, 1),
    PARROT("b_parrot", Role.SUPPORT, 100, PlugType.KIAI, 1),
    BAT("b_bat", Role.SUPPORT, 45, PlugType.YUMO, 1),
    TURTLE("b_turtle", Role.SUPPORT, 90, PlugType.HAGANE, 2),
    AXOLOTL("b_axolotl", Role.HEAL, 90, PlugType.SEIMEI, 2),
    FROG("b_frog", Role.SUPPORT, 40, PlugType.YUMO, 1),
    SQUID("b_squid", Role.SUPPORT, 75, PlugType.SEIMEI, 1),
    GLOW_SQUID("b_glow_squid", Role.SUPPORT, 60, PlugType.SEIMEI, 2),
    CAMEL("b_camel", Role.SUPPORT, 90, PlugType.FUKUTSU, 1),
    SNIFFER("b_sniffer", Role.SUPPORT, 180, PlugType.SEIMEI, 2),
    STRIDER("b_strider", Role.SUPPORT, 120, PlugType.FUKUTSU, 2),
    SNOW_GOLEM("b_snow_golem", Role.SUPPORT, 60, PlugType.YUMO, 1),
    ALLAY("b_allay", Role.HEAL, 90, PlugType.SEIMEI, 2),
    VILLAGER("b_villager", Role.SUPPORT, 120, PlugType.KIAI, 1),
    // 依頼の報酬でイデアをもらう、中立のMob
    WOLF("b_wolf", Role.SUPPORT, 80, PlugType.YUMO, 1),
    POLAR_BEAR("b_polar_bear", Role.ATTACK, 65, PlugType.SHISHI, 2),
    BEE("b_bee", Role.ATTACK, 60, PlugType.YUMO, 1),
    LLAMA("b_llama", Role.SUPPORT, 65, PlugType.FUKUTSU, 1),
    DOLPHIN("b_dolphin", Role.SUPPORT, 75, PlugType.SEIMEI, 2),
    PANDA("b_panda", Role.SUPPORT, 90, PlugType.HAGANE, 1),
    // 追加した魚。イデアは、交換所で本物の魚と交換する
    SUZUME("b_suzume", Role.HEAL, 70, PlugType.SEIMEI, 1),
    KUJYAKU("b_kujyaku", Role.ATTACK, 65, PlugType.YUMO, 1),
    HUGU("b_hugu", Role.ATTACK, 60, PlugType.HAGANE, 1),
    ANKOU("b_ankou", Role.SUPPORT, 80, PlugType.KIAI, 2),
    KATUO("b_katuo", Role.ATTACK, 60, PlugType.YUMO, 2),
    TUNA("b_tuna", Role.ATTACK, 120, PlugType.SHISHI, 3),
    // 敵対Mob（1回目）。イデアはネームドエネミーが落とす
    HUSK("b_husk", Role.ATTACK, 70, PlugType.FUKUTSU, 1),
    DROWNED("b_drowned", Role.ATTACK, 60, PlugType.YUMO, 1),
    STRAY("b_stray", Role.ATTACK, 65, PlugType.YUMO, 1),
    CAVE_SPIDER("b_cave_spider", Role.ATTACK, 70, PlugType.KIAI, 2),
    WITCH("b_witch", Role.ATTACK, 75, PlugType.SEIMEI, 2),
    PHANTOM("b_phantom", Role.ATTACK, 65, PlugType.YUMO, 2),
    SLIME("b_slime", Role.ATTACK, 60, PlugType.SEIMEI, 1),
    MAGMA_CUBE("b_magma_cube", Role.ATTACK, 65, PlugType.HAGANE, 2),
    // 敵対Mob（2回目）
    BLAZE("b_blaze", Role.ATTACK, 60, PlugType.YUMO, 2),
    GHAST("b_ghast", Role.ATTACK, 80, PlugType.SEIMEI, 2),
    WITHER_SKELETON("b_wither_skeleton", Role.ATTACK, 70, PlugType.SHISHI, 2),
    HOGLIN("b_hoglin", Role.ATTACK, 65, PlugType.HAGANE, 2),
    PIGLIN_BRUTE("b_piglin_brute", Role.ATTACK, 75, PlugType.YUMO, 3),
    GUARDIAN("b_guardian", Role.ATTACK, 70, PlugType.FUKUTSU, 2),
    SHULKER("b_shulker", Role.ATTACK, 70, PlugType.HAGANE, 3),
    ZOMBIE_VILLAGER("b_zombie_villager", Role.ATTACK, 75, PlugType.SEIMEI, 2),
    // 敵対Mob（3回目）。イデアは依頼の報酬
    PILLAGER("b_pillager", Role.ATTACK, 55, PlugType.YUMO, 1),
    ZOGLIN("b_zoglin", Role.ATTACK, 70, PlugType.YUMO, 2),
    VINDICATOR("b_vindicator", Role.ATTACK, 60, PlugType.YUMO, 2),
    SILVERFISH("b_silverfish", Role.ATTACK, 55, PlugType.FUKUTSU, 2),
    ENDERMITE("b_endermite", Role.ATTACK, 55, PlugType.KIAI, 2),
    VEX("b_vex", Role.ATTACK, 70, PlugType.SHISHI, 2),
    EVOKER("b_evoker", Role.ATTACK, 75, PlugType.SHISHI, 2),
    RAVAGER("b_ravager", Role.ATTACK, 90, PlugType.HAGANE, 3),
    // ボス。イデアは、本人を倒すと1個
    ELDER_GUARDIAN("b_elder_guardian", Role.ATTACK, 120, PlugType.FUKUTSU, 3),
    WITHER("b_wither", Role.ATTACK, 150, PlugType.SHISHI, 3),
    WARDEN("b_warden", Role.ATTACK, 150, PlugType.HAGANE, 3),
    ENDER_DRAGON("b_ender_dragon", Role.ATTACK, 180, PlugType.SHISHI, 3),
    // オリジナルのMob。CTとアビリティは原作と同じ
    LAND_FOX("b_land_fox", Role.ATTACK, 60, PlugType.KIAI, 1);

    public enum Role { ATTACK, SUPPORT, HEAL }

    public final String id;
    public final Role role;
    private final int seconds;
    public final PlugType ability;
    public final int grade;

    BKind(String id, Role role, int seconds, PlugType ability, int grade) {
        this.id = id;
        this.role = role;
        this.seconds = seconds;
        this.ability = ability;
        this.grade = grade;
    }

    public int cooldown() {
        return seconds * 20;
    }
}
