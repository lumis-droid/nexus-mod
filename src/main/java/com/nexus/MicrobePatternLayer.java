package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Couche de motif (taches / rayures / marbré) peinte par-dessus le corps, teintée par la couleur d'accent. */
public class MicrobePatternLayer extends RenderLayer<Microbe, MicrobeModel> {
    private static final ResourceLocation[] PAT = {
            null,
            new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_pattern_1.png"),
            new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_pattern_2.png"),
            new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_pattern_3.png"),
    };

    public MicrobePatternLayer(RenderLayerParent<Microbe, MicrobeModel> parent) { super(parent); }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, Microbe e, float limbSwing, float limbSwingAmount, float partialTick, float age, float yRot, float xRot) {
        int p = e.getPattern();
        if (p <= 0 || p >= PAT.length || PAT[p] == null) return;
        int rgb = Genome.RGB[Math.max(0, Math.min(Genome.RGB.length - 1, e.getAccent()))];
        float r = ((rgb >> 16) & 0xFF) / 255f, g = ((rgb >> 8) & 0xFF) / 255f, b = (rgb & 0xFF) / 255f;
        var vc = buffer.getBuffer(RenderType.entityCutoutNoCull(PAT[p]));
        this.getParentModel().renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, r, g, b, 1f);
    }
}
