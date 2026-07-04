package com.nexus;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class NexusSavedData extends SavedData {
    public final Set<Long> reinforced = new HashSet<>();
    public final Set<Long> noDrop = new HashSet<>();
    /** Blocs corrompus : position -> id du bloc d'origine (pour restauration par le Purificateur). Ne droppent rien. */
    public final Map<Long, String> corrupted = new HashMap<>();
    /** Positions des blocs-source de Corruption (pour /nexus corruption clear). */
    public final Set<Long> corruptionSources = new HashSet<>();
    /** Positions des Stabilisateurs posés : bloquent la propagation de la corruption autour d'eux. */
    public final Set<Long> stabilizers = new HashSet<>();
    /** Totem du Village actif (un seul par dimension) : position du bloc bas, et niveau. MIN_VALUE = aucun. */
    public long totemPos = Long.MIN_VALUE;
    public int totemLevel = 0;
    public long lastRitual = Long.MIN_VALUE;

    public static NexusSavedData load(CompoundTag tag) {
        NexusSavedData d = new NexusSavedData();
        for (long l : tag.getLongArray("reinforced")) d.reinforced.add(l);
        for (long l : tag.getLongArray("noDrop")) d.noDrop.add(l);
        ListTag cor = tag.getList("corrupted", Tag.TAG_COMPOUND);
        for (int i = 0; i < cor.size(); i++) { CompoundTag c = cor.getCompound(i); d.corrupted.put(c.getLong("p"), c.getString("b")); }
        for (long l : tag.getLongArray("corruptionSources")) d.corruptionSources.add(l);
        for (long l : tag.getLongArray("stabilizers")) d.stabilizers.add(l);
        if (tag.contains("totemPos")) d.totemPos = tag.getLong("totemPos");
        d.totemLevel = tag.getInt("totemLevel");
        if (tag.contains("lastRitual")) d.lastRitual = tag.getLong("lastRitual");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("reinforced", reinforced.stream().mapToLong(Long::longValue).toArray());
        tag.putLongArray("noDrop", noDrop.stream().mapToLong(Long::longValue).toArray());
        ListTag cor = new ListTag();
        for (var e : corrupted.entrySet()) { CompoundTag c = new CompoundTag(); c.putLong("p", e.getKey()); c.putString("b", e.getValue()); cor.add(c); }
        tag.put("corrupted", cor);
        tag.putLongArray("corruptionSources", corruptionSources.stream().mapToLong(Long::longValue).toArray());
        tag.putLongArray("stabilizers", stabilizers.stream().mapToLong(Long::longValue).toArray());
        tag.putLong("totemPos", totemPos);
        tag.putInt("totemLevel", totemLevel);
        tag.putLong("lastRitual", lastRitual);
        return tag;
    }

    @SuppressWarnings("deprecation")
    public static NexusSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(NexusSavedData::load, NexusSavedData::new, "nexus_data");
    }
}
