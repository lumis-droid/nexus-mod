package com.nexus;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** L'Écho de Kaelen : colosse voûté (~3,5 blocs avec l'échelle du renderer).
 *  Torse massif, bras de gorille qui traînent, cornes glitch asymétriques, cœur saillant
 *  sur la poitrine, et 3 fragments d'obsidienne en orbite. Animations procédurales :
 *  respiration, marche pesante, coup de bras, orbite des fragments, tremblement d'enrage. */
public class KaelenBossModel extends HierarchicalModel<KaelenBoss> {
    private final ModelPart root, body, head, armL, armR, legL, legR, jaw;
    private final ModelPart frag0, frag1, frag2;

    public KaelenBossModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.armL = body.getChild("armL");
        this.armR = body.getChild("armR");
        this.legL = root.getChild("legL");
        this.legR = root.getChild("legR");
        this.jaw = head.getChild("jaw");
        this.frag0 = root.getChild("frag0");
        this.frag1 = root.getChild("frag1");
        this.frag2 = root.getChild("frag2");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();

        PartDefinition body = part.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-10f, -22f, -6f, 20f, 22f, 12f),
                PartPose.offset(0f, 12f, 0f));
        body.addOrReplaceChild("core",
                CubeListBuilder.create().texOffs(104, 0).addBox(-3f, -16f, -7.5f, 6f, 6f, 2f), PartPose.ZERO);
        body.addOrReplaceChild("spike0",
                CubeListBuilder.create().texOffs(104, 50).addBox(-1f, -4f, -1f, 2f, 6f, 2f),
                PartPose.offsetAndRotation(0f, -20f, 5.5f, 0.45f, 0f, 0f));
        body.addOrReplaceChild("spike1",
                CubeListBuilder.create().texOffs(112, 50).addBox(-1f, -3f, -1f, 2f, 5f, 2f),
                PartPose.offsetAndRotation(-4f, -16f, 5.5f, 0.5f, 0f, -0.2f));
        body.addOrReplaceChild("spike2",
                CubeListBuilder.create().texOffs(104, 60).addBox(-1f, -3f, -1f, 2f, 5f, 2f),
                PartPose.offsetAndRotation(4f, -16f, 5.5f, 0.5f, 0f, 0.2f));
        PartDefinition armL = body.addOrReplaceChild("armL",
                CubeListBuilder.create().texOffs(0, 40).addBox(-1f, -2f, -3.5f, 6f, 24f, 7f),
                PartPose.offset(10f, -19f, 0f));
        armL.addOrReplaceChild("shoulderL",
                CubeListBuilder.create().texOffs(0, 72).addBox(-1.5f, -3.5f, -4.5f, 8f, 6f, 9f), PartPose.ZERO);
        armL.addOrReplaceChild("fistL",
                CubeListBuilder.create().texOffs(0, 90).addBox(-1.5f, 21f, -4f, 7f, 6f, 8f), PartPose.ZERO);
        PartDefinition armR = body.addOrReplaceChild("armR",
                CubeListBuilder.create().texOffs(28, 40).addBox(-5f, -2f, -3.5f, 6f, 24f, 7f),
                PartPose.offset(-10f, -19f, 0f));
        armR.addOrReplaceChild("shoulderR",
                CubeListBuilder.create().texOffs(34, 72).addBox(-6.5f, -3.5f, -4.5f, 8f, 6f, 9f), PartPose.ZERO);
        armR.addOrReplaceChild("fistR",
                CubeListBuilder.create().texOffs(32, 90).addBox(-5.5f, 21f, -4f, 7f, 6f, 8f), PartPose.ZERO);

        PartDefinition head = part.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(64, 0).addBox(-5f, -10f, -4.5f, 10f, 10f, 9f),
                PartPose.offset(0f, -8f, -1f));
        head.addOrReplaceChild("corneL",
                CubeListBuilder.create().texOffs(104, 10).addBox(-1f, -5f, -1f, 2f, 5f, 2f),
                PartPose.offsetAndRotation(-3.5f, -9f, 0f, 0f, 0f, 0.3f));
        head.addOrReplaceChild("corneR",
                CubeListBuilder.create().texOffs(104, 18).addBox(-1f, -4f, -1f, 2f, 4f, 2f),
                PartPose.offsetAndRotation(3.8f, -8.5f, 1f, 0.15f, 0f, -0.45f));
        head.addOrReplaceChild("jaw",
                CubeListBuilder.create().texOffs(64, 20).addBox(-3f, 0f, -4.5f, 6f, 2f, 5f),
                PartPose.offset(0f, 0f, 0f));

        part.addOrReplaceChild("legL",
                CubeListBuilder.create().texOffs(56, 40).addBox(-2.5f, 0f, -3f, 5f, 12f, 6f),
                PartPose.offset(5f, 12f, 0f));
        part.addOrReplaceChild("legR",
                CubeListBuilder.create().texOffs(80, 40).addBox(-2.5f, 0f, -3f, 5f, 12f, 6f),
                PartPose.offset(-5f, 12f, 0f));

        part.addOrReplaceChild("frag0",
                CubeListBuilder.create().texOffs(104, 26).addBox(-1.5f, -1.5f, -1.5f, 3f, 3f, 3f), PartPose.offset(0f, -4f, 0f));
        part.addOrReplaceChild("frag1",
                CubeListBuilder.create().texOffs(104, 34).addBox(-1.5f, -1.5f, -1.5f, 3f, 3f, 3f), PartPose.offset(0f, -4f, 0f));
        part.addOrReplaceChild("frag2",
                CubeListBuilder.create().texOffs(104, 42).addBox(-1.5f, -1.5f, -1.5f, 3f, 3f, 3f), PartPose.offset(0f, -4f, 0f));

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(KaelenBoss e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        boolean enrage = e.isEnrage();

        head.yRot = netHeadYaw * ((float) Math.PI / 180f);
        head.xRot = headPitch * ((float) Math.PI / 180f) + 0.12f;

        float souffle = Mth.sin(age * (enrage ? 0.16f : 0.08f)) * 0.5f;
        body.y = 12f + souffle;
        head.y = -8f + souffle;
        body.xRot = 0.12f;

        float walk = limbSwing * 0.4f;
        legL.xRot = Mth.cos(walk) * 0.7f * limbSwingAmount;
        legR.xRot = Mth.cos(walk + (float) Math.PI) * 0.7f * limbSwingAmount;
        armL.xRot = 0.15f + Mth.cos(walk + (float) Math.PI) * 0.45f * limbSwingAmount;
        armR.xRot = 0.15f + Mth.cos(walk) * 0.45f * limbSwingAmount;
        armL.zRot = -0.08f;
        armR.zRot = 0.08f;

        float atk = Mth.sin(this.attackTime * (float) Math.PI);
        armR.xRot -= atk * 2.4f;
        armL.xRot -= atk * 1.3f;
        body.xRot += atk * 0.25f;

        float vitesse = enrage ? 0.24f : 0.08f;
        float rayon = enrage ? 17f : 14f;
        ModelPart[] frags = { frag0, frag1, frag2 };
        for (int i = 0; i < 3; i++) {
            float a = age * vitesse + i * ((float) Math.PI * 2f / 3f);
            frags[i].x = Mth.cos(a) * rayon;
            frags[i].z = Mth.sin(a) * rayon;
            frags[i].y = -4f + Mth.sin(age * 0.15f + i * 2.1f) * 4f;
            frags[i].yRot = a;
            frags[i].xRot = age * 0.1f + i;
        }

        jaw.xRot = enrage ? 0.45f + Mth.sin(age * 0.6f) * 0.15f : 0.12f + Mth.sin(age * 0.07f) * 0.05f;

        if (enrage) {
            head.zRot = Mth.sin(age * 1.3f) * 0.06f;
            body.zRot = Mth.sin(age * 1.1f) * 0.03f;
        } else {
            head.zRot = 0f;
            body.zRot = 0f;
        }
    }

    @Override public ModelPart root() { return root; }
}
