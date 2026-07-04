package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class PilierRenderer implements BlockEntityRenderer<PilierBlockEntity> {
    public PilierRenderer(BlockEntityRendererProvider.Context ctx) { }

    @Override
    public void render(PilierBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        ItemStack s = be.getHeld();
        if (s.isEmpty()) return;

        long time = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        boolean central = be.getBlockState().getBlock() == NexusMod.PILIER_NEXUS.get();

        float target = (central && be.active) ? 1f : 0f;
        be.clientAnim += (target - be.clientAnim) * 0.012f;
        if (be.clientAnim < 0.001f) be.clientAnim = 0f;
        if (be.clientAnim > 0.999f) be.clientAnim = 1f;
        float t = be.clientAnim;

        float bob = (float) Math.sin((time + pt) / 10.0) * 0.06f;
        double restY = 1.25;
        double activeY = TotemLogic.SPHERE_HEIGHT + be.lift + 0.5;
        double itemY = restY + (activeY - restY) * easeInOut(t) + bob;

        float pulse = 1f + 0.12f * t * (float) Math.sin((time + pt) / 5.0);

        ps.pushPose();
        ps.translate(0.5, itemY, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees((time + pt) * (3f + t * 8f)));
        float scale = (0.6f + 0.7f * t) * pulse;
        ps.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(s, ItemDisplayContext.GROUND, light, overlay, ps, buf, be.getLevel(), 0);
        ps.popPose();
    }

    private static float easeInOut(float x) {
        return x < 0.5f ? 2f * x * x : 1f - (float) Math.pow(-2f * x + 2f, 2) / 2f;
    }
}
