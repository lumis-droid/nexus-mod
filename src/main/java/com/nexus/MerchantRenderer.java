package com.nexus;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.resources.ResourceLocation;

public class MerchantRenderer extends MobRenderer<MerchantVillager, PlayerModel<MerchantVillager>> {
    public static final String[] SKIN_NAMES = { "Marchand", "Forgeron", "Mage", "Voyageur" };
    public static final int SKIN_COUNT = SKIN_NAMES.length;

    private static final ResourceLocation[] SKINS = {
        new ResourceLocation(NexusMod.MODID, "textures/entity/merchant/skin0.png"),
        new ResourceLocation(NexusMod.MODID, "textures/entity/merchant/skin1.png"),
        new ResourceLocation(NexusMod.MODID, "textures/entity/merchant/skin2.png"),
        new ResourceLocation(NexusMod.MODID, "textures/entity/merchant/skin3.png"),
    };

    public MerchantRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.4f);
        this.addLayer(new CustomHeadLayer<>(this, ctx.getModelSet(), ctx.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(MerchantVillager e) {
        return SKINS[Math.floorMod(e.getSkin(), SKINS.length)];
    }
}
