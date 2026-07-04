package com.nexus;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Serveur -> clients : la liste des liens de corde (pour le rendu de la laisse). */
public class SyncBondsPacket {
    private final List<UUID[]> pairs;

    public SyncBondsPacket(List<NexusBondData.Bond> bonds) {
        this.pairs = new ArrayList<>();
        for (NexusBondData.Bond b : bonds) this.pairs.add(new UUID[]{ b.a, b.b });
    }
    private SyncBondsPacket(List<UUID[]> pairs, boolean raw) { this.pairs = pairs; }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(pairs.size());
        for (UUID[] p : pairs) { buf.writeUUID(p[0]); buf.writeUUID(p[1]); }
    }
    public static SyncBondsPacket decode(FriendlyByteBuf buf) {
        int n = buf.readInt();
        List<UUID[]> list = new ArrayList<>();
        for (int i = 0; i < n; i++) list.add(new UUID[]{ buf.readUUID(), buf.readUUID() });
        return new SyncBondsPacket(list, true);
    }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> NexusClientData.updateBonds(pairs)));
        ctx.get().setPacketHandled(true);
    }
}
