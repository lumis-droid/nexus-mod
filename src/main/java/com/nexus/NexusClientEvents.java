package com.nexus;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Evenements cote client (touche corde, touche Pouvoir, double saut du Zéphyr). */
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = NexusMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class NexusClientEvents {
    private static boolean sautConsomme = false;
    private static boolean sautPrecedent = false;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (NexusKeys.REEL != null) {
            while (NexusKeys.REEL.consumeClick()) { /* vide la file de clics */ }
            if (NexusKeys.REEL.isDown()) {
                NexusNetwork.sendReel();
            }
        }

        if (NexusKeys.POUVOIR != null)
            while (NexusKeys.POUVOIR.consumeClick())
                NexusNetwork.CHANNEL.sendToServer(new PouvoirNyoxitePacket());

        var p = mc.player;
        if (p.onGround() || p.isInWater() || p.getVehicle() != null) sautConsomme = false;
        boolean saut = mc.options.keyJump.isDown();
        if (saut && !sautPrecedent && !p.onGround() && !sautConsomme
                && !p.getAbilities().flying && !p.isInWater() && p.getVehicle() == null
                && !p.isFallFlying()
                && NexusPouvoirs.equipee(p) == NyoxiteArtefactItem.Pouvoir.ZEPHYR) {
            sautConsomme = true;
            var d = p.getDeltaMovement();
            p.setDeltaMovement(d.x * 1.35, 0.55, d.z * 1.35);
            NexusNetwork.CHANNEL.sendToServer(new DoubleSautPacket());
        }
        sautPrecedent = saut;
    }
}
