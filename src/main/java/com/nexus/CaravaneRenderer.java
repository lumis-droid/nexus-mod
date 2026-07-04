package com.nexus;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class CaravaneRenderer extends MobRenderer<CaravaneEntity, CaravaneModel> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(NexusMod.MODID, "caravane"), "main");
    private static final ResourceLocation TEX =
            new ResourceLocation(NexusMod.MODID, "textures/entity/caravane.png");

    public CaravaneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new CaravaneModel(ctx.bakeLayer(LAYER)), 1.0f);
    }

    @Override
    public ResourceLocation getTextureLocation(CaravaneEntity e) { return TEX; }
}
