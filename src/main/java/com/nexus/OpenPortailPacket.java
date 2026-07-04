package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Serveur -> client : ouvre l'écran de choix de destination du Portail (arche). */
public class OpenPortailPacket {
    private final int entityId;
    private final boolean otarie;
    private final int count, max;

    public OpenPortailPacket(int entityId, boolean otarie, int count, int max) {
        this.entityId = entityId; this.otarie = otarie; this.count = count; this.max = max;
    }

    public void encode(FriendlyByteBuf b) { b.writeVarInt(entityId); b.writeBoolean(otarie); b.writeVarInt(count); b.writeVarInt(max); }
    public static OpenPortailPacket decode(FriendlyByteBuf b) {
        return new OpenPortailPacket(b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> PortailScreen.open(entityId, otarie, count, max)));
        ctx.get().setPacketHandled(true);
    }
}
