package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.NappoEntity;
import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

// ナッポの形と動き。形は Blockbench で作った nappo.bbmodel を変換したもの
public class NappoModel extends HierarchicalModel<NappoEntity> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(MineProtocol.MOD_ID, "nappo"), "main");

    private final ModelPart root, all, spin, body, head, rightLeg, leftLeg;
    private final ModelPart[] leaves;

    public NappoModel(ModelPart root) {
        this.root = root;
        this.all = root.getChild("all");
        this.spin = all.getChild("spin");
        this.body = spin.getChild("body");
        this.head = body.getChild("head");
        this.rightLeg = spin.getChild("right_leg");
        this.leftLeg = spin.getChild("left_leg");
        this.leaves = new ModelPart[]{head.getChild("leaf_right"), head.getChild("leaf_left"), head.getChild("leaf_right_side"),
                head.getChild("leaf_left_side"), head.getChild("leaf_center")};
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(NappoEntity nappo, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float amount = Math.min(limbAmount, 1.0F);

        // 頭が大きいので、向ける角度は小さめにする
        head.yRot += Mth.clamp(headYaw, -40.0F, 40.0F) * Mth.DEG_TO_RAD * 0.8F;
        head.xRot += Mth.clamp(headPitch, -25.0F, 25.0F) * Mth.DEG_TO_RAD * 0.8F;

        // 歩く：足を振り、体を左右にゆらしながら小さく跳ねる
        float step = limbSwing * 1.3F;
        rightLeg.xRot += Mth.cos(step) * 1.2F * amount;
        leftLeg.xRot -= Mth.cos(step) * 1.2F * amount;
        all.zRot += Mth.cos(step) * 0.12F * amount;
        all.y -= Math.abs(Mth.sin(step)) * 2.0F * amount;

        // 葉っぱは、いつもゆっくりゆれる。走るとうしろへなびく
        for (int i = 0; i < leaves.length; i++) {
            float size = i < 2 ? 1.0F : 0.4F;
            leaves[i].xRot += (Mth.sin(age * 0.08F + i * 1.3F) * 0.05F + Mth.sin(step * 2.0F + i) * 0.08F * amount - 0.12F * amount) * size;
        }

        // 攻撃：頭突き
        if (attackTime > 0.0F) {
            float hit = Mth.sin(attackTime * Mth.PI);
            body.xRot += hit * 0.5F;
            head.xRot += hit * 0.35F;
        }

        float t = nappo.actTime(age);
        if (nappo.act() == NappoEntity.DANCE) {
            // 踊る：左右に大きくゆれて跳ね、真ん中で1回転する
            float in = Mth.clamp(t / 6.0F, 0.0F, 1.0F) * Mth.clamp((NappoEntity.DANCE_TICKS - t) / 6.0F, 0.0F, 1.0F);
            float beat = t * Mth.PI / 8.0F;
            all.zRot += Mth.sin(beat) * 0.28F * in;
            all.y -= Math.abs(Mth.sin(beat)) * 4.0F * in;
            head.zRot -= Mth.sin(beat) * 0.2F * in;
            rightLeg.zRot -= Math.max(0.0F, Mth.sin(beat)) * 0.7F * in;
            leftLeg.zRot += Math.max(0.0F, -Mth.sin(beat)) * 0.7F * in;
            float turn = Mth.clamp((t - 32.0F) / 16.0F, 0.0F, 1.0F);
            all.yRot += turn * turn * (3.0F - 2.0F * turn) * Mth.TWO_PI;
            for (int i = 0; i < leaves.length; i++) leaves[i].xRot += Mth.sin(beat * 2.0F) * (i < 2 ? 0.18F : 0.07F) * in;
        } else if (nappo.act() == NappoEntity.ROLL) {
            // 転がる：前へ2回転
            float angle = Mth.clamp(t / NappoEntity.ROLL_TICKS, 0.0F, 1.0F) * Mth.TWO_PI * 2.0F;
            spin.xRot += angle;
            // 逆さのとき、葉っぱが地面に埋まらないように持ち上げる
            all.y -= (1.0F - Mth.cos(angle)) * 5.0F;
            rightLeg.xRot -= 0.6F;
            leftLeg.xRot -= 0.6F;
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition all = root.addOrReplaceChild("all", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition spin = all.addOrReplaceChild("spin", CubeListBuilder.create(), PartPose.offset(0.0F, -12.0F, 0.0F));
        PartDefinition right_leg = spin.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(52, 17).addBox(-1.5F, 0.0F, -3.0F, 3.0F, 2.0F, 6.0F), PartPose.offset(-2.5F, 10.0F, 0.0F));
        PartDefinition left_leg = spin.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(72, 57).addBox(-1.5F, 0.0F, -3.0F, 3.0F, 2.0F, 6.0F), PartPose.offset(2.5F, 10.0F, 0.0F));
        PartDefinition body = spin.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(52, 0).addBox(-5.0F, -7.0F, -5.0F, 10.0F, 7.0F, 10.0F)
                .texOffs(50, 81).addBox(-4.0F, -6.0F, -6.0F, 8.0F, 5.0F, 1.0F)
                .texOffs(52, 25).addBox(-4.0F, -7.0F, -6.0F, 8.0F, 1.0F, 1.0F)
                .texOffs(88, 79).addBox(-4.0F, -7.0F, 5.0F, 8.0F, 1.0F, 1.0F)
                .texOffs(88, 77).addBox(-4.0F, -1.0F, -6.0F, 8.0F, 1.0F, 1.0F)
                .texOffs(90, 57).addBox(-4.0F, -1.0F, 5.0F, 8.0F, 1.0F, 1.0F)
                .texOffs(68, 81).addBox(-4.0F, -6.0F, 5.0F, 8.0F, 5.0F, 1.0F)
                .texOffs(10, 95).addBox(4.0F, -6.0F, -6.0F, 1.0F, 5.0F, 1.0F)
                .texOffs(98, 16).addBox(4.0F, -6.0F, 5.0F, 1.0F, 5.0F, 1.0F)
                .texOffs(14, 95).addBox(-5.0F, -6.0F, -6.0F, 1.0F, 5.0F, 1.0F)
                .texOffs(98, 22).addBox(-5.0F, -6.0F, 5.0F, 1.0F, 5.0F, 1.0F), PartPose.offset(0.0F, 10.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 54).addBox(-8.0F, -13.0F, 6.0F, 16.0F, 11.0F, 2.0F)
                .texOffs(36, 54).addBox(-8.0F, -13.0F, -8.0F, 16.0F, 11.0F, 2.0F)
                .texOffs(70, 45).addBox(-7.0F, -15.0F, -8.0F, 14.0F, 2.0F, 2.0F)
                .texOffs(0, 0).addBox(-7.0F, -15.0F, -6.0F, 14.0F, 15.0F, 12.0F)
                .texOffs(70, 49).addBox(-7.0F, -2.0F, 6.0F, 14.0F, 2.0F, 2.0F)
                .texOffs(72, 53).addBox(-7.0F, -2.0F, -8.0F, 14.0F, 2.0F, 2.0F)
                .texOffs(36, 27).addBox(8.0F, -13.0F, -8.0F, 1.0F, 11.0F, 16.0F)
                .texOffs(32, 67).addBox(7.0F, -15.0F, -6.0F, 2.0F, 2.0F, 12.0F)
                .texOffs(60, 67).addBox(7.0F, -2.0F, -6.0F, 2.0F, 2.0F, 12.0F)
                .texOffs(70, 17).addBox(-9.0F, -15.0F, -6.0F, 2.0F, 2.0F, 12.0F)
                .texOffs(70, 31).addBox(-9.0F, -2.0F, -6.0F, 2.0F, 2.0F, 12.0F)
                .texOffs(0, 27).addBox(-9.0F, -13.0F, -8.0F, 1.0F, 11.0F, 16.0F), PartPose.offset(0.0F, -7.0F, 0.0F));
        head.addOrReplaceChild("head_0", CubeListBuilder.create().texOffs(0, 67).addBox(-9.0F, -14.0F, -6.0F, 2.0F, 2.0F, 14.0F), PartPose.offsetAndRotation(1.0F, -1.0F, 15.0F, 0.0F, -1.5708F, 0.0F));
        PartDefinition leaf_right = head.addOrReplaceChild("leaf_right", CubeListBuilder.create(), PartPose.offset(-4.0F, -15.0F, 4.0F));
        leaf_right.addOrReplaceChild("leaf_right_0", CubeListBuilder.create().texOffs(92, 0).addBox(-3.0F, 2.0F, -3.0F, 4.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(1.0F, -8.0F, 2.0F, 0.0F, -0.392699F, 0.0F));
        leaf_right.addOrReplaceChild("leaf_right_1", CubeListBuilder.create().texOffs(0, 95).addBox(-3.0F, 0.0F, -2.0F, 4.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(1.0F, -8.0F, 2.0F, 0.0F, -0.392699F, 0.0F));
        leaf_right.addOrReplaceChild("leaf_right_2", CubeListBuilder.create().texOffs(92, 93).addBox(-3.0F, -1.0F, -1.0F, 4.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(1.0F, -8.0F, 2.0F, 0.0F, -0.392699F, 0.0F));
        leaf_right.addOrReplaceChild("leaf_right_3", CubeListBuilder.create().texOffs(18, 83).addBox(-3.0F, -2.0F, 0.0F, 4.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(1.0F, -8.0F, 2.0F, 0.0F, -0.392699F, 0.0F));
        leaf_right.addOrReplaceChild("leaf_right_4", CubeListBuilder.create().texOffs(90, 59).addBox(-3.0F, -3.0F, 1.0F, 4.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(1.0F, -8.0F, 2.0F, 0.0F, -0.392699F, 0.0F));
        leaf_right.addOrReplaceChild("leaf_right_5", CubeListBuilder.create().texOffs(0, 83).addBox(-3.0F, -4.0F, 2.0F, 4.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(1.0F, -8.0F, 2.0F, 0.0F, -0.392699F, 0.0F));
        leaf_right.addOrReplaceChild("leaf_right_6", CubeListBuilder.create().texOffs(50, 87).addBox(-3.0F, -5.0F, 4.0F, 4.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(1.0F, -8.0F, 2.0F, 0.0F, -0.392699F, 0.0F));
        PartDefinition leaf_left = head.addOrReplaceChild("leaf_left", CubeListBuilder.create(), PartPose.offset(4.0F, -15.0F, 4.0F));
        leaf_left.addOrReplaceChild("leaf_left_0", CubeListBuilder.create().texOffs(86, 81).addBox(-2.0F, -5.0F, 6.0F, 4.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0F, 0.349066F, 0.0F));
        leaf_left.addOrReplaceChild("leaf_left_1", CubeListBuilder.create().texOffs(92, 8).addBox(-2.0F, 2.0F, -1.0F, 4.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0F, 0.349066F, 0.0F));
        leaf_left.addOrReplaceChild("leaf_left_2", CubeListBuilder.create().texOffs(0, 98).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0F, 0.349066F, 0.0F));
        leaf_left.addOrReplaceChild("leaf_left_3", CubeListBuilder.create().texOffs(18, 94).addBox(-2.0F, -1.0F, 1.0F, 4.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0F, 0.349066F, 0.0F));
        leaf_left.addOrReplaceChild("leaf_left_4", CubeListBuilder.create().texOffs(28, 94).addBox(-2.0F, -2.0F, 2.0F, 4.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0F, 0.349066F, 0.0F));
        leaf_left.addOrReplaceChild("leaf_left_5", CubeListBuilder.create().texOffs(50, 93).addBox(-2.0F, -3.0F, 3.0F, 4.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0F, 0.349066F, 0.0F));
        leaf_left.addOrReplaceChild("leaf_left_6", CubeListBuilder.create().texOffs(32, 81).addBox(-2.0F, -4.0F, 4.0F, 4.0F, 2.0F, 5.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0F, 0.349066F, 0.0F));
        PartDefinition leaf_right_side = head.addOrReplaceChild("leaf_right_side", CubeListBuilder.create(), PartPose.offset(-4.0F, -14.0F, 3.0F));
        leaf_right_side.addOrReplaceChild("leaf_right_side_0", CubeListBuilder.create().texOffs(64, 93).addBox(-3.0F, -3.0F, 1.0F, 4.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.698132F, 0.0F));
        leaf_right_side.addOrReplaceChild("leaf_right_side_1", CubeListBuilder.create().texOffs(68, 87).addBox(-3.0F, -4.0F, 2.0F, 4.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.698132F, 0.0F));
        leaf_right_side.addOrReplaceChild("leaf_right_side_2", CubeListBuilder.create().texOffs(86, 87).addBox(-3.0F, -5.0F, 4.0F, 4.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.698132F, 0.0F));
        PartDefinition leaf_left_side = head.addOrReplaceChild("leaf_left_side", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -3.0F, -1.0F, 0.0F, 1.74533F, 0.0F));
        leaf_left_side.addOrReplaceChild("leaf_left_side_0", CubeListBuilder.create().texOffs(18, 88).addBox(-3.0F, -5.0F, 4.0F, 4.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(-4.0F, -11.0F, 4.0F, 0.0F, -0.698132F, 0.0F));
        leaf_left_side.addOrReplaceChild("leaf_left_side_1", CubeListBuilder.create().texOffs(78, 93).addBox(-3.0F, -3.0F, 1.0F, 4.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(-4.0F, -11.0F, 4.0F, 0.0F, -0.698132F, 0.0F));
        leaf_left_side.addOrReplaceChild("leaf_left_side_2", CubeListBuilder.create().texOffs(88, 65).addBox(-3.0F, -4.0F, 2.0F, 4.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(-4.0F, -11.0F, 4.0F, 0.0F, -0.698132F, 0.0F));
        PartDefinition leaf_center = head.addOrReplaceChild("leaf_center", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.0F, -9.0F, 5.0F, 0.0F, 0.392699F, 0.0F));
        leaf_center.addOrReplaceChild("leaf_center_0", CubeListBuilder.create().texOffs(38, 94).addBox(-3.0F, -2.0F, 0.0F, 4.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(2.9134F, -8.0F, 1.3806F, 0.0F, -0.392699F, 0.0F));
        leaf_center.addOrReplaceChild("leaf_center_1", CubeListBuilder.create().texOffs(36, 88).addBox(-3.0F, -3.0F, 1.0F, 4.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(2.9134F, -8.0F, 1.3806F, 0.0F, -0.392699F, 0.0F));
        leaf_center.addOrReplaceChild("leaf_center_2", CubeListBuilder.create().texOffs(88, 71).addBox(-3.0F, -4.0F, 2.0F, 4.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(2.9134F, -8.0F, 1.3806F, 0.0F, -0.392699F, 0.0F));
        leaf_center.addOrReplaceChild("leaf_center_3", CubeListBuilder.create().texOffs(0, 89).addBox(-3.0F, -5.0F, 4.0F, 4.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(2.9134F, -8.0F, 1.3806F, 0.0F, -0.392699F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
