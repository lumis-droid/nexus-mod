package com.nexus;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** Collection de Microps d'un joueur : compteurs par couleur + traits découverts (persistant). */
public final class MicrobeData {
    public static final int COLORS = 5;
    public static final String[] NAMES = { "Rouge", "Vert", "Bleu", "Jaune", "Violet" };
    private static final String KEY = "nexus_microbes";
    private static final String KEY_SHINY = "nexus_microbes_shiny";
    private static final String KEY_PATTERNS = "nexus_microbes_patterns";
    private static final String KEY_TRAITS = "nexus_microbes_traits";
    private static final String KEY_OTARIE = "nexus_microbes_otarie";
    private static final String KEY_OTARIE_SHINY = "nexus_microbes_otarie_shiny";
    private static final String KEY_LUCIOLE = "nexus_microbes_luciole";
    private static final String KEY_LUCIOLE_SHINY = "nexus_microbes_luciole_shiny";
    private static final String KEY_CAILLOU = "nexus_microbes_caillou";
    private static final String KEY_CAILLOU_SHINY = "nexus_microbes_caillou_shiny";
    private static final String KEY_REWARDED = "nexus_microbes_rewarded";

    public static int[] get(Player p) {
        int[] a = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getIntArray(KEY);
        return a.length == COLORS ? a : new int[COLORS];
    }
    public static int[] getShiny(Player p) {
        int[] a = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getIntArray(KEY_SHINY);
        return a.length == COLORS ? a : new int[COLORS];
    }
    /** Masque de bits des motifs déjà capturés (bit p = motif p vu). */
    public static int patternsSeen(Player p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(KEY_PATTERNS);
    }
    /** Masque des TRAITS découverts (T_QUEUE | T_VENTRE | T_LUEUR) — migre les anciennes Otaries. */
    public static int traitsSeen(Player p) {
        CompoundTag persist = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        int t = persist.getInt(KEY_TRAITS);
        if (persist.getInt(KEY_OTARIE) > 0) t |= Genome.T_QUEUE | Genome.T_VENTRE;
        return t;
    }

    /** Compteurs des 8 Microps : 5 couleurs + Otarie + Luciole + Caillou. */
    public static int[] counts8(Player p) {
        CompoundTag persist = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        int[] c = get(p);
        return new int[] { c[0], c[1], c[2], c[3], c[4],
                persist.getInt(KEY_OTARIE), persist.getInt(KEY_LUCIOLE), persist.getInt(KEY_CAILLOU) };
    }
    public static int[] shiny8(Player p) {
        CompoundTag persist = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        int[] c = getShiny(p);
        return new int[] { c[0], c[1], c[2], c[3], c[4],
                persist.getInt(KEY_OTARIE_SHINY), persist.getInt(KEY_LUCIOLE_SHINY), persist.getInt(KEY_CAILLOU_SHINY) };
    }

    /** Enregistre un Microp capturé. L'Otarie, la Luciole et le Caillou comptent comme des Microps À PART. */
    public static void add(Player p, int gene) {
        CompoundTag persist = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        int espece = Genome.species(gene);
        if (espece == 1) {
            persist.putInt(KEY_OTARIE, persist.getInt(KEY_OTARIE) + 1);
            if (Genome.shiny(gene)) persist.putInt(KEY_OTARIE_SHINY, persist.getInt(KEY_OTARIE_SHINY) + 1);
        } else if (espece == 2) {
            persist.putInt(KEY_LUCIOLE, persist.getInt(KEY_LUCIOLE) + 1);
            if (Genome.shiny(gene)) persist.putInt(KEY_LUCIOLE_SHINY, persist.getInt(KEY_LUCIOLE_SHINY) + 1);
        } else if (espece == 3) {
            persist.putInt(KEY_CAILLOU, persist.getInt(KEY_CAILLOU) + 1);
            if (Genome.shiny(gene)) persist.putInt(KEY_CAILLOU_SHINY, persist.getInt(KEY_CAILLOU_SHINY) + 1);
        } else {
            int color = Genome.color(gene);
            if (color >= 0 && color < COLORS) {
                int[] a = get(p); a[color]++; persist.putIntArray(KEY, a);
                if (Genome.shiny(gene)) { int[] sh = getShiny(p); sh[color]++; persist.putIntArray(KEY_SHINY, sh); }
            }
        }
        persist.putInt(KEY_PATTERNS, persist.getInt(KEY_PATTERNS) | (1 << Genome.pattern(gene)));
        persist.putInt(KEY_TRAITS, persist.getInt(KEY_TRAITS) | Genome.traits(gene));
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persist);
    }

    public static int distinct(Player p) {
        int n = 0;
        for (int c : get(p)) if (c > 0) n++;
        return n;
    }

    /** Collection complète : les 5 couleurs, l'Otarie, la Luciole ET le Caillou. */
    public static boolean isComplete(Player p) {
        CompoundTag persist = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        return distinct(p) >= COLORS && persist.getInt(KEY_OTARIE) > 0
                && persist.getInt(KEY_LUCIOLE) > 0 && persist.getInt(KEY_CAILLOU) > 0;
    }

    /** Renvoie vrai UNE seule fois : collection complète et récompense pas encore remise. */
    public static boolean tryClaimComplete(Player p) {
        if (!isComplete(p)) return false;
        CompoundTag persist = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persist.getBoolean(KEY_REWARDED)) return false;
        persist.putBoolean(KEY_REWARDED, true);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persist);
        return true;
    }

    private MicrobeData() {}
}
