package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Serveur → client : nombre de cœurs corrompus persistants du joueur (pour le HUD). */
public class SyncCorruptionPacket {
    private final int hearts;

    public SyncCorruptionPacket(int hearts) { this.hearts = hearts; }

    public void encode(FriendlyByteBuf buf) { buf.writeVarInt(hearts); }
    public static SyncCorruptionPacket decode(FriendlyByteBuf buf) { return new SyncCorruptionPacket(buf.readVarInt()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> NexusClientData.corruptedHearts = hearts));
        ctx.get().setPacketHandled(true);
    }
}
