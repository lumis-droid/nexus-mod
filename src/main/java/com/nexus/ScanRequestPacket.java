package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : demande la fiche de scan du Microp choisi dans la liste de la Station. */
public class ScanRequestPacket {
    private final int entityId;
    public ScanRequestPacket(int entityId) { this.entityId = entityId; }

    public void encode(FriendlyByteBuf b) { b.writeVarInt(entityId); }
    public static ScanRequestPacket decode(FriendlyByteBuf b) { return new ScanRequestPacket(b.readVarInt()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            if (sp.serverLevel().getEntity(entityId) instanceof Microbe m && sp.distanceToSqr(m) <= 144) {
                NexusNetwork.openScan(sp, m);
                if (m.getMicropLevel() >= Microbe.MAX_LEVEL) Objectifs.inc(sp, "scan_lvl10", 1);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
