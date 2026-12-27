package com.Baran.MineProtocol.weapon;

// 武器種。mult は攻撃力の倍率、speed は1秒間に振れる回数、skills は4つのスキルのID
public enum WeaponKind {
    SWORD("sword", 1.0D, 1.6D, "shield_charge", "crescent_light", "rampart", "bind_slash");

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

    // 0.5きざみに丸めた攻撃力
    public double attack(WeaponSeries series) {
        return Math.round(series.attack * mult * 2.0D) / 2.0D;
    }
}
