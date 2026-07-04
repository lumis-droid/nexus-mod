package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : vendre `quantite` unités de la demande d'index donné (0-2) à Orin. */
public class NegociantVendPacket {
    private final int index, quantite;
    public NegociantVendPacket(int index, int quantite) { this.index = index; this.quantite = quantite; }

    public void encode(FriendlyByteBuf b) { b.writeVarInt(index); b.writeVarInt(quantite); }
    public static NegociantVendPacket decode(FriendlyByteBuf b) { return new NegociantVendPacket(b.readVarInt(), b.readVarInt()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) NexusVillage.vend(p, index, quantite);
        });
        ctx.get().setPacketHandled(true);
    }
}
