package com.nexus;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Interface du Totem du Village : niveau, rayon, bonus et amélioration (coûts colorés selon l'inventaire). */
public class TotemScreen extends Screen {
    private static final int PANEL_W = 250;
    private final BlockPos pos;
    private final int level;
    private final boolean active;

    public TotemScreen(BlockPos pos, int level, boolean active) {
        super(Component.literal("Totem du Village"));
        this.pos = pos; this.level = level; this.active = active;
    }

    public static void open(BlockPos pos, int level, boolean active) {
        Minecraft.getInstance().setScreen(new TotemScreen(pos, level, active));
    }

    private int left() { return (this.width - PANEL_W) / 2; }
    private int top() { return 24; }

    private int perksStartY() { return top() + 67; }
    private int afterPerksY() { return perksStartY() + level * 11 + 6; }
    private int costStartY() { return afterPerksY() + 42; }
    private int buttonY() {
        if (level >= Totem.MAX_LEVEL) return afterPerksY() + 22;
        return costStartY() + Totem.upgradeCost(level).size() * 18 + 4;
    }

    private static int countInv(ItemStack want) {
        var p = Minecraft.getInstance().player;
        if (p == null) return 0;
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (s.is(want.getItem())) n += s.getCount();
        return n;
    }
    private boolean canAfford() {
        for (ItemStack c : Totem.upgradeCost(level)) if (countInv(c) < c.getCount()) return false;
        return true;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int by = active ? buttonY() : top() + 90;
        if (active && level < Totem.MAX_LEVEL) {
            boolean ok = canAfford();
            Button up = Button.builder(Component.literal(ok ? "§a✦ Améliorer le Village" : "§cRessources insuffisantes"),
                    b -> NexusNetwork.sendTotemUpgrade(pos))
                    .bounds(cx - 110, by, 220, 20).build();
            up.active = ok;
            addRenderableWidget(up);
            by += 24;
        }
        addRenderableWidget(Button.builder(Component.literal("Fermer"), b -> onClose())
                .bounds(cx - 70, by, 140, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        this.renderBackground(g);
        int x = left(), top = top(), cx = this.width / 2;
        int panelBottom = buttonY() + (level < Totem.MAX_LEVEL && active ? 50 : 28);
        if (!active) panelBottom = top + 120;

        g.fill(x - 6, top - 6, x + PANEL_W + 6, panelBottom, 0xE00D0716);
        g.fill(x - 6, top - 6, x + PANEL_W + 6, top - 3, 0xFFFFC832);
        g.fill(x - 6, panelBottom - 3, x + PANEL_W + 6, panelBottom, 0xFF8A6A12);
        g.drawCenteredString(this.font, "§e§l✦ Totem du Village ✦", cx, top + 4, 0xFFFFFF);

        if (!active) {
            g.drawCenteredString(this.font, "§cTotem inerte", cx, top + 44, 0xFFFFFF);
            g.drawCenteredString(this.font, "§7Un autre Village est déjà actif dans ce monde.", cx, top + 60, 0xFFFFFF);
            super.render(g, mx, my, pt);
            return;
        }

        StringBuilder pips = new StringBuilder("§7Niveau  ");
        for (int i = 1; i <= Totem.MAX_LEVEL; i++) pips.append(i <= level ? "§e◆" : "§8◇");
        g.drawCenteredString(this.font, pips.toString(), cx, top + 22, 0xFFFFFF);
        g.drawCenteredString(this.font, "§7Rayon protégé : §e" + Totem.radius(level) + " blocs", cx, top + 36, 0xFFFFFF);

        g.drawString(this.font, "§6Bonus du Village :", x + 4, top + 54, 0xFFFFFF);
        int y = perksStartY();
        for (int l = 1; l <= level; l++) { g.drawString(this.font, "§a✔ §f" + Totem.perk(l), x + 8, y, 0xFFFFFF); y += 11; }

        y = afterPerksY();
        if (level < Totem.MAX_LEVEL) {
            g.fill(x, y - 4, x + PANEL_W, y - 3, 0x40FFC832);
            g.drawString(this.font, "§6→ Niveau " + (level + 1) + " §7(rayon §e" + Totem.radius(level + 1) + "§7)", x + 4, y, 0xFFFFFF);
            g.drawString(this.font, "§7" + Totem.perk(level + 1), x + 8, y + 12, 0xFFFFFF);
            g.drawString(this.font, "§6Coût :", x + 4, y + 26, 0xFFFFFF);
            int cy = costStartY();
            for (ItemStack c : Totem.upgradeCost(level)) {
                boolean ok = countInv(c) >= c.getCount();
                g.renderItem(c, x + 8, cy - 2);
                g.drawString(this.font, (ok ? "§a" : "§c") + countInv(c) + "§7/§f" + c.getCount() + " §7" + c.getHoverName().getString(), x + 30, cy + 2, 0xFFFFFF);
                cy += 18;
            }
        } else {
            g.drawCenteredString(this.font, "§e★ Niveau maximum atteint ★", cx, y + 4, 0xFFFFFF);
        }
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
