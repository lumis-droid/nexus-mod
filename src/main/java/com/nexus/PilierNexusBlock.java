package com.nexus;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class PilierNexusBlock extends AbstractPilierBlock {
    public PilierNexusBlock(Properties p) { super(p); }
    @Override public boolean accepts(ItemStack s) { return s.getItem() == NexusMod.ASTREON.get(); }

    @Override @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        if (l.isClientSide || t != NexusMod.PILIER_BE.get()) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<PilierBlockEntity>) TotemLogic::serverTick;
    }
}
