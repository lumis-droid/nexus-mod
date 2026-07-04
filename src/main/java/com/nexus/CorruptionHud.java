package com.nexus;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * HUD de corruption (client). Deux choses DISSOCIÉES :
 *  - Cœurs corrompus : compteur PERSISTANT du joueur ({@link NexusClientData#corruptedHearts}, synchro serveur).
 *    Dessinés en permanence par-dessus les derniers cœurs ; ne disparaissent jamais (impossible à retirer).
 *  - Bug d'écran : déclenché par l'effet Corruption (proximité ≤3 blocs d'un bloc corrompu). Effet visuel
 *    renforcé (décalage RGB, tranches glitch, scanlines, bruit, voile violet) dont l'intensité monte avec l'ampli.
 */
@Mod.EventBusSubscriber(modid = NexusMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CorruptionHud {
    private static final ResourceLocation CORRUPTED_HEART = new ResourceLocation(NexusMod.MODID, "textures/gui/corrupted_heart.png");
    private static final int FRAMES = 8;
    private static final int SHEET_H = 9 * FRAMES;
    private static final RandomSource RAND = RandomSource.create();
    private static final int[] GLITCH = { 0x70FF0033, 0x7000FFFF, 0x70FF00FF, 0x7000FF66, 0x70FFFFFF, 0x70000000 };

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post e) {
        if (!e.getOverlay().id().equals(VanillaGuiOverlay.PLAYER_HEALTH.id())) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui || p.isCreative() || p.isSpectator()) return;

        int corrupted = NexusClientData.corruptedHearts;
        MobEffectInstance eff = p.getEffect(NexusMod.CORRUPTION_EFFECT.get());
        if (corrupted <= 0 && eff == null) return;

        GuiGraphics g = e.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        RenderSystem.enableBlend();

        if (eff != null) drawScreenGlitch(g, w, h, eff.getAmplifier());

        if (corrupted > 0) {
            int baseHearts = Mth.ceil((float) p.getAttributeBaseValue(Attributes.MAX_HEALTH) / 2.0f);
            int k = Math.min(corrupted, baseHearts - 1);
            int playable = baseHearts - k;
            int left = w / 2 - 91;
            int top = h - 39;
            long time = p.level() != null ? p.level().getGameTime() : 0L;
            for (int slot = playable; slot < baseHearts; slot++) {
                int x = left + (slot % 10) * 8;
                int y = top - (slot / 10) * 10;
                int frame = (int) (((time / 2) + slot) % FRAMES);
                g.blit(CORRUPTED_HEART, x, y, 0f, frame * 9f, 9, 9, 9, SHEET_H);
            }
        }

        RenderSystem.disableBlend();
    }

    private static void drawScreenGlitch(GuiGraphics g, int w, int h, int amp) {
        int lvl = amp + 1;

        int slices = 3 + lvl * 3;
        for (int n = 0; n < slices; n++) {
            int y = RAND.nextInt(h);
            int bh = 1 + RAND.nextInt(2 + lvl * 2);
            int x = RAND.nextInt(Math.max(1, w / 3));
            int bw = w / 3 + RAND.nextInt(Math.max(1, w / 2));
            g.fill(x, y, Math.min(w, x + bw), Math.min(h, y + bh), GLITCH[RAND.nextInt(GLITCH.length)]);
        }

        int rgbBands = lvl;
        for (int n = 0; n < rgbBands; n++) {
            int y = RAND.nextInt(h);
            int bh = 2 + RAND.nextInt(4);
            int off = 2 + RAND.nextInt(6 + lvl * 2);
            g.fill(0, y, w, y + bh, 0x55FF0033);
            g.fill(off, y + 1, w, y + bh + 1, 0x5500FFFF);
        }

        int noise = lvl * 6;
        for (int n = 0; n < noise; n++) {
            int x = RAND.nextInt(w), y = RAND.nextInt(h);
            int s = 2 + RAND.nextInt(3 + lvl);
            g.fill(x, y, Math.min(w, x + s), Math.min(h, y + s), GLITCH[RAND.nextInt(GLITCH.length)]);
        }

        for (int y = (RAND.nextInt(2)); y < h; y += 2)
            g.fill(0, y, w, y + 1, 0x14000000);

        int veil = Math.min(0x40, 0x10 + amp * 0x10);
        g.fill(0, 0, w, h, (veil << 24) | 0x7A1FA2);
        int edge = 0x33000000;
        int band = 24 + amp * 12;
        g.fill(0, 0, w, band, edge);
        g.fill(0, h - band, w, h, edge);
        g.fill(0, 0, band, h, edge);
        g.fill(w - band, 0, w, h, edge);
    }
}
