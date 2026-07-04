package com.nexus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public class NexusStandData extends SavedData {
    public final List<Map<Long, String>> shapes = new ArrayList<>();
    public final Map<String, CompoundTag> types = new HashMap<>();

    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map<Long, String> shape : shapes) {
            CompoundTag s = new CompoundTag();
            ListTag entries = new ListTag();
            for (var e : shape.entrySet()) {
                CompoundTag c = new CompoundTag();
                c.putLong("o", e.getKey()); c.putString("b", e.getValue());
                entries.add(c);
            }
            s.put("e", entries); list.add(s);
        }
        tag.put("shapes", list);
        CompoundTag tp = new CompoundTag();
        for (var e : types.entrySet()) tp.put(e.getKey(), e.getValue());
        tag.put("types", tp);
        return tag;
    }

    public static NexusStandData load(CompoundTag tag) {
        NexusStandData d = new NexusStandData();
        ListTag list = tag.getList("shapes", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ListTag entries = list.getCompound(i).getList("e", Tag.TAG_COMPOUND);
            Map<Long, String> shape = new HashMap<>();
            for (int k = 0; k < entries.size(); k++) {
                CompoundTag c = entries.getCompound(k);
                shape.put(c.getLong("o"), c.getString("b"));
            }
            d.shapes.add(shape);
        }
        CompoundTag tp = tag.getCompound("types");
        for (String k : tp.getAllKeys()) d.types.put(k, tp.getCompound(k));
        return d;
    }

    @SuppressWarnings("deprecation")
    public static NexusStandData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(NexusStandData::load, NexusStandData::new, "nexus_stands");
    }
}
