package com.nexus;

import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public class SyncPositionsPacket {
    private final long[] reinforced;
    private final long[] noDrop;

    public SyncPositionsPacket(Set<Long> r, Set<Long> n) {
        this.reinforced = r.stream().mapToLong(Long::longValue).toArray();
        this.noDrop = n.stream().mapToLong(Long::longValue).toArray();
    }
    private SyncPositionsPacket(long[] r, long[] n) { this.reinforced = r; this.noDrop = n; }

    public void encode(FriendlyByteBuf buf) {
        buf.writeLongArray(reinforced);
        buf.writeLongArray(noDrop);
    }
    public static SyncPositionsPacket decode(FriendlyByteBuf buf) {
        return new SyncPositionsPacket(buf.readLongArray(), buf.readLongArray());
    }
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> NexusClientData.update(reinforced, noDrop)));
        ctx.get().setPacketHandled(true);
    }
}
