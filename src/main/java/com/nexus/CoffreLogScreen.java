package com.nexus;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Le journal d'un conteneur, version enquêteur : vue Journal (chronologie avec séparateurs par jour,
 *  têtes de skin, liseré coloré par action) + vue Bilan (totaux par joueur, détail au survol),
 *  filtres, recherche joueur/objet, barre de défilement draggable, date exacte au survol. */
public class CoffreLogScreen extends Screen {
    private static final int W = 420, LIGNE_H = 16, LIGNES = 12, LIGNE_B = 24, LIGNES_B = 8, LIST_Y = 58;

    private final CoffreLogPacket data;
    private final List<CoffreLogData.Entree> vue = new ArrayList<>();
    private final List<Object> lignes = new ArrayList<>();
    private final List<Bilan> bilans = new ArrayList<>();
    private final int totalPris, totalDepose;

    private int mode = 0;
    private int filtre = 0;
    private int scroll = 0;
    private boolean scrollDrag = false;
    private EditBox recherche;
    private String rechercheTexte = "";

    private static final String[] MODES = { "Journal", "Bilan" };
    private static final String[] FILTRES = { "Tout", "Pris", "Déposé", "Passages" };

    private record Bilan(String joueur, int pris, int depose, int visites, long dernier,
                         Map<String, Integer> prisItems, Map<String, Integer> deposeItems) {}

    public CoffreLogScreen(CoffreLogPacket data) {
        super(Component.literal("Journal du conteneur"));
        this.data = data;
        vue.addAll(data.entrees);
        Collections.reverse(vue);

        Map<String, int[]> compte = new LinkedHashMap<>();
        Map<String, Long> derniers = new HashMap<>();
        Map<String, Map<String, Integer>> prisM = new HashMap<>(), depM = new HashMap<>();
        int tp = 0, td = 0;
        for (var e : data.entrees) {
            int[] c = compte.computeIfAbsent(e.joueur(), k -> new int[3]);
            derniers.merge(e.joueur(), e.temps(), Math::max);
            switch (e.type()) {
                case 2 -> { c[0] += e.nb(); tp += e.nb(); prisM.computeIfAbsent(e.joueur(), k -> new LinkedHashMap<>()).merge(e.item(), e.nb(), Integer::sum); }
                case 3 -> { c[1] += e.nb(); td += e.nb(); depM.computeIfAbsent(e.joueur(), k -> new LinkedHashMap<>()).merge(e.item(), e.nb(), Integer::sum); }
                case 0, 6 -> c[2]++;
            }
        }
        totalPris = tp; totalDepose = td;
        for (var en : compte.entrySet())
            bilans.add(new Bilan(en.getKey(), en.getValue()[0], en.getValue()[1], en.getValue()[2],
                    derniers.getOrDefault(en.getKey(), 0L),
                    prisM.getOrDefault(en.getKey(), Map.of()), depM.getOrDefault(en.getKey(), Map.of())));
        bilans.sort((a, b) -> Long.compare(b.dernier(), a.dernier()));
        reconstruit();
    }
    public static void open(CoffreLogPacket data) {
        Minecraft.getInstance().setScreen(new CoffreLogScreen(data));
    }

    private int panelH() { return LIST_Y + LIGNES * LIGNE_H + 38; }
    private int x0() { return (width - W) / 2; }
    private int y0() { return (height - panelH()) / 2; }
    private int listY() { return y0() + LIST_Y; }
    private int listH() { return LIGNES * LIGNE_H; }

    @Override
    protected void init() {
        clearWidgets();
        recherche = new EditBox(font, x0() + W - 110, y0() + 39, 100, 14, Component.literal("recherche"));
        recherche.setHint(Component.literal("§8chercher…"));
        recherche.setValue(rechercheTexte);
        recherche.setResponder(t -> { rechercheTexte = t; scroll = 0; reconstruit(); });
        addRenderableWidget(recherche);
        addRenderableWidget(Button.builder(Component.literal("Fermer"), b -> onClose())
                .bounds(x0() + W - 66, y0() + panelH() - 26, 58, 18).build());
    }


    private String q() { return rechercheTexte.trim().toLowerCase(); }

    private boolean matche(CoffreLogData.Entree e) {
        if (filtre == 1 && e.type() != 2) return false;
        if (filtre == 2 && e.type() != 3) return false;
        if (filtre == 3 && (e.type() == 2 || e.type() == 3)) return false;
        String q = q();
        if (q.isEmpty()) return true;
        if (e.joueur().toLowerCase().contains(q)) return true;
        return !e.item().isEmpty() && nomItem(e.item()).toLowerCase().contains(q);
    }

    private void reconstruit() {
        lignes.clear();
        String jour = null;
        for (var e : vue) {
            if (!matche(e)) continue;
            String j = jourDe(e.temps());
            if (!j.equals(jour)) { lignes.add(j); jour = j; }
            lignes.add(e);
        }
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    private List<Bilan> bilansFiltres() {
        String q = q();
        if (q.isEmpty()) return bilans;
        List<Bilan> l = new ArrayList<>();
        for (Bilan b : bilans) if (b.joueur().toLowerCase().contains(q)) l.add(b);
        return l;
    }

    private int maxScroll() {
        int total = mode == 0 ? lignes.size() : bilansFiltres().size();
        int vis = mode == 0 ? LIGNES : LIGNES_B;
        return Math.max(0, total - vis);
    }


    private int tabW(String s) { return font.width(s) + 12; }

    /** Zones cliquables : {x, w, code} — codes 0/1 = mode, 10..13 = filtre. */
    private List<int[]> zonesTabs() {
        List<int[]> z = new ArrayList<>();
        int x = x0() + 10;
        for (int i = 0; i < MODES.length; i++) { z.add(new int[]{ x, tabW(MODES[i]), i }); x += tabW(MODES[i]) + 3; }
        if (mode == 0) {
            x += 10;
            for (int i = 0; i < FILTRES.length; i++) { z.add(new int[]{ x, tabW(FILTRES[i]), 10 + i }); x += tabW(FILTRES[i]) + 3; }
        }
        return z;
    }

    private void tab(GuiGraphics g, int x, int y, String label, boolean actif, boolean hover) {
        int w = tabW(label);
        g.fill(x, y, x + w, y + 14, actif ? 0xFF6A56B8 : hover ? 0xFF3A2C68 : 0xFF241748);
        g.fill(x, y + 13, x + w, y + 14, actif ? 0xFFF3A927 : 0xFF120C24);
        g.drawString(font, (actif ? "§f" : "§7") + label, x + 6, y + 3, 0xFFFFFF, false);
    }


    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn == 0) {
            int ty = y0() + 39;
            for (int[] z : zonesTabs())
                if (mx >= z[0] && mx <= z[0] + z[1] && my >= ty && my <= ty + 14) {
                    if (z[2] < 10) mode = z[2]; else filtre = z[2] - 10;
                    scroll = 0;
                    reconstruit();
                    return true;
                }
            if (maxScroll() > 0 && mx >= x0() + W - 16 && mx <= x0() + W - 8
                    && my >= listY() && my <= listY() + listH()) {
                scrollDrag = true;
                mouseDragged(mx, my, 0, 0, 0);
                return true;
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (scrollDrag && maxScroll() > 0) {
            float frac = (float) (my - listY() - 8) / (listH() - 16);
            scroll = Mth.clamp(Math.round(frac * maxScroll()), 0, maxScroll());
            return true;
        }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        scrollDrag = false;
        return super.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll = Mth.clamp(scroll + (delta < 0 ? 3 : -3), 0, maxScroll());
        return true;
    }


    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int x = x0(), y = y0();
        NexusUi.panel(g, font, x, y, W, panelH(), NexusUi.VIOLET, "§d§l✦ Journal — " + (data.existe ? data.nom : "?"));

        if (!data.existe) {
            g.drawCenteredString(font, "§8Aucun journal ici (conteneur d'entité ou privé).", x + W / 2, y + LIST_Y + 40, 0x888888);
            super.render(g, mx, my, pt);
            return;
        }

        g.drawString(font, "§7En §f" + data.pos.getX() + " " + data.pos.getY() + " " + data.pos.getZ()
                + " §8· §7" + data.entrees.size() + " action" + (data.entrees.size() > 1 ? "s" : "")
                + " §8· §c▲ " + totalPris + " sortis §8· §a▼ " + totalDepose + " déposés", x + 10, y + 26, 0xFFFFFF, false);

        int ty = y + 39;
        for (int[] z : zonesTabs()) {
            boolean actif = z[2] < 10 ? mode == z[2] : filtre == z[2] - 10;
            boolean hover = mx >= z[0] && mx <= z[0] + z[1] && my >= ty && my <= ty + 14;
            tab(g, z[0], ty, z[2] < 10 ? MODES[z[2]] : FILTRES[z[2] - 10], actif, hover);
        }

        if (mode == 0) rendJournal(g, mx, my);
        else rendBilan(g, mx, my);

        rendScrollbar(g, mx, my);
        g.drawCenteredString(font, "§8▲ sorti · ▼ déposé · survolez une ligne pour la date exacte",
                x + W / 2, y + panelH() - 22, 0x888888);
        super.render(g, mx, my, pt);
        rendTooltips(g, mx, my);
    }

    private void rendJournal(GuiGraphics g, int mx, int my) {
        int x = x0();
        long now = System.currentTimeMillis();
        if (lignes.isEmpty())
            g.drawCenteredString(font, "§8Rien à signaler" + (q().isEmpty() && filtre == 0 ? " pour l'instant." : " avec ces filtres."),
                    x + W / 2, listY() + 40, 0x888888);

        int visibles = Math.min(LIGNES, lignes.size() - scroll);
        for (int i = 0; i < visibles; i++) {
            Object o = lignes.get(scroll + i);
            int ry = listY() + i * LIGNE_H;
            if (o instanceof String sep) {
                NexusUi.section(g, font, x + 40, ry + 4, W - 80, sep);
                continue;
            }
            CoffreLogData.Entree en = (CoffreLogData.Entree) o;
            boolean hover = mx >= x + 8 && mx <= x + W - 18 && my >= ry && my <= ry + LIGNE_H;
            NexusUi.row(g, x + 8, ry, W - 26, LIGNE_H, hover, i % 2 == 0);
            g.fill(x + 8, ry + 1, x + 10, ry + LIGNE_H - 1, stripCouleur(en.type()));

            g.drawString(font, "§8" + fmtDelta(now - en.temps()), x + 14, ry + 4, 0xFFFFFF, false);
            PlayerFaceRenderer.draw(g, skinDe(en.joueur()), x + 74, ry + 4, 8);
            g.drawString(font, "§f" + font.plainSubstrByWidth(en.joueur(), 66), x + 86, ry + 4, 0xFFFFFF, false);

            int ax = x + 158;
            switch (en.type()) {
                case 0 -> g.drawString(font, "§7a ouvert le conteneur", ax, ry + 4, 0xFFFFFF, false);
                case 1 -> g.drawString(font, "§8a refermé", ax, ry + 4, 0xFFFFFF, false);
                case 6 -> g.drawString(font, "§7a jeté un coup d'œil §8(" + en.nb() + " s, rien touché)", ax, ry + 4, 0xFFFFFF, false);
                case 4 -> g.drawString(font, "§d■ a posé le conteneur", ax, ry + 4, 0xFFFFFF, false);
                case 5 -> g.drawString(font, "§c§l✖ A DÉTRUIT LE CONTENEUR", ax, ry + 4, 0xFFFFFF, false);
                case 2, 3 -> {
                    ItemStack st = stackDe(en.item());
                    var pose = g.pose();
                    pose.pushPose();
                    pose.translate(ax, ry + 1, 0);
                    pose.scale(0.8f, 0.8f, 1f);
                    g.renderItem(st, 0, 0);
                    pose.popPose();
                    String txt = (en.type() == 2 ? "§c▲ pris §f" : "§a▼ déposé §f") + en.nb() + " × " + nomItem(en.item());
                    g.drawString(font, font.plainSubstrByWidth(txt, W - (ax - x) - 34), ax + 15, ry + 4, 0xFFFFFF, false);
                }
            }
        }
    }

    private void rendBilan(GuiGraphics g, int mx, int my) {
        int x = x0();
        long now = System.currentTimeMillis();
        List<Bilan> l = bilansFiltres();
        if (l.isEmpty())
            g.drawCenteredString(font, "§8Aucun joueur à afficher.", x + W / 2, listY() + 40, 0x888888);

        int visibles = Math.min(LIGNES_B, l.size() - scroll);
        for (int i = 0; i < visibles; i++) {
            Bilan b = l.get(scroll + i);
            int ry = listY() + i * LIGNE_B;
            boolean hover = mx >= x + 8 && mx <= x + W - 18 && my >= ry && my <= ry + LIGNE_B;
            NexusUi.row(g, x + 8, ry, W - 26, LIGNE_B - 2, hover, i % 2 == 0);
            boolean suspect = b.pris() > 16 && b.pris() > b.depose() * 3;
            g.fill(x + 8, ry + 1, x + 10, ry + LIGNE_B - 3, suspect ? 0xFFCC4444 : 0xFF55516A);

            PlayerFaceRenderer.draw(g, skinDe(b.joueur()), x + 15, ry + 4, 14);
            g.drawString(font, "§f§l" + font.plainSubstrByWidth(b.joueur(), 96), x + 35, ry + 2, 0xFFFFFF, false);
            g.drawString(font, "§c▲ " + b.pris() + " §8· §a▼ " + b.depose() + " §8· §7" + b.visites()
                    + " visite" + (b.visites() > 1 ? "s" : "") + (suspect ? " §8· §c⚠ à surveiller" : ""),
                    x + 35, ry + 12, 0xFFFFFF, false);
            String ago = "§8" + fmtDelta(now - b.dernier());
            g.drawString(font, ago, x + W - 30 - font.width(fmtDelta(now - b.dernier())), ry + 7, 0xFFFFFF, false);
        }
    }

    private void rendScrollbar(GuiGraphics g, int mx, int my) {
        if (maxScroll() <= 0) return;
        int x = x0(), sbX = x + W - 16, sbY = listY(), sbH = listH();
        int total = (mode == 0 ? lignes.size() : bilansFiltres().size());
        int vis = mode == 0 ? LIGNES : LIGNES_B;
        g.fill(sbX, sbY, sbX + 6, sbY + sbH, 0xFF0A0718);
        int thumbH = Math.max(14, sbH * vis / total);
        int thumbY = sbY + (int) ((sbH - thumbH) * (float) scroll / maxScroll());
        boolean hover = scrollDrag || (mx >= sbX && mx <= sbX + 6 && my >= sbY && my <= sbY + sbH);
        g.fill(sbX, thumbY, sbX + 6, thumbY + thumbH, hover ? 0xFFF3A927 : 0xFF6A56B8);
    }

    private void rendTooltips(GuiGraphics g, int mx, int my) {
        int x = x0();
        if (my < listY() || mx < x + 8 || mx > x + W - 18) return;
        if (mode == 0) {
            int i = (my - listY()) / LIGNE_H;
            if (my >= listY() + LIGNES * LIGNE_H || scroll + i >= lignes.size()) return;
            if (lignes.get(scroll + i) instanceof CoffreLogData.Entree en)
                g.renderTooltip(font, Component.literal("§7" + fmtExact(en.temps())), mx, my);
        } else {
            int i = (my - listY()) / LIGNE_B;
            List<Bilan> l = bilansFiltres();
            if (my >= listY() + LIGNES_B * LIGNE_B || scroll + i >= l.size()) return;
            Bilan b = l.get(scroll + i);
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal("§f§l" + b.joueur() + " §8— dernier passage " + fmtDelta(System.currentTimeMillis() - b.dernier())));
            detailTip(tip, "§c▲ Sorti du coffre :", b.prisItems());
            detailTip(tip, "§a▼ Déposé :", b.deposeItems());
            if (b.prisItems().isEmpty() && b.deposeItems().isEmpty())
                tip.add(Component.literal("§8N'a rien pris ni déposé."));
            g.renderComponentTooltip(font, tip, mx, my);
        }
    }

    private void detailTip(List<Component> tip, String titre, Map<String, Integer> items) {
        if (items.isEmpty()) return;
        tip.add(Component.literal(titre));
        int n = 0;
        for (var e : items.entrySet()) {
            if (++n > 6) { tip.add(Component.literal("§8   … et " + (items.size() - 6) + " autres")); break; }
            tip.add(Component.literal("§7   " + e.getValue() + " × " + nomItem(e.getKey())));
        }
    }


    private static int stripCouleur(byte t) {
        return switch (t) {
            case 2 -> 0xFFCC4444;
            case 3 -> 0xFF4FBF5F;
            case 4 -> 0xFFB05CE0;
            case 5 -> 0xFFFF2222;
            default -> 0xFF55516A;
        };
    }

    private static ItemStack stackDe(String id) {
        Item it = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(id));
        return it == null ? ItemStack.EMPTY : new ItemStack(it);
    }

    private static final Map<String, String> NOMS = new HashMap<>();
    private static String nomItem(String id) {
        return NOMS.computeIfAbsent(id, k -> {
            ItemStack st = stackDe(k);
            return st.isEmpty() ? k : st.getHoverName().getString();
        });
    }

    private static ResourceLocation skinDe(String nom) {
        var mc = Minecraft.getInstance();
        if (mc.getConnection() != null) {
            var info = mc.getConnection().getPlayerInfo(nom);
            if (info != null) return info.getSkinLocation();
        }
        return DefaultPlayerSkin.getDefaultSkin(UUID.nameUUIDFromBytes(("OfflinePlayer:" + nom).getBytes(StandardCharsets.UTF_8)));
    }

    private static String jourDe(long ms) {
        LocalDate d = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate now = LocalDate.now();
        if (d.equals(now)) return "Aujourd'hui";
        if (d.equals(now.minusDays(1))) return "Hier";
        return String.format("Le %02d/%02d", d.getDayOfMonth(), d.getMonthValue());
    }

    private static String fmtExact(long ms) {
        return new SimpleDateFormat("'Le' dd/MM/yyyy 'à' HH:mm:ss").format(new Date(ms));
    }

    private static String fmtDelta(long ms) {
        long s = Math.max(0, ms / 1000);
        if (s < 5) return "à l'instant";
        if (s < 60) return "il y a " + s + " s";
        if (s < 3600) return "il y a " + (s / 60) + " min";
        if (s < 86400) return "il y a " + (s / 3600) + " h";
        return "il y a " + (s / 86400) + " j";
    }

    @Override public boolean isPauseScreen() { return false; }
}
