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

/** Rendu du Nid douillet : le nid (modèle 3D de l'item) + les 2 Microps installés qui se regardent. */
public class NidRenderer extends EntityRenderer<NidEntity> {
    private static final ResourceLocation TEX = new ResourceLocation(NexusMod.MODID, "textures/block/nid_paille.png");

    public NidRenderer(EntityRendererProvider.Context ctx) { super(ctx); this.shadowRadius = 0.4f; }

    @Override
    public void render(NidEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        pose.pushPose();
        pose.translate(0, 0.5, 0);
        Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(NexusMod.NID_ITEM.get()),
                ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buf, e.level(), e.getId());
        pose.popPose();
        var disp = Minecraft.getInstance().getEntityRenderDispatcher();
        disp.setRenderShadow(false);
        long t = e.level().getGameTime();
        int[] genes = { e.getGeneA(), e.getGeneB() };
        for (int k = 0; k < 2; k++) {
            if (genes[k] < 0) continue;
            Microbe m = PotMicropsRenderer.demo(genes[k]);
            if (m == null) continue;
            m.tickCount = (int) t;
            double bob = Math.abs(Math.sin((t + k * 7) * 0.1)) * 0.04;
            pose.pushPose();
            pose.translate(k == 0 ? -0.18 : 0.18, 0.12 + bob, 0);
            pose.scale(0.55f, 0.55f, 0.55f);
            disp.render(m, 0, 0, 0, k == 0 ? 90f : -90f, partial, pose, buf, light);
            pose.popPose();
        }
        disp.setRenderShadow(true);
        super.render(e, yaw, partial, pose, buf, light);
    }

    @Override public ResourceLocation getTextureLocation(NidEntity e) { return TEX; }
}
