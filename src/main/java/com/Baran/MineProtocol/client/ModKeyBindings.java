package com.Baran.MineProtocol.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

public class ModKeyBindings {

    public static final KeyMapping QUEST_LOG = new KeyMapping("key.mineprotocol.quest_log",
            InputConstants.Type.KEYSYM, InputConstants.KEY_I, "key.categories.mineprotocol");

    public static final KeyMapping IMAGINE = new KeyMapping("key.mineprotocol.imagine",
            InputConstants.Type.KEYSYM, InputConstants.KEY_K, "key.categories.mineprotocol");
}
