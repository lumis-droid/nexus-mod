package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** L'état de la préparation en cours sur la Table à crocs (coups, rythme, variété). */
public class TableCrocsBlockEntity extends BlockEntity {
    int coupes = 0;
    int pilons = 0;
    int variety = 0;

    public TableCrocsBlockEntity(BlockPos pos, BlockState state) { super(NexusMod.TABLE_CROCS_BE.get(), pos, state); }

    void reset() {
        coupes = 0; pilons = 0; variety = 0;
        setChanged();
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        coupes = tag.getInt("Coupes");
        pilons = tag.getInt("Pilons");
        variety = tag.getInt("Variety");
    }
    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Coupes", coupes);
        tag.putInt("Pilons", pilons);
        tag.putInt("Variety", variety);
    }
}
