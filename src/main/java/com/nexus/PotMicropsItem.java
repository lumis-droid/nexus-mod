package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Pot en verre à Microps : item-bloc qui mémorise les Microps capturés (max 3) — instantanés complets. */
public class PotMicropsItem extends BlockItem {
    public PotMicropsItem(Properties p) { super(NexusMod.POT_MICROPS.get(), p); }

    /** Instantanés des Microps stockés (migre les anciens formats). */
    public static List<CompoundTag> getMicrops(ItemStack s) {
        return PotMicropsBlockEntity.readList(s.getTagElement("BlockEntityTag"));
    }
    public static void setMicrops(ItemStack s, List<CompoundTag> list) {
        CompoundTag bet = s.getOrCreateTagElement("BlockEntityTag");
        ListTag lt = new ListTag();
        for (CompoundTag t : list) lt.add(t.copy());
        bet.put("MicropsData", lt);
        bet.remove("Genes"); bet.remove("Microps");
    }

    /** Génomes (phénotypes) pour l'affichage. */
    public static int[] getGenes(ItemStack s) {
        List<CompoundTag> list = getMicrops(s);
        int[] g = new int[list.size()];
        for (int i = 0; i < g.length; i++) g[i] = MicropSnapshot.gene(list.get(i));
        return g;
    }

    /** Ajoute un Microp (instantané complet) si le pot a de la place. Retourne vrai si rangé. */
    public static boolean addSnap(ItemStack s, CompoundTag snap) {
        List<CompoundTag> list = getMicrops(s);
        if (list.size() >= PotMicropsBlockEntity.CAP) return false;
        list.add(snap);
        setMicrops(s, list);
        return true;
    }
    public static boolean hasSpace(ItemStack s) { return getMicrops(s).size() < PotMicropsBlockEntity.CAP; }

    @Override public boolean isFoil(ItemStack s) {
        for (int g : getGenes(s)) if (Genome.shiny(g)) return true;
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        List<CompoundTag> list = getMicrops(stack);
        tooltip.add(Component.literal("§7Microps : §f" + list.size() + "§7/" + PotMicropsBlockEntity.CAP));
        for (CompoundTag t : list) {
            int g = MicropSnapshot.gene(t);
            int col = Genome.color(g);
            if (col >= 0 && col < MicrobeData.NAMES.length) {
                String tr = Genome.traitsLabel(g);
                String who = "§f" + MicrobeData.NAMES[col] + (tr.isEmpty() ? "" : " §b(" + tr + ")");
                String nm = MicropSnapshot.name(t);
                tooltip.add(Component.literal("§8• " + who + (Genome.shiny(g) ? " §e✦" : "")
                        + (Genome.pattern(g) != 0 ? " §7(" + Genome.PATTERN_NAMES[Genome.pattern(g)] + ")" : "")
                        + (nm.isEmpty() ? "" : " §b" + nm)
                        + " §8niv." + MicropSnapshot.level(t)));
            }
        }
        if (list.isEmpty()) tooltip.add(Component.translatable("tooltip.nexus.pot_microps").withStyle(ChatFormatting.GRAY));
    }
}
