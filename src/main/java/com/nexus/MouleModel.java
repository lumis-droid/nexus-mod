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

/** Plaque de cuisson garnie : plateau d'étain à rebord + 6 boules de pâte bien en relief. */
public class MouleModel extends Model {
    private final ModelPart root;

    public MouleModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();
        PartDefinition base = part.addOrReplaceChild("base", CubeListBuilder.create(), PartPose.ZERO);
        base.addOrReplaceChild("plateau",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -1f, -3f, 8f, 1f, 6f), PartPose.ZERO);
        base.addOrReplaceChild("bordN",
                CubeListBuilder.create().texOffs(0, 12).addBox(-4f, -1.8f, -3f, 8f, 0.8f, 0.6f), PartPose.ZERO);
        base.addOrReplaceChild("bordS",
                CubeListBuilder.create().texOffs(0, 14).addBox(-4f, -1.8f, 2.4f, 8f, 0.8f, 0.6f), PartPose.ZERO);
        base.addOrReplaceChild("bordW",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4f, -1.8f, -2.4f, 0.6f, 0.8f, 4.8f), PartPose.ZERO);
        base.addOrReplaceChild("bordE",
                CubeListBuilder.create().texOffs(12, 16).addBox(3.4f, -1.8f, -2.4f, 0.6f, 0.8f, 4.8f), PartPose.ZERO);
        int i = 0;
        for (float bx : new float[] { -2.9f, -0.7f, 1.5f })
            for (float bz : new float[] { -2.1f, 0.5f }) {
                base.addOrReplaceChild("pate" + i,
                        CubeListBuilder.create().texOffs(i % 2 == 0 ? 0 : 9, 8).addBox(0f, -2.1f, 0f, 1.9f, 1.1f, 1.7f),
                        PartPose.offset(bx, 0f, bz));
                i++;
            }
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, vc, light, overlay, r, g, b, a);
    }
}
