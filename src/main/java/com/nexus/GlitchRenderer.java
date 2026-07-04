package com.nexus;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

/** Rendu du Glitch : modèle zombie mais texture glitch dédiée. */
public class GlitchRenderer extends ZombieRenderer {
    private static final ResourceLocation TEX = new ResourceLocation(NexusMod.MODID, "textures/entity/glitch.png");

    public GlitchRenderer(EntityRendererProvider.Context c) { super(c); }

    @Override public ResourceLocation getTextureLocation(Zombie entity) { return TEX; }
}
