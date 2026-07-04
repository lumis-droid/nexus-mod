package com.nexus;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Kaelen : humanoïde fin en blouse de laboratoire, lunettes rondes, carnet ouvert sur la main.
 *  Il respire, feuillette nerveusement son carnet et est parcouru de frissons (il est malade). */
public class AssistantModel<T extends net.minecraft.world.entity.Mob> extends HierarchicalModel<T> {
    private final ModelPart root, head, body, armL, armR, legL, legR, carnet;

    public AssistantModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.armL = root.getChild("armL");
        this.armR = root.getChild("armR");
        this.legL = root.getChild("legL");
        this.legR = root.getChild("legR");
        this.carnet = armR.getChild("carnet");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();

        PartDefinition head = part.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -8f, -4f, 8f, 8f, 8f),
                PartPose.offset(0f, 0f, 0f));
        head.addOrReplaceChild("lunettes",
                CubeListBuilder.create().texOffs(0, 58).addBox(-4.5f, -6f, -4.6f, 9f, 2f, 1f), PartPose.ZERO);

        PartDefinition body = part.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(32, 0).addBox(-4f, 0f, -2f, 8f, 12f, 4f),
                PartPose.offset(0f, 0f, 0f));
        body.addOrReplaceChild("blouse",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.5f, 9f, -2.5f, 9f, 6f, 5f), PartPose.ZERO);

        part.addOrReplaceChild("armL",
                CubeListBuilder.create().texOffs(32, 16).addBox(-1f, -1f, -1.5f, 3f, 12f, 3f),
                PartPose.offset(4.5f, 2f, 0f));
        PartDefinition armR = part.addOrReplaceChild("armR",
                CubeListBuilder.create().texOffs(44, 16).addBox(-2f, -1f, -1.5f, 3f, 12f, 3f),
                PartPose.offsetAndRotation(-4.5f, 2f, 0f, -1.15f, 0f, 0f));
        armR.addOrReplaceChild("carnet",
                CubeListBuilder.create().texOffs(40, 50).addBox(-3f, 9.5f, -3f, 6f, 1f, 5f), PartPose.ZERO);

        part.addOrReplaceChild("legL",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2f, 0f, -2f, 4f, 12f, 4f),
                PartPose.offset(2f, 12f, 0f));
        part.addOrReplaceChild("legR",
                CubeListBuilder.create().texOffs(16, 32).addBox(-2f, 0f, -2f, 4f, 12f, 4f),
                PartPose.offset(-2f, 12f, 0f));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(T e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * ((float) Math.PI / 180f);
        head.xRot = headPitch * ((float) Math.PI / 180f);

        float souffle = Mth.sin(age * 0.09f) * 0.3f;
        body.y = souffle * 0.5f;
        float frisson = Mth.sin(age * 0.021f);
        float tremble = frisson > 0.97f ? Mth.sin(age * 2.2f) * 0.05f : 0f;
        head.zRot = tremble;
        body.zRot = tremble * 0.5f;

        float walk = limbSwing * 0.6f;
        legL.xRot = Mth.cos(walk) * 0.9f * limbSwingAmount;
        legR.xRot = Mth.cos(walk + (float) Math.PI) * 0.9f * limbSwingAmount;
        armL.xRot = Mth.cos(walk + (float) Math.PI) * 0.7f * limbSwingAmount + Mth.sin(age * 0.07f) * 0.04f;
        armL.zRot = -0.05f;

        armR.xRot = -1.15f + Mth.sin(age * 0.13f) * 0.06f;
        carnet.zRot = Mth.sin(age * 0.13f) * 0.03f;
    }

    @Override public ModelPart root() { return root; }
}
