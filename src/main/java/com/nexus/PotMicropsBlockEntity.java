package com.nexus;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Pot à Microps : stocke jusqu'à 3 Microps (instantanés complets, affichés vivants par le renderer). */
public class PotMicropsBlockEntity extends BlockEntity {
    public static final int CAP = 3;
    private List<CompoundTag> microps = new ArrayList<>();

    public PotMicropsBlockEntity(BlockPos p, BlockState s) { super(NexusMod.POT_MICROPS_BE.get(), p, s); }

    public List<CompoundTag> getMicrops() { return microps; }
    /** Génomes (phénotypes) pour le renderer. */
    public int[] getGenes() {
        int[] g = new int[microps.size()];
        for (int i = 0; i < g.length; i++) g[i] = MicropSnapshot.gene(microps.get(i));
        return g;
    }
    public void setMicrops(List<CompoundTag> list) {
        this.microps = list == null ? new ArrayList<>() : list;
        setChanged();
        if (level != null) level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (CompoundTag t : microps) list.add(t.copy());
        tag.put("MicropsData", list);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        microps = readList(tag);
    }
    /** Lit la liste d'instantanés (migre les anciens formats Genes / Microps). */
    static List<CompoundTag> readList(CompoundTag tag) {
        List<CompoundTag> out = new ArrayList<>();
        if (tag == null) return out;
        if (tag.contains("MicropsData")) {
            ListTag list = tag.getList("MicropsData", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) out.add(list.getCompound(i));
        } else if (tag.contains("Genes")) {
            for (int g : tag.getIntArray("Genes")) out.add(MicropSnapshot.fromGene(g, 1, 50, ""));
        } else if (tag.contains("Microps")) {
            for (int old : tag.getIntArray("Microps")) out.add(MicropSnapshot.fromGene(Genome.fromLegacy(old), 1, 50, ""));
        }
        return out;
    }

    @Override public CompoundTag getUpdateTag() { CompoundTag t = new CompoundTag(); saveAdditional(t); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
