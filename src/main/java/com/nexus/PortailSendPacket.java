package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : envoie le Microp en caisse vers la destination choisie (arche du portail). */
public class PortailSendPacket {
    private final int entityId;
    private final int dest;

    public PortailSendPacket(int entityId, int dest) { this.entityId = entityId; this.dest = dest; }

    public void encode(FriendlyByteBuf b) { b.writeVarInt(entityId); b.writeVarInt(dest); }
    public static PortailSendPacket decode(FriendlyByteBuf b) { return new PortailSendPacket(b.readVarInt(), b.readVarInt()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            if (sp.serverLevel().getEntity(entityId) instanceof PortailEntity portail
                    && sp.distanceToSqr(portail) <= 64) {
                portail.depart(sp, dest);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
