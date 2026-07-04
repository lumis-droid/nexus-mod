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

/** État de l'élection de maire (global, overworld). */
public class NexusElectionData extends SavedData {
    public boolean open = false;
    public final Map<UUID, String> candidates = new LinkedHashMap<>();
    public final Map<UUID, UUID> votes = new LinkedHashMap<>();
    public UUID mayor;
    public String mayorName;
    public int electionId = 0;
    public long voteEnd = 0;
    public long mandatEnd = 0;

    public int decret = -1;
    public long decretFin = 0;
    public long decretProchain = 0;
    public String decretPar = "";
    public UUID consul;
    public String consulName = "";
    public long consulFin = 0;
    public final List<String> decretHistorique = new ArrayList<>();

    public int votesFor(UUID candidate) {
        int n = 0;
        for (UUID c : votes.values()) if (c.equals(candidate)) n++;
        return n;
    }

    /** Résultats triés (du plus voté au moins voté). */
    public List<Map.Entry<UUID, Integer>> results() {
        List<Map.Entry<UUID, Integer>> list = new ArrayList<>();
        for (UUID c : candidates.keySet()) list.add(Map.entry(c, votesFor(c)));
        list.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        return list;
    }

    public void resetVotes() { votes.clear(); }
    public void resetAll() { open = false; candidates.clear(); votes.clear(); }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("open", open);
        ListTag cs = new ListTag();
        for (var e : candidates.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putUUID("id", e.getKey()); c.putString("name", e.getValue());
            cs.add(c);
        }
        tag.put("candidates", cs);
        ListTag vs = new ListTag();
        for (var e : votes.entrySet()) {
            CompoundTag v = new CompoundTag();
            v.putUUID("voter", e.getKey()); v.putUUID("for", e.getValue());
            vs.add(v);
        }
        tag.put("votes", vs);
        if (mayor != null) { tag.putUUID("mayor", mayor); tag.putString("mayorName", mayorName == null ? "" : mayorName); }
        tag.putInt("electionId", electionId);
        tag.putLong("voteEnd", voteEnd);
        tag.putLong("mandatEnd", mandatEnd);
        tag.putInt("decret", decret);
        tag.putLong("decretFin", decretFin);
        tag.putLong("decretProchain", decretProchain);
        tag.putString("decretPar", decretPar == null ? "" : decretPar);
        if (consul != null) {
            tag.putUUID("consul", consul);
            tag.putString("consulName", consulName == null ? "" : consulName);
            tag.putLong("consulFin", consulFin);
        }
        ListTag hs = new ListTag();
        for (String h : decretHistorique) { CompoundTag c = new CompoundTag(); c.putString("l", h); hs.add(c); }
        tag.put("decretHistorique", hs);
        return tag;
    }

    public static NexusElectionData load(CompoundTag tag) {
        NexusElectionData d = new NexusElectionData();
        d.open = tag.getBoolean("open");
        ListTag cs = tag.getList("candidates", Tag.TAG_COMPOUND);
        for (int i = 0; i < cs.size(); i++) { CompoundTag c = cs.getCompound(i); d.candidates.put(c.getUUID("id"), c.getString("name")); }
        ListTag vs = tag.getList("votes", Tag.TAG_COMPOUND);
        for (int i = 0; i < vs.size(); i++) { CompoundTag v = vs.getCompound(i); d.votes.put(v.getUUID("voter"), v.getUUID("for")); }
        if (tag.contains("mayor")) { d.mayor = tag.getUUID("mayor"); d.mayorName = tag.getString("mayorName"); }
        d.electionId = tag.getInt("electionId");
        d.voteEnd = tag.getLong("voteEnd");
        d.mandatEnd = tag.getLong("mandatEnd");
        d.decret = tag.contains("decret") ? tag.getInt("decret") : -1;
        d.decretFin = tag.getLong("decretFin");
        d.decretProchain = tag.getLong("decretProchain");
        d.decretPar = tag.getString("decretPar");
        if (tag.contains("consul")) {
            d.consul = tag.getUUID("consul");
            d.consulName = tag.getString("consulName");
            d.consulFin = tag.getLong("consulFin");
        }
        ListTag hs = tag.getList("decretHistorique", Tag.TAG_COMPOUND);
        for (int i = 0; i < hs.size(); i++) d.decretHistorique.add(hs.getCompound(i).getString("l"));
        return d;
    }

    @SuppressWarnings("deprecation")
    public static NexusElectionData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(NexusElectionData::load, NexusElectionData::new, "nexus_election");
    }
}
