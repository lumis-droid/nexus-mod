package com.nexus;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/** Le grand-œuvre de la fonderie : couler 5 strates de minerais rares À LA SUITE dans le
 *  Motif : nyoxite. La SÉQUENCE fait l'artefact — bonne séquence = Nyoxite de pouvoir,
 *  mauvaise = Nyoxite trouble. Alphabet : diamant, émeraude, débris antiques, améthyste,
 *  quartz, nyxite. */
public final class NexusNyoxite {
    private NexusNyoxite() {}

    /** Minerais rares acceptés comme strate (catalyseur du fondeur). */
    public static final Set<Item> CATALYSEURS = Set.of(
            Items.DIAMOND, Items.EMERALD, Items.NETHERITE_SCRAP,
            Items.AMETHYST_SHARD, Items.QUARTZ);

    public static boolean estCatalyseur(ItemStack st) {
        return CATALYSEURS.contains(st.getItem()) || st.is(NexusMod.NYXITE.get());
    }

    /** séquence (ids joints par ',') -> artefact. */
    public static final Map<String, Supplier<Item>> RECETTES = new LinkedHashMap<>();
    static {
        RECETTES.put(seq("minecraft:diamond", "minecraft:netherite_scrap", "minecraft:diamond", "minecraft:netherite_scrap", "minecraft:diamond"),
                () -> NexusMod.NYOXITE_COLOSSE.get());
        RECETTES.put(seq("minecraft:quartz", "minecraft:emerald", "minecraft:quartz", "minecraft:emerald", "minecraft:quartz"),
                () -> NexusMod.NYOXITE_ZEPHYR.get());
        RECETTES.put(seq("minecraft:netherite_scrap", "minecraft:quartz", "minecraft:netherite_scrap", "minecraft:quartz", "minecraft:netherite_scrap"),
                () -> NexusMod.NYOXITE_SALAMANDRE.get());
        RECETTES.put(seq("minecraft:emerald", "minecraft:emerald", "nexus:nyxite", "minecraft:emerald", "minecraft:emerald"),
                () -> NexusMod.NYOXITE_VIE.get());
        RECETTES.put(seq("minecraft:amethyst_shard", "nexus:nyxite", "minecraft:amethyst_shard", "nexus:nyxite", "minecraft:amethyst_shard"),
                () -> NexusMod.NYOXITE_SPECTRE.get());
        RECETTES.put(seq("nexus:nyxite", "minecraft:amethyst_shard", "minecraft:emerald", "minecraft:amethyst_shard", "nexus:nyxite"),
                () -> NexusMod.NYOXITE_ABYSSE.get());
    }

    private static String seq(String... ids) { return String.join(",", ids); }

    public static String id(ItemStack st) {
        return String.valueOf(ForgeRegistries.ITEMS.getKey(st.getItem()));
    }

    /** L'artefact d'une séquence complète (trouble si aucune recette ne correspond). */
    public static Item artefact(List<String> strates) {
        Supplier<Item> s = RECETTES.get(String.join(",", strates));
        return s != null ? s.get() : NexusMod.NYOXITE_TROUBLE.get();
    }

    /** Vrai si ce début de séquence peut encore mener à une recette (pour le feedback sonore). */
    public static boolean prefixePrometteur(List<String> strates) {
        String p = String.join(",", strates);
        return RECETTES.keySet().stream().anyMatch(k -> k.startsWith(p));
    }
}
