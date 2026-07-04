package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Table de scan : contient une Caisse à analyser (affiche niveau/bonheur). */
public class TableScanBlockEntity extends BlockEntity {
    private ItemStack caisse = ItemStack.EMPTY;

    public TableScanBlockEntity(BlockPos p, BlockState s) { super(NexusMod.TABLE_SCAN_BE.get(), p, s); }

    public ItemStack getCaisse() { return caisse; }
    public boolean hasCaisse() { return !caisse.isEmpty(); }
    public void setCaisse(ItemStack s) { caisse = s; setChanged(); if (level != null) level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3); }

    @Override protected void saveAdditional(CompoundTag t) { super.saveAdditional(t); if (!caisse.isEmpty()) t.put("Caisse", caisse.save(new CompoundTag())); }
    @Override public void load(CompoundTag t) { super.load(t); caisse = t.contains("Caisse") ? ItemStack.of(t.getCompound("Caisse")) : ItemStack.EMPTY; }
    @Override public CompoundTag getUpdateTag() { CompoundTag t = new CompoundTag(); saveAdditional(t); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
