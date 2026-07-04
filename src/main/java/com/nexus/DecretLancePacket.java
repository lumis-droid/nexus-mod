package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : le maire (ou Consul) lance le décret d'index donné depuis le Pupitre. */
public class DecretLancePacket {
    private final int id;
    public DecretLancePacket(int id) { this.id = id; }

    public void encode(FriendlyByteBuf b) { b.writeVarInt(id); }
    public static DecretLancePacket decode(FriendlyByteBuf b) { return new DecretLancePacket(b.readVarInt()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) NexusDecret.lance(p.server, p, id);
        });
        ctx.get().setPacketHandled(true);
    }
}
