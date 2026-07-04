package com.nexus;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public class NexusLootData extends SavedData {
    public final Map<String, LootboxType> types = new HashMap<>();

    public CompoundTag save(CompoundTag tag) {
        CompoundTag types = new CompoundTag();
        for (var e : this.types.entrySet()) types.put(e.getKey(), e.getValue().save());
        tag.put("types", types);
        return tag;
    }

    public static NexusLootData load(CompoundTag tag) {
        NexusLootData d = new NexusLootData();
        CompoundTag types = tag.getCompound("types");
        for (String k : types.getAllKeys()) d.types.put(k, LootboxType.load(types.getCompound(k)));
        return d;
    }

    @SuppressWarnings("deprecation")
    public static NexusLootData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(NexusLootData::load, NexusLootData::new, "nexus_lootboxes");
    }
}
