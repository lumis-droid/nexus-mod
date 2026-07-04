package com.nexus;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Serveur -> client : ouvre l'écran du bulletin (choix du candidat). */
public class OpenBulletinPacket {
    public record Cand(UUID id, String name) {}
    private final List<Cand> candidates;

    public OpenBulletinPacket(List<Cand> candidates) { this.candidates = candidates; }

    public void encode(FriendlyByteBuf b) {
        b.writeVarInt(candidates.size());
        for (Cand c : candidates) { b.writeUUID(c.id()); b.writeUtf(c.name()); }
    }
    public static OpenBulletinPacket decode(FriendlyByteBuf b) {
        int n = b.readVarInt();
        List<Cand> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) list.add(new Cand(b.readUUID(), b.readUtf()));
        return new OpenBulletinPacket(list);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BulletinScreen.open(candidates)));
        ctx.get().setPacketHandled(true);
    }
}
