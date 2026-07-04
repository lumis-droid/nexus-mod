package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Rendu 3D de la plaque de cuisson : plateau à rebord + boules de pâte (couleur selon la variété). */
public class MouleRenderer extends EntityRenderer<MouleEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(NexusMod.MODID, "moule"), "main");
    private static final ResourceLocation[] TEX = {
            new ResourceLocation(NexusMod.MODID, "textures/entity/moule_0.png"),
            new ResourceLocation(NexusMod.MODID, "textures/entity/moule_1.png"),
            new ResourceLocation(NexusMod.MODID, "textures/entity/moule_2.png"),
            new ResourceLocation(NexusMod.MODID, "textures/entity/moule_3.png"),
    };
    private final MouleModel model;

    public MouleRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new MouleModel(ctx.bakeLayer(LAYER));
    }

    @Override
    public void render(MouleEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        pose.pushPose();
        pose.translate(0, 0.14, 0);
        pose.mulPose(Axis.XP.rotationDegrees(180));
        pose.mulPose(Axis.YP.rotationDegrees(e.getYRot()));
        var vc = buf.getBuffer(model.renderType(getTextureLocation(e)));
        model.renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
        pose.popPose();
        super.render(e, yaw, partial, pose, buf, light);
    }

    @Override public ResourceLocation getTextureLocation(MouleEntity e) {
        return TEX[Math.max(0, Math.min(TEX.length - 1, e.getVariety()))];
    }
}
