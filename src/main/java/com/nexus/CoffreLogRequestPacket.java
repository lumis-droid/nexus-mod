package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : le joueur clique le bouton « Log » du conteneur qu'il a ouvert. */
public class CoffreLogRequestPacket {
    public CoffreLogRequestPacket() {}

    public void encode(FriendlyByteBuf b) {}

    public static CoffreLogRequestPacket decode(FriendlyByteBuf b) { return new CoffreLogRequestPacket(); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) NexusCoffreLog.demande(sp);
        });
        ctx.get().setPacketHandled(true);
    }
}
