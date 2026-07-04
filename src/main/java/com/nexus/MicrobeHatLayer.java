package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Couche des chapeaux : rend l'accessoire équipé, qui suit le rebond du corps. */
public class MicrobeHatLayer extends RenderLayer<Microbe, MicrobeModel> {
    private static final ResourceLocation TEX = new ResourceLocation(NexusMod.MODID, "textures/entity/chapeaux.png");
    private final ChapeauxModel model;

    public MicrobeHatLayer(RenderLayerParent<Microbe, MicrobeModel> parent, ChapeauxModel model) {
        super(parent);
        this.model = model;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, Microbe e, float limbSwing, float limbSwingAmount, float partialTick, float age, float yRot, float xRot) {
        int hat = e.getHat();
        if (hat <= 0) return;
        model.setup(hat);
        pose.pushPose();
        pose.translate(0, (this.getParentModel().bodyY() - 24f) / 16f, 0);
        var vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEX));
        model.renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
        pose.popPose();
    }
}
