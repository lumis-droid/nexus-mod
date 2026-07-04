package com.nexus;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/** Une Nyoxite : artefact forgé en 5 strates de minerais rares dans la fonderie.
 *  Équipable dans l'emplacement « Nyoxite » (Curios), une seule à la fois — son pouvoir
 *  est actif tant qu'elle est portée. */
public class NyoxiteArtefactItem extends Item implements ICurioItem {

    public enum Pouvoir {
        COLOSSE("Le poids des montagnes coule dans vos veines.",
                "§9Passif : aucun recul, aucun dégât de chute",
                "§6Actif [R] : Frappe sismique — onde de choc à 8 blocs (25 s)"),
        ZEPHYR("Le vent ne vous précède plus, il vous suit.",
                "§fPassif : DOUBLE SAUT (re-sautez en plein vol)",
                "§6Actif [R] : Ruée — dash fulgurant du regard (8 s)"),
        SALAMANDRE("Le feu vous reconnaît comme l'un des siens.",
                "§6Passif : immunité feu et lave · vos agresseurs s'enflamment",
                "§6Actif [R] : Souffle ardent — cône de flammes (15 s)"),
        VIE("Quelque chose en vous refuse de faiblir.",
                "§aPassif : vol de vie — chaque coup porté vous rend ½ cœur",
                "§6Actif [R] : Éclosion — soigne 3 ♥ à vous et vos alliés proches, coûte 6 🍗 (45 s)"),
        SPECTRE("On ne voit que ce qui bouge.",
                "§5Passif : invisible tant que vous êtes accroupi et immobile",
                "§6Actif [R] : Pas spectral — clignez de 8 blocs, à travers les murs (20 s)"),
        ABYSSE("Les profondeurs vous ont adopté.",
                "§3Passif : respiration infinie · minage sous l'eau à pleine vitesse · nage vive",
                "§6Actif [R] : Poigne abyssale — attire la créature visée jusqu'à vous (12 s)"),
        TROUBLE("L'alliage a mal pris. Il ne murmure rien.",
                "§8Aucun pouvoir. Les strates étaient mal ordonnées.",
                "§8Actif [R] : … rien ? Vraiment ?");

        public final String legende, passif, actif;
        Pouvoir(String legende, String passif, String actif) {
            this.legende = legende; this.passif = passif; this.actif = actif;
        }
    }

    private final Pouvoir pouvoir;

    public NyoxiteArtefactItem(Pouvoir pouvoir) {
        super(new Item.Properties().stacksTo(1)
                .rarity(pouvoir == Pouvoir.TROUBLE ? Rarity.UNCOMMON : Rarity.EPIC));
        this.pouvoir = pouvoir;
    }

    public Pouvoir pouvoir() { return pouvoir; }

    /** Clic droit = s'équipe directement dans l'emplacement Nyoxite. */
    public boolean canEquipFromUse(SlotContext ctx, ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("§7« " + pouvoir.legende + " »"));
        tip.add(Component.literal(pouvoir.passif));
        tip.add(Component.literal(pouvoir.actif));
        if (pouvoir != Pouvoir.TROUBLE)
            tip.add(Component.literal("§8Se porte dans l'emplacement Nyoxite (une seule)."));
    }

    @Override
    public boolean isFoil(ItemStack stack) { return pouvoir != Pouvoir.TROUBLE; }
}
