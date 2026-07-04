package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Affiche la Caisse scannée + les stats (niveau, bonheur) en texte flottant. */
public class TableScanRenderer implements BlockEntityRenderer<TableScanBlockEntity> {
    private final Font font;
    public TableScanRenderer(BlockEntityRendererProvider.Context ctx) { this.font = ctx.getFont(); }

    @Override
    public void render(TableScanBlockEntity be, float partial, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        if (!be.hasCaisse()) return;
        ItemStack c = be.getCaisse();
        pose.pushPose();
        pose.translate(0.5, 1.0, 0.5);
        float bob = (float) Math.sin((be.getLevel() == null ? 0 : be.getLevel().getGameTime()) * 0.08) * 0.03f;
        pose.translate(0, bob, 0);
        pose.scale(0.5f, 0.5f, 0.5f);
        Minecraft.getInstance().getItemRenderer().renderStatic(c, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buf, be.getLevel(), 0);
        pose.popPose();

        int col = CaisseItem.getColor(c);
        String name = col >= 0 && col < MicrobeData.NAMES.length ? MicrobeData.NAMES[col] : "?";
        String given = CaisseItem.getMicropName(c);
        float y = 1.62f;
        if (!given.isEmpty()) { line(pose, buf, light, "§b" + given, y + 0.12f); }
        line(pose, buf, light, (CaisseItem.isShiny(c) ? "§e✦ " : "§f") + name, y);
        line(pose, buf, light, "§aNiv " + CaisseItem.getLevelM(c) + "  §d♥ " + CaisseItem.getHappy(c) + "%", 1.50f);
    }

    private void line(PoseStack pose, MultiBufferSource buf, int light, String text, float y) {
        pose.pushPose();
        pose.translate(0.5, y, 0.5);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-0.022f, -0.022f, 0.022f);
        float w = -font.width(text) / 2f;
        font.drawInBatch(text, w, 0, 0xFFFFFF, false, pose.last().pose(), buf, Font.DisplayMode.NORMAL, 0, light);
        pose.popPose();
    }
}
