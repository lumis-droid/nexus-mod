package com.nexus;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Urne de vote, style NEXUS : candidats avec leur tête, scores SECRETS pendant le vote,
 *  résultats + médailles au dépouillement, bulletin à prendre, défilement à la molette. */
public class ElectionScreen extends AbstractContainerScreen<ElectionMenu> {
    private static final int MAX_VISIBLE = 6, ROWH = 22, LIST_Y = 66;
    private int scroll = 0;

    public ElectionScreen(ElectionMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 250;
        this.imageHeight = LIST_Y + Math.max(1, shown()) * ROWH + 58;
    }

    private int shown() { return Math.min(menu.candidates.size(), MAX_VISIBLE); }

    @Override
    protected void init() {
        super.init();
        int x = leftPos, y = topPos;
        Button bulletin = Button.builder(Component.literal("§6📄 Prendre un bulletin"),
                btn -> NexusNetwork.CHANNEL.sendToServer(new ElectionPacket(3, null)))
                .bounds(x + 8, y + imageHeight - 50, 130, 18).build();
        bulletin.active = menu.open && !menu.candidates.isEmpty();
        addRenderableWidget(bulletin);

        String label = menu.iAmCandidate ? "Me retirer" : "✋ Me présenter";
        Button pres = Button.builder(Component.literal(label),
                btn -> NexusNetwork.CHANNEL.sendToServer(new ElectionPacket(menu.iAmCandidate ? 2 : 1, null)))
                .bounds(x + 8, y + imageHeight - 26, 106, 18).build();
        pres.active = menu.open;
        addRenderableWidget(pres);
        addRenderableWidget(Button.builder(Component.literal("Fermer"), btn -> onClose())
                .bounds(x + imageWidth - 64, y + imageHeight - 26, 56, 18).build());
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll = Math.max(0, Math.min(menu.candidates.size() - MAX_VISIBLE, scroll - (int) Math.signum(delta)));
        return true;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        NexusUi.panel(g, font, leftPos, topPos, imageWidth, imageHeight, NexusUi.OR, "§f§l🗳 Urne de vote");
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        super.render(g, mx, my, pt);
        int x = leftPos, y = topPos;

        if (menu.open) {
            String temps = menu.minutesLeft >= 0 ? "  §7(clôture dans §f" + (menu.minutesLeft >= 90 ? (menu.minutesLeft / 60 + 1) + " h" : (menu.minutesLeft + 1) + " min") + "§7)" : "";
            g.drawString(font, "§a● Élection en cours" + temps, x + 10, y + 28, 0xFFFFFF, false);
            g.drawString(font, "§6🗳 " + menu.participation + " bulletin" + (menu.participation > 1 ? "s" : "") + " dans l'urne §8— scores secrets !", x + 10, y + 40, 0xFFFFFF, false);
            g.drawString(font, menu.myVote != null ? "§7Ton bulletin est dedans ✔ (revoter = nouveau bulletin)" : "§7Prends un bulletin, coche, et JETTE-le sur l'urne !", x + 10, y + 52, 0xFFFFFF, false);
        } else {
            g.drawString(font, "§c● Élection fermée", x + 10, y + 28, 0xFFFFFF, false);
            g.drawString(font, menu.mayorName.isEmpty() ? "§7Aucun maire en poste." : "§6👑 Maire actuel : §e§l" + menu.mayorName, x + 10, y + 40, 0xFFFFFF, false);
            g.drawString(font, "§8Derniers résultats :", x + 10, y + 52, 0xFFFFFF, false);
        }

        if (menu.candidates.isEmpty())
            g.drawString(font, "§8Aucun candidat pour l'instant… lance-toi !", x + 14, y + LIST_Y + 6, 0xFFFFFF, false);
        int maxVotes = 1;
        for (var c : menu.candidates) maxVotes = Math.max(maxVotes, c.votes());
        String[] medailles = { "🥇", "🥈", "🥉" };
        for (int i = 0; i < shown(); i++) {
            int idx = scroll + i;
            if (idx >= menu.candidates.size()) break;
            ElectionMenu.Cand c = menu.candidates.get(idx);
            int ry = y + LIST_Y + i * ROWH;
            NexusUi.row(g, x + 8, ry, imageWidth - 16, ROWH - 3, false, idx % 2 == 0);
            NexusUi.playerHead(g, c.id(), x + 14, ry + 2, 14);
            boolean moi = c.id().equals(menu.myVote);
            g.drawString(font, (moi ? "§e" : "§f") + c.name() + (moi ? " §6★" : ""), x + 34, ry + 5, 0xFFFFFF, false);
            if (!menu.open && c.votes() >= 0) {
                String med = idx < 3 ? medailles[idx] + " " : "";
                String score = med + c.votes() + " voix";
                g.drawString(font, "§6" + score, x + imageWidth - 14 - font.width(score), ry + 1, 0xFFFFFF, false);
                int bw = 70;
                g.fill(x + imageWidth - 14 - bw, ry + 12, x + imageWidth - 14, ry + 16, 0xFF0A0718);
                g.fill(x + imageWidth - 14 - bw, ry + 12, x + imageWidth - 14 - bw + (int) (bw * (c.votes() / (float) maxVotes)), ry + 16, NexusUi.OR);
            } else {
                g.drawString(font, "§8? voix", x + imageWidth - 14 - font.width("? voix"), ry + 5, 0xFFFFFF, false);
            }
        }
        if (menu.candidates.size() > MAX_VISIBLE)
            g.drawCenteredString(font, "§7▲▼ molette : " + (scroll + 1) + "-" + Math.min(scroll + MAX_VISIBLE, menu.candidates.size()) + "/" + menu.candidates.size(),
                    x + imageWidth / 2, y + LIST_Y + shown() * ROWH + 1, 0xFFFFFF);
        renderTooltip(g, mx, my);
    }

    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {}
}
