package com.nexus;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Pupitre du maire : les 12 décrets en cartes (tooltip = description), statut en tête,
 *  registre des derniers décrets en pied. Seul le maire (ou le Consul) peut cliquer. */
public class PupitreScreen extends Screen {
    private static final int W = 312, CW = 142, CH = 20, GAP = 4, GY = 52, HIST = 3;
    private final OpenPupitrePacket data;

    public PupitreScreen(OpenPupitrePacket data) {
        super(Component.literal("Pupitre du maire"));
        this.data = data;
    }
    public static void open(OpenPupitrePacket data) {
        Minecraft.getInstance().setScreen(new PupitreScreen(data));
    }

    private int rows() { return (NexusDecret.DEFS.size() + 1) / 2; }
    private int histShown() { return Math.min(data.historique.size(), HIST); }
    private int panelH() { return GY + rows() * (CH + GAP) + 16 + Math.max(1, histShown()) * 11 + 34; }
    private int x0() { return (width - W) / 2; }
    private int y0() { return (height - panelH()) / 2; }

    private boolean dispo() { return data.peutLancer && data.decretActif < 0 && data.cooldownMs <= 0; }

    private int cardX(int i) { return x0() + 10 + (i % 2) * (CW + 8); }
    private int cardY(int i) { return y0() + GY + (i / 2) * (CH + GAP); }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Fermer"), b -> onClose())
                .bounds(x0() + W - 66, y0() + panelH() - 26, 56, 18).build());
    }

    private int carteAt(double mx, double my) {
        for (int i = 0; i < NexusDecret.DEFS.size(); i++)
            if (mx >= cardX(i) && mx <= cardX(i) + CW && my >= cardY(i) && my <= cardY(i) + CH) return i;
        return -1;
    }


    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int x = x0(), y = y0();
        NexusUi.panel(g, font, x, y, W, panelH(), NexusUi.OR, "§f§l📜 Pupitre du maire");

        if (data.mayorName.isEmpty()) {
            g.drawString(font, "§7Aucun maire en exercice — le pupitre attend son élu.", x + 10, y + 28, 0xFFFFFF, false);
        } else {
            String consul = data.consulName.isEmpty() ? "" : "  §d👑 Consul : " + data.consulName;
            g.drawString(font, "§6👑 Maire : §e" + data.mayorName + consul, x + 10, y + 28, 0xFFFFFF, false);
        }
        String etat;
        if (data.decretActif >= 0) {
            var def = NexusDecret.DEFS.get(data.decretActif);
            etat = "§a● En vigueur : " + def.emoji() + " §f" + def.nom() + " §7(encore " + fmt(data.resteMs) + ") §8— par " + data.decretPar;
        } else if (!data.peutLancer) {
            etat = "§7● Seul le maire" + (data.consulName.isEmpty() ? "" : " (ou le Consul)") + " peut décréter ici.";
        } else if (data.cooldownMs > 0) {
            etat = "§c● Prochain décret possible dans §e" + fmt(data.cooldownMs);
        } else {
            etat = "§a● Clique le Pupitre (sans sneak) : §e3 décrets§a seront tirés au sort !";
        }
        g.drawString(font, etat, x + 10, y + 40, 0xFFFFFF, false);

        int survol = carteAt(mx, my);
        for (int i = 0; i < NexusDecret.DEFS.size(); i++) {
            var def = NexusDecret.DEFS.get(i);
            boolean hover = i == survol;
            NexusUi.row(g, cardX(i), cardY(i), CW, CH, hover && dispo(), i % 4 >= 2);
            String txt = (dispo() ? "§f" : "§8") + def.emoji() + " " + (dispo() && hover ? "§e" : "") + def.nom();
            g.drawString(font, txt, cardX(i) + 6, cardY(i) + 6, 0xFFFFFF, false);
        }

        int hy = y + GY + rows() * (CH + GAP) + 4;
        NexusUi.section(g, font, x + 10, hy, W - 20, "Registre municipal");
        if (data.historique.isEmpty())
            g.drawString(font, "§8Aucun décret pour l'instant. L'Histoire attend.", x + 12, hy + 14, 0xFFFFFF, false);
        for (int i = 0; i < histShown(); i++)
            g.drawString(font, data.historique.get(i), x + 12, hy + 14 + i * 11, 0xFFFFFF, false);

        super.render(g, mx, my, pt);

        if (survol >= 0) {
            var def = NexusDecret.DEFS.get(survol);
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal(def.emoji() + " §e§l" + def.nom()));
            for (var line : font.getSplitter().splitLines(def.desc(), 190, net.minecraft.network.chat.Style.EMPTY))
                tip.add(Component.literal("§7" + line.getString()));
            if (def.instant()) tip.add(Component.literal("§8Effet immédiat"));
            if (!dispo() && data.peutLancer && data.decretActif < 0)
                tip.add(Component.literal("§c⏳ En récupération (" + fmt(data.cooldownMs) + ")"));
            g.renderComponentTooltip(font, tip, mx, my);
        }
    }

    private static String fmt(long ms) {
        long min = Math.max(0, ms) / 60_000L;
        if (min < 1) return "moins d'une minute";
        if (min < 60) return min + " min";
        return (min / 60) + " h " + (min % 60 > 0 ? (min % 60) + " min" : "");
    }

    @Override public boolean isPauseScreen() { return false; }
}
