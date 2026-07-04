package com.nexus;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Destinations d'expédition de Microps Land : durée, risque, butin et rapports. */
public final class Expedition {
    public static final int PRAIRIE = 0, GROTTE = 1, ABYSSE = 2;
    public static final String[] NOMS = { "Prairie chantante", "Grotte scintillante", "Abysse nacrée" };
    public static final String[] COULEURS = { "§a", "§e", "§b" };
    /** Durées en ticks : 10 / 20 / 30 minutes. */
    public static final int[] DUREES = { 12000, 24000, 36000 };
    /** Chance (%) de revenir épuisé (bonheur au plancher) — croît avec la difficulté. */
    public static final int[] RISQUE = { 0, 15, 25 };
    /** XP d'expédition : min + aléa. */
    private static final int[] XP_MIN = { 6, 12, 20 };
    private static final int[] XP_RAND = { 5, 7, 11 };

    private Expedition() {}

    public static String duree(int dest) { return (DUREES[dest] / 1200) + " min"; }

    /** Résout une expédition terminée : dépose la caisse + le butin, applique XP/fatigue, envoie le rapport. */
    public static void resolve(ServerLevel sl, BlockPos pos, CompoundTag snap, int dest, net.minecraft.server.level.ServerPlayer sp) {
        RandomSource r = sl.random;
        int gene = MicropSnapshot.gene(snap);
        String nom = MicropSnapshot.name(snap);
        String qui = !nom.isEmpty() ? nom : "Le Microp " + MicrobeData.NAMES[Genome.color(gene)];

        int xp = XP_MIN[dest] + r.nextInt(XP_RAND[dest]);
        int levelsUp = MicropSnapshot.addXp(snap, xp);

        boolean roc = Genome.hasTrait(gene, Genome.T_ROC);
        boolean epuise = !roc && r.nextInt(100) < RISQUE[dest];
        if (epuise) snap.putInt("Happy", 10);

        List<ItemStack> loot = rollLoot(r, gene, MicropSnapshot.level(snap), dest, sl.isNight());
        BlockPos out = pos.above();
        Block.popResource(sl, out, CaisseItem.filled(snap));
        for (ItemStack s : loot) Block.popResource(sl, out, s);

        if (sp != null) {
            sp.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "§d📜 §lRapport d'expédition §r§7— " + COULEURS[dest] + NOMS[dest]));
            sp.sendSystemMessage(net.minecraft.network.chat.Component.literal("§7" + flavor(r, dest, qui)));
            StringBuilder sb = new StringBuilder("§7Rapporte :");
            for (ItemStack s : loot) sb.append(" §f").append(s.getCount()).append("× ").append(s.getHoverName().getString()).append("§7,");
            sp.sendSystemMessage(net.minecraft.network.chat.Component.literal(sb.substring(0, sb.length() - 1)));
            String xpLine = "§7XP gagnée : §a+" + xp + (levelsUp > 0 ? " §6(niveau +" + levelsUp + " !)" : "");
            sp.sendSystemMessage(net.minecraft.network.chat.Component.literal(xpLine));
            if (epuise) sp.sendSystemMessage(net.minecraft.network.chat.Component.literal("§c⚠ " + qui + " est revenu épuisé… laisse-le se reposer."));
        }
    }

    /** Butin selon la destination, le niveau, le tempérament, la rareté, le shiny et les traits. */
    private static List<ItemStack> rollLoot(RandomSource r, int gene, int level, int dest, boolean nuit) {
        List<ItemStack> out = new ArrayList<>();
        int rar = Genome.rarity(gene), temper = Genome.temper(gene);
        boolean queue = Genome.hasTrait(gene, Genome.T_QUEUE), lueur = Genome.hasTrait(gene, Genome.T_LUEUR), shiny = Genome.shiny(gene);

        int gelee = 1 + level / 3 + (temper == 2 ? 2 : 0) + r.nextInt(2);
        int spore = 1 + r.nextInt(2 + level / 2) + (temper == 4 ? 1 : 0);
        if (level >= Microbe.MAX_LEVEL) { gelee += 2; spore += 1; }
        switch (dest) {
            case PRAIRIE -> {
                gelee += 1;
                out.add(new ItemStack(NexusMod.GELEE_MICROP.get(), gelee));
                out.add(new ItemStack(NexusMod.SPORE_LUMINEUSE.get(), spore));
                if (r.nextInt(100) < 4 + rar * 6)
                    out.add(new ItemStack(NexusMod.ECLAT_PRISMATIQUE.get(), 1));
            }
            case GROTTE -> {
                out.add(new ItemStack(NexusMod.GELEE_MICROP.get(), gelee));
                out.add(new ItemStack(NexusMod.SPORE_LUMINEUSE.get(), spore + 1));
                if (r.nextInt(100) < 10 + rar * 12)
                    out.add(new ItemStack(NexusMod.ECLAT_PRISMATIQUE.get(), 1 + r.nextInt(rar + 1)));
                if (r.nextInt(100) < (shiny ? 35 : 3))
                    out.add(new ItemStack(NexusMod.POUSSIERE_ETOILE.get(), 1));
            }
            case ABYSSE -> {
                out.add(new ItemStack(NexusMod.GELEE_MICROP.get(), gelee));
                out.add(new ItemStack(NexusMod.SPORE_LUMINEUSE.get(), spore + 2));
                out.add(new ItemStack(NexusMod.PERLE_ABYSSALE.get(), 1 + (r.nextInt(100) < 40 ? 1 : 0)));
                if (r.nextInt(100) < 12 + rar * 12)
                    out.add(new ItemStack(NexusMod.ECLAT_PRISMATIQUE.get(), 1 + r.nextInt(rar + 1)));
                if (r.nextInt(100) < (shiny ? 40 : 6))
                    out.add(new ItemStack(NexusMod.POUSSIERE_ETOILE.get(), 1));
            }
        }
        if (queue && dest != ABYSSE && r.nextInt(100) < 10)
            out.add(new ItemStack(NexusMod.PERLE_ABYSSALE.get(), 1));
        if (lueur && r.nextInt(100) < (nuit ? 65 : 25))
            out.add(new ItemStack(NexusMod.NECTAR_LUNAIRE.get(), 1 + (nuit && r.nextInt(100) < 35 ? 1 : 0)));
        return out;
    }

    private static final String[][] RECITS = {
            { "%s a gambadé dans les hautes herbes et sifflé avec les fleurs-cloches.",
              "%s a fait la sieste au soleil, entouré de papillons de spores.",
              "%s a suivi un ruisseau de gelée jusqu'à une clairière secrète.",
              "%s a joué à cache-cache avec des Microps sauvages de la Prairie." },
            { "%s a rampé dans un boyau étroit et découvert une salle aux cristaux chantants.",
              "%s a échappé de justesse à un éboulement… quelle aventure !",
              "%s a suivi une lueur étrange jusqu'au cœur de la Grotte.",
              "%s a gratté la roche toute la nuit — ses griffes en tremblent encore." },
            { "%s a plongé là où la lumière n'existe plus et dansé avec les méduses.",
              "%s a déniché un banc d'huîtres nacrées au fond de l'Abysse.",
              "%s a surfé les courants abyssaux comme un vrai loup de mer.",
              "%s a chanté avec les baleines-spores des profondeurs." } };
    private static String flavor(RandomSource r, int dest, String qui) {
        return String.format(RECITS[dest][r.nextInt(RECITS[dest].length)], qui);
    }
}
