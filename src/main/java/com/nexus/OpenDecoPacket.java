package com.nexus;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Serveur -> client : ouvre l'interface de la Table de décoration (choix de la déco). */
public class OpenDecoPacket {
    private final BlockPos pos;
    private final int selected;

    public OpenDecoPacket(BlockPos pos, int selected) { this.pos = pos; this.selected = selected; }

    public void encode(FriendlyByteBuf b) { b.writeBlockPos(pos); b.writeVarInt(selected); }
    public static OpenDecoPacket decode(FriendlyByteBuf b) { return new OpenDecoPacket(b.readBlockPos(), b.readVarInt()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> DecoScreen.open(pos, selected)));
        ctx.get().setPacketHandled(true);
    }
}
