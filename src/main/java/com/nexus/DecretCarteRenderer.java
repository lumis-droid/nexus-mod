package com.nexus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Carte de décret : BILLBOARD (toujours face au joueur) — fond de carte tarot doré
 *  + icône du décret par-dessus, en pleine luminosité, avec le nom au-dessus. */
public class DecretCarteRenderer extends EntityRenderer<DecretCarteEntity> {
    private final ItemRenderer itemRenderer;

    public DecretCarteRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.itemRenderer = ctx.getItemRenderer();
        this.shadowRadius = 0f;
    }

    @Override
    public void render(DecretCarteEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        float age = e.tickCount + pt;
        float bob = Mth.sin(age * 0.08f) * 0.08f;

        ps.pushPose();
        ps.translate(0, 0.55 + bob, 0);
        ps.mulPose(this.entityRenderDispatcher.cameraOrientation());
        ps.mulPose(Axis.YP.rotationDegrees(180f));

        ps.pushPose();
        ps.scale(1.55f, 1.55f, 1.55f);
        itemRenderer.renderStatic(new ItemStack(NexusMod.CARTE_DECRET.get()), ItemDisplayContext.FIXED,
                0xF000F0, OverlayTexture.NO_OVERLAY, ps, buf, e.level(), e.getId());
        ps.popPose();

        ps.pushPose();
        ps.translate(0, -0.06, -0.06);
        ps.scale(0.8f, 0.8f, 0.8f);
        ItemStack icone = new ItemStack(NexusDecret.DEFS.get(
                Math.min(e.getDecret(), NexusDecret.DEFS.size() - 1)).icone());
        itemRenderer.renderStatic(icone, ItemDisplayContext.FIXED,
                0xF000F0, OverlayTexture.NO_OVERLAY, ps, buf, e.level(), e.getId() + 1);
        ps.popPose();

        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }

    @Override
    public ResourceLocation getTextureLocation(DecretCarteEntity e) { return InventoryMenu.BLOCK_ATLAS; }
}
