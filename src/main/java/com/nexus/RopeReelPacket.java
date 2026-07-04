package com.nexus;

import java.util.UUID;
import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : le joueur tient la touche pour remonter/ramener son partenaire de corde. */
public class RopeReelPacket {
    public RopeReelPacket() {}
    public void encode(FriendlyByteBuf b) {}
    public static RopeReelPacket decode(FriendlyByteBuf b) { return new RopeReelPacket(); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null) return;
            MinecraftServer server = p.getServer();
            if (server == null) return;
            NexusBondData data = NexusBondData.get(server);
            UUID partner = data.partnerOf(p.getUUID());
            if (partner == null) return;
            Entity q = NexusEvents.resolve(server, partner);
            if (q == null || q.level() != p.level()) return;

            Vec3 to = p.position().subtract(q.position());
            if (to.length() < 0.6) return;
            Vec3 horiz = new Vec3(to.x, 0, to.z);
            double hl = horiz.length();
            Vec3 dirH = hl > 0.05 ? horiz.scale(1.0 / hl) : Vec3.ZERO;
            double up = p.getY() > q.getY() + 0.3 ? 0.22 : 0.04;
            Vec3 imp = dirH.scale(0.12).add(0, up, 0);
            q.setDeltaMovement(q.getDeltaMovement().scale(0.55).add(imp));
            q.fallDistance = 0f;
            q.hurtMarked = true;
            if (q instanceof ServerPlayer sq) sq.connection.send(new ClientboundSetEntityMotionPacket(sq));
        });
        ctx.get().setPacketHandled(true);
    }
}
