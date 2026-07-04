package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/** Rendu d'un utilitaire d'élevage : modèle 3D de l'item correspondant. */
public class UtilityRenderer extends EntityRenderer<UtilityEntity> {
    private static final ResourceLocation TEX = new ResourceLocation(NexusMod.MODID, "textures/block/lampe_spores.png");

    public UtilityRenderer(EntityRendererProvider.Context ctx) { super(ctx); this.shadowRadius = 0.35f; }

    @Override
    public void render(UtilityEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        pose.pushPose();
        pose.translate(0, 0.5, 0);
        Minecraft.getInstance().getItemRenderer().renderStatic(UtilityEntity.itemFor(e.kind()),
                ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buf, e.level(), e.getId());
        pose.popPose();
        super.render(e, yaw, partial, pose, buf, light);
    }

    @Override public ResourceLocation getTextureLocation(UtilityEntity e) { return TEX; }
}
