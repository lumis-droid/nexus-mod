package com.nexus;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Orin, le Négociant : marchand corpulent au gros nez, béret, tablier de cuir, bourse à la
 *  ceinture, et une BALANCE à main qu'il lève pour peser. Ventre qui respire, balance qui oscille. */
public class NegociantModel extends HierarchicalModel<NegociantVillager> {
    private final ModelPart root, head, body, armL, armR, legL, legR, balance;

    public NegociantModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.armL = root.getChild("armL");
        this.armR = root.getChild("armR");
        this.legL = root.getChild("legL");
        this.legR = root.getChild("legR");
        this.balance = armR.getChild("balance");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();

        PartDefinition head = part.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -8f, -4f, 8f, 8f, 8f),
                PartPose.offset(0f, 3f, 0f));
        head.addOrReplaceChild("nez",
                CubeListBuilder.create().texOffs(34, 0).addBox(-1f, -4f, -5f, 2f, 3f, 1f), PartPose.ZERO);
        PartDefinition beret = head.addOrReplaceChild("beret",
                CubeListBuilder.create().texOffs(0, 48).addBox(-4.5f, -9.6f, -4.5f, 9f, 2f, 9f),
                PartPose.rotation(0f, 0f, 0.08f));
        beret.addOrReplaceChild("brim",
                CubeListBuilder.create().texOffs(0, 64).addBox(-5.5f, -8.1f, -5.5f, 11f, 1f, 11f), PartPose.ZERO);
        beret.addOrReplaceChild("plume",
                CubeListBuilder.create().texOffs(46, 64).addBox(-0.5f, -5f, -0.5f, 1f, 5f, 2f),
                PartPose.offsetAndRotation(3.6f, -9f, 2f, 0.2f, 0f, -0.35f));

        PartDefinition body = part.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-5f, 0f, -3f, 10f, 11f, 6f),
                PartPose.offset(0f, 3f, 0f));
        body.addOrReplaceChild("tablier",
                CubeListBuilder.create().texOffs(32, 32).addBox(-4f, 4f, -3.7f, 8f, 8f, 1f), PartPose.ZERO);
        body.addOrReplaceChild("bourse",
                CubeListBuilder.create().texOffs(52, 16).addBox(2f, 8f, -4.4f, 3f, 3f, 2f), PartPose.ZERO);
        body.addOrReplaceChild("ceinture",
                CubeListBuilder.create().texOffs(0, 78).addBox(-5.2f, 8.5f, -3.2f, 10.4f, 2f, 6.4f), PartPose.ZERO);
        body.addOrReplaceChild("sacoche",
                CubeListBuilder.create().texOffs(36, 78).addBox(4.9f, 5.5f, -1.5f, 1.6f, 4f, 4f), PartPose.ZERO);

        PartDefinition armL = part.addOrReplaceChild("armL",
                CubeListBuilder.create().texOffs(32, 16).addBox(-1f, -1f, -1.5f, 3f, 11f, 3f),
                PartPose.offsetAndRotation(6f, 4.5f, 0f, -1.0f, 0f, 0f));
        armL.addOrReplaceChild("sac",
                CubeListBuilder.create().texOffs(0, 90).addBox(-1.5f, 8.5f, -4.5f, 4f, 4f, 4f), PartPose.ZERO);
        PartDefinition armR = part.addOrReplaceChild("armR",
                CubeListBuilder.create().texOffs(46, 16).addBox(-2f, -1f, -1.5f, 3f, 11f, 3f),
                PartPose.offsetAndRotation(-6f, 4.5f, 0f, -0.9f, 0f, 0f));
        armR.addOrReplaceChild("balance",
                CubeListBuilder.create().texOffs(56, 32).addBox(-0.5f, 9f, -5.5f, 1f, 5f, 1f)
                        .texOffs(52, 40).addBox(-2f, 14f, -7f, 4f, 1f, 4f),
                PartPose.ZERO);

        part.addOrReplaceChild("legL",
                CubeListBuilder.create().texOffs(0, 34).addBox(-2f, 0f, -2f, 4f, 10f, 4f),
                PartPose.offset(2.2f, 14f, 0f));
        part.addOrReplaceChild("legR",
                CubeListBuilder.create().texOffs(16, 34).addBox(-2f, 0f, -2f, 4f, 10f, 4f),
                PartPose.offset(-2.2f, 14f, 0f));

        return LayerDefinition.create(mesh, 64, 128);
    }

    @Override
    public void setupAnim(NegociantVillager e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * ((float) Math.PI / 180f);
        head.xRot = headPitch * ((float) Math.PI / 180f);

        float souffle = 1f + Mth.sin(age * 0.1f) * 0.015f;
        body.xScale = souffle; body.zScale = souffle;

        float walk = limbSwing * 0.6f;
        legL.xRot = Mth.cos(walk) * 0.8f * limbSwingAmount;
        legR.xRot = Mth.cos(walk + (float) Math.PI) * 0.8f * limbSwingAmount;
        armL.xRot = -1.0f + Mth.sin(age * 0.07f) * 0.05f;
        armL.zRot = -0.08f;

        float pesee = Mth.sin(age * 0.03f);
        armR.xRot = -0.9f + (pesee > 0.85f ? Mth.sin(age * 0.25f) * 0.12f : 0f);
        balance.zRot = Mth.sin(age * 0.11f) * 0.08f;
        balance.xRot = Mth.cos(age * 0.09f) * 0.05f;
    }

    @Override public ModelPart root() { return root; }
}
