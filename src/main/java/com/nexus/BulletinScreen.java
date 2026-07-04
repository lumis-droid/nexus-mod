package com.nexus;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Le bulletin en main : on coche son candidat (têtes + noms), le choix s'écrit sur le papier. */
public class BulletinScreen extends Screen {
    private static final int W = 220, ROWH = 22, MAX_VISIBLE = 7;
    private final List<OpenBulletinPacket.Cand> candidates;
    private int scroll = 0;

    public BulletinScreen(List<OpenBulletinPacket.Cand> candidates) {
        super(Component.literal("Mon bulletin"));
        this.candidates = candidates;
    }
    public static void open(List<OpenBulletinPacket.Cand> candidates) {
        Minecraft.getInstance().setScreen(new BulletinScreen(candidates));
    }

    private int shown() { return Math.min(candidates.size(), MAX_VISIBLE); }
    private int panelH() { return 58 + shown() * ROWH + 30; }
    private int x0() { return (width - W) / 2; }
    private int y0() { return (height - panelH()) / 2; }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Annuler"), b -> onClose())
                .bounds(x0() + W / 2 - 34, y0() + panelH() - 26, 68, 18).build());
    }

    private int rowAt(double mx, double my) {
        for (int i = 0; i < shown(); i++) {
            int ry = y0() + 52 + i * ROWH;
            if (mx >= x0() + 12 && mx <= x0() + W - 12 && my >= ry && my <= ry + ROWH - 3) return scroll + i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        int r = rowAt(mx, my);
        if (r >= 0 && r < candidates.size()) {
            NexusNetwork.CHANNEL.sendToServer(new ElectionPacket(4, candidates.get(r).id()));
            onClose();
            return true;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll = Math.max(0, Math.min(candidates.size() - MAX_VISIBLE, scroll - (int) Math.signum(delta)));
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int x = x0(), y = y0(), h = panelH();
        g.fill(x - 3, y - 3, x + W + 3, y + h + 3, 0xFF3A3324);
        g.fill(x, y, x + W, y + h, 0xFFF4EDD8);
        g.fill(x, y, x + W, y + 18, 0xFFE8DDbb);
        g.drawCenteredString(this.font, "§8§l🗳 BULLETIN DE VOTE", x + W / 2, y + 5, 0);
        g.drawCenteredString(this.font, "§7Coche ton candidat — c'est §0secret§7 !", x + W / 2, y + 26, 0);
        g.drawCenteredString(this.font, "§8(puis jette le bulletin dans l'Urne)", x + W / 2, y + 37, 0);

        int hover = rowAt(mx, my);
        for (int i = 0; i < shown(); i++) {
            int idx = scroll + i;
            if (idx >= candidates.size()) break;
            var c = candidates.get(idx);
            int ry = y + 52 + i * ROWH;
            boolean hov = idx == hover;
            if (hov) g.fill(x + 12, ry, x + W - 12, ry + ROWH - 3, 0x33AA8833);
            g.fill(x + 16, ry + 4, x + 26, ry + 14, 0xFF6B5E42);
            g.fill(x + 17, ry + 5, x + 25, ry + 13, 0xFFFDF8E8);
            if (hov) g.drawString(this.font, "§2✔", x + 18, ry + 5, 0, false);
            NexusUi.playerHead(g, c.id(), x + 32, ry + 2, 14);
            g.drawString(this.font, (hov ? "§0§l" : "§0") + c.name(), x + 52, ry + 5, 0, false);
        }
        if (candidates.size() > MAX_VISIBLE)
            g.drawCenteredString(this.font, "§7▲▼ molette : " + (scroll + 1) + "-" + Math.min(scroll + MAX_VISIBLE, candidates.size()) + "/" + candidates.size(), x + W / 2, y + 52 + shown() * ROWH + 2, 0);
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
