package com.nexus;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Un motif de fonderie : une plaque gravée d'une forme en creux. Posé dans le Porte-motif,
 *  il reçoit le métal ardent en fusion et donne sa forme à la pièce. S'use à chaque coulée. */
public class MotifItem extends Item {
    private final Supplier<Item> produit;
    private final int quantite;
    private final boolean nyoxite;

    public MotifItem(Supplier<Item> produit, int quantite) {
        super(new Item.Properties().durability(10));
        this.produit = produit;
        this.quantite = quantite;
        this.nyoxite = false;
    }

    /** Le motif à nyoxite : il reçoit 5 strates de minerais rares, la séquence fait l'artefact. */
    public MotifItem() {
        super(new Item.Properties().durability(10).rarity(net.minecraft.world.item.Rarity.RARE));
        this.produit = null;
        this.quantite = 0;
        this.nyoxite = true;
    }

    public boolean estNyoxite() { return nyoxite; }

    /** Ce que la coulée démoule (vide pour le motif à nyoxite : géré par strates). */
    public ItemStack coule() { return nyoxite ? ItemStack.EMPTY : new ItemStack(produit.get(), quantite); }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("§7Se pose dans le §6Porte-motif§7 de la fonderie."));
        if (nyoxite) {
            tip.add(Component.literal("§5Reçoit 5 strates de minerais rares, coulées à la suite."));
            tip.add(Component.literal("§5L'ORDRE des strates décide de la Nyoxite obtenue."));
            tip.add(Component.literal("§8Une gravure ancienne : « diamant, débris, diamant, débris, diamant"));
            tip.add(Component.literal("§8réveillent le Colosse ». Les autres séquences sont à découvrir…"));
        } else {
            tip.add(Component.literal("§6Coule : " + (quantite > 1 ? quantite + " × " : "") + coule().getHoverName().getString()));
            tip.add(Component.literal("§8Résiste à 10 coulées."));
        }
    }
}
