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

/** Rendu d'une décoration : on affiche le modèle 3D de l'item correspondant au variant. */
public class DecorationRenderer extends EntityRenderer<DecorationEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("textures/block/oak_planks.png");

    public DecorationRenderer(EntityRendererProvider.Context ctx) { super(ctx); this.shadowRadius = 0.4f; }

    static ItemStack itemFor(int v) {
        return switch (v) {
            case 1 -> new ItemStack(NexusMod.DECO_ARBRE.get());
            case 2 -> new ItemStack(NexusMod.DECO_ROCHER.get());
            case 3 -> new ItemStack(NexusMod.DECO_PLAGE.get());
            case 4 -> new ItemStack(NexusMod.DECO_TAPIS.get());
            case 5 -> new ItemStack(NexusMod.DECO_ETANG.get());
            case 6 -> new ItemStack(NexusMod.DECO_CHEMIN.get());
            case 7 -> new ItemStack(NexusMod.DECO_FONTAINE.get());
            case 8 -> new ItemStack(NexusMod.DECO_TOBOGGAN.get());
            case 9 -> new ItemStack(NexusMod.DECO_CHAMPI.get());
            default -> new ItemStack(NexusMod.DECO_MAISON.get());
        };
    }

    @Override
    public void render(DecorationEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buf, int light) {
        pose.pushPose();
        pose.translate(0, 0.5, 0);
        pose.scale(0.7f, 0.7f, 0.7f);
        Minecraft.getInstance().getItemRenderer().renderStatic(itemFor(e.getVariant()), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buf, e.level(), e.getId());
        pose.popPose();
        super.render(e, yaw, partial, pose, buf, light);
    }

    @Override public ResourceLocation getTextureLocation(DecorationEntity e) { return TEX; }
}
