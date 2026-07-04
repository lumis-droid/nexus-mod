package com.nexus;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

/** Carnet à Microps : livre ouvert à onglets — Collection (5 couleurs + traits), Objectifs, Guide (+ stats). */
public class CarnetScreen extends Screen {
    private static final int W = 320, H = 214;
    private static final int LEATHER = 0xFF6B3F28, LEATHER_D = 0xFF40251A, PAGE = 0xFFF1EAD0, PAGE_SH = 0xFFE2D8B6, SPINE = 0xFF552F1C;
    private static final int[] COL = { 0xFFE0413A, 0xFF49C24A, 0xFF3A78E0, 0xFFE8D23A, 0xFFC44AE0, 0xFF9AA0AE, 0xFFEFE9A8, 0xFF8F8B84 };
    private static final int ENTRIES = 8;
    private static final String[] NOMS = { "Rouge", "Vert", "Bleu", "Jaune", "Violet", "Otarie", "Luciole", "Caillou" };
    private static final int ROW0 = 36, ROWH = 20;

    private static final String[][] GUIDE = {
        { "§0§lLes couleurs",
          "§85 couleurs : §4Rouge§8,",
          "§2Vert§8, §1Bleu§8, §6Jaune§8,",
          "§5Violet§8.",
          "",
          "§0À la ponte :",
          "§4R§8 + §1B§8 = §5Violet",
          "§1B§8 + §6J§8 = §2Vert",
          "§4R§8 + §2V§8 = §6Jaune",
          "§8Sinon : la couleur",
          "§8d'un parent." },
        { "§0§lLes traits",
          "§8Cumulables sur toute",
          "§8couleur :",
          "§3• Queue / Ventre",
          "§3  (Otarie)",
          "§3• Lueur / Lanterne",
          "§3  (Luciole)",
          "§3• Carapace / Cornes",
          "§3  (Caillou)",
          "§0Hérédité : 1 parent",
          "§0= 40 %, 2 = 80 %." },
        { "§0§lMicrops à part",
          "§8Réunis les 2 traits",
          "§8d'une espèce : le",
          "§8petit DEVIENT ce",
          "§8Microp (robe dédiée).",
          "",
          "§0Dans la nature :",
          "§8• Otarie : le jour",
          "§8• Luciole : la nuit",
          "§8• Caillou : pluie",
          "§8  et grottes" },
        { "§0§lLes maladies",
          "§8Un Microp négligé",
          "§8attrape parfois :",
          "§2• Rhume des spores",
          "§8  (éternue, ralenti)",
          "§5• Fièvre lunaire",
          "§8  (insomnie la nuit)",
          "",
          "§0Remède§8 : guérit tout.",
          "§0Vitamine§8 : protège 1 j.",
          "§8Carapace : immunisé !" },
        { "§0§lMotifs & taille",
          "§8Motifs (taches,",
          "§8rayures, marbré) :",
          "§5RÉCESSIFS§8 — il faut",
          "§82 parents porteurs.",
          "§8Le scan révèle les",
          "§8porteurs cachés.",
          "",
          "§8Taille = moyenne",
          "§8des parents (±1)." },
        { "§0§lCaractères",
          "§8• §0Calme§8 : serein",
          "§8• §0Joueur§8 : ballon,",
          "§8  toboggan (+XP)",
          "§8• §0Glouton§8 : mange +,",
          "§8  produit +",
          "§8• §0Timide§8 : lent",
          "§8• §0Vif§8 : rapide",
          "",
          "§8Visible au scan." },
        { "§0§lShiny & famille",
          "§6✦ Shiny§8 : tiré à la",
          "§8ponte. Bonheur des",
          "§8parents = + de chance.",
          "",
          "§4Consanguinité :",
          "§8bonheur max 60,",
          "§8maladies +, muta ×2.",
          "§8Le Nid te prévient",
          "§8AVANT le croisement." },
        { "§0§lLa boucle d'élevage",
          "§81. Gamelle + Crocs",
          "§82. Heureux = §damoureux",
          "§83. Parade → §0œuf",
          "§84. Éclosion : près d'un",
          "§8   §0Incubateur§8 posé !",
          "§85. Bébé (~5 min)",
          "",
          "§8Le §0Nid§8 = croisement",
          "§8choisi + prédictions." } };

    private final int[] counts, shiny;
    private final int patterns, traitsSeen;
    private final int[] objectifs;
    private final int claimed;
    private final int[] stats;
    private final Microbe[] demo = new Microbe[ENTRIES];
    private int selected = -1;
    private int tab = 0;
    private int guidePage = 0;
    private final List<Button> claimButtons = new ArrayList<>();
    private Button prevBtn, nextBtn;

    public CarnetScreen(int[] counts, int[] shiny, int patterns, int traitsSeen, int[] objectifs, int claimed, int[] stats) {
        super(Component.literal("Carnet à Microps"));
        this.counts = counts; this.shiny = shiny; this.patterns = patterns; this.traitsSeen = traitsSeen;
        this.objectifs = objectifs; this.claimed = claimed; this.stats = stats;
    }
    public static void open(int[] counts, int[] shiny, int patterns, int traitsSeen, int[] objectifs, int claimed, int[] stats) {
        Minecraft.getInstance().setScreen(new CarnetScreen(counts, shiny, patterns, traitsSeen, objectifs, claimed, stats));
    }

    private int x0() { return (this.width - W) / 2; }
    private int y0() { return (this.height - H) / 2; }
    private int spine() { return x0() + W / 2; }

    private Microbe demo(int i) {
        if (demo[i] == null && Minecraft.getInstance().level != null) {
            Microbe m = NexusMod.MICROBE.get().create(Minecraft.getInstance().level);
            if (m != null) {
                if (i == 5) m.applyGenome(Genome.pack(2, shiny[i] > 0, 0, 2, 3, 0, Genome.T_QUEUE | Genome.T_VENTRE));
                else if (i == 6) m.applyGenome(Genome.pack(3, shiny[i] > 0, 0, 3, 3, 0, Genome.T_LUEUR | Genome.T_LANTERNE));
                else if (i == 7) m.applyGenome(Genome.pack(0, shiny[i] > 0, 0, 0, 3, 0, Genome.T_CARAPACE | Genome.T_ROC));
                else { m.setColor(i); m.setShiny(shiny[i] > 0); }
            }
            demo[i] = m;
        }
        return demo[i];
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Fermer"), b -> onClose())
                .bounds(x0() + W - 76, y0() + H - 24, 66, 18).build());
        prevBtn = addRenderableWidget(Button.builder(Component.literal("‹"), b -> { guidePage = Math.max(0, guidePage - 1); majGuide(); })
                .bounds(x0() + 12, y0() + H - 24, 20, 18).build());
        nextBtn = addRenderableWidget(Button.builder(Component.literal("›"), b -> { guidePage = Math.min(maxPage() - 1, guidePage + 1); majGuide(); })
                .bounds(x0() + 36, y0() + H - 24, 20, 18).build());
        claimButtons.clear();
        int n = Math.min(Objectifs.LISTE.size(), objectifs.length);
        for (int i = 0; i < n; i++) {
            final int idx = i;
            int col = i < (n + 1) / 2 ? 0 : 1;
            int row = col == 0 ? i : i - (n + 1) / 2;
            int bx = col == 0 ? spine() - 38 : x0() + W - 40;
            int by = y0() + 40 + row * 24;
            claimButtons.add(addRenderableWidget(Button.builder(Component.literal("§aOK"), btn -> NexusNetwork.sendClaimObjectif(idx))
                    .bounds(bx, by, 26, 14).build()));
        }
        setTab(tab);
    }

    /** Nombre de doubles pages du guide (la dernière contient les Stats à droite). */
    private int maxPage() { return (GUIDE.length + 2) / 2; }

    private void majGuide() {
        prevBtn.visible = nextBtn.visible = tab == 2;
        prevBtn.active = guidePage > 0;
        nextBtn.active = guidePage < maxPage() - 1;
    }

    private void setTab(int t) {
        tab = t;
        int n = Math.min(Objectifs.LISTE.size(), objectifs.length);
        for (int i = 0; i < claimButtons.size(); i++) {
            boolean done = i < n && objectifs[i] >= Objectifs.LISTE.get(i).target();
            boolean got = (claimed & (1 << i)) != 0;
            claimButtons.get(i).visible = t == 1 && done && !got;
        }
        majGuide();
    }

    private boolean inTab(double mx, double my, int i) {
        int tx = x0() + 12 + i * 78;
        return mx >= tx && mx <= tx + 74 && my >= y0() - 16 && my <= y0() + 2;
    }

    private int rowAt(double mx, double my) {
        for (int i = 0; i < ENTRIES; i++) {
            int ry = y0() + ROW0 + i * ROWH;
            if (mx >= x0() + 12 && mx <= spine() - 10 && my >= ry - 2 && my <= ry + ROWH - 3) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        for (int i = 0; i < 3; i++) if (inTab(mx, my, i)) { setTab(i); return true; }
        if (tab == 0) {
            int r = rowAt(mx, my);
            if (r >= 0 && counts[r] > 0) { selected = r; return true; }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        this.renderBackground(g);
        int x = x0(), y = y0(), sx = spine();

        String[] tabs = { "Collection", "Objectifs", "Guide" };
        for (int i = 0; i < 3; i++) {
            int tx = x + 12 + i * 78;
            boolean actif = tab == i;
            g.fill(tx, y - 16, tx + 74, y + 2, actif ? LEATHER : LEATHER_D);
            g.fill(tx, y - 16, tx + 74, y - 15, actif ? 0xFF8A5638 : 0xFF553524);
            g.drawCenteredString(this.font, (actif ? "§f§l" : "§7") + tabs[i], tx + 37, y - 12, 0xFFFFFF);
        }
        g.fill(x - 3, y - 3, x + W + 3, y + H + 3, LEATHER_D);
        g.fill(x, y, x + W, y + H, LEATHER);
        g.fill(x + 8, y + 8, x + W - 8, y + H - 8, PAGE);
        g.fill(sx - 12, y + 8, sx - 3, y + H - 8, PAGE_SH);
        g.fill(sx + 3, y + 8, sx + 12, y + H - 8, PAGE_SH);
        g.fill(sx - 3, y + 6, sx + 3, y + H - 6, SPINE);
        String titre = tab == 0 ? "§0§lCarnet à Microps" : tab == 1 ? "§0§lObjectifs d'élevage" : "§0§lGuide de l'éleveur";
        g.drawCenteredString(this.font, titre, x + W / 2, y + 11, 0);

        switch (tab) {
            case 0 -> renderCollection(g, mx, my);
            case 1 -> renderObjectifs(g, mx, my);
            case 2 -> renderGuide(g);
        }
        super.render(g, mx, my, pt);
    }

    private void renderCollection(GuiGraphics g, int mx, int my) {
        int x = x0(), y = y0(), sx = spine();
        int distinct = 0; for (int c : counts) if (c > 0) distinct++;
        int totalShiny = 0; for (int c : shiny) totalShiny += c;
        String entete = "§7Microps : §0" + distinct + "/" + ENTRIES + (distinct >= ENTRIES ? " §6✦ COMPLET !" : "")
                + (totalShiny > 0 ? "   §6✦" + totalShiny : "");
        g.drawCenteredString(this.font, entete, x + W / 4 + 4, y + 22, 0);
        int segW = (sx - 10 - (x + 12)) / ENTRIES;
        for (int i = 0; i < ENTRIES; i++) {
            int bx = x + 12 + i * segW;
            g.fill(bx, y + 30, bx + segW - 1, y + 32, counts[i] > 0 ? COL[i] : 0xFF9C917A);
        }
        int hover = rowAt(mx, my);
        for (int i = 0; i < ENTRIES; i++) {
            int ry = y + ROW0 + i * ROWH;
            boolean found = counts[i] > 0;
            if (found && (i == hover || i == selected)) g.fill(x + 12, ry - 2, sx - 10, ry + ROWH - 4, 0x22332200);
            if (found && demo(i) != null)
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 30, ry + 16, 17, x + 30 - mx, ry + 4 - my, demo(i));
            else { g.fill(x + 22, ry + 1, x + 40, ry + 16, 0xFF000000); g.fill(x + 23, ry + 2, x + 39, ry + 15, 0xFF2A2A33); }
            int c = found ? COL[i] : 0xFF3A3A44;
            g.fill(x + 46, ry + 4, x + 54, ry + 12, 0xFF000000); g.fill(x + 47, ry + 5, x + 53, ry + 11, c);
            g.drawString(this.font, found ? "§0" + NOMS[i] : "§8???", x + 58, ry, 0, false);
            g.drawString(this.font, found ? "§7capt. : §8" + counts[i] + (shiny[i] > 0 ? " §6✦" + shiny[i] : "") : "§8non découvert", x + 58, ry + 10, 0, false);
        }

        int show = (hover >= 0 && counts[hover] > 0) ? hover : selected;
        int rcx = x + 3 * W / 4;
        if (show >= 0) {
            g.drawCenteredString(this.font, "§0§l" + NOMS[show], rcx, y + 24, 0);
            g.fillGradient(sx + 18, y + 34, x + W - 18, y + 104, 0x2823163E, 0x44100A26);
            g.fill(sx + 18, y + 103, x + W - 18, y + 104, COL[show]);
            if (demo(show) != null)
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, rcx, y + 100, 58, rcx - mx, y + 72 - my, demo(show));
            String sousTitre = show == 5 ? "§8Transmet queue & ventre" : show == 6 ? "§8Transmet lueur & lanterne"
                    : show == 7 ? "§8Transmet carapace & cornes" : "§8Se mélange aux autres couleurs";
            g.drawCenteredString(this.font, sousTitre, rcx, y + 108, 0);
            g.drawCenteredString(this.font, "§7Capturés : §0" + counts[show] + (shiny[show] > 0 ? "   §6✦ Shiny : " + shiny[show] : ""), rcx, y + 119, 0);
        } else {
            g.drawCenteredString(this.font, "§8Survole un Microp…", rcx, y + 56, 0);
        }
        int sy = y + 134;
        int motifsSeen = Integer.bitCount(patterns & ((1 << Genome.PATTERNS) - 1));
        g.drawString(this.font, "§0Motifs : §7" + motifsSeen + "/" + Genome.PATTERNS, sx + 16, sy, 0, false); sy += 11;
        for (int i = 1; i < Genome.PATTERNS; i++) {
            boolean seen = (patterns & (1 << i)) != 0;
            g.drawString(this.font, seen ? "§2✔ " + Genome.PATTERN_NAMES[i] : "§8• ???", sx + 20, sy, 0, false); sy += 10;
        }
    }

    private void renderObjectifs(GuiGraphics g, int mx, int my) {
        int x = x0(), y = y0(), sx = spine();
        int n = Math.min(Objectifs.LISTE.size(), objectifs.length);
        int done = 0;
        for (int i = 0; i < n; i++) if (objectifs[i] >= Objectifs.LISTE.get(i).target()) done++;
        g.drawCenteredString(this.font, "§7Accomplis : §0" + done + "/" + n + "  §8(survole = récompense)", x + W / 2, y + 24, 0);
        int hovered = -1;
        for (int i = 0; i < n; i++) {
            Objectifs.Objectif o = Objectifs.LISTE.get(i);
            int col = i < (n + 1) / 2 ? 0 : 1;
            int row = col == 0 ? i : i - (n + 1) / 2;
            int tx = col == 0 ? x + 14 : sx + 8;
            int ty = y + 40 + row * 24;
            boolean ok = objectifs[i] >= o.target();
            boolean got = (claimed & (1 << i)) != 0;
            if (mx >= tx - 2 && mx <= tx + 138 && my >= ty - 2 && my <= ty + 17) {
                hovered = i;
                g.fill(tx - 2, ty - 2, tx + 138, ty + 17, 0x18332200);
            }
            String check = got ? "§2✔" : ok ? "§6✦" : "§8•";
            g.drawString(this.font, check + " §0" + o.label(), tx, ty, 0, false);
            int bw = 80;
            float frac = Math.min(1f, objectifs[i] / (float) o.target());
            g.fill(tx + 8, ty + 11, tx + 8 + bw, ty + 15, 0xFF9C917A);
            g.fill(tx + 8, ty + 11, tx + 8 + (int) (bw * frac), ty + 15, got ? 0xFF4E8C46 : ok ? 0xFFC08A2A : 0xFF6B84B8);
            g.drawString(this.font, got ? "§2reçu" : ok ? "§6prêt !" : "§7" + objectifs[i] + "/" + o.target(), tx + 8 + bw + 5, ty + 9, 0, false);
        }
        if (hovered >= 0) {
            Objectifs.Objectif o = Objectifs.LISTE.get(hovered);
            var reward = new net.minecraft.world.item.ItemStack(o.reward().get(), o.rewardCount());
            g.renderTooltip(this.font, Component.literal("§6Récompense : §f" + o.rewardCount() + "× " + reward.getHoverName().getString()), mx, my);
        }
    }

    private void renderGuide(GuiGraphics g) {
        int x = x0(), y = y0(), sx = spine();
        int gauche = guidePage * 2, droite = gauche + 1;
        if (gauche < GUIDE.length) drawGuidePage(g, x + 16, y + 26, gauche);
        else drawStats(g, x + 16, y + 26);
        if (droite < GUIDE.length) drawGuidePage(g, sx + 10, y + 26, droite);
        else drawStats(g, sx + 10, y + 26);
        g.drawCenteredString(this.font, "§8— " + (guidePage + 1) + "/" + maxPage() + " —", x + W / 2, y + H - 20, 0);
    }

    private void drawGuidePage(GuiGraphics g, int tx, int ty, int page) {
        int sy = ty;
        for (String line : GUIDE[page]) {
            g.drawString(this.font, line, tx, sy, 0, false);
            sy += line.isEmpty() ? 5 : 11;
        }
    }

    private void drawStats(GuiGraphics g, int tx, int ty) {
        int sy = ty;
        g.drawString(this.font, "§0§lMes stats d'éleveur", tx, sy, 0, false); sy += 15;
        String[] noms = { "Microps capturés", "Œufs éclos", "Expéditions", "Shinies attrapés", "Microps soignés" };
        for (int i = 0; i < noms.length && i < stats.length; i++) {
            g.drawString(this.font, "§7" + noms[i] + " : §0" + stats[i], tx, sy, 0, false); sy += 12;
        }
        sy += 6;
        g.drawString(this.font, "§8Continue comme ça,", tx, sy, 0, false); sy += 10;
        g.drawString(this.font, "§8éleveur de légende !", tx, sy, 0, false);
    }

    @Override public boolean isPauseScreen() { return false; }
}
