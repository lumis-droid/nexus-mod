package com.nexus;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Lieux nommés du serveur (global, persistant) pour le rituel du Prisma. */
public class NexusLocationData extends SavedData {
    public static class Loc {
        public final String name, dim;
        public final BlockPos pos;
        public Loc(String name, String dim, BlockPos pos) { this.name = name; this.dim = dim; this.pos = pos; }
    }
    public final Map<String, Loc> locations = new HashMap<>();

    public static NexusLocationData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(NexusLocationData::load, NexusLocationData::new, "nexus_locations");
    }

    public void set(String name, String dim, BlockPos pos) {
        locations.put(name.toLowerCase(Locale.ROOT), new Loc(name, dim, pos));
        setDirty();
    }
    public Loc get(String name) {
        return name == null ? null : locations.get(name.toLowerCase(Locale.ROOT));
    }
    public boolean remove(String name) {
        boolean r = locations.remove(name.toLowerCase(Locale.ROOT)) != null;
        if (r) setDirty();
        return r;
    }

    public static NexusLocationData load(CompoundTag tag) {
        NexusLocationData d = new NexusLocationData();
        ListTag list = tag.getList("locations", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            d.locations.put(c.getString("key"),
                    new Loc(c.getString("name"), c.getString("dim"), new BlockPos(c.getInt("x"), c.getInt("y"), c.getInt("z"))));
        }
        return d;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<String, Loc> e : locations.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putString("key", e.getKey());
            c.putString("name", e.getValue().name);
            c.putString("dim", e.getValue().dim);
            c.putInt("x", e.getValue().pos.getX());
            c.putInt("y", e.getValue().pos.getY());
            c.putInt("z", e.getValue().pos.getZ());
            list.add(c);
        }
        tag.put("locations", list);
        return tag;
    }
}
