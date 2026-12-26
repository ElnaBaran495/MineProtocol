package com.Baran.MineProtocol.imagine;

import net.minecraft.network.chat.Component;

// Eイマジンのソケットの形。並び順がそのままソケットの番号になる
public enum ImagineShape {
    CLOVER("clover"),
    MOUNTAIN("mountain"),
    ARROW("arrow"),
    WINDMILL("windmill"),
    JAR("jar");

    public final String id;

    ImagineShape(String id) {
        this.id = id;
    }

    public Component displayName() {
        return Component.translatable("imagine.mineprotocol.shape." + id);
    }
}
