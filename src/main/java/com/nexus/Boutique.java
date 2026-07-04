package com.nexus;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.world.item.Item;

/** Articles de la Boutique : un résultat (xN) contre 2 coûts, rangés par catégorie. AUCUN œuf en vente. */
public final class Boutique {
    public static final String[] CATS = { "Utilitaires", "Soins & Crocs", "Chapeaux", "Kits de sol" };

    public record Article(Supplier<Item> result, int nOut, Supplier<Item> costA, int nA, Supplier<Item> costB, int nB, int cat) {}

    public static final List<Article> ARTICLES = List.of(
            new Article(() -> NexusMod.DISTRIBUTEUR_ITEM.get(), 1, () -> NexusMod.PIECE_GLUANTE.get(), 20, () -> NexusMod.SPORE_LUMINEUSE.get(), 2, 0),
            new Article(() -> NexusMod.LAMPE_SPORES_ITEM.get(), 1, () -> NexusMod.PIECE_GLUANTE.get(), 15, () -> NexusMod.SPORE_LUMINEUSE.get(), 3, 0),
            new Article(() -> NexusMod.INCUBATEUR_ITEM.get(), 1, () -> NexusMod.PIECE_GLUANTE.get(), 30, () -> NexusMod.ECLAT_PRISMATIQUE.get(), 1, 0),
            new Article(() -> NexusMod.BORNE_FERTILITE_ITEM.get(), 1, () -> NexusMod.PIECE_GLUANTE.get(), 50, () -> NexusMod.POUSSIERE_ETOILE.get(), 1, 0),
            new Article(() -> NexusMod.BALLON_ITEM.get(), 1, () -> NexusMod.PIECE_GLUANTE.get(), 10, () -> NexusMod.SPORE_LUMINEUSE.get(), 2, 0),
            new Article(() -> NexusMod.FOUR_CROCS_ITEM.get(), 1, () -> NexusMod.PIECE_GLUANTE.get(), 25, () -> NexusMod.GELEE_MICROP.get(), 2, 0),
            new Article(() -> NexusMod.PINCE_CUISINE.get(), 1, () -> NexusMod.PIECE_GLUANTE.get(), 8, () -> NexusMod.GELEE_MICROP.get(), 1, 0),
            new Article(() -> NexusMod.CROCS.get(), 16, () -> NexusMod.PIECE_GLUANTE.get(), 6, () -> NexusMod.GELEE_MICROP.get(), 1, 1),
            new Article(() -> NexusMod.CROCS_MIEL.get(), 8, () -> NexusMod.PIECE_GLUANTE.get(), 12, () -> NexusMod.GELEE_MICROP.get(), 2, 1),
            new Article(() -> NexusMod.CROCS_DORE.get(), 4, () -> NexusMod.PIECE_GLUANTE.get(), 14, () -> NexusMod.SPORE_LUMINEUSE.get(), 2, 1),
            new Article(() -> NexusMod.CROCS_MARIN.get(), 8, () -> NexusMod.PIECE_GLUANTE.get(), 10, () -> NexusMod.GELEE_MICROP.get(), 2, 1),
            new Article(() -> NexusMod.REMEDE.get(), 2, () -> NexusMod.PIECE_GLUANTE.get(), 8, () -> NexusMod.GELEE_MICROP.get(), 2, 1),
            new Article(() -> NexusMod.VITAMINE.get(), 2, () -> NexusMod.NECTAR_LUNAIRE.get(), 1, () -> NexusMod.PIECE_GLUANTE.get(), 6, 1),
            new Article(() -> NexusMod.POUSSIERE_ETOILE.get(), 1, () -> NexusMod.NECTAR_LUNAIRE.get(), 4, () -> NexusMod.PIECE_GLUANTE.get(), 10, 1),
            new Article(() -> NexusMod.CHAPEAU_NOEUD.get(), 1, () -> NexusMod.PERLE_ABYSSALE.get(), 2, () -> NexusMod.PIECE_GLUANTE.get(), 10, 2),
            new Article(() -> NexusMod.CHAPEAU_BERET.get(), 1, () -> NexusMod.PERLE_ABYSSALE.get(), 2, () -> NexusMod.PIECE_GLUANTE.get(), 10, 2),
            new Article(() -> NexusMod.CHAPEAU_LUNETTES.get(), 1, () -> NexusMod.PERLE_ABYSSALE.get(), 3, () -> NexusMod.PIECE_GLUANTE.get(), 15, 2),
            new Article(() -> NexusMod.CHAPEAU_COURONNE.get(), 1, () -> NexusMod.PERLE_ABYSSALE.get(), 4, () -> NexusMod.POUSSIERE_ETOILE.get(), 1, 2),
            new Article(() -> NexusMod.CHAPEAU_HAUT.get(), 1, () -> NexusMod.PERLE_ABYSSALE.get(), 3, () -> NexusMod.NECTAR_LUNAIRE.get(), 1, 2),
            new Article(() -> NexusMod.KIT_SABLE.get(), 1, () -> NexusMod.PIECE_GLUANTE.get(), 6, () -> NexusMod.GELEE_MICROP.get(), 1, 3),
            new Article(() -> NexusMod.KIT_BASSIN.get(), 1, () -> NexusMod.PIECE_GLUANTE.get(), 8, () -> NexusMod.GELEE_MICROP.get(), 1, 3),
            new Article(() -> NexusMod.KIT_COPEAUX.get(), 1, () -> NexusMod.PIECE_GLUANTE.get(), 6, () -> NexusMod.GELEE_MICROP.get(), 1, 3),
            new Article(() -> NexusMod.KIT_FLEURI.get(), 1, () -> NexusMod.PIECE_GLUANTE.get(), 8, () -> NexusMod.GELEE_MICROP.get(), 1, 3)
    );

    /** Nom d'affichage d'un article. */
    public static String label(Article a) {
        String n = new net.minecraft.world.item.ItemStack(a.result().get()).getHoverName().getString();
        return a.nOut() > 1 ? n + " ×" + a.nOut() : n;
    }

    private Boutique() {}
}
