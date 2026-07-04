package com.nexus;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Boutique 3.0 : onglets par catégorie + cartes d'articles (icône, nom, coûts colorés, bouton). */
public class BoutiqueScreen extends Screen {
    private static final int W = 340, CARD_W = 156, CARD_H = 44, GAP = 6;
    private final List<Button> buyButtons = new ArrayList<>();
    private final List<Integer> shown = new ArrayList<>();
    private int tab = 0;

    public BoutiqueScreen() { super(Component.literal("Boutique")); }
    public static void open() { Minecraft.getInstance().setScreen(new BoutiqueScreen()); }

    private int rowsShown() { return (shown.size() + 1) / 2; }
    private int panelH() { return 52 + rowsShown() * (CARD_H + GAP) + 30; }
    private int x0() { return (this.width - W) / 2; }
    private int y0() { return Math.max(8, (this.height - panelH()) / 2); }

    private static int owned(Item item) {
        Player p = Minecraft.getInstance().player;
        if (p == null) return 0;
        int n = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) n += inv.getItem(i).getCount();
        return n;
    }
    private static boolean affordable(Boutique.Article a) {
        return owned(a.costA().get()) >= a.nA() && owned(a.costB().get()) >= a.nB();
    }

    private int cardX(int i) { return x0() + 10 + (i % 2) * (CARD_W + 8); }
    private int cardY(int i) { return y0() + 48 + (i / 2) * (CARD_H + GAP); }

    @Override
    protected void init() {
        clearWidgets();
        buyButtons.clear();
        shown.clear();
        for (int i = 0; i < Boutique.ARTICLES.size(); i++)
            if (Boutique.ARTICLES.get(i).cat() == tab) shown.add(i);
        int tw = (W - 20) / Boutique.CATS.length;
        for (int c = 0; c < Boutique.CATS.length; c++) {
            final int cat = c;
            Button b = Button.builder(Component.literal((c == tab ? "§6§l" : "§7") + Boutique.CATS[c]), btn -> { tab = cat; init(); })
                    .bounds(x0() + 10 + c * tw, y0() + 24, tw - 3, 18).build();
            b.active = c != tab;
            addRenderableWidget(b);
        }
        for (int i = 0; i < shown.size(); i++) {
            final int idx = shown.get(i);
            Button b = Button.builder(Component.literal("§aOK"), btn -> NexusNetwork.sendBoutiqueBuy(idx))
                    .bounds(cardX(i) + CARD_W - 32, cardY(i) + CARD_H - 24, 26, 18).build();
            buyButtons.add(addRenderableWidget(b));
        }
        addRenderableWidget(Button.builder(Component.literal("Fermer"), b -> onClose())
                .bounds(x0() + W / 2 - 40, y0() + panelH() - 26, 80, 18).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int x = x0(), y = y0(), h = panelH();
        NexusUi.panel(g, this.font, x, y, W, h, NexusUi.OR, "§6§l✦ Boutique des Microps ✦");

        for (int i = 0; i < shown.size(); i++) {
            Boutique.Article a = Boutique.ARTICLES.get(shown.get(i));
            int cx = cardX(i), cy = cardY(i);
            boolean ok = affordable(a);
            buyButtons.get(i).active = ok;
            boolean hover = mx >= cx && mx < cx + CARD_W && my >= cy && my < cy + CARD_H;
            g.fill(cx, cy, cx + CARD_W, cy + CARD_H, hover ? 0xFF2A1E52 : 0xFF1E1540);
            g.fill(cx, cy, cx + 3, cy + CARD_H, ok ? NexusUi.VERT : 0xFF555566);
            g.renderItem(new ItemStack(a.result().get()), cx + 8, cy + 5);
            g.drawString(this.font, "§f" + Boutique.label(a), cx + 28, cy + 5, 0xFFFFFF, false);
            int px = cx + 28;
            px = cost(g, px, cy + 18, a.costA().get(), a.nA());
            g.drawString(this.font, "§8+", px, cy + 19, 0xFFFFFF, false); px += 8;
            cost(g, px, cy + 18, a.costB().get(), a.nB());
        }
        g.drawCenteredString(this.font, "§8Paie avec les objets de ton inventaire.", x + W / 2, y + h - 42, 0x888888);
        super.render(g, mx, my, pt);
    }

    /** Dessine un coût (icône réduite + « n/possédé ») et renvoie le x suivant. */
    private int cost(GuiGraphics g, int cx, int cy, Item item, int need) {
        var pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy + 1, 0);
        pose.scale(0.55f, 0.55f, 1f);
        g.renderItem(new ItemStack(item), 0, 0);
        pose.popPose();
        int have = owned(item);
        String txt = (have >= need ? "§a" : "§c") + need + "§7/" + Math.min(have, 999);
        g.drawString(this.font, txt, cx + 11, cy + 1, 0xFFFFFF, false);
        return cx + 11 + this.font.width(txt) + 5;
    }

    @Override public boolean isPauseScreen() { return false; }
}
