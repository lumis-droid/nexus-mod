package com.nexus;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Écran du Médaillon : saisis le nom du Microp. */
public class RenameScreen extends Screen {
    private static final int W = 220, H = 96;
    private final int entityId;
    private final String actuel;
    private EditBox box;

    public RenameScreen(int entityId, String actuel) {
        super(Component.literal("Médaillon"));
        this.entityId = entityId; this.actuel = actuel == null ? "" : actuel;
    }
    public static void open(int entityId, String actuel) {
        Minecraft.getInstance().setScreen(new RenameScreen(entityId, actuel));
    }

    private int x0() { return (width - W) / 2; }
    private int y0() { return (height - H) / 2; }

    @Override
    protected void init() {
        box = new EditBox(this.font, x0() + 14, y0() + 34, W - 28, 18, Component.literal("Nom"));
        box.setMaxLength(24);
        box.setValue(actuel);
        addRenderableWidget(box);
        setInitialFocus(box);
        addRenderableWidget(Button.builder(Component.literal("§aBaptiser"), b -> valider())
                .bounds(x0() + 14, y0() + 62, 92, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Annuler"), b -> onClose())
                .bounds(x0() + W - 106, y0() + 62, 92, 20).build());
    }

    private void valider() {
        String nom = box.getValue().trim();
        if (!nom.isEmpty()) NexusNetwork.sendRename(entityId, nom);
        onClose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mod) {
        if (key == 257 || key == 335) { valider(); return true; }
        return super.keyPressed(key, scan, mod);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int x = x0(), y = y0();
        NexusUi.panel(g, this.font, x, y, W, H, NexusUi.OR, "§6§l🏅 Médaillon de renommage");
        g.drawString(this.font, "§7Nom du Microp :", x + 14, y + 24, 0xFFFFFF, false);
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
