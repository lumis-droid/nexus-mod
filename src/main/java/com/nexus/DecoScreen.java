package com.nexus;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Atelier de décoration : liste illustrée à gauche, grande vitrine à droite,
 *  effet de chaque déco et bouton « Fabriquer » direct (1 Pièce gluante). */
public class DecoScreen extends Screen {
    private static final int W = 330, H = 202;
    private static final int ROW0 = 30, ROWH = 20, LIST_W = 128;
    private static final String[] EFFETS = {
            "Abri douillet : 2× moins de maladies autour.",
            "Stimule la production de colorant (+10 %).",
            "Les Microps s'y grattent le dos : +XP passive.",
            "Compte comme de l'eau : les traits marins adorent.",
            "De l'eau + un petit bonus de bonheur pour tous.",
            "Les caractères Joueurs y glissent : +XP et joie.",
            "Veilleuse nocturne — les Lueurs s'y retrouvent." };
    private final BlockPos pos;
    private int selected;
    private Button fabriquerBtn;

    public DecoScreen(BlockPos pos, int selected) {
        super(Component.literal("Atelier de décoration"));
        this.pos = pos;
        this.selected = Math.max(0, Math.min(TableDecorationBlock.NAMES.length - 1, selected));
    }
    public static void open(BlockPos pos, int selected) {
        Minecraft.getInstance().setScreen(new DecoScreen(pos, selected));
    }

    private int x0() { return (width - W) / 2; }
    private int y0() { return (height - H) / 2; }

    /** Pièces gluantes dans l'inventaire du joueur (côté client). */
    private int pieces() {
        var p = Minecraft.getInstance().player;
        if (p == null) return 0;
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(NexusMod.PIECE_GLUANTE.get())) n += s.getCount();
        }
        return n;
    }

    @Override
    protected void init() {
        fabriquerBtn = addRenderableWidget(Button.builder(Component.literal("§a✔ Fabriquer"), b -> {
            NexusNetwork.sendDecoBuild(pos, selected);
        }).bounds(x0() + LIST_W + 24, y0() + H - 28, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Fermer"), b -> onClose())
                .bounds(x0() + W - 66, y0() + H - 28, 56, 20).build());
    }

    private int rowAt(double mx, double my) {
        for (int i = 0; i < TableDecorationBlock.NAMES.length; i++) {
            int ry = y0() + ROW0 + i * ROWH;
            if (mx >= x0() + 10 && mx <= x0() + LIST_W && my >= ry && my <= ry + ROWH - 2) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        int r = rowAt(mx, my);
        if (r >= 0 && r != selected) {
            selected = r;
            NexusNetwork.sendDecoSelect(pos, r);
            Minecraft.getInstance().getSoundManager().play(
                    net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.4f));
            return true;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int x = x0(), y = y0();
        NexusUi.panel(g, this.font, x, y, W, H, NexusUi.ROSE, "§d§l✿ Atelier de décoration");

        int hover = rowAt(mx, my);
        for (int i = 0; i < TableDecorationBlock.NAMES.length; i++) {
            int ry = y + ROW0 + i * ROWH;
            boolean sel = i == selected;
            if (sel) {
                g.fill(x + 10, ry, x + LIST_W, ry + ROWH - 2, 0x552E1B4E);
                g.fill(x + 10, ry, x + 13, ry + ROWH - 2, NexusUi.ROSE);
            } else if (i == hover) {
                g.fill(x + 10, ry, x + LIST_W, ry + ROWH - 2, 0x33241A44);
            }
            g.renderItem(DecorationRenderer.itemFor(TableDecorationBlock.CHOICE_IDS[i]), x + 17, ry + 1);
            g.drawString(this.font, (sel ? "§f§l" : "§7") + TableDecorationBlock.NAMES[i], x + 38, ry + 5, 0xFFFFFF, false);
        }

        int px0 = x + LIST_W + 12, py0 = y + ROW0, px1 = x + W - 12, py1 = y + 112;
        g.fillGradient(px0, py0, px1, py1, 0xFF241A44, 0xFF0C0820);
        g.fill(px0, py0, px1, py0 + 1, NexusUi.ROSE);
        g.fill(px0, py1 - 1, px1, py1, 0x66E05CC0);
        var pose = g.pose();
        pose.pushPose();
        pose.translate((px0 + px1) / 2f - 38, (py0 + py1) / 2f - 36, 50);
        pose.scale(4.8f, 4.8f, 4.8f);
        g.renderItem(DecorationRenderer.itemFor(TableDecorationBlock.CHOICE_IDS[selected]), 0, 0);
        pose.popPose();
        g.drawCenteredString(this.font, "§f§l" + TableDecorationBlock.NAMES[selected], (px0 + px1) / 2, py1 + 5, 0xFFFFFF);

        int ty = py1 + 17;
        for (var line : this.font.split(Component.literal("§d" + EFFETS[Math.min(selected, EFFETS.length - 1)]), px1 - px0 - 8)) {
            g.drawCenteredString(this.font, line, (px0 + px1) / 2, ty, 0xFFFFFF);
            ty += 10;
        }

        g.drawCenteredString(this.font, "§8Apparaît sur la table :", (px0 + px1) / 2, ty + 4, 0xAAAAAA);
        g.drawCenteredString(this.font, "§8déplace-la à la §fpince§8.", (px0 + px1) / 2, ty + 13, 0xAAAAAA);

        int n = pieces();
        fabriquerBtn.active = n > 0;
        g.renderItem(new ItemStack(NexusMod.PIECE_GLUANTE.get()), x + 14, y + H - 26);
        g.drawString(this.font, n > 0 ? "§7×1  §8(tu en as §a" + n + "§8)" : "§c×1  §8(aucune !)", x + 33, y + H - 21, 0xFFFFFF, false);
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
