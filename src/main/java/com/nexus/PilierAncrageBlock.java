package com.nexus;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class PilierAncrageBlock extends AbstractPilierBlock {
    public PilierAncrageBlock(Properties p) { super(p); }
    @Override public boolean accepts(ItemStack s) { return s.getItem() instanceof ArtifactItem; }
    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity>
        net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level l, BlockState s, net.minecraft.world.level.block.entity.BlockEntityType<T> t) { return null; }
}
