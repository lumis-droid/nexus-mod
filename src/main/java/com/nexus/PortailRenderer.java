package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Rendu de l'arche du Portail vers Microps Land (modèle 3D de l'item, orienté selon la pose). */
public class PortailRenderer extends EntityRenderer<PortailEntity> {
    private static final ResourceLocation TEX = new ResourceLocation(NexusMod.MODID, "textures/block/portail_roche.png");

    public PortailRenderer(EntityRendererProvider.Context ctx) { super(ctx); this.shadowRadius = 0.5f; }

    @Override
    public void render(PortailEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        pose.pushPose();
        pose.translate(0, 1.0, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
        pose.scale(2.0f, 2.0f, 2.0f);
        Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(NexusMod.PORTAIL_MICROPS_ITEM.get()),
                ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buf, e.level(), e.getId());
        pose.popPose();
        super.render(e, yaw, partial, pose, buf, light);
    }

    @Override public ResourceLocation getTextureLocation(PortailEntity e) { return TEX; }
}
