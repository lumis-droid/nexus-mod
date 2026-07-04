package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;

/** Rendu du Pot à Microps : affiche les Microps stockés qui se baladent à l'intérieur. */
public class PotMicropsRenderer implements BlockEntityRenderer<PotMicropsBlockEntity> {
    private static final java.util.Map<Integer, Microbe> DEMO = new java.util.HashMap<>();

    public PotMicropsRenderer(BlockEntityRendererProvider.Context ctx) {}

    static Microbe demo(int gene) {
        if (Minecraft.getInstance().level == null) return null;
        return DEMO.computeIfAbsent(gene, g -> {
            Microbe m = NexusMod.MICROBE.get().create(Minecraft.getInstance().level);
            if (m != null) m.applyGenome(g);
            return m;
        });
    }

    @Override
    public void render(PotMicropsBlockEntity be, float partial, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        int[] genes = be.getGenes();
        if (genes.length == 0 || be.getLevel() == null) return;
        long t = be.getLevel().getGameTime();
        EntityRenderDispatcher disp = Minecraft.getInstance().getEntityRenderDispatcher();
        disp.setRenderShadow(false);
        for (int k = 0; k < genes.length; k++) {
            Microbe m = demo(genes[k]);
            if (m == null) continue;
            m.tickCount = (int) t;
            double ang = t * 0.05 + k * (Math.PI * 2 / genes.length);
            double cx = 0.5 + Math.cos(ang) * 0.17;
            double cz = 0.5 + Math.sin(ang) * 0.17;
            double cy = 0.06 + Math.abs(Math.sin(t * 0.12 + k)) * 0.06;
            pose.pushPose();
            pose.translate(cx, cy, cz);
            pose.scale(0.5f, 0.5f, 0.5f);
            disp.render(m, 0, 0, 0, (float) Math.toDegrees(-ang), partial, pose, buf, light);
            pose.popPose();
        }
        disp.setRenderShadow(true);
    }
}
