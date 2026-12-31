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
    EINRAIN_B("b_einrain_b", Role.ATTACK, 70, PlugType.KIAI, 3);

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
