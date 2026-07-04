package com.nexus;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraftforge.common.ForgeConfigSpec;

public class NexusConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> PRISMA_INGREDIENTS;
    public static final ForgeConfigSpec.BooleanValue MERCHANT_INVULNERABLE;
    public static final ForgeConfigSpec.BooleanValue STRUCTURE_ROTATION;
    public static final ForgeConfigSpec.IntValue MAX_TRADE_USES;
    public static final ForgeConfigSpec.BooleanValue MERCHANT_NAME_VISIBLE;
    public static final ForgeConfigSpec.IntValue RESTOCK_SECONDS;
    public static final ForgeConfigSpec.IntValue TOTEM_RADIUS;
    public static final ForgeConfigSpec.IntValue TOTEM_RANGE;
    public static final ForgeConfigSpec.BooleanValue TOTEM_BUFFS;
    public static final ForgeConfigSpec.BooleanValue TOTEM_TIME_WARP;
    public static final ForgeConfigSpec.BooleanValue TOTEM_ARENA;
    public static final ForgeConfigSpec.BooleanValue TOTEM_COMBAT;
    public static final ForgeConfigSpec.DoubleValue ROPE_MAX;
    public static final ForgeConfigSpec.IntValue ELECTION_MANDAT_JOURS;
    public static final ForgeConfigSpec.IntValue ELECTION_VOTE_HEURES;
    public static final ForgeConfigSpec.IntValue DECRET_COOLDOWN_HEURES;
    public static final ForgeConfigSpec.IntValue DECRET_DUREE_MINUTES;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("stands");
        MERCHANT_INVULNERABLE = b.comment("Les marchands sont invulnerables et impossibles a pousser.")
                .define("merchantInvulnerable", true);
        STRUCTURE_ROTATION = b.comment("Detecter la structure dans les 4 orientations horizontales.")
                .define("structureRotation", true);
        MAX_TRADE_USES = b.comment("Nombre max d'utilisations par echange (stock).")
                .defineInRange("maxTradeUses", 9999, 1, 9999999);
        MERCHANT_NAME_VISIBLE = b.comment("Afficher le nom du marchand au-dessus de lui en permanence.")
                .define("merchantNameAlwaysVisible", true);
        RESTOCK_SECONDS = b.comment("Recharge du stock des marchands (secondes, 0 = jamais).")
                .defineInRange("restockSeconds", 600, 0, 86400);
        b.pop();
        b.push("totem");
        TOTEM_RADIUS = b.comment("Distance (en blocs) des piliers d'ancrage par rapport au pilier central, sur chaque diagonale.")
                .defineInRange("totemRadius", 3, 1, 16);
        TOTEM_RANGE = b.comment("Portee des buffs du totem actif (rayon en blocs).")
                .defineInRange("totemRange", 16, 1, 64);
        TOTEM_BUFFS = b.comment("Le totem actif accorde des buffs aux joueurs proches.")
                .define("totemBuffs", true);
        TOTEM_TIME_WARP = b.comment("Cinematique : accelerer le cycle jour/nuit a l'activation du totem.")
                .define("totemTimeWarp", true);
        TOTEM_ARENA = b.comment("Cinematique : faire jaillir une arene de bedrock apres 20 s.")
                .define("totemArena", true);
        TOTEM_COMBAT = b.comment("Phase de combat : le cristal attaque et invoque des vagues de mobs surpuissants.")
                .define("totemCombat", true);
        b.pop();
        b.push("corde");
        ROPE_MAX = b.comment("Distance max (blocs) entre 2 joueurs relies par une corde.")
                .defineInRange("ropeMaxDistance", 5.0, 2.0, 64.0);
        b.pop();
        b.push("election");
        ELECTION_MANDAT_JOURS = b.comment("Duree du mandat de maire (jours REELS). A l'echeance, une nouvelle election s'ouvre automatiquement.")
                .defineInRange("mandatJours", 7, 1, 90);
        ELECTION_VOTE_HEURES = b.comment("Duree d'une election (heures REELLES) avant cloture et depouillement automatiques.")
                .defineInRange("voteHeures", 24, 1, 336);
        DECRET_COOLDOWN_HEURES = b.comment("Temps (heures REELLES) entre deux decrets du maire au Pupitre.")
                .defineInRange("decretCooldownHeures", 20, 1, 168);
        DECRET_DUREE_MINUTES = b.comment("Duree (minutes REELLES) de l'effet d'un decret.")
                .defineInRange("decretDureeMinutes", 60, 5, 240);
        b.pop();
        b.push("prisma");
        PRISMA_INGREDIENTS = b.comment("Ingredients a jeter dans le chaudron pour localiser un lieu (format: 'modid:item quantite').")
                .defineList("prismaIngredients",
                        List.of(
                                "minecraft:ender_pearl 16",
                                "minecraft:amethyst_shard 32",
                                "minecraft:diamond 8",
                                "minecraft:gold_ingot 32",
                                "minecraft:blaze_powder 16",
                                "minecraft:ghast_tear 3",
                                "minecraft:echo_shard 6",
                                "minecraft:nether_star 1",
                                "nexus:nyxite 4"),
                        o -> o instanceof String);
        b.pop();
        SPEC = b.build();
    }

    /** Liste des ingredients parsee en map itemId -> quantite. */
    public static Map<String, Integer> prismaIngredients() {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (String s : PRISMA_INGREDIENTS.get()) {
            String[] parts = s.trim().split("\\s+");
            if (parts.length == 0 || parts[0].isEmpty()) continue;
            int n = 1;
            if (parts.length >= 2) { try { n = Integer.parseInt(parts[1]); } catch (NumberFormatException ignored) {} }
            m.merge(parts[0], Math.max(1, n), Integer::sum);
        }
        return m;
    }
}
