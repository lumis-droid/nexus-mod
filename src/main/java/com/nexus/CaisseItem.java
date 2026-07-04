package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Caisse à Microp : item-bloc qui peut contenir 1 Microp (instantané complet dans BlockEntityTag.Microp). */
public class CaisseItem extends BlockItem {
    public CaisseItem(Properties p) { super(NexusMod.CAISSE.get(), p); }

    /** Instantané du Microp contenu, ou null si vide (migre les anciens formats). */
    public static net.minecraft.nbt.CompoundTag getSnap(ItemStack s) {
        var b = s.getTagElement("BlockEntityTag");
        if (b == null) return null;
        if (b.contains("Microp")) return b.getCompound("Microp");
        if (b.contains("Gene"))
            return MicropSnapshot.fromGene(b.getInt("Gene"), b.getInt("Level"), b.getInt("Happy"), b.getString("Name"));
        if (b.contains("Color"))
            return MicropSnapshot.fromGene(Genome.pack(b.getInt("Color"), b.getBoolean("Shiny"), 0, 0, 3, 0),
                    b.getInt("Level"), b.getInt("Happy"), b.getString("Name"));
        return null;
    }
    /** Génome (phénotype) du Microp contenu, ou -1 si vide. */
    public static int getGene(ItemStack s) { return MicropSnapshot.gene(getSnap(s)); }
    public static int getColor(ItemStack s) { int g = getGene(s); return g < 0 ? -1 : Genome.color(g); }
    public static boolean isShiny(ItemStack s) { int g = getGene(s); return g >= 0 && Genome.shiny(g); }
    public static boolean isEmpty(ItemStack s) { return getGene(s) < 0; }
    public static int getLevelM(ItemStack s) { return MicropSnapshot.level(getSnap(s)); }
    public static int getHappy(ItemStack s) { return MicropSnapshot.happy(getSnap(s)); }
    public static String getMicropName(ItemStack s) { return MicropSnapshot.name(getSnap(s)); }

    /** Caisse pleine à partir d'un instantané complet. */
    public static ItemStack filled(net.minecraft.nbt.CompoundTag snap) {
        ItemStack s = new ItemStack(NexusMod.CAISSE_ITEM.get());
        var bet = s.getOrCreateTagElement("BlockEntityTag");
        bet.put("Microp", snap.copy());
        return s;
    }
    /** Caisse pleine (ancien chemin : génome simple). */
    public static ItemStack filled(int gene, int level, int happy, String name) {
        return filled(MicropSnapshot.fromGene(gene, level, happy, name));
    }

    @Override public boolean isFoil(ItemStack s) { return isShiny(s); }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        int g = getGene(stack);
        if (g >= 0) {
            int c = Genome.color(g);
            String nm = getMicropName(stack);
            String tr = Genome.traitsLabel(g);
            tooltip.add(Component.literal("§7Contient : §f" + MicrobeData.NAMES[c] + (tr.isEmpty() ? "" : " §b(" + tr + ")") + (Genome.shiny(g) ? " §e✦" : "")));
            if (!nm.isEmpty()) tooltip.add(Component.literal("§7Nom : §b" + nm));
            if (Genome.pattern(g) != 0) tooltip.add(Component.literal("§7Motif : §f" + Genome.PATTERN_NAMES[Genome.pattern(g)]));
            tooltip.add(Component.literal("§7Rareté : " + Genome.rarityLabel(g)));
        } else tooltip.add(Component.translatable("tooltip.nexus.caisse").withStyle(ChatFormatting.GRAY));
    }
}
