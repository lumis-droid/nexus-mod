package com.nexus;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.inventory.Slot;

public class StandScreen extends AbstractContainerScreen<StandMenu> {
    private EditBox nameField;
    private int profession = 0;
    private int skin = 0;

    public StandScreen(StandMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176; this.imageHeight = 226;
    }

    @Override
    protected void init() {
        super.init();
        this.profession = menu.be != null ? menu.be.profession : 0;
        this.skin = menu.be != null ? menu.be.skinIndex : 0;
        int x = leftPos, y = topPos;
        nameField = new EditBox(font, x + 100, y + 18, 68, 16, Component.literal("nom"));
        nameField.setValue(menu.be != null ? menu.be.merchantName : "Marchand");
        nameField.setMaxLength(32);
        addRenderableWidget(nameField);
        addRenderableWidget(Button.builder(Component.literal("◀"), b -> profession = Math.floorMod(profession - 1, NexusProfessions.count())).bounds(x + 100, y + 40, 16, 16).build());
        addRenderableWidget(Button.builder(Component.literal("▶"), b -> profession = Math.floorMod(profession + 1, NexusProfessions.count())).bounds(x + 152, y + 40, 16, 16).build());
        addRenderableWidget(Button.builder(Component.literal("◀"), b -> skin = Math.floorMod(skin - 1, MerchantRenderer.SKIN_COUNT)).bounds(x + 100, y + 76, 16, 16).build());
        addRenderableWidget(Button.builder(Component.literal("▶"), b -> skin = Math.floorMod(skin + 1, MerchantRenderer.SKIN_COUNT)).bounds(x + 152, y + 76, 16, 16).build());
        addRenderableWidget(Button.builder(Component.literal("Valider"), b ->
            NexusNetwork.CHANNEL.sendToServer(new StandPacket(nameField.getValue(), profession, skin))).bounds(x + 100, y + 102, 68, 18).build());
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF2b2b33);
        g.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFFC6C6C6);
        for (Slot s : menu.slots) g.fill(leftPos + s.x - 1, topPos + s.y - 1, leftPos + s.x + 17, topPos + s.y + 17, 0xFF8B8B8B);
        for (int r = 0; r < 6; r++) g.drawString(font, "→", leftPos + 64, topPos + 22 + r * 18, 0x303030, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        super.render(g, mx, my, pt);
        VillagerProfession prof = NexusProfessions.byIndex(profession);
        g.drawString(font, "Metier:", leftPos + 100, topPos + 32, 0x303030, false);
        g.drawString(font, prof.name(), leftPos + 118, topPos + 44, 0x202020, false);
        g.drawString(font, "Skin:", leftPos + 100, topPos + 68, 0x303030, false);
        g.drawString(font, MerchantRenderer.SKIN_NAMES[Math.floorMod(skin, MerchantRenderer.SKIN_COUNT)], leftPos + 118, topPos + 80, 0x202020, false);
        g.drawString(font, "Prix → Vente", leftPos + 8, topPos + 6, 0x303030, false);
        renderTooltip(g, mx, my);
    }

    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {}

    @Override public boolean keyPressed(int k, int sc, int m) {
        if (nameField.isFocused() && k != 256) { nameField.keyPressed(k, sc, m); return true; }
        return super.keyPressed(k, sc, m);
    }
    @Override public boolean charTyped(char c, int m) {
        if (nameField.isFocused()) return nameField.charTyped(c, m);
        return super.charTyped(c, m);
    }
}
