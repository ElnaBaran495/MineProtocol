package com.Baran.MineProtocol.weapon;

import net.minecraft.network.chat.Component;

// 武器のシリーズ（弱い順）。attack は基準の攻撃力
public enum WeaponSeries {
    ADVENTURERS("adventurers", 6.0D, WeaponElement.NONE, 0xFFD4D4D4),
    DRAGON_NAIL("dragon_nail", 6.5D, WeaponElement.THUNDER, 0xFF1C6FFF),
    KAMI_NO_KAYOIJI("kami_no_kayoiji", 7.0D, WeaponElement.FIRE, 0xFFE8532A),
    STINGER("stinger", 9.0D, WeaponElement.EARTH, 0xFFC2963A),
    MUON_NO_NAGORI("muon_no_nagori", 9.5D, WeaponElement.ICE, 0xFFA5D3DC),
    HORNET("hornet", 10.0D, WeaponElement.DARK, 0xFF9A5AD0),
    BRAVE("brave", 13.0D, WeaponElement.LIGHT, 0xFFF7DC5A),
    TAIDOKO("taidoko", 13.5D, WeaponElement.FIRE, 0xFFC8404A),
    MUKO_NO_SEIGAN("muko_no_seigan", 14.0D, WeaponElement.THUNDER, 0xFFA795F0),
    REFUGE("refuge", 14.5D, WeaponElement.ICE, 0xFF1FAE9C);

    public final String id;
    public final double attack;
    public final WeaponElement element;
    public final int color;

    WeaponSeries(String id, double attack, WeaponElement element, int color) {
        this.id = id;
        this.attack = attack;
        this.element = element;
        this.color = color;
    }

    public Component displayName() {
        return Component.translatable("weapon.mineprotocol.series." + id);
    }

    public static WeaponSeries byId(String id) {
        for (WeaponSeries s : values()) if (s.id.equals(id)) return s;
        return null;
    }
}
