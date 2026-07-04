package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Rendu du Microbe : tout petit, texture selon la couleur + icône d'état au-dessus de la tête (façon Sims). */
public class MicrobeRenderer extends MobRenderer<Microbe, MicrobeModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(NexusMod.MODID, "microbe"), "main");
    public static final ModelLayerLocation HAT_LAYER = new ModelLayerLocation(new ResourceLocation(NexusMod.MODID, "chapeaux"), "main");
    private static final ResourceLocation[] TEX = {
            new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_0.png"),
            new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_1.png"),
            new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_2.png"),
            new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_3.png"),
            new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_4.png"),
    };
    /** Les Microps à part entière ont leur robe dédiée : Otarie grise, Luciole lumineuse, Caillou de pierre. */
    private static final ResourceLocation OTARIE_TEX = new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_otarie.png");
    private static final ResourceLocation LUCIOLE_TEX = new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_luciole.png");
    private static final ResourceLocation CAILLOU_TEX = new ResourceLocation(NexusMod.MODID, "textures/entity/microbe_caillou.png");
    private static final ResourceLocation IC_MALADE = new ResourceLocation(NexusMod.MODID, "textures/gui/icone_malade.png");
    private static final ResourceLocation IC_FAIM   = new ResourceLocation(NexusMod.MODID, "textures/gui/icone_faim.png");
    private static final ResourceLocation IC_AMOUR  = new ResourceLocation(NexusMod.MODID, "textures/gui/icone_amour.png");
    private static final ResourceLocation IC_DODO   = new ResourceLocation(NexusMod.MODID, "textures/gui/icone_dodo.png");

    public MicrobeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MicrobeModel(ctx.bakeLayer(LAYER)), 0.12f);
        this.addLayer(new MicrobePatternLayer(this));
        this.addLayer(new MicrobeGlintLayer(this));
        this.addLayer(new MicrobeSickLayer(this));
        this.addLayer(new MicrobeGlowLayer(this));
        this.addLayer(new MicrobeHatLayer(this, new ChapeauxModel(ctx.bakeLayer(HAT_LAYER))));
    }

    @Override
    public void render(Microbe e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        super.render(e, yaw, partial, pose, buf, light);
        ResourceLocation icon = e.isSick() ? IC_MALADE
                : e.icone(Microbe.IC_FAIM) ? IC_FAIM
                : e.icone(Microbe.IC_AMOUR) ? IC_AMOUR
                : e.icone(Microbe.IC_DODO) ? IC_DODO : null;
        if (icon == null) return;
        pose.pushPose();
        float bob = (float) Math.sin((e.tickCount + partial) * 0.08) * 0.03f;
        pose.translate(0, e.getBbHeight() + 0.42f + bob, 0);
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        pose.scale(-1f, -1f, 1f);
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(icon));
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float s = 0.19f;
        iv(vc, m, n, -s, -s, 0f, 0f, light);
        iv(vc, m, n, -s,  s, 0f, 1f, light);
        iv(vc, m, n,  s,  s, 1f, 1f, light);
        iv(vc, m, n,  s, -s, 1f, 0f, light);
        pose.popPose();
    }

    private static void iv(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float u, float v, int light) {
        vc.vertex(m, x, y, 0).color(255, 255, 255, 255).uv(u, v)
          .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 1, 0).endVertex();
    }

    @Override public ResourceLocation getTextureLocation(Microbe e) {
        if (e.isOtarie()) return OTARIE_TEX;
        if (e.isLuciole()) return LUCIOLE_TEX;
        if (e.isCaillou()) return CAILLOU_TEX;
        return TEX[Math.max(0, Math.min(TEX.length - 1, e.getColor()))];
    }
    @Override protected float getFlipDegrees(Microbe e) { return 0f; }
    @Override protected void scale(Microbe e, com.mojang.blaze3d.vertex.PoseStack pose, float partial) {
        float s = 0.7f * (1f + (e.getMicropLevel() - 1) * 0.05f) * Genome.sizeMul(e.getSizeGene());
        if (e.isBaby()) s *= 0.55f;
        pose.scale(s, s, s);
        if (e.isDodo()) pose.scale(1.06f, 0.78f, 1.06f);
    }
}
