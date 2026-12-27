package com.Baran.MineProtocol.effect;

import com.Baran.MineProtocol.client.weapon.BuffIcon;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;

import java.util.function.Consumer;

// 武器のバフの残り時間を、ポーション効果と同じ場所に出すためのもの。効果そのものは weapon/ のスキルが計算する
public class WeaponBuffEffect extends MobEffect {

    // アイコンに使うスキルのID。親クラスのコンストラクタから initializeClient が呼ばれるので、まだ入っていないことがある
    private final String skill;

    public WeaponBuffEffect(String skill) {
        super(MobEffectCategory.BENEFICIAL, 0x9B5DE5);
        this.skill = skill;
    }

    public String skill() {
        return skill;
    }

    @Override
    public void initializeClient(Consumer<IClientMobEffectExtensions> consumer) {
        consumer.accept(new BuffIcon());
    }
}
