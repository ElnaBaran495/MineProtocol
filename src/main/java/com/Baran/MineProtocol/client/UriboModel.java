package com.Baran.MineProtocol.client;

import com.Baran.MineProtocol.entity.UriboEntity;
import com.Baran.MineProtocol.main.MineProtocol;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

// ウリボの形と動き。絵（32×32）の並びに合わせた、小さな4本足の体
public class UriboModel extends HierarchicalModel<UriboEntity> {

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(MineProtocol.MOD_ID, "uribo"), "main");

    private final ModelPart root, all, head, rightFront, leftFront, rightHind, leftHind;
    private float rest;

    public UriboModel(ModelPart root) {
        this.root = root;
        this.all = root.getChild("all");
        this.head = all.getChild("head");
        this.rightFront = all.getChild("right_front");
        this.leftFront = all.getChild("left_front");
        this.rightHind = all.getChild("right_hind");
        this.leftHind = all.getChild("left_hind");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(UriboEntity uribo, float limbSwing, float limbAmount, float partialTick) {
        rest = uribo.restAmount(partialTick);
    }

    @Override
    public void setupAnim(UriboEntity uribo, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float up = 1.0F - rest;
        head.yRot += Mth.clamp(headYaw, -45.0F, 45.0F) * Mth.DEG_TO_RAD * up;
        head.xRot += headPitch * Mth.DEG_TO_RAD * up;

        // 足が短いので、細かく動かす
        float step = limbSwing * 1.3F, swing = 1.2F * Math.min(limbAmount, 1.0F);
        rightFront.xRot += Mth.cos(step) * swing;
        leftHind.xRot += Mth.cos(step) * swing;
        leftFront.xRot -= Mth.cos(step) * swing;
        rightHind.xRot -= Mth.cos(step) * swing;

        // 攻撃：頭でつく
        if (attackTime > 0.0F) {
            float hit = Mth.sin(attackTime * Mth.PI);
            head.z -= hit * 2.0F;
            head.xRot += hit * 0.4F;
        }

        // 横たわる：体を横にたおして、ゆっくり息をする
        if (rest > 0.0F) {
            float t = rest * rest * (3.0F - 2.0F * rest);
            all.zRot += t * 1.45F;
            all.y -= t * 3.4F;
            all.x -= t * 4.0F;
            float breath = Mth.sin(age * 0.1F) * 0.06F * t;
            head.xRot += breath + 0.15F * t;
            rightFront.xRot += 0.4F * t + breath;
            leftFront.xRot += 0.2F * t - breath;
            rightHind.xRot -= 0.4F * t + breath;
            leftHind.xRot -= 0.2F * t - breath;
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition all = mesh.getRoot().addOrReplaceChild("all", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -8.0F, -4.0F, 7.0F, 6.0F, 9.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        all.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 15).addBox(-3.5F, -4.0F, -5.0F, 7.0F, 6.0F, 6.0F, new CubeDeformation(0.025F))
                .texOffs(6, 27).addBox(-1.5F, -1.0F, -6.0F, 3.0F, 2.0F, 1.0F), PartPose.offset(0.0F, -6.0F, -4.0F));
        leg(all, "right_front", 0, 0, -2.4F, -2.5F);
        leg(all, "left_front", 23, 0, 2.4F, -2.5F);
        leg(all, "right_hind", 0, 4, -2.4F, 3.5F);
        leg(all, "left_hind", 23, 4, 2.4F, 3.5F);
        return LayerDefinition.create(mesh, 32, 32);
    }

    private static void leg(PartDefinition all, String name, int u, int v, float x, float z) {
        all.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(x, -2.0F, z));
    }
}
