package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Mémorise la décoration sélectionnée sur la Table de décoration. */
public class TableDecorationBlockEntity extends BlockEntity {
    private int selected = 0;
    public TableDecorationBlockEntity(BlockPos p, BlockState s) { super(NexusMod.TABLE_DECO_BE.get(), p, s); }
    public int getSelected() { return selected; }
    public void cycle() { selected = (selected + 1) % TableDecorationBlock.NAMES.length; setChanged(); }
    public void setSelected(int s) { selected = ((s % TableDecorationBlock.NAMES.length) + TableDecorationBlock.NAMES.length) % TableDecorationBlock.NAMES.length; setChanged(); }
    @Override protected void saveAdditional(CompoundTag t) { super.saveAdditional(t); t.putInt("Sel", selected); }
    @Override public void load(CompoundTag t) { super.load(t); selected = t.getInt("Sel"); }
}
