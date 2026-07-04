package com.nexus;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/** Les 5 chapeaux des Microps : couronne, nœud papillon, béret marin, lunettes rondes, haut-de-forme. */
public class ChapeauxModel extends Model {
    public static final int COURONNE = 1, NOEUD = 2, BERET = 3, LUNETTES = 4, HAUT_DE_FORME = 5;
    private final ModelPart root, couronne, noeud, beret, lunettes, haut;

    public ChapeauxModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.couronne = root.getChild("couronne");
        this.noeud = root.getChild("noeud");
        this.beret = root.getChild("beret");
        this.lunettes = root.getChild("lunettes");
        this.haut = root.getChild("haut");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();
        PartDefinition cour = part.addOrReplaceChild("couronne",
                CubeListBuilder.create().texOffs(0, 0).addBox(-1.6f, -1.0f, -1.6f, 3.2f, 1.0f, 3.2f), PartPose.offset(0f, 17.8f, 0f));
        cour.addOrReplaceChild("p1", CubeListBuilder.create().texOffs(0, 5).addBox(-0.4f, -1.0f, -0.4f, 0.8f, 1.0f, 0.8f), PartPose.offset(-1.1f, -1.0f, -1.1f));
        cour.addOrReplaceChild("p2", CubeListBuilder.create().texOffs(0, 5).addBox(-0.4f, -1.0f, -0.4f, 0.8f, 1.0f, 0.8f), PartPose.offset(1.1f, -1.0f, -1.1f));
        cour.addOrReplaceChild("p3", CubeListBuilder.create().texOffs(0, 5).addBox(-0.4f, -1.0f, -0.4f, 0.8f, 1.0f, 0.8f), PartPose.offset(-1.1f, -1.0f, 1.1f));
        cour.addOrReplaceChild("p4", CubeListBuilder.create().texOffs(0, 5).addBox(-0.4f, -1.0f, -0.4f, 0.8f, 1.0f, 0.8f), PartPose.offset(1.1f, -1.0f, 1.1f));
        PartDefinition nd = part.addOrReplaceChild("noeud",
                CubeListBuilder.create().texOffs(8, 0).addBox(-0.5f, -0.5f, -0.3f, 1.0f, 1.0f, 0.6f), PartPose.offset(0f, 22.8f, -2.7f));
        nd.addOrReplaceChild("aileL", CubeListBuilder.create().texOffs(12, 0).addBox(-1.6f, -0.9f, -0.25f, 1.6f, 1.8f, 0.5f), PartPose.offsetAndRotation(-0.4f, 0f, 0f, 0f, 0f, 0.2f));
        nd.addOrReplaceChild("aileR", CubeListBuilder.create().texOffs(12, 0).addBox(0f, -0.9f, -0.25f, 1.6f, 1.8f, 0.5f), PartPose.offsetAndRotation(0.4f, 0f, 0f, 0f, 0f, -0.2f));
        PartDefinition ber = part.addOrReplaceChild("beret",
                CubeListBuilder.create().texOffs(0, 8).addBox(-2.2f, -0.7f, -2.2f, 4.4f, 0.8f, 4.4f), PartPose.offsetAndRotation(0.4f, 18.0f, 0f, 0f, 0f, -0.12f));
        ber.addOrReplaceChild("toupet", CubeListBuilder.create().texOffs(0, 10).addBox(-0.3f, -0.7f, -0.3f, 0.6f, 0.7f, 0.6f), PartPose.offset(0f, -0.7f, 0f));
        PartDefinition lun = part.addOrReplaceChild("lunettes",
                CubeListBuilder.create().texOffs(17, 8).addBox(-1.9f, -0.2f, -0.2f, 3.8f, 0.4f, 0.4f), PartPose.offset(0f, 21.3f, -2.65f));
        lun.addOrReplaceChild("verreL", CubeListBuilder.create().texOffs(17, 10).addBox(-0.8f, -0.8f, -0.2f, 1.6f, 1.6f, 0.4f), PartPose.offset(-1.1f, 0.4f, -0.05f));
        lun.addOrReplaceChild("verreR", CubeListBuilder.create().texOffs(17, 10).addBox(-0.8f, -0.8f, -0.2f, 1.6f, 1.6f, 0.4f), PartPose.offset(1.1f, 0.4f, -0.05f));
        PartDefinition hf = part.addOrReplaceChild("haut",
                CubeListBuilder.create().texOffs(0, 14).addBox(-2.4f, -0.5f, -2.4f, 4.8f, 0.5f, 4.8f), PartPose.offset(0f, 18.0f, 0f));
        hf.addOrReplaceChild("tube", CubeListBuilder.create().texOffs(0, 20).addBox(-1.5f, -3.2f, -1.5f, 3.0f, 3.2f, 3.0f), PartPose.offset(0f, -0.5f, 0f));
        return LayerDefinition.create(mesh, 32, 32);
    }

    /** Montre uniquement le chapeau demandé (0 = aucun). */
    public void setup(int hat) {
        couronne.visible = hat == COURONNE;
        noeud.visible = hat == NOEUD;
        beret.visible = hat == BERET;
        lunettes.visible = hat == LUNETTES;
        haut.visible = hat == HAUT_DE_FORME;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, vc, light, overlay, r, g, b, a);
    }
}
