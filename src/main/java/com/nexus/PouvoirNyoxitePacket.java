package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : le joueur appuie sur la touche Pouvoir (R) — capacité active de sa Nyoxite. */
public class PouvoirNyoxitePacket {
    public PouvoirNyoxitePacket() {}

    public void encode(FriendlyByteBuf b) {}

    public static PouvoirNyoxitePacket decode(FriendlyByteBuf b) { return new PouvoirNyoxitePacket(); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) NexusPouvoirs.activePouvoir(sp);
        });
        ctx.get().setPacketHandled(true);
    }
}
