package com.Baran.MineProtocol.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

public class ModKeyBindings {

    public static final KeyMapping QUEST_LOG = new KeyMapping("key.mineprotocol.quest_log",
            InputConstants.Type.KEYSYM, InputConstants.KEY_I, "key.categories.mineprotocol");

    public static final KeyMapping IMAGINE = new KeyMapping("key.mineprotocol.imagine",
            InputConstants.Type.KEYSYM, InputConstants.KEY_K, "key.categories.mineprotocol");

    // スキルの説明を見る画面
    public static final KeyMapping SKILL_INFO = new KeyMapping("key.mineprotocol.skill_info",
            InputConstants.Type.KEYSYM, InputConstants.KEY_B, "key.categories.mineprotocol");

    // 武器のスキル1〜4
    public static final KeyMapping[] SKILLS = {
            skill(1, InputConstants.KEY_R), skill(2, InputConstants.KEY_V),
            skill(3, InputConstants.KEY_G), skill(4, InputConstants.KEY_Z)
    };

    public static final KeyMapping ULT = new KeyMapping("key.mineprotocol.ult",
            InputConstants.Type.KEYSYM, InputConstants.KEY_X, "key.categories.mineprotocol");

    // Bイマジン1と2
    public static final KeyMapping[] BATTLE = {
            battle(1, InputConstants.KEY_C), battle(2, InputConstants.KEY_H)
    };

    private static KeyMapping battle(int number, int key) {
        return new KeyMapping("key.mineprotocol.battle" + number, InputConstants.Type.KEYSYM, key, "key.categories.mineprotocol");
    }

    private static KeyMapping skill(int number, int key) {
        return new KeyMapping("key.mineprotocol.skill" + number, InputConstants.Type.KEYSYM, key, "key.categories.mineprotocol");
    }
}
