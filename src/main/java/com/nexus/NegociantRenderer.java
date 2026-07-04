package com.nexus;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Rendu d'Orin : modèle de marchand dédié (béret, gros nez, tablier, balance). */
public class NegociantRenderer extends MobRenderer<NegociantVillager, NegociantModel> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(NexusMod.MODID, "negociant"), "main");
    private static final ResourceLocation TEX =
            new ResourceLocation(NexusMod.MODID, "textures/entity/negociant.png");

    public NegociantRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NegociantModel(ctx.bakeLayer(LAYER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(NegociantVillager e) { return TEX; }
}
