package com.nexus;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Maison personnelle par joueur (UUID -> position + dimension). Global (overworld data storage). */
public class NexusHomeData extends SavedData {
    public static class Home {
        public final String dim; public final double x, y, z; public final float yaw, pitch;
        public Home(String dim, double x, double y, double z, float yaw, float pitch) {
            this.dim = dim; this.x = x; this.y = y; this.z = z; this.yaw = yaw; this.pitch = pitch;
        }
    }

    public final Map<UUID, Home> homes = new HashMap<>();

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag m = new CompoundTag();
        for (var e : homes.entrySet()) {
            Home h = e.getValue();
            CompoundTag c = new CompoundTag();
            c.putString("dim", h.dim);
            c.putDouble("x", h.x); c.putDouble("y", h.y); c.putDouble("z", h.z);
            c.putFloat("yaw", h.yaw); c.putFloat("pitch", h.pitch);
            m.put(e.getKey().toString(), c);
        }
        tag.put("homes", m);
        return tag;
    }

    public static NexusHomeData load(CompoundTag tag) {
        NexusHomeData d = new NexusHomeData();
        CompoundTag m = tag.getCompound("homes");
        for (String k : m.getAllKeys()) {
            CompoundTag c = m.getCompound(k);
            try {
                d.homes.put(UUID.fromString(k), new Home(c.getString("dim"),
                        c.getDouble("x"), c.getDouble("y"), c.getDouble("z"),
                        c.getFloat("yaw"), c.getFloat("pitch")));
            } catch (IllegalArgumentException ignored) {}
        }
        return d;
    }

    @SuppressWarnings("deprecation")
    public static NexusHomeData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(NexusHomeData::load, NexusHomeData::new, "nexus_homes");
    }
}
