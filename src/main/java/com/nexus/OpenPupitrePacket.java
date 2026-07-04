package com.nexus;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Serveur -> client : ouvre le Pupitre du maire avec un instantané de l'état des décrets. */
public class OpenPupitrePacket {
    public final boolean peutLancer;
    public final int decretActif;
    public final long resteMs;
    public final long cooldownMs;
    public final String decretPar, mayorName, consulName;
    public final List<String> historique;

    public OpenPupitrePacket(boolean peutLancer, int decretActif, long resteMs, long cooldownMs,
                             String decretPar, String mayorName, String consulName, List<String> historique) {
        this.peutLancer = peutLancer; this.decretActif = decretActif; this.resteMs = resteMs;
        this.cooldownMs = cooldownMs; this.decretPar = decretPar; this.mayorName = mayorName;
        this.consulName = consulName; this.historique = historique;
    }

    public void encode(FriendlyByteBuf b) {
        b.writeBoolean(peutLancer);
        b.writeVarInt(decretActif);
        b.writeVarLong(resteMs);
        b.writeVarLong(cooldownMs);
        b.writeUtf(decretPar);
        b.writeUtf(mayorName);
        b.writeUtf(consulName);
        b.writeVarInt(historique.size());
        for (String h : historique) b.writeUtf(h);
    }

    public static OpenPupitrePacket decode(FriendlyByteBuf b) {
        boolean peut = b.readBoolean();
        int actif = b.readVarInt();
        long reste = b.readVarLong(), cd = b.readVarLong();
        String par = b.readUtf(), maire = b.readUtf(), consul = b.readUtf();
        int n = b.readVarInt();
        List<String> h = new ArrayList<>();
        for (int i = 0; i < n; i++) h.add(b.readUtf());
        return new OpenPupitrePacket(peut, actif, reste, cd, par, maire, consul, h);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PupitreScreen.open(this)));
        ctx.get().setPacketHandled(true);
    }
}
