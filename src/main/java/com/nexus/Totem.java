package com.nexus;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Données partagées (client + serveur) du Totem du Village : rayons et coûts d'amélioration. */
public final class Totem {
    public static final int MAX_LEVEL = 8;
    /** Rayon (horizontal) protégé par niveau. Index = niveau (0 = inactif). */
    private static final int[] RADIUS = { 0, 16, 24, 32, 48, 64, 80, 100, 128 };

    public static int radius(int level) {
        return RADIUS[Math.max(0, Math.min(MAX_LEVEL, level))];
    }

    /** Bonus textuel d'un niveau (pour l'interface). */
    public static String perk(int level) {
        switch (level) {
            case 1: return "Bloque la propagation de la corruption";
            case 2: return "Nettoie lentement la corruption de la zone";
            case 3: return "Les mobs corrompus n'apparaissent plus dans la zone";
            case 4: return "Régénération aux joueurs du village";
            case 5: return "Purifie lentement les cœurs corrompus des joueurs";
            case 6: return "Aucun monstre n'apparaît dans la zone";
            case 7: return "Résistance aux joueurs du village";
            case 8: return "Vitesse + purification accélérée de la zone";
            default: return "";
        }
    }

    /** Coût pour passer de currentLevel à currentLevel+1 (vide si déjà au max). Mix : Essences + Pièces + matériaux. */
    public static List<ItemStack> upgradeCost(int currentLevel) {
        List<ItemStack> c = new ArrayList<>();
        switch (currentLevel + 1) {
            case 1:
                break;
            case 2:
                c.add(new ItemStack(NexusMod.ESSENCE_PURIFIANTE.get(), 4));
                c.add(new ItemStack(NexusMod.PIECE.get(), 16));
                c.add(new ItemStack(Items.DIAMOND, 4));
                break;
            case 3:
                c.add(new ItemStack(NexusMod.ESSENCE_PURIFIANTE.get(), 8));
                c.add(new ItemStack(NexusMod.PIECE.get(), 32));
                c.add(new ItemStack(Items.DIAMOND, 8));
                break;
            case 4:
                c.add(new ItemStack(NexusMod.ESSENCE_PURIFIANTE.get(), 16));
                c.add(new ItemStack(NexusMod.PIECE.get(), 48));
                c.add(new ItemStack(Items.DIAMOND_BLOCK, 2));
                break;
            case 5:
                c.add(new ItemStack(NexusMod.ESSENCE_PURIFIANTE.get(), 32));
                c.add(new ItemStack(NexusMod.PIECE.get(), 64));
                c.add(new ItemStack(Items.NETHER_STAR, 1));
                break;
            case 6:
                c.add(new ItemStack(NexusMod.ESSENCE_PURIFIANTE.get(), 24));
                c.add(new ItemStack(NexusMod.PIECE.get(), 80));
                c.add(new ItemStack(Items.DIAMOND_BLOCK, 4));
                break;
            case 7:
                c.add(new ItemStack(NexusMod.ESSENCE_PURIFIANTE.get(), 32));
                c.add(new ItemStack(NexusMod.PIECE.get(), 128));
                c.add(new ItemStack(Items.NETHERITE_INGOT, 4));
                break;
            case 8:
                c.add(new ItemStack(NexusMod.ESSENCE_PURIFIANTE.get(), 48));
                c.add(new ItemStack(NexusMod.PIECE.get(), 256));
                c.add(new ItemStack(Items.NETHER_STAR, 2));
                break;
            default:
                break;
        }
        return c;
    }

    private Totem() {}
}
