package com.nexus;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Pioche assemblée d'une Tête de pioche ardente et d'un bâton : palier Ardent (au-dessus
 *  du diamant), si chaude que les minerais sortent déjà fondus (NexusFonderie.onBreak). */
public class PiocheArdenteItem extends PickaxeItem {
    public PiocheArdenteItem() {
        super(ArdentTier.INSTANCE, 1, -2.8f, new net.minecraft.world.item.Item.Properties()
                .rarity(net.minecraft.world.item.Rarity.RARE));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("§6Le taillant est brûlant en permanence."));
        tip.add(Component.literal("§7Fond ce qu'elle mine : le fer sort en lingots,"));
        tip.add(Component.literal("§7le sable en verre, la pierre reste lisse…"));
        tip.add(Component.literal("§8Palier Ardent : surpasse le diamant · se répare au Lingot ardent."));
    }
}
