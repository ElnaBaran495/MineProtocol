package com.Baran.MineProtocol.weapon;

// 武器種。mult は攻撃力の倍率、speed は1秒間に振れる回数、skills は4つのスキルのID
public enum WeaponKind {
    SWORD("sword", 1.0D, 1.6D, "shield_charge", "crescent_light", "rampart", "bind_slash"),
    AXE("axe", 0.6D, 2.8D, "storm_rush", "drain_spiral", "war_cry", "desperado"),
    BOW("bow", 1.0D, 1.6D, "strike_arrow", "lethal_shower", "shock_wave", "twin_flash"),
    STAFF("staff", 0.8D, 1.2D, "lightning", "concentrate", "icicle", "blizzard"),
    HAMMER("hammer", 1.8D, 0.8D, "strike_fall", "rock_body", "dust_vortex", "gravity_drive"),
    SPEAR("spear", 0.9D, 1.5D, "rapid_spear", "upper_dance", "grand_pile", "stab_impact");

    public final String id;
    public final double mult;
    public final double speed;
    public final String[] skills;

    WeaponKind(String id, double mult, double speed, String... skills) {
        this.id = id;
        this.mult = mult;
        this.speed = speed;
        this.skills = skills;
    }

    // ベーススキル（0：左クリック、1：右クリック）を強化するときのID
    public String base(int button) {
        return id + (button == 0 ? "_left" : "_right");
    }

    // 必殺技のID
    public String ult() {
        return switch (this) {
            case SWORD -> "glitter_mode";
            case AXE -> "vortex_impact";
            case BOW -> "mortal_gravity";
            case STAFF -> "meteor_inferno";
            case HAMMER -> "grand_buster";
            case SPEAR -> "end_of_javelin";
        };
    }

    // 0.5きざみに丸めた攻撃力
    public double attack(WeaponSeries series) {
        return Math.round(series.attack * mult * 2.0D) / 2.0D;
    }

    // 左クリックで殴らず、撃つ武器
    public boolean ranged() {
        return this == BOW || this == STAFF;
    }

    // スキルで減るゲージ（杖はEP、ハンマーはカートリッジ）。grade はそのスキルの段階、branch は 1 がα、2 がβ
    public int cost(int skill, int grade, int branch) {
        return switch (this) {
            case STAFF -> skill == 0 ? branch == 1 ? 10 : 12 : skill == 2 ? 25 : 0;
            case HAMMER -> skill == 1 ? 0 : skill == 2 && grade >= 4 ? 2 : 3;
            default -> 0;
        };
    }
}
