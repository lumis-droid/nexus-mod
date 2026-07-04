package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Modèle d'un Microp. Classique : corps + dôme + 2 antennes + 2 pieds.
 *  Otarie (chibi) : le dôme/antennes disparaissent ; le corps devient la tête-corps
 *  (les yeux sont sur sa face avant), avec museau, oreilles, gros ventre clair, nageoires et queue. */
public class MicrobeModel extends HierarchicalModel<Microbe> {
    private final ModelPart root, body, dome, antL, antR, armL, armR;
    private final ModelPart belly, snout, earL, earR, tail, fluke, moustL, moustR, flipperL, flipperR;
    private final ModelPart lanterne, plaque, crete, corneL, corneR;

    public MicrobeModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.dome = body.getChild("dome");
        this.antL = body.getChild("antL");
        this.antR = body.getChild("antR");
        this.armL = body.getChild("armL");
        this.armR = body.getChild("armR");
        this.belly = body.getChild("belly");
        this.snout = body.getChild("snout");
        this.earL = body.getChild("earL");
        this.earR = body.getChild("earR");
        this.tail = body.getChild("tail");
        this.fluke = this.tail.getChild("fluke");
        this.moustL = body.getChild("moustL");
        this.moustR = body.getChild("moustR");
        this.flipperL = body.getChild("flipperL");
        this.flipperR = body.getChild("flipperR");
        this.lanterne = body.getChild("lanterne");
        this.plaque = body.getChild("plaque");
        this.crete = body.getChild("crete");
        this.corneL = body.getChild("corneL");
        this.corneR = body.getChild("corneR");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();
        PartDefinition body = part.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -4.0f, -2.5f, 5f, 4f, 5f), PartPose.offset(0f, 24f, 0f));
        body.addOrReplaceChild("dome",
                CubeListBuilder.create().texOffs(0, 10).addBox(-2.0f, -6.0f, -2.0f, 4f, 2f, 4f), PartPose.ZERO);
        body.addOrReplaceChild("antL",
                CubeListBuilder.create().texOffs(20, 0).addBox(-0.5f, -3.0f, -0.5f, 1f, 3f, 1f), PartPose.offsetAndRotation(-1.3f, -6.0f, 0f, 0f, 0f, 0.35f));
        body.addOrReplaceChild("antR",
                CubeListBuilder.create().texOffs(24, 0).addBox(-0.5f, -3.0f, -0.5f, 1f, 3f, 1f), PartPose.offsetAndRotation(1.3f, -6.0f, 0f, 0f, 0f, -0.35f));
        body.addOrReplaceChild("armL",
                CubeListBuilder.create().texOffs(28, 4).addBox(-0.5f, 0f, -0.5f, 1f, 2f, 1f), PartPose.offsetAndRotation(-2.7f, -3.2f, 0f, 0f, 0f, 0.25f));
        body.addOrReplaceChild("armR",
                CubeListBuilder.create().texOffs(28, 4).addBox(-0.5f, 0f, -0.5f, 1f, 2f, 1f), PartPose.offsetAndRotation(2.7f, -3.2f, 0f, 0f, 0f, -0.25f));
        body.addOrReplaceChild("footL",
                CubeListBuilder.create().texOffs(0, 17).addBox(-2.0f, 0.0f, -1.0f, 1f, 1f, 2f), PartPose.ZERO);
        body.addOrReplaceChild("footR",
                CubeListBuilder.create().texOffs(8, 17).addBox(1.0f, 0.0f, -1.0f, 1f, 1f, 2f), PartPose.ZERO);

        body.addOrReplaceChild("belly",
                CubeListBuilder.create().texOffs(16, 20).addBox(-2.4f, -1.6f, -3.15f, 4.8f, 2.6f, 1.1f), PartPose.ZERO);
        body.addOrReplaceChild("snout",
                CubeListBuilder.create().texOffs(16, 14).addBox(-0.7f, -2.4f, -3.35f, 1.4f, 1.1f, 1.0f), PartPose.ZERO);
        body.addOrReplaceChild("earL",
                CubeListBuilder.create().texOffs(16, 10).addBox(-0.6f, -1.3f, -0.6f, 1.2f, 1.4f, 1.0f), PartPose.offsetAndRotation(-1.5f, -4.0f, -1.3f, 0f, 0f, 0.3f));
        body.addOrReplaceChild("earR",
                CubeListBuilder.create().texOffs(24, 10).addBox(-0.6f, -1.3f, -0.6f, 1.2f, 1.4f, 1.0f), PartPose.offsetAndRotation(1.5f, -4.0f, -1.3f, 0f, 0f, -0.3f));
        PartDefinition tail = body.addOrReplaceChild("tail",
                CubeListBuilder.create().texOffs(0, 20).addBox(-1.4f, -0.4f, 0f, 2.8f, 1.0f, 2.0f), PartPose.offsetAndRotation(0f, -1.0f, 2.4f, -0.35f, 0f, 0f));
        tail.addOrReplaceChild("fluke",
                CubeListBuilder.create().texOffs(0, 26).addBox(-2.4f, -0.25f, 0f, 4.8f, 0.6f, 1.8f), PartPose.offsetAndRotation(0f, 0.1f, 1.9f, -0.35f, 0f, 0f));
        body.addOrReplaceChild("moustL",
                CubeListBuilder.create().texOffs(26, 14).addBox(-1.4f, -0.1f, -0.1f, 1.4f, 0.2f, 0.2f), PartPose.offsetAndRotation(-0.7f, -2.0f, -3.2f, 0f, 0.25f, 0.12f));
        body.addOrReplaceChild("moustR",
                CubeListBuilder.create().texOffs(26, 14).addBox(0f, -0.1f, -0.1f, 1.4f, 0.2f, 0.2f), PartPose.offsetAndRotation(0.7f, -2.0f, -3.2f, 0f, -0.25f, -0.12f));
        body.addOrReplaceChild("flipperL",
                CubeListBuilder.create().texOffs(0, 20).addBox(-0.4f, -0.25f, -1.0f, 0.9f, 0.7f, 2.6f), PartPose.offsetAndRotation(-2.5f, -1.4f, -0.8f, 0f, 0.35f, 0.25f));
        body.addOrReplaceChild("flipperR",
                CubeListBuilder.create().texOffs(0, 20).addBox(-0.5f, -0.25f, -1.0f, 0.9f, 0.7f, 2.6f), PartPose.offsetAndRotation(2.5f, -1.4f, -0.8f, 0f, -0.35f, -0.25f));

        body.addOrReplaceChild("lanterne",
                CubeListBuilder.create().texOffs(16, 16).addBox(-0.8f, -0.8f, 0f, 1.6f, 1.6f, 1.6f), PartPose.offsetAndRotation(0f, -1.6f, 2.3f, 0.25f, 0f, 0f));

        body.addOrReplaceChild("plaque",
                CubeListBuilder.create().texOffs(16, 24).addBox(-1.8f, -1.6f, 0f, 3.6f, 3.2f, 0.9f), PartPose.offsetAndRotation(0f, -2.2f, 2.3f, 0.12f, 0f, 0f));
        body.addOrReplaceChild("crete",
                CubeListBuilder.create().texOffs(23, 16).addBox(-0.5f, -0.8f, -1.6f, 1.0f, 0.8f, 3.2f), PartPose.offset(0f, -4.0f, 0.8f));
        body.addOrReplaceChild("corneL",
                CubeListBuilder.create().texOffs(28, 0).addBox(-0.4f, -1.4f, -0.4f, 0.8f, 1.4f, 0.8f), PartPose.offsetAndRotation(-1.4f, -4.0f, -1.0f, -0.15f, 0f, -0.3f));
        body.addOrReplaceChild("corneR",
                CubeListBuilder.create().texOffs(28, 0).addBox(-0.4f, -1.4f, -0.4f, 0.8f, 1.4f, 0.8f), PartPose.offsetAndRotation(1.4f, -4.0f, -1.0f, -0.15f, 0f, 0.3f));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void setupAnim(Microbe e, float limbSwing, float limbSwingAmount, float age, float yRot, float xRot) {
        this.body.y = 24.0f + Mth.cos(age * 0.35f) * 0.7f;
        float wig = Mth.cos(age * 0.4f) * 0.18f;
        this.antL.zRot = 0.35f + wig;
        this.antR.zRot = -0.35f - wig;

        boolean ventre = e.hasVentre();
        boolean queue = e.hasQueue();
        this.dome.visible = !ventre; this.antL.visible = !ventre; this.antR.visible = !ventre;
        this.armL.visible = !ventre; this.armR.visible = !ventre;
        this.belly.visible = ventre; this.snout.visible = ventre;
        this.earL.visible = ventre; this.earR.visible = ventre;
        this.moustL.visible = ventre; this.moustR.visible = ventre;
        this.tail.visible = queue; this.flipperL.visible = queue; this.flipperR.visible = queue;
        this.lanterne.visible = e.hasLanterne() && !queue;
        boolean carapace = e.hasCarapace();
        this.plaque.visible = carapace && !queue && !e.hasLanterne();
        this.crete.visible = carapace && !ventre;
        this.corneL.visible = e.hasRoc(); this.corneR.visible = e.hasRoc();
        float swing = Mth.cos(limbSwing * 0.8f) * limbSwingAmount * 0.9f;
        this.armL.xRot = swing; this.armR.xRot = -swing;
        if (queue) {
            this.tail.xRot = -0.35f + Mth.cos(age * 0.3f) * 0.15f;
            this.fluke.xRot = -0.35f + Mth.cos(age * 0.3f + 0.8f) * 0.2f;
            this.flipperL.zRot = 0.25f + Mth.cos(age * 0.35f) * 0.12f;
            this.flipperR.zRot = -0.25f - Mth.cos(age * 0.35f) * 0.12f;
        }
        if (ventre) {
            this.earL.zRot = 0.3f + wig * 0.4f;
            this.earR.zRot = -0.3f - wig * 0.4f;
            this.moustL.zRot = 0.12f + wig * 0.3f;
            this.moustR.zRot = -0.12f - wig * 0.3f;
        }
        this.body.xRot = e.isEating() ? 0.45f + Mth.cos(age * 1.6f) * 0.22f : 0f;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        this.root.render(pose, vc, light, overlay, r, g, b, a);
    }

    /** Hauteur actuelle du corps (pour que les chapeaux suivent le rebond). */
    public float bodyY() { return body.y; }

    @Override public ModelPart root() { return root; }
}
