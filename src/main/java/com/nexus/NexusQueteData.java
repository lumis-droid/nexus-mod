package com.nexus;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** État global de la quête « L'Assistant » (fil rouge Astreon). Une seule instance, sur l'overworld. */
public class NexusQueteData extends SavedData {
    public int phase = 0;
    public UUID assistant;
    public UUID boss;
    public long transformTick = 0;
    public int pagePity = 0;
    public final Set<UUID> recompenses = new HashSet<>();
    public long demolCentre = 0;
    public int demolNiveau = 0;

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("phase", phase);
        if (assistant != null) tag.putUUID("assistant", assistant);
        if (boss != null) tag.putUUID("boss", boss);
        tag.putLong("transformTick", transformTick);
        tag.putInt("pagePity", pagePity);
        tag.putLong("demolCentre", demolCentre);
        tag.putInt("demolNiveau", demolNiveau);
        ListTag rs = new ListTag();
        for (UUID u : recompenses) { CompoundTag c = new CompoundTag(); c.putUUID("id", u); rs.add(c); }
        tag.put("recompenses", rs);
        return tag;
    }

    public static NexusQueteData load(CompoundTag tag) {
        NexusQueteData d = new NexusQueteData();
        d.phase = tag.getInt("phase");
        if (tag.contains("assistant")) d.assistant = tag.getUUID("assistant");
        if (tag.contains("boss")) d.boss = tag.getUUID("boss");
        d.transformTick = tag.getLong("transformTick");
        d.pagePity = tag.getInt("pagePity");
        d.demolCentre = tag.getLong("demolCentre");
        d.demolNiveau = tag.getInt("demolNiveau");
        ListTag rs = tag.getList("recompenses", Tag.TAG_COMPOUND);
        for (int i = 0; i < rs.size(); i++) d.recompenses.add(rs.getCompound(i).getUUID("id"));
        return d;
    }

    @SuppressWarnings("deprecation")
    public static NexusQueteData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(NexusQueteData::load, NexusQueteData::new, "nexus_quete");
    }
}
