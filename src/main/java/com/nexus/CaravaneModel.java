package com.nexus;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Le chariot : châssis, parois, bâche bombée, timon, lanterne, 4 roues qui TOURNENT en roulant,
 *  et des sacs de marchandises qui apparaissent selon le chargement (0/1/2). */
public class CaravaneModel extends HierarchicalModel<CaravaneEntity> {
    private final ModelPart root, bache, faitiere, fanion, drapeau;
    private final ModelPart roueAvG, roueAvD, roueArG, roueArD;
    private final ModelPart sacs1, sacs2;

    public CaravaneModel(ModelPart root) {
        this.root = root;
        this.bache = root.getChild("bache");
        this.faitiere = root.getChild("faitiere");
        this.fanion = root.getChild("fanion");
        this.drapeau = fanion.getChild("drapeau");
        this.roueAvG = root.getChild("roueAvG");
        this.roueAvD = root.getChild("roueAvD");
        this.roueArG = root.getChild("roueArG");
        this.roueArD = root.getChild("roueArD");
        this.sacs1 = root.getChild("sacs1");
        this.sacs2 = root.getChild("sacs2");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();

        part.addOrReplaceChild("chassis",
                CubeListBuilder.create().texOffs(0, 0).addBox(-9f, -2f, -14f, 18f, 3f, 28f),
                PartPose.offset(0f, 13f, 0f));
        part.addOrReplaceChild("paroiG",
                CubeListBuilder.create().texOffs(0, 32).addBox(-1f, -8f, -14f, 2f, 8f, 28f),
                PartPose.offset(8f, 11f, 0f));
        part.addOrReplaceChild("paroiD",
                CubeListBuilder.create().texOffs(60, 32).addBox(-1f, -8f, -14f, 2f, 8f, 28f),
                PartPose.offset(-8f, 11f, 0f));
        part.addOrReplaceChild("paroiAv",
                CubeListBuilder.create().texOffs(64, 0).addBox(-7f, -8f, -1f, 14f, 8f, 2f),
                PartPose.offset(0f, 11f, -13f));
        part.addOrReplaceChild("paroiAr",
                CubeListBuilder.create().texOffs(64, 12).addBox(-7f, -6f, -1f, 14f, 6f, 2f),
                PartPose.offset(0f, 11f, 13f));
        part.addOrReplaceChild("bache",
                CubeListBuilder.create().texOffs(0, 70).addBox(-8.5f, -8f, -8f, 17f, 8f, 20f),
                PartPose.offset(0f, 3f, 3f));
        part.addOrReplaceChild("faitiere",
                CubeListBuilder.create().texOffs(78, 88).addBox(-6f, -2.5f, -7f, 12f, 3f, 18f),
                PartPose.offset(0f, -4.6f, 3f));
        part.addOrReplaceChild("siege",
                CubeListBuilder.create().texOffs(78, 71).addBox(-5f, -2f, -3f, 10f, 3f, 6f),
                PartPose.offset(0f, 9f, -11f));
        part.addOrReplaceChild("dossier",
                CubeListBuilder.create().texOffs(78, 80).addBox(-5f, -5f, 0f, 10f, 5f, 2f),
                PartPose.offset(0f, 7f, -9f));
        part.addOrReplaceChild("timon",
                CubeListBuilder.create().texOffs(96, 20).addBox(-1f, -1f, -10f, 2f, 2f, 10f),
                PartPose.offsetAndRotation(0f, 15f, -14f, 0.15f, 0f, 0f));
        part.addOrReplaceChild("lanterne",
                CubeListBuilder.create().texOffs(120, 20).addBox(-1.5f, 0f, -1.5f, 3f, 4f, 3f),
                PartPose.offset(7f, 1f, -13.5f));
        PartDefinition fanion = part.addOrReplaceChild("fanion",
                CubeListBuilder.create().texOffs(110, 71).addBox(-0.5f, -8f, -0.5f, 1f, 8f, 1f),
                PartPose.offset(-7f, 3f, 13f));
        fanion.addOrReplaceChild("drapeau",
                CubeListBuilder.create().texOffs(114, 71).addBox(0f, -8f, 0.5f, 0.5f, 4f, 6f), PartPose.ZERO);
        part.addOrReplaceChild("roueAvG", CubeListBuilder.create().texOffs(56, 102).addBox(-1f, -5f, -5f, 2f, 10f, 10f), PartPose.offset(10f, 19f, -8f));
        part.addOrReplaceChild("roueAvD", CubeListBuilder.create().texOffs(80, 102).addBox(-1f, -5f, -5f, 2f, 10f, 10f), PartPose.offset(-10f, 19f, -8f));
        part.addOrReplaceChild("roueArG", CubeListBuilder.create().texOffs(0, 102).addBox(-1f, -6f, -6f, 2f, 12f, 12f), PartPose.offset(10f, 18f, 8f));
        part.addOrReplaceChild("roueArD", CubeListBuilder.create().texOffs(28, 102).addBox(-1f, -6f, -6f, 2f, 12f, 12f), PartPose.offset(-10f, 18f, 8f));
        part.addOrReplaceChild("sacs1",
                CubeListBuilder.create().texOffs(104, 102).addBox(-6f, -4f, -7f, 6f, 4f, 6f)
                        .texOffs(104, 112).addBox(1f, -4f, -6f, 5f, 4f, 5f),
                PartPose.offset(0f, 11f, 0f));
        part.addOrReplaceChild("sacs2",
                CubeListBuilder.create().texOffs(0, 116).addBox(-5f, -8f, -7f, 5f, 4f, 5f)
                        .texOffs(26, 116).addBox(0f, -7f, -5f, 6f, 3f, 6f),
                PartPose.offset(0f, 11f, 0f));

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(CaravaneEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        float spin = limbSwing * 0.7f;
        roueAvG.xRot = spin; roueAvD.xRot = spin;
        roueArG.xRot = spin * 0.85f; roueArD.xRot = spin * 0.85f;
        boolean roule = e.roule();
        bache.y = 3f + (roule ? Mth.sin(age * 0.6f) * 0.25f : 0f);
        faitiere.y = -4.6f + (roule ? Mth.sin(age * 0.6f + 0.4f) * 0.2f : 0f);
        root.zRot = roule ? Mth.sin(age * 0.35f) * 0.015f : 0f;
        drapeau.yRot = Mth.sin(age * (roule ? 0.5f : 0.12f)) * (roule ? 0.5f : 0.2f);
        int charge = e.getCharge();
        sacs1.visible = charge >= 1;
        sacs2.visible = charge >= 2;
    }

    @Override public ModelPart root() { return root; }
}
