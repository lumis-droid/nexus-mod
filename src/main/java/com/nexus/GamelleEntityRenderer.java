package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Rendu de la Gamelle (entité) : le bol + les Crocs dedans. */
public class GamelleEntityRenderer extends EntityRenderer<GamelleEntity> {
    private static final ResourceLocation TEX = new ResourceLocation(NexusMod.MODID, "textures/block/gamelle.png");
    private static final double[][] SPOTS = { {-0.12,-0.12},{0.12,-0.12},{0.0,0.06},{-0.12,0.12},{0.12,0.12},{0.0,-0.04} };

    public GamelleEntityRenderer(EntityRendererProvider.Context ctx) { super(ctx); this.shadowRadius = 0.3f; }

    @Override
    public void render(GamelleEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        pose.pushPose();
        pose.translate(0, 0.25, 0);
        Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(NexusMod.GAMELLE_ITEM.get()), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buf, e.level(), e.getId());
        pose.popPose();
        int n = Math.min(GamelleEntity.MAX, e.getCrocs());
        ItemStack crocs = new ItemStack(NexusMod.CROCS.get());
        for (int i = 0; i < n; i++) {
            pose.pushPose();
            pose.translate(SPOTS[i][0], 0.14 + (i % 2) * 0.03, SPOTS[i][1]);
            pose.scale(0.3f, 0.3f, 0.3f);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(75));
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(i * 47f));
            Minecraft.getInstance().getItemRenderer().renderStatic(crocs, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buf, e.level(), 0);
            pose.popPose();
        }
        super.render(e, yaw, partial, pose, buf, light);
    }

    @Override public ResourceLocation getTextureLocation(GamelleEntity e) { return TEX; }
}
