package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.LandFox;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

// ランドフォックスの動き。形は、バニラのオオカミのもの（ModelLayers.WOLF）をそのまま使う
public class LandFoxModel extends HierarchicalModel<LandFox> {

    private final ModelPart root, head, body, mane, tail, rightFront, leftFront, rightHind, leftHind;

    public LandFoxModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.mane = root.getChild("upper_body");
        this.tail = root.getChild("tail");
        this.rightFront = root.getChild("right_front_leg");
        this.leftFront = root.getChild("left_front_leg");
        this.rightHind = root.getChild("right_hind_leg");
        this.leftHind = root.getChild("left_hind_leg");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(LandFox fox, float walk, float speed, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.xRot = pitch * Mth.DEG_TO_RAD;
        head.yRot = yaw * Mth.DEG_TO_RAD;
        // 襲っているときは、しっぽを上げる
        tail.xRot = fox.isAggressive() ? 1.3F : 0.75F + Mth.sin(age * 0.08F) * 0.06F;
        tail.yRot = Mth.cos(walk * 0.6662F) * 0.9F * speed + Mth.sin(age * 0.1F) * 0.12F;
        if (fox.leaping()) {
            // 前足を前へ、うしろ足をうしろへ伸ばす
            rightFront.xRot = leftFront.xRot = -1.1F;
            rightHind.xRot = leftHind.xRot = 1.1F;
            tail.xRot = 1.5F;
            return;
        }
        float swing = Mth.cos(walk * 0.6662F) * 1.4F * speed;
        rightHind.xRot = leftFront.xRot = swing;
        leftHind.xRot = rightFront.xRot = -swing;
        if (!fox.crouching()) return;
        // 前を低くして構え、おしりを左右に振る
        head.y += 4.0F;
        mane.y += 3.5F;
        body.y += 1.5F;
        body.xRot += 0.18F;
        rightFront.xRot = leftFront.xRot = -1.2F;
        rightFront.y = leftFront.y = 20.0F;
        body.zRot = Mth.sin(age * 1.2F) * 0.08F;
        tail.yRot = Mth.sin(age * 1.2F) * 0.5F;
    }
}
