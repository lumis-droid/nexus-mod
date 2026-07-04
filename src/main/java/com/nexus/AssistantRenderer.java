package com.nexus;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Rendu de Kaelen l'Assistant (modèle custom : blouse, lunettes, carnet). */
public class AssistantRenderer extends MobRenderer<AssistantVillager, AssistantModel<AssistantVillager>> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(NexusMod.MODID, "assistant"), "main");
    private static final ResourceLocation TEX =
            new ResourceLocation(NexusMod.MODID, "textures/entity/assistant.png");

    public AssistantRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new AssistantModel<>(ctx.bakeLayer(LAYER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(AssistantVillager e) { return TEX; }
}
