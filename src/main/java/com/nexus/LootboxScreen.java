package com.nexus;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class LootboxScreen extends AbstractContainerScreen<LootboxMenu> {
    private EditBox nameField;
    private int rolls = 3;

    public LootboxScreen(LootboxMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 200;
    }

    @Override
    protected void init() {
        super.init();
        this.rolls = menu.be != null ? menu.be.rolls : 3;
        int x = leftPos, y = topPos;
        nameField = new EditBox(font, x + 8, y + 161, 86, 16, Component.literal("nom"));
        nameField.setValue(menu.be != null ? menu.be.typeName : "commune");
        nameField.setMaxLength(32);
        addRenderableWidget(nameField);
        addRenderableWidget(Button.builder(Component.literal("Sauver"), b -> send(0)).bounds(x + 8, y + 180, 60, 16).build());
        addRenderableWidget(Button.builder(Component.literal("Donner"), b -> send(1)).bounds(x + 70, y + 180, 60, 16).build());
        addRenderableWidget(Button.builder(Component.literal("-"), b -> rolls = Math.max(1, rolls - 1)).bounds(x + 100, y + 160, 14, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> rolls++).bounds(x + 156, y + 160, 14, 16).build());
    }

    private void send(int action) {
        NexusNetwork.CHANNEL.sendToServer(new LootboxEditorPacket(action, nameField.getValue(), rolls));
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF2b2b33);
        g.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFFC6C6C6);
        for (Slot s : menu.slots)
            g.fill(leftPos + s.x - 1, topPos + s.y - 1, leftPos + s.x + 17, topPos + s.y + 17, 0xFF8B8B8B);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        super.render(g, mx, my, pt);
        g.drawString(font, "Tirages: " + rolls, leftPos + 117, topPos + 164, 0x303030, false);
        g.drawString(font, "Nombre/case = chance & quantite", leftPos + 8, topPos + 150, 0x303030, false);
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 8, 6, 0x303030, false);
    }

    @Override
    public boolean keyPressed(int key, int sc, int mods) {
        if (nameField.isFocused() && key != 256) { nameField.keyPressed(key, sc, mods); return true; }
        return super.keyPressed(key, sc, mods);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (nameField.isFocused()) return nameField.charTyped(c, mods);
        return super.charTyped(c, mods);
    }
}
