package com.Baran.MineProtocol.weapon;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

// 武器の属性。シリーズごとに固定で、当てると軽い追加効果が出る（NONE は何も出ない）（中身は WeaponCombat）
public enum WeaponElement {
    NONE("none", ChatFormatting.GRAY),
    FIRE("fire", ChatFormatting.RED),
    THUNDER("thunder", ChatFormatting.YELLOW),
    EARTH("earth", ChatFormatting.GOLD),
    ICE("ice", ChatFormatting.AQUA),
    DARK("dark", ChatFormatting.DARK_PURPLE),
    LIGHT("light", ChatFormatting.WHITE);

    public final String id;
    private final ChatFormatting color;

    WeaponElement(String id, ChatFormatting color) {
        this.id = id;
        this.color = color;
    }

    public Component displayName() {
        return Component.translatable("weapon.mineprotocol.element." + id).withStyle(color);
    }
}
