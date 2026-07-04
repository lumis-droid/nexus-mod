package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Le joueur valide son kit de duel. */
public class DuelKitPacket {
    public DuelKitPacket() {}
    public void encode(FriendlyByteBuf b) {}
    public static DuelKitPacket decode(FriendlyByteBuf b) { return new DuelKitPacket(); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) NexusDuel.setReady(p);
        });
        ctx.get().setPacketHandled(true);
    }
}
