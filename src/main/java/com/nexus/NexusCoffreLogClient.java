package com.nexus;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Ajoute l'onglet « Journal » à GAUCHE des écrans de stockage (coffre, tonneau, shulker,
 *  distributeur, entonnoir, fours, alambic) : il demande le journal du conteneur au serveur. */
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = NexusMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class NexusCoffreLogClient {

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post e) {
        if (!(e.getScreen() instanceof AbstractContainerScreen<?> s)) return;
        boolean stockage = s instanceof ContainerScreen || s instanceof ShulkerBoxScreen
                || s instanceof DispenserScreen || s instanceof HopperScreen
                || s instanceof AbstractFurnaceScreen || s instanceof BrewingStandScreen;
        if (!stockage) return;
        e.addListener(new BoutonJournal(s.getGuiLeft() - 60, s.getGuiTop() + 2));
    }

    /** Onglet NEXUS dessiné maison : violet sombre, doré au survol, accroché au bord gauche du GUI. */
    static class BoutonJournal extends Button {
        BoutonJournal(int x, int y) {
            super(x, y, 58, 16, Component.literal("Journal"),
                    b -> NexusNetwork.CHANNEL.sendToServer(new CoffreLogRequestPacket()), DEFAULT_NARRATION);
            setTooltip(Tooltip.create(Component.literal(
                    "§d✦ Journal du conteneur§r\n§7Qui a ouvert, pris ou déposé quoi, et quand.")));
        }

        @Override
        public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            boolean h = isHoveredOrFocused();
            int x = getX(), y = getY();
            g.fill(x, y, x + width, y + height, h ? 0xFFF3A927 : 0xFF241748);
            g.fill(x, y, x + width, y + 1, h ? 0xFFFFE8B0 : 0xFF6A56B8);
            g.fill(x, y + height - 1, x + width, y + height, 0xFF120C24);
            g.fill(x, y, x + 1, y + height, h ? 0xFFFFE8B0 : 0xFF6A56B8);
            g.fill(x + width - 1, y, x + width, y + height, 0xFF120C24);
            var font = Minecraft.getInstance().font;
            String t = "≡ Journal";
            g.drawString(font, (h ? "§0" : "§6") + t, x + (width - font.width(t)) / 2, y + 4, 0xFFFFFF, false);
        }
    }
}
