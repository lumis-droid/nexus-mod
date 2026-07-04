package com.nexus;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Le Comptoir d'Orin, version soignée : 5 cartes de rachat (la vedette est cerclée d'or pulsant),
 *  jauge de caisse en pièces, boutons de vente dessinés maison (1 / 16 / Tout) avec survol doré. */
public class NegociantScreen extends Screen {
    private static final int W = 330, CARD_H = 34, GAP = 4, LIST_Y = 76;
    private final OpenNegociantPacket data;

    public NegociantScreen(OpenNegociantPacket data) {
        super(Component.literal("Orin, le Négociant"));
        this.data = data;
    }
    public static void open(OpenNegociantPacket data) {
        Minecraft.getInstance().setScreen(new NegociantScreen(data));
    }

    private int n() { return data.demandes.length; }
    private int panelH() { return LIST_Y + n() * (CARD_H + GAP) + 34; }
    private int x0() { return (width - W) / 2; }
    private int y0() { return (height - panelH()) / 2; }
    private int cardY(int i) { return y0() + LIST_Y + i * (CARD_H + GAP); }

    private Item itemDe(int i) { return (Item) NexusVillage.POOL[data.demandes[i]][0]; }

    private int owned(Item item) {
        Player p = Minecraft.getInstance().player;
        if (p == null) return 0;
        int total = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) total += inv.getItem(i).getCount();
        return total;
    }

    @Override
    protected void init() {
        clearWidgets();
        addRenderableWidget(Button.builder(Component.literal("Fermer"), b -> onClose())
                .bounds(x0() + W - 66, y0() + panelH() - 26, 58, 18).build());
    }

    private static final int[] QTES = { 1, 16, 999 };
    private static final String[] QTE_LABELS = { "1", "16", "Tout" };

    private int boutonX(int b) { return x0() + W - 118 + b * 37; }

    private int boutonAt(double mx, double my) {
        for (int i = 0; i < n(); i++)
            for (int b = 0; b < 3; b++) {
                int bx = boutonX(b), by = cardY(i) + (CARD_H - 16) / 2;
                if (mx >= bx && mx <= bx + 34 && my >= by && my <= by + 16) return i * 3 + b;
            }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        int hit = boutonAt(mx, my);
        if (hit >= 0) {
            NexusNetwork.CHANNEL.sendToServer(new NegociantVendPacket(hit / 3, QTES[hit % 3]));
            onClose();
            return true;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int x = x0(), y = y0();
        NexusUi.panel(g, font, x, y, W, panelH(), NexusUi.OR, "§6§l⚖ Le Comptoir d'Orin");
        g.drawString(font, "§7« Cinq marchandises m'intéressent aujourd'hui. »", x + 10, y + 26, 0xFFFFFF, false);

        NexusUi.bar(g, font, x + 10, y + 40, W - 20, Mth.clamp(data.caisse / 500f, 0f, 1f), NexusUi.OR,
                "Caisse d'Orin : " + NexusVillage.fmt(data.caisse));
        g.drawString(font, "§7Ta limite du jour : §6" + NexusVillage.fmt(data.capRestant) + "§7 restants", x + 10, y + 58, 0xFFFFFF, false);

        long ms = net.minecraft.Util.getMillis();
        int survol = boutonAt(mx, my);
        for (int i = 0; i < n(); i++) {
            int cy = cardY(i);
            boolean vedette = i == 0;
            g.fill(x + 8, cy, x + W - 8, cy + CARD_H, vedette ? 0xFF2E2410 : 0xFF1E1540);
            g.fill(x + 8, cy + CARD_H / 2, x + W - 8, cy + CARD_H, vedette ? 0xFF271F0D : 0xFF191134);
            int lisere = vedette
                    ? (0xFF000000 | (int) (195 + 60 * Math.sin(ms / 250.0)) << 16 | (int) (140 + 50 * Math.sin(ms / 250.0)) << 8 | 0x20)
                    : 0xFF555566;
            g.fill(x + 8, cy, x + 11, cy + CARD_H, lisere);
            if (vedette) {
                g.fill(x + 8, cy, x + W - 8, cy + 1, lisere);
                g.fill(x + 8, cy + CARD_H - 1, x + W - 8, cy + CARD_H, lisere);
                g.fill(x + W - 9, cy, x + W - 8, cy + CARD_H, lisere);
            }
            var pose = g.pose();
            pose.pushPose();
            pose.translate(x + 16, cy + 6, 0);
            pose.scale(1.35f, 1.35f, 1f);
            g.renderItem(new ItemStack(itemDe(i)), 0, 0);
            pose.popPose();
            ItemStack st = new ItemStack(itemDe(i));
            g.drawString(font, (vedette ? "§6§l★ " : "§f") + st.getHoverName().getString(), x + 44, cy + 5, 0xFFFFFF, false);
            int possede = owned(itemDe(i));
            g.drawString(font, "§6" + data.prix[i] + " c§7/u §8· §7en poche : " + (possede > 0 ? "§f" : "§8") + possede,
                    x + 44, cy + 17, 0xFFFFFF, false);
            for (int b = 0; b < 3; b++) {
                int bx = boutonX(b), by = cy + (CARD_H - 16) / 2;
                boolean hover = survol == i * 3 + b;
                boolean actif = possede > 0 && data.caisse > 0 && data.capRestant > 0;
                g.fill(bx, by, bx + 34, by + 16, hover && actif ? 0xFFF3A927 : actif ? 0xFF3A2C68 : 0xFF26203A);
                g.fill(bx, by, bx + 34, by + 1, 0xFF6A56B8);
                g.fill(bx, by + 15, bx + 34, by + 16, 0xFF120C24);
                String lbl = (hover && actif ? "§0" : actif ? "§f" : "§8") + QTE_LABELS[b];
                g.drawString(font, lbl, bx + 17 - font.width(QTE_LABELS[b]) / 2, by + 4, 0xFFFFFF, false);
            }
        }
        g.drawCenteredString(font, "§8Vends depuis ton inventaire · gains versés sur ton compte (/solde)",
                x + W / 2, y + panelH() - 40, 0x888888);
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
