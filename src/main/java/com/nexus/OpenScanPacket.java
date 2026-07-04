package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Serveur -> client : ouvre la fenêtre de scan (génome + allèles + niveau + bonheur + lignée + arbre). */
public class OpenScanPacket {
    private final int gene, alA, alB, level, happy, parentA, parentB, generation;
    private final int[] grands;
    private final boolean inbred, baby;
    private final int maladie;
    private final String name;

    public OpenScanPacket(int gene, int alA, int alB, int level, int happy, String name,
                          int parentA, int parentB, int[] grands, int generation, boolean inbred, boolean baby, int maladie) {
        this.gene = gene; this.alA = alA; this.alB = alB; this.level = level; this.happy = happy;
        this.name = name == null ? "" : name;
        this.parentA = parentA; this.parentB = parentB;
        this.grands = grands != null && grands.length == 4 ? grands : new int[] { -1, -1, -1, -1 };
        this.generation = generation; this.inbred = inbred; this.baby = baby; this.maladie = maladie;
    }

    public void encode(FriendlyByteBuf b) {
        b.writeVarInt(gene); b.writeInt(alA); b.writeInt(alB);
        b.writeVarInt(level); b.writeVarInt(happy); b.writeUtf(name);
        b.writeInt(parentA); b.writeInt(parentB);
        for (int g : grands) b.writeInt(g);
        b.writeVarInt(generation); b.writeBoolean(inbred); b.writeBoolean(baby); b.writeVarInt(maladie);
    }
    public static OpenScanPacket decode(FriendlyByteBuf b) {
        int gene = b.readVarInt(), alA = b.readInt(), alB = b.readInt();
        int level = b.readVarInt(), happy = b.readVarInt();
        String name = b.readUtf();
        int pA = b.readInt(), pB = b.readInt();
        int[] grands = { b.readInt(), b.readInt(), b.readInt(), b.readInt() };
        return new OpenScanPacket(gene, alA, alB, level, happy, name, pA, pB, grands,
                b.readVarInt(), b.readBoolean(), b.readBoolean(), b.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ScanScreen.open(gene, alA, alB, level, happy, name, parentA, parentB, grands, generation, inbred, baby, maladie)));
        ctx.get().setPacketHandled(true);
    }
}
