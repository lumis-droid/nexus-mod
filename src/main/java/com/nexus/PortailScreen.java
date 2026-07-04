package com.nexus;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Écran du Portail : cartes de destination (durée, risque, butin). */
public class PortailScreen extends Screen {
    private static final int W = 310, CARD_H = 38, H = 64 + 3 * (CARD_H + 6) + 34;
    private final int entityId;
    private final boolean otarie;
    private final int count, max;

    public PortailScreen(int entityId, boolean otarie, int count, int max) {
        super(Component.literal("Portail vers Microps Land"));
        this.entityId = entityId; this.otarie = otarie; this.count = count; this.max = max;
    }
    public static void open(int entityId, boolean otarie, int count, int max) {
        Minecraft.getInstance().setScreen(new PortailScreen(entityId, otarie, count, max));
    }

    private int x0() { return (width - W) / 2; }
    private int y0() { return (height - H) / 2; }
    private int cardY(int i) { return y0() + 58 + i * (CARD_H + 6); }

    @Override
    protected void init() {
        String[] noms = { "§a§l☘ Prairie chantante", "§e§l◆ Grotte scintillante",
                otarie ? "§b§l≋ Abysse nacrée" : "§8§l≋ Abysse nacrée" };
        for (int i = 0; i < 3; i++) {
            final int dest = i;
            Button b = Button.builder(Component.literal("Partir !"), btn -> {
                NexusNetwork.sendPortailDest(entityId, dest);
                onClose();
            }).bounds(x0() + W - 66, cardY(i) + 9, 54, 20).build();
            if (i == Expedition.ABYSSE && !otarie) b.active = false;
            addRenderableWidget(b);
        }
        addRenderableWidget(Button.builder(Component.literal("Annuler"), b -> onClose())
                .bounds(x0() + W / 2 - 40, y0() + H - 26, 80, 18).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int x = x0(), y = y0();
        NexusUi.panel(g, this.font, x, y, W, H, NexusUi.VIOLET, "§d§l≋ Portail vers Microps Land");
        g.drawCenteredString(this.font, "§7Où envoyer ton Microp ? §8(" + count + "/" + max + " en expédition)", x + W / 2, y + 28, 0xAAAAAA);
        g.drawCenteredString(this.font, "§8Zones risquées = plus de butin… mais retour parfois épuisé.", x + W / 2, y + 40, 0x888888);

        String[] noms = { "§a§l☘ Prairie chantante", "§e§l◆ Grotte scintillante",
                otarie ? "§b§l≋ Abysse nacrée" : "§8§l≋ Abysse nacrée §8(queue d'otarie requise)" };
        String[] infos = {
                "§7" + Expedition.duree(0) + " · risque §a◇◇◇§7 · gelée ++, spores",
                "§7" + Expedition.duree(1) + " · risque §e◆◆◇§7 · éclats ++, poussière",
                otarie ? "§7" + Expedition.duree(2) + " · risque §b◆◆◇§7 · §bPerles abyssales§7, poussière ++"
                       : "§8" + Expedition.duree(2) + " · réservée aux porteurs de queue d'otarie" };
        int[] accents = { 0xFF5FCF6A, 0xFFF3A927, otarie ? 0xFF49B4FF : 0xFF555566 };
        for (int i = 0; i < 3; i++) {
            int cy = cardY(i);
            boolean hover = mx >= x + 8 && mx <= x + W - 8 && my >= cy && my < cy + CARD_H;
            g.fill(x + 8, cy, x + W - 8, cy + CARD_H, hover ? 0xFF2A1E52 : 0xFF1E1540);
            g.fill(x + 8, cy, x + 11, cy + CARD_H, accents[i]);
            g.drawString(this.font, noms[i], x + 18, cy + 6, 0xFFFFFF, false);
            g.drawString(this.font, infos[i], x + 18, cy + 20, 0xFFFFFF, false);
        }
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
