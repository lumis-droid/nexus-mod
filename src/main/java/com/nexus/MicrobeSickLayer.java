package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Couche « malade » : taches verdâtres peintes par-dessus le corps quand le Microp est souffrant. */
public class MicrobeSickLayer extends RenderLayer<Microbe, MicrobeModel> {
    private static final ResourceLocation TEX = new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_sick.png");

    public MicrobeSickLayer(RenderLayerParent<Microbe, MicrobeModel> parent) { super(parent); }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, Microbe e, float limbSwing, float limbSwingAmount, float partialTick, float age, float yRot, float xRot) {
        if (!e.isSick()) return;
        var vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEX));
        this.getParentModel().renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
    }
}
