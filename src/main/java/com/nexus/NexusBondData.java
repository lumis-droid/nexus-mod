package com.nexus;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/** Liens de corde entre joueurs (global, persistant). */
public class NexusBondData extends SavedData {
    public static class Bond {
        public final UUID a, b;
        /** Positions au tick precedent (transient, pour detecter les teleportations). */
        public transient Vec3 prevA, prevB;
        public Bond(UUID a, UUID b) { this.a = a; this.b = b; }
    }
    public final List<Bond> bonds = new ArrayList<>();

    /** Renvoie l'UUID du partenaire de id, ou null si non lie. */
    public UUID partnerOf(UUID id) {
        for (Bond b : bonds) {
            if (b.a.equals(id)) return b.b;
            if (b.b.equals(id)) return b.a;
        }
        return null;
    }

    public static NexusBondData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(NexusBondData::load, NexusBondData::new, "nexus_bonds");
    }

    public boolean isBonded(UUID id) {
        for (Bond b : bonds) if (b.a.equals(id) || b.b.equals(id)) return true;
        return false;
    }
    public void add(UUID a, UUID b) { bonds.add(new Bond(a, b)); setDirty(); }
    public boolean removeFor(UUID id) {
        boolean r = bonds.removeIf(b -> b.a.equals(id) || b.b.equals(id));
        if (r) setDirty();
        return r;
    }

    public static NexusBondData load(CompoundTag tag) {
        NexusBondData d = new NexusBondData();
        ListTag list = tag.getList("bonds", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            if (c.hasUUID("a") && c.hasUUID("b")) d.bonds.add(new Bond(c.getUUID("a"), c.getUUID("b")));
        }
        return d;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Bond b : bonds) {
            CompoundTag c = new CompoundTag();
            c.putUUID("a", b.a); c.putUUID("b", b.b);
            list.add(c);
        }
        tag.put("bonds", list);
        return tag;
    }
}
