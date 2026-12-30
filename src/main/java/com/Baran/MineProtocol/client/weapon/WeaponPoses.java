package com.Baran.MineProtocol.client.weapon;

import com.Baran.MineProtocol.weapon.WeaponItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

// 武器種ごとの持ち方への振り分け。武器の位置と角度は、モデルの display に書いてある
public class WeaponPoses {

    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        // ほかの人から見た腕の形。null なら、バニラの普通の持ち方になる
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            if (hand != InteractionHand.MAIN_HAND || !(stack.getItem() instanceof WeaponItem weapon)) return null;
            return switch (weapon.kind()) {
                case GUITAR -> GuitarRender.pose(entity);
                case HAMMER -> HammerRender.pose();
                default -> null;
            };
        }

        // 自分の画面の動き。true なら、バニラの振る動きの代わりに使う
        @Override
        public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float partial, float equip, float swing) {
            return HammerRender.isHammer(stack) && !player.isUsingItem() && HammerRender.hand(pose, player, arm, equip, swing);
        }
    };
}
