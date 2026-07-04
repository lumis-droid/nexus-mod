package com.nexus;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Liste de la Station de scan : tous les Microps de l'enclos — clique celui à examiner. */
public class ScanListScreen extends Screen {
    private static final int W = 280;
    private final int[] ids;
    private final String[] labels;

    public ScanListScreen(int[] ids, String[] labels) {
        super(Component.literal("Station de scan"));
        this.ids = ids; this.labels = labels;
    }
    public static void open(int[] ids, String[] labels) {
        Minecraft.getInstance().setScreen(new ScanListScreen(ids, labels));
    }

    private int panelH() { return 34 + ids.length * 24 + 30; }
    private int x0() { return (width - W) / 2; }
    private int y0() { return Math.max(8, (height - panelH()) / 2); }

    @Override
    protected void init() {
        int x = x0(), y = y0() + 28;
        for (int i = 0; i < ids.length; i++) {
            final int id = ids[i];
            addRenderableWidget(Button.builder(Component.literal(labels[i]), b -> {
                NexusNetwork.sendScanRequest(id);
                onClose();
            }).bounds(x + 10, y + i * 24, W - 20, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Fermer"), b -> onClose())
                .bounds(x + W / 2 - 40, y0() + panelH() - 26, 80, 18).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int x = x0(), y = y0(), h = panelH();
        NexusUi.panel(g, this.font, x, y, W, h, NexusUi.TEAL, "§b§l⌕ Station de scan §r§7— " + ids.length + " Microp(s)");
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
