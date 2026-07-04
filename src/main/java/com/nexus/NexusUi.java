package com.nexus;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Habillage commun des interfaces NEXUS : panneau sombre violet, bordure d'accent, en-tête, barres. */
public final class NexusUi {
    public static final int BG = 0xFF17102E;
    public static final int BG_HEADER = 0xFF241748;
    public static final int EDGE = 0xFF0E0A1C;
    public static final int VIOLET = 0xFF7A5CC8;
    public static final int TEAL = 0xFF49B4B4;
    public static final int OR = 0xFFF3A927;
    public static final int ROSE = 0xFFE05CC0;
    public static final int VERT = 0xFF5FCF6A;

    private NexusUi() {}

    /** Panneau complet : bordure d'accent + fond + bandeau + titre. Renvoie le y du contenu. */
    public static int panel(GuiGraphics g, Font font, int x, int y, int w, int h, int accent, String titre) {
        g.fill(x - 3, y - 3, x + w + 3, y + h + 3, accent);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, EDGE);
        g.fill(x, y, x + w, y + h, BG);
        g.fill(x, y, x + w, y + 20, BG_HEADER);
        g.fill(x, y + 20, x + w, y + 21, accent);
        g.fill(x - 3, y - 3, x - 2, y - 2, 0x00000000);
        g.fill(x + w + 2, y - 3, x + w + 3, y - 2, 0x00000000);
        g.fill(x - 3, y + h + 2, x - 2, y + h + 3, 0x00000000);
        g.fill(x + w + 2, y + h + 2, x + w + 3, y + h + 3, 0x00000000);
        g.drawString(font, titre, x + 10, y + 6, 0xFFFFFFFF, true);
        return y + 26;
    }

    /** Ligne de section « ── Titre ── ». */
    public static void section(GuiGraphics g, Font font, int x, int y, int w, String titre) {
        int tw = font.width(titre);
        int cy = y + 4;
        g.fill(x, cy, x + (w - tw) / 2 - 4, cy + 1, 0x334E3E7A);
        g.fill(x + (w + tw) / 2 + 4, cy, x + w, cy + 1, 0x334E3E7A);
        g.drawString(font, "§8" + titre, x + (w - tw) / 2, y, 0xFFFFFFFF, false);
    }

    /** Barre de progression étiquetée. */
    public static void bar(GuiGraphics g, Font font, int x, int y, int w, float frac, int fill, String label) {
        frac = Math.max(0f, Math.min(1f, frac));
        g.drawString(font, label, x, y, 0xFFFFFFFF, false);
        int by = y + 10;
        g.fill(x, by, x + w, by + 5, 0xFF0A0718);
        g.fill(x, by, x + (int) (w * frac), by + 5, fill);
        g.fill(x, by, x + w, by + 1, 0x33FFFFFF);
    }

    /** Fond de rangée avec surbrillance au survol. */
    public static void row(GuiGraphics g, int x, int y, int w, int h, boolean hover, boolean alt) {
        if (hover) g.fill(x, y, x + w, y + h, 0x33FFFFFF);
        else if (alt) g.fill(x, y, x + w, y + h, 0x22FFFFFF);
    }

    /** Tête (visage du skin) d'un joueur — skin par défaut si le joueur est hors ligne. */
    public static void playerHead(GuiGraphics g, java.util.UUID id, int x, int y, int size) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        var info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(id) : null;
        var skin = info != null ? info.getSkinLocation() : net.minecraft.client.resources.DefaultPlayerSkin.getDefaultSkin(id);
        net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, skin, x, y, size);
    }
}
