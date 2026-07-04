package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Serveur -> client : ouvre le Carnet à Microps (collection + traits + objectifs + stats). */
public class OpenCarnetPacket {
    private final int[] counts;
    private final int[] shiny;
    private final int patterns;
    private final int traits;
    private final int[] objectifs;
    private final int claimed;
    private final int[] stats;

    public OpenCarnetPacket(int[] counts, int[] shiny, int patterns, int traits, int[] objectifs, int claimed, int[] stats) {
        this.counts = counts; this.shiny = shiny; this.patterns = patterns; this.traits = traits;
        this.objectifs = objectifs; this.claimed = claimed; this.stats = stats;
    }

    public void encode(FriendlyByteBuf b) {
        b.writeVarIntArray(counts); b.writeVarIntArray(shiny); b.writeVarInt(patterns); b.writeVarInt(traits);
        b.writeVarIntArray(objectifs); b.writeVarInt(claimed); b.writeVarIntArray(stats);
    }
    public static OpenCarnetPacket decode(FriendlyByteBuf b) {
        return new OpenCarnetPacket(b.readVarIntArray(), b.readVarIntArray(), b.readVarInt(), b.readVarInt(),
                b.readVarIntArray(), b.readVarInt(), b.readVarIntArray());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> CarnetScreen.open(counts, shiny, patterns, traits, objectifs, claimed, stats)));
        ctx.get().setPacketHandled(true);
    }
}
