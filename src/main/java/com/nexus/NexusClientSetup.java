package com.nexus;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = NexusMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class NexusClientSetup {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            MenuScreens.register(NexusMod.LOOTBOX_MENU.get(), LootboxScreen::new);
            MenuScreens.register(NexusMod.STAND_MENU.get(), StandScreen::new);
            MenuScreens.register(NexusMod.ELECTION_MENU.get(), ElectionScreen::new);
            MenuScreens.register(NexusMod.DUEL_MENU.get(), DuelKitScreen::new);
        });
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(NexusMod.MERCHANT.get(), MerchantRenderer::new);
        e.registerEntityRenderer(NexusMod.GLITCH.get(), GlitchRenderer::new);
        e.registerEntityRenderer(NexusMod.GLITCH_SKELETON.get(), GlitchSkeletonRenderer::new);
        e.registerEntityRenderer(NexusMod.ASSISTANT.get(), AssistantRenderer::new);
        e.registerEntityRenderer(NexusMod.DECRET_CARTE.get(), DecretCarteRenderer::new);
        e.registerEntityRenderer(NexusMod.CARAVANE.get(), CaravaneRenderer::new);
        e.registerEntityRenderer(NexusMod.NEGOCIANT.get(), NegociantRenderer::new);
        e.registerEntityRenderer(NexusMod.KAELEN_BOSS.get(), KaelenBossRenderer::new);
        e.registerEntityRenderer(NexusMod.MICROBE.get(), MicrobeRenderer::new);
        e.registerEntityRenderer(NexusMod.MOULE_ENTITE.get(), MouleRenderer::new);
        e.registerEntityRenderer(NexusMod.BALLON_ENTITY.get(), BallonRenderer::new);
        e.registerEntityRenderer(NexusMod.DECORATION.get(), DecorationRenderer::new);
        e.registerEntityRenderer(NexusMod.GAMELLE.get(), GamelleEntityRenderer::new);
        e.registerEntityRenderer(NexusMod.SCAN_STATION.get(), ScanStationRenderer::new);
        e.registerEntityRenderer(NexusMod.NID.get(), NidRenderer::new);
        e.registerEntityRenderer(NexusMod.PORTAIL_ENTITE.get(), PortailRenderer::new);
        e.registerEntityRenderer(NexusMod.UTILITY_ENTITE.get(), UtilityRenderer::new);
        e.registerBlockEntityRenderer(NexusMod.PILIER_BE.get(), PilierRenderer::new);
        e.registerBlockEntityRenderer(NexusMod.PRISMA_STAND_BE.get(), PrismaStandRenderer::new);
        e.registerBlockEntityRenderer(NexusMod.CORRUPTION_BE.get(), CorruptionBlockRenderer::new);
        e.registerBlockEntityRenderer(NexusMod.POT_MICROPS_BE.get(), PotMicropsRenderer::new);
        e.registerBlockEntityRenderer(NexusMod.CAISSE_BE.get(), CaisseRenderer::new);
        e.registerBlockEntityRenderer(NexusMod.TABLE_SCAN_BE.get(), TableScanRenderer::new);
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(MicrobeRenderer.LAYER, MicrobeModel::create);
        e.registerLayerDefinition(KaelenBossRenderer.LAYER, KaelenBossModel::create);
        e.registerLayerDefinition(AssistantRenderer.LAYER, AssistantModel::create);
        e.registerLayerDefinition(CaravaneRenderer.LAYER, CaravaneModel::create);
        e.registerLayerDefinition(NegociantRenderer.LAYER, NegociantModel::create);
        e.registerLayerDefinition(MicrobeRenderer.HAT_LAYER, ChapeauxModel::create);
        e.registerLayerDefinition(MouleRenderer.LAYER, MouleModel::create);
    }

    @SubscribeEvent
    public static void onItemColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item e) {
        e.register((stack, layer) -> layer == 0 ? 0x7A1FA2 : 0xFFFFFF, NexusMod.CORRUPTION_BOUTEILLE.get());
        e.register((stack, layer) -> layer == 0 ? 0x18C8D8 : 0xFFFFFF, NexusMod.CORRUPTION_DISTILLEE.get());
        e.register((stack, layer) -> layer == 0 ? OeufMicropItem.tint(stack) : 0xFFFFFF, NexusMod.OEUF_MICROP.get());
    }
}
