package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class PrismaStandRenderer implements BlockEntityRenderer<PrismaStandBlockEntity> {
    public PrismaStandRenderer(BlockEntityRendererProvider.Context ctx) { }

    @Override
    public void render(PrismaStandBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        ItemStack s = be.getPrisma();
        if (s.isEmpty()) return;
        long time = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float bob = (float) Math.sin((time + pt) / 8.0) * 0.07f;
        ps.pushPose();
        ps.translate(0.5, 1.05 + bob, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees((time + pt) * 4f));
        float sc = 0.55f;
        ps.scale(sc, sc, sc);
        Minecraft.getInstance().getItemRenderer().renderStatic(s, ItemDisplayContext.GROUND, light, overlay, ps, buf, be.getLevel(), 0);
        ps.popPose();
    }
}
