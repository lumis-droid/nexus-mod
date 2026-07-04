package com.nexus;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Serveur -> client : ouvre l'interface du Totem du Village. */
public class OpenTotemPacket {
    private final BlockPos pos;
    private final int level;
    private final boolean active;

    public OpenTotemPacket(BlockPos pos, int level, boolean active) { this.pos = pos; this.level = level; this.active = active; }

    public void encode(FriendlyByteBuf b) { b.writeBlockPos(pos); b.writeVarInt(level); b.writeBoolean(active); }
    public static OpenTotemPacket decode(FriendlyByteBuf b) { return new OpenTotemPacket(b.readBlockPos(), b.readVarInt(), b.readBoolean()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> TotemScreen.open(pos, level, active)));
        ctx.get().setPacketHandled(true);
    }
}
