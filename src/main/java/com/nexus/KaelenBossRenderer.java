package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Rendu du colosse : échelle ×1.3 (≈3,5 blocs), il « grandit » depuis le sol pendant l'intro. */
public class KaelenBossRenderer extends MobRenderer<KaelenBoss, KaelenBossModel> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(NexusMod.MODID, "kaelen_boss"), "main");
    private static final ResourceLocation TEX =
            new ResourceLocation(NexusMod.MODID, "textures/entity/kaelen_boss.png");

    public KaelenBossRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new KaelenBossModel(ctx.bakeLayer(LAYER)), 1.2f);
        addLayer(new KaelenBossGlowLayer(this));
    }

    @Override
    protected void scale(KaelenBoss e, PoseStack pose, float partialTick) {
        float s = 1.3f * (0.25f + 0.75f * e.introProgress(partialTick));
        pose.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(KaelenBoss e) { return TEX; }
}
