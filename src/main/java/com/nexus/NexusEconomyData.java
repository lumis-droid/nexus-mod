package com.nexus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Porte-monnaie virtuel par joueur (en Pièces Nexus). Global, overworld. */
public class NexusEconomyData extends SavedData {
    public final Map<UUID, Long> balance = new LinkedHashMap<>();
    public final Map<UUID, String> names = new LinkedHashMap<>();

    public long get(UUID id) { return balance.getOrDefault(id, 0L); }

    public void set(UUID id, long amount, String name) {
        balance.put(id, Math.max(0, amount));
        if (name != null) names.put(id, name);
        setDirty();
    }

    public void add(UUID id, long delta, String name) { set(id, get(id) + delta, name); }

    /** Classement (du plus riche au moins riche). */
    public List<Map.Entry<UUID, Long>> top(int limit) {
        List<Map.Entry<UUID, Long>> l = new ArrayList<>(balance.entrySet());
        l.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        return l.size() > limit ? l.subList(0, limit) : l;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (var e : balance.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putUUID("id", e.getKey());
            c.putLong("bal", e.getValue());
            c.putString("name", names.getOrDefault(e.getKey(), ""));
            list.add(c);
        }
        tag.put("accounts", list);
        return tag;
    }

    public static NexusEconomyData load(CompoundTag tag) {
        NexusEconomyData d = new NexusEconomyData();
        ListTag list = tag.getList("accounts", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            d.balance.put(c.getUUID("id"), c.getLong("bal"));
            d.names.put(c.getUUID("id"), c.getString("name"));
        }
        return d;
    }

    @SuppressWarnings("deprecation")
    public static NexusEconomyData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(NexusEconomyData::load, NexusEconomyData::new, "nexus_economy");
    }
}
