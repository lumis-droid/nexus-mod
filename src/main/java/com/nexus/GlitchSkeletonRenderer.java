package com.nexus;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.AbstractSkeleton;

/** Rendu du squelette corrompu : modèle squelette + texture glitch. */
public class GlitchSkeletonRenderer extends SkeletonRenderer {
    private static final ResourceLocation TEX = new ResourceLocation(NexusMod.MODID, "textures/entity/glitch_skeleton.png");

    public GlitchSkeletonRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override public ResourceLocation getTextureLocation(AbstractSkeleton entity) { return TEX; }
}
