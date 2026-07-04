package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : réclame la récompense d'un objectif du Carnet, puis rafraîchit le Carnet. */
public class ClaimObjectifPacket {
    private final int index;
    public ClaimObjectifPacket(int index) { this.index = index; }

    public void encode(FriendlyByteBuf b) { b.writeVarInt(index); }
    public static ClaimObjectifPacket decode(FriendlyByteBuf b) { return new ClaimObjectifPacket(b.readVarInt()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            if (Objectifs.claim(sp, index)) NexusNetwork.openCarnet(sp);
        });
        ctx.get().setPacketHandled(true);
    }
}
