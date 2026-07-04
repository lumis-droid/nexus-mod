package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Couche brillante (glint enchanté) pour les Microps shiny. */
public class MicrobeGlintLayer extends RenderLayer<Microbe, MicrobeModel> {
    public MicrobeGlintLayer(RenderLayerParent<Microbe, MicrobeModel> parent) { super(parent); }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, Microbe e, float limbSwing, float limbSwingAmount, float partialTick, float age, float yRot, float xRot) {
        if (!e.isShiny()) return;
        var vc = buffer.getBuffer(RenderType.entityGlintDirect());
        this.getParentModel().renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
    }
}
