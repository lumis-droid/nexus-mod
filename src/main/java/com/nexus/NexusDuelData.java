package com.nexus;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Données persistantes du système de duel :
 *  - les 2 points de spawn de l'arène ;
 *  - les inventaires sauvegardés des joueurs en duel (anti-perte si le serveur redémarre en plein duel).
 */
public class NexusDuelData extends SavedData {
    public BlockPos pos1, pos2;
    public BlockPos center;
    public int radius = 0;
    public BlockPos ready1, ready2;
    public BlockPos spectator;
    public String dim = "minecraft:overworld";
    /** UUID -> état complet sauvegardé à restaurer (inv, xp, position…). */
    public final Map<UUID, CompoundTag> pending = new HashMap<>();

    public boolean arenaReady() { return pos1 != null && pos2 != null && center != null && radius > 0; }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (pos1 != null) tag.putLong("pos1", pos1.asLong());
        if (pos2 != null) tag.putLong("pos2", pos2.asLong());
        if (center != null) tag.putLong("center", center.asLong());
        tag.putInt("radius", radius);
        if (ready1 != null) tag.putLong("ready1", ready1.asLong());
        if (ready2 != null) tag.putLong("ready2", ready2.asLong());
        if (spectator != null) tag.putLong("spectator", spectator.asLong());
        tag.putString("dim", dim);
        ListTag list = new ListTag();
        for (var e : pending.entrySet()) {
            CompoundTag c = e.getValue().copy();
            c.putUUID("uuid", e.getKey());
            list.add(c);
        }
        tag.put("pending", list);
        return tag;
    }

    public static NexusDuelData load(CompoundTag tag) {
        NexusDuelData d = new NexusDuelData();
        if (tag.contains("pos1")) d.pos1 = BlockPos.of(tag.getLong("pos1"));
        if (tag.contains("pos2")) d.pos2 = BlockPos.of(tag.getLong("pos2"));
        if (tag.contains("center")) d.center = BlockPos.of(tag.getLong("center"));
        d.radius = tag.getInt("radius");
        if (tag.contains("ready1")) d.ready1 = BlockPos.of(tag.getLong("ready1"));
        if (tag.contains("ready2")) d.ready2 = BlockPos.of(tag.getLong("ready2"));
        if (tag.contains("spectator")) d.spectator = BlockPos.of(tag.getLong("spectator"));
        if (tag.contains("dim")) d.dim = tag.getString("dim");
        ListTag list = tag.getList("pending", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            d.pending.put(c.getUUID("uuid"), c);
        }
        return d;
    }

    @SuppressWarnings("deprecation")
    public static NexusDuelData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(NexusDuelData::load, NexusDuelData::new, "nexus_duel");
    }
}
