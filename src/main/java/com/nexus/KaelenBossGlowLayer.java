package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Couche ÉMISSIVE du colosse : yeux cyan, cœur violet et fissures brillent dans le noir. */
public class KaelenBossGlowLayer extends RenderLayer<KaelenBoss, KaelenBossModel> {
    private static final ResourceLocation TEX =
            new ResourceLocation(NexusMod.MODID, "textures/entity/kaelen_boss_glow.png");

    public KaelenBossGlowLayer(RenderLayerParent<KaelenBoss, KaelenBossModel> parent) { super(parent); }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, KaelenBoss e,
                       float limbSwing, float limbSwingAmount, float partialTick, float age, float yRot, float xRot) {
        var vc = buffer.getBuffer(RenderType.eyes(TEX));
        this.getParentModel().renderToBuffer(pose, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
    }
}
