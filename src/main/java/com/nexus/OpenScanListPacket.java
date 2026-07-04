package com.nexus;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Serveur -> client : la Station de scan liste les Microps de l'enclos (id + libellé), à choisir. */
public class OpenScanListPacket {
    record Entry(int id, String label) {}
    private final List<Entry> entries;

    public OpenScanListPacket(List<Entry> entries) { this.entries = entries; }

    /** Construit la liste depuis les Microps proches de la station. */
    public static OpenScanListPacket of(List<Microbe> microps) {
        List<Entry> e = new ArrayList<>();
        for (Microbe m : microps) {
            int g = m.getGenome();
            String tr = Genome.traitsLabel(g);
            String who = "§f" + MicrobeData.NAMES[Genome.color(g)] + (tr.isEmpty() ? "" : " §b(" + tr + ")");
            String label = (m.hasCustomName() ? "§b" + m.getCustomName().getString() + " §7(" + who + "§7)" : who)
                    + " §7niv." + m.getMicropLevel()
                    + " " + Genome.rarityLabel(g)
                    + (m.isBaby() ? " §d(bébé)" : "") + (m.isSick() ? " §2☠" : "");
            e.add(new Entry(m.getId(), label));
        }
        return new OpenScanListPacket(e);
    }

    public void encode(FriendlyByteBuf b) {
        b.writeVarInt(entries.size());
        for (Entry e : entries) { b.writeVarInt(e.id()); b.writeUtf(e.label()); }
    }
    public static OpenScanListPacket decode(FriendlyByteBuf b) {
        int n = b.readVarInt();
        List<Entry> e = new ArrayList<>(n);
        for (int i = 0; i < n; i++) e.add(new Entry(b.readVarInt(), b.readUtf()));
        return new OpenScanListPacket(e);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                int[] ids = new int[entries.size()];
                String[] labels = new String[entries.size()];
                for (int i = 0; i < entries.size(); i++) { ids[i] = entries.get(i).id(); labels[i] = entries.get(i).label(); }
                ScanListScreen.open(ids, labels);
            }));
        ctx.get().setPacketHandled(true);
    }
}
