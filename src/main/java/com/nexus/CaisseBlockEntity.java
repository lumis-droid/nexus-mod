package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Contenu d'une Caisse posée : 1 Microp (instantané complet : allèles, XP, lignée…) ou vide. */
public class CaisseBlockEntity extends BlockEntity {
    private CompoundTag snap = null;

    public CaisseBlockEntity(BlockPos p, BlockState s) { super(NexusMod.CAISSE_BE.get(), p, s); }

    public CompoundTag getSnap() { return snap; }
    public int getGene() { return MicropSnapshot.gene(snap); }
    public int getColor() { int g = getGene(); return g < 0 ? -1 : Genome.color(g); }
    public boolean isShiny() { int g = getGene(); return g >= 0 && Genome.shiny(g); }
    public int getMicropLevel() { return MicropSnapshot.level(snap); }
    public int getHappy() { return MicropSnapshot.happy(snap); }
    public String getName() { return MicropSnapshot.name(snap); }
    public boolean isEmpty() { return snap == null || getGene() < 0; }
    public void clear() { setSnap(null); }
    public void setSnap(CompoundTag t) {
        this.snap = t;
        setChanged();
        if (level != null) level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
    }

    @Override protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        if (snap != null) t.put("Microp", snap.copy());
    }
    @Override public void load(CompoundTag t) {
        super.load(t);
        if (t.contains("Microp")) snap = t.getCompound("Microp").copy();
        else if (t.contains("Gene"))
            snap = MicropSnapshot.fromGene(t.getInt("Gene"), t.getInt("Level"), t.getInt("Happy"), t.getString("Name"));
        else if (t.contains("Color"))
            snap = MicropSnapshot.fromGene(Genome.pack(t.getInt("Color"), t.getBoolean("Shiny"), 0, 0, 3, 0),
                    t.getInt("Level"), t.getInt("Happy"), t.getString("Name"));
        else snap = null;
    }
    @Override public CompoundTag getUpdateTag() { CompoundTag t = new CompoundTag(); saveAdditional(t); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
