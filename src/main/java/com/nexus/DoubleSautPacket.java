package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : double saut du Zéphyr (l'élan est client, le serveur valide et habille). */
public class DoubleSautPacket {
    public DoubleSautPacket() {}

    public void encode(FriendlyByteBuf b) {}

    public static DoubleSautPacket decode(FriendlyByteBuf b) { return new DoubleSautPacket(); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) NexusPouvoirs.doubleSaut(sp);
        });
        ctx.get().setPacketHandled(true);
    }
}
