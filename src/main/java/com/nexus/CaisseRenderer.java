package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Affiche le Microp contenu dans une Caisse posée. */
public class CaisseRenderer implements BlockEntityRenderer<CaisseBlockEntity> {
    public CaisseRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(CaisseBlockEntity be, float partial, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        if (be.isEmpty() || be.getLevel() == null) return;
        if (!be.getBlockState().getValue(CaisseBlock.OPEN)) return;
        Microbe m = PotMicropsRenderer.demo(be.getGene());
        if (m == null) return;
        long t = be.getLevel().getGameTime();
        m.tickCount = (int) t;
        pose.pushPose();
        pose.translate(0.5, 0.06, 0.5);
        pose.scale(0.32f, 0.32f, 0.32f);
        Minecraft.getInstance().getEntityRenderDispatcher().setRenderShadow(false);
        Minecraft.getInstance().getEntityRenderDispatcher().render(m, 0, 0, 0, (t % 360) * 1.0f, partial, pose, buf, light);
        Minecraft.getInstance().getEntityRenderDispatcher().setRenderShadow(true);
        pose.popPose();
    }
}
