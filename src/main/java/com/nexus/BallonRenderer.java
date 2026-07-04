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

/** Rendu du Ballon : on affiche le modèle 3D de l'item, en le faisant rouler selon son déplacement. */
public class BallonRenderer extends EntityRenderer<BallonEntity> {
    private static final ResourceLocation TEX = new ResourceLocation(NexusMod.MODID, "textures/block/ballon.png");
    private float roll;

    public BallonRenderer(EntityRendererProvider.Context ctx) { super(ctx); this.shadowRadius = 0.35f; }

    @Override
    public void render(BallonEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        pose.pushPose();
        pose.translate(0, 0.45, 0);
        double speed = Math.hypot(e.getDeltaMovement().x, e.getDeltaMovement().z);
        roll += (float) speed * 60f;
        pose.mulPose(Axis.YP.rotationDegrees((e.tickCount + partial) * 1.5f));
        pose.mulPose(Axis.XP.rotationDegrees(roll));
        pose.scale(1.6f, 1.6f, 1.6f);
        ItemStack stack = new ItemStack(NexusMod.BALLON_ITEM.get());
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buf, e.level(), e.getId());
        pose.popPose();
        super.render(e, yaw, partial, pose, buf, light);
    }

    @Override public ResourceLocation getTextureLocation(BallonEntity e) { return TEX; }
}
