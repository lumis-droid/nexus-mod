package com.nexus;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/** Herbe à Crocs : culture façon blé. Récoltée, elle donne des Herbes à Crocs (graine + ingrédient),
 *  transformées en Crocs à la Table à Crocs. */
public class CropHerbeBlock extends CropBlock {
    public CropHerbeBlock(Properties p) { super(p); }

    @Override protected ItemLike getBaseSeedId() { return NexusMod.HERBE_CROCS.get(); }
}
