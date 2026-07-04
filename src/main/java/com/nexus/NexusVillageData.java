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

/** État persistant de la vie économique du village : Négociant (demandes du jour, caisse),
 *  Loterie (tickets, cagnotte, gain en attente) et Caravane (mises, voyage, parts).
 *  Tous les montants sont en CENTIMES (1 Pièce = 100 c). */
public class NexusVillageData extends SavedData {
    public int jour = 0;

    public int[] demandes = new int[0];
    public int caisse = 0;
    public final Map<UUID, Integer> ventesJour = new HashMap<>();

    public int ticketsVendus = 0;
    public final Map<UUID, Integer> ticketsJoueur = new HashMap<>();
    public final Map<Integer, UUID> tickets = new HashMap<>();
    public int cagnotte = 0;
    public int gainNumero = -1;
    public int gainJour = 0;
    public int gainMontant = 0;

    public BlockPos garage = null;
    public UUID chariot = null;
    public final Map<UUID, Integer> mises = new HashMap<>();
    public boolean enVoyage = false;
    public long retourMs = 0;
    public int cargaison = 0;
    public final Map<UUID, Integer> misesVoyage = new HashMap<>();
    public final Map<UUID, Integer> parts = new HashMap<>();
    public int dernierResultat = 0;

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("jour", jour);
        tag.putIntArray("demandes", demandes);
        tag.putInt("caisse", caisse);
        tag.put("ventesJour", mapIntTag(ventesJour));
        tag.putInt("ticketsVendus", ticketsVendus);
        tag.put("ticketsJoueur", mapIntTag(ticketsJoueur));
        ListTag ts = new ListTag();
        for (var e : tickets.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putInt("n", e.getKey()); c.putUUID("id", e.getValue());
            ts.add(c);
        }
        tag.put("tickets", ts);
        tag.putInt("cagnotte", cagnotte);
        tag.putInt("gainNumero", gainNumero);
        tag.putInt("gainJour", gainJour);
        tag.putInt("gainMontant", gainMontant);
        if (garage != null) tag.putLong("garage", garage.asLong());
        if (chariot != null) tag.putUUID("chariot", chariot);
        tag.put("mises", mapIntTag(mises));
        tag.putBoolean("enVoyage", enVoyage);
        tag.putLong("retourMs", retourMs);
        tag.putInt("cargaison", cargaison);
        tag.put("misesVoyage", mapIntTag(misesVoyage));
        tag.put("parts", mapIntTag(parts));
        tag.putInt("dernierResultat", dernierResultat);
        return tag;
    }

    private static ListTag mapIntTag(Map<UUID, Integer> m) {
        ListTag l = new ListTag();
        for (var e : m.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putUUID("id", e.getKey()); c.putInt("v", e.getValue());
            l.add(c);
        }
        return l;
    }

    private static void litMap(CompoundTag tag, String cle, Map<UUID, Integer> dest) {
        ListTag l = tag.getList(cle, Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) dest.put(l.getCompound(i).getUUID("id"), l.getCompound(i).getInt("v"));
    }

    public static NexusVillageData load(CompoundTag tag) {
        NexusVillageData d = new NexusVillageData();
        d.jour = tag.getInt("jour");
        d.demandes = tag.getIntArray("demandes");
        d.caisse = tag.getInt("caisse");
        litMap(tag, "ventesJour", d.ventesJour);
        d.ticketsVendus = tag.getInt("ticketsVendus");
        litMap(tag, "ticketsJoueur", d.ticketsJoueur);
        ListTag ts = tag.getList("tickets", Tag.TAG_COMPOUND);
        for (int i = 0; i < ts.size(); i++) d.tickets.put(ts.getCompound(i).getInt("n"), ts.getCompound(i).getUUID("id"));
        d.cagnotte = tag.getInt("cagnotte");
        d.gainNumero = tag.getInt("gainNumero");
        d.gainJour = tag.getInt("gainJour");
        d.gainMontant = tag.getInt("gainMontant");
        d.garage = tag.contains("garage") ? BlockPos.of(tag.getLong("garage")) : null;
        d.chariot = tag.contains("chariot") ? tag.getUUID("chariot") : null;
        litMap(tag, "mises", d.mises);
        d.enVoyage = tag.getBoolean("enVoyage");
        d.retourMs = tag.getLong("retourMs");
        d.cargaison = tag.getInt("cargaison");
        litMap(tag, "misesVoyage", d.misesVoyage);
        litMap(tag, "parts", d.parts);
        d.dernierResultat = tag.getInt("dernierResultat");
        return d;
    }

    @SuppressWarnings("deprecation")
    public static NexusVillageData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(NexusVillageData::load, NexusVillageData::new, "nexus_village");
    }
}
