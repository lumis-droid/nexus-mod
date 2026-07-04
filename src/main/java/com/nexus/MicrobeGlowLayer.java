package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Traits lumineux de la Luciole : couches ÉMISSIVES (pleine luminosité) — le Microp brille vraiment dans le noir.
 *  Lueur = points lumineux sur le corps ; Lanterne = abdomen incandescent. */
public class MicrobeGlowLayer extends RenderLayer<Microbe, MicrobeModel> {
    private static final ResourceLocation TEX = new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_glow.png");
    private static final ResourceLocation TEX_LANTERNE = new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_glow_lanterne.png");

    public MicrobeGlowLayer(RenderLayerParent<Microbe, MicrobeModel> parent) { super(parent); }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, Microbe e, float limbSwing, float limbSwingAmount, float partialTick, float age, float yRot, float xRot) {
        if (e.hasLueur()) {
            var vc = buffer.getBuffer(RenderType.eyes(TEX));
            this.getParentModel().renderToBuffer(pose, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
        }
        if (e.hasLanterne()) {
            var vc = buffer.getBuffer(RenderType.eyes(TEX_LANTERNE));
            this.getParentModel().renderToBuffer(pose, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
        }
    }
}
