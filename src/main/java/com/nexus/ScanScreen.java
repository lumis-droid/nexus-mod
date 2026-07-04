package com.nexus;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

/** Fenêtre de la Station de scan : fiche détaillée d'un Microp (génome + gènes cachés + lignée + arbre). */
public class ScanScreen extends Screen {
    private static final int W = 262, H = 258;
    private static final int[] RARITY_ARGB = { 0xFF9AA0AE, 0xFF5FCf6A, 0xFF49B4FF, 0xFFC062E6, 0xFFF3A927 };

    private final int gene, alA, alB, level, happy, parentA, parentB, generation;
    private final int[] grands;
    private final boolean inbred, baby;
    private final int maladie;
    private final String name;
    private Microbe demo;

    public ScanScreen(int gene, int alA, int alB, int level, int happy, String name,
                      int parentA, int parentB, int[] grands, int generation, boolean inbred, boolean baby, int maladie) {
        super(Component.literal("Scan Microp"));
        this.gene = gene; this.alA = alA; this.alB = alB; this.level = level; this.happy = happy;
        this.name = name == null ? "" : name;
        this.parentA = parentA; this.parentB = parentB; this.grands = grands;
        this.generation = generation; this.inbred = inbred; this.baby = baby; this.maladie = maladie;
    }
    public static void open(int gene, int alA, int alB, int level, int happy, String name,
                            int parentA, int parentB, int[] grands, int generation, boolean inbred, boolean baby, int maladie) {
        Minecraft.getInstance().setScreen(new ScanScreen(gene, alA, alB, level, happy, name, parentA, parentB, grands, generation, inbred, baby, maladie));
    }

    private int x0() { return (width - W) / 2; }
    private int y0() { return (height - H) / 2; }

    private Microbe demo() {
        if (demo == null && Minecraft.getInstance().level != null) {
            Microbe m = NexusMod.MICROBE.get().create(Minecraft.getInstance().level);
            if (m != null) { m.applyGenome(gene); m.setMicropLevel(Math.max(1, level)); m.setHappiness(happy); m.setBaby(baby ? Microbe.BABY_TICKS : 0); }
            demo = m;
        }
        return demo;
    }

    private static String describe(int g) {
        if (g < 0) return "§8?";
        String s = MicrobeData.NAMES[Genome.color(g)];
        String tr = Genome.traitsLabel(g);
        if (!tr.isEmpty()) s += " (" + tr + ")";
        if (Genome.shiny(g)) s += " §e✦";
        return "§f" + s;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Fermer"), b -> onClose())
                .bounds(x0() + W - 72, y0() + H - 24, 62, 16).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int x = x0(), y = y0();
        int rare = Genome.rarity(gene), accentArgb = RARITY_ARGB[rare];
        NexusUi.panel(g, this.font, x, y, W, H, accentArgb, "§f§l⌕ Station de scan");
        String rl = Genome.RARITY_COLORS[rare] + "✦ " + Genome.RARITY_NAMES[rare];
        g.drawString(this.font, rl, x + W - 10 - this.font.width(rl), y + 6, 0xFFFFFFFF, false);

        int col = Genome.color(gene);

        int vx0 = x + 10, vy0 = y + 28, vx1 = x + 108, vy1 = y + H - 12;
        g.fillGradient(vx0, vy0, vx1, vy1, 0xFF241A44, 0xFF0C0820);
        g.fill(vx0, vy0, vx1, vy0 + 1, accentArgb);
        int px = (vx0 + vx1) / 2, py = vy1 - 20;
        if (demo() != null)
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, px, py, 44, px - mx, (vy0 + 46) - my, demo());

        int sx = x + 120, sy = y + 28, line = 12;
        if (!name.isEmpty()) { stat(g, sx, sy, "Nom", "§b" + name); sy += line; }
        stat(g, sx, sy, "Couleur", "§f" + MicrobeData.NAMES[col] + (Genome.shiny(gene) ? " §e✦" : "")
                + (baby ? " §d(bébé)" : "") + (maladie > 0 ? " §2☠ " + Microbe.MALADIE_NOMS[maladie] : "")); sy += line;
        String traitsL = Genome.traitsLabel(gene);
        stat(g, sx, sy, "Traits", traitsL.isEmpty() ? "§8aucun" : "§b" + traitsL); sy += line;
        stat(g, sx, sy, "Motif", "§f" + Genome.PATTERN_NAMES[Genome.pattern(gene)]); sy += line;
        stat(g, sx, sy, "Taille", "§f" + Genome.SIZE_NAMES[Genome.size(gene)]); sy += line;
        stat(g, sx, sy, "Caractère", "§f" + Genome.TEMPER_NAMES[Genome.temper(gene)]); sy += line;

        java.util.List<String> carried = Genome.carried(alA, alB);
        if (!carried.isEmpty()) { stat(g, sx, sy, "Porteur", "§d" + String.join("§7, §d", carried)); sy += line; }
        sy += 3;

        NexusUi.section(g, this.font, sx, sy, W - 130, "Lignée"); sy += line;
        stat(g, sx, sy, "Génér.", "§f" + generation + (inbred ? "  §c⚠ Consanguin" : "")); sy += line;
        if (parentA != -1 || parentB != -1) {
            stat(g, sx, sy, "Parents", describe(parentA) + " §7× " + describe(parentB)); sy += line;
            boolean anyGrand = false;
            for (int gp : grands) if (gp != -1) { anyGrand = true; break; }
            if (anyGrand) {
                stat(g, sx, sy, "Gds-par. A", describe(grands[0]) + " §7× " + describe(grands[1])); sy += line;
                stat(g, sx, sy, "Gds-par. B", describe(grands[2]) + " §7× " + describe(grands[3])); sy += line;
            }
        } else { stat(g, sx, sy, "Parents", "§8sauvage"); sy += line; }

        int by = y + H - 44, bw = W - 130;
        bar(g, sx, by, bw, level / (float) Microbe.MAX_LEVEL, 0xFF4CD964, "Niveau §a" + level + "§7/" + Microbe.MAX_LEVEL + (level >= Microbe.MAX_LEVEL ? " §6⭐ Vétéran" : ""));
        bar(g, sx, by + 20, bw, happy / 100f, 0xFFE05CC0, "Bonheur §d" + happy + "%");

        super.render(g, mx, my, pt);
    }

    private void stat(GuiGraphics g, int x, int y, String k, String v) {
        g.drawString(this.font, "§7" + k, x, y, 0xFFFFFFFF, false);
        g.drawString(this.font, v, x + 52, y, 0xFFFFFFFF, false);
    }

    private void bar(GuiGraphics g, int x, int y, int w, float frac, int fill, String label) {
        NexusUi.bar(g, this.font, x, y, w, frac, fill, label);
    }

    @Override public boolean isPauseScreen() { return false; }
}
