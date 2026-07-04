package com.nexus;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Portail vers Microps Land : mémorise les Microps partis en expédition (instantané complet + destination + retour). */
public class PortailBlockEntity extends BlockEntity {
    public static final int MAX = 5;
    private final List<CompoundTag> out = new ArrayList<>();

    public PortailBlockEntity(BlockPos p, BlockState s) { super(NexusMod.PORTAIL_BE.get(), p, s); }

    public int count() { return out.size(); }
    public boolean isFull() { return out.size() >= MAX; }

    /** Ajoute une expédition (un Microp part vers une destination). */
    public void send(CompoundTag snap, int dest, long retTick) {
        CompoundTag t = new CompoundTag();
        t.put("Snap", snap.copy()); t.putInt("Dest", dest); t.putLong("Ret", retTick);
        out.add(t); setChanged();
    }

    /** Retire et renvoie les expéditions terminées (retour <= maintenant). */
    public List<CompoundTag> collect(long now) {
        List<CompoundTag> done = new ArrayList<>();
        out.removeIf(t -> { if (t.getLong("Ret") <= now) { done.add(t); return true; } return false; });
        if (!done.isEmpty()) setChanged();
        return done;
    }

    /** Vide TOUTES les expéditions (migration du vieux bloc vers l'arche). */
    public List<CompoundTag> collectAll() {
        List<CompoundTag> all = new ArrayList<>(out);
        out.clear(); setChanged();
        return all;
    }

    /** Ticks avant le prochain retour (Long.MAX_VALUE si aucune expédition en cours). */
    public long nextReturnIn(long now) {
        long best = Long.MAX_VALUE;
        for (CompoundTag t : out) { long r = t.getLong("Ret") - now; if (r > 0 && r < best) best = r; }
        return best;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (CompoundTag t : out) list.add(t);
        tag.put("Out", list);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        out.clear();
        ListTag list = tag.getList("Out", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            if (!t.contains("Snap") && t.contains("Gene")) {
                CompoundTag n = new CompoundTag();
                n.put("Snap", MicropSnapshot.fromGene(t.getInt("Gene"), t.getInt("Level"), t.getInt("Happy"), t.getString("Name")));
                n.putInt("Dest", Expedition.GROTTE);
                n.putLong("Ret", t.getLong("Ret"));
                t = n;
            }
            out.add(t);
        }
    }
}
