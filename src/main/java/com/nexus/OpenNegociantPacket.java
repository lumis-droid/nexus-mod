package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Serveur -> client : ouvre le comptoir d'Orin (les 3 demandes du jour, sa caisse, ton plafond). */
public class OpenNegociantPacket {
    public final int[] demandes;
    public final int[] prix;
    public final int caisse;
    public final int capRestant;

    public OpenNegociantPacket(int[] demandes, int[] prix, int caisse, int capRestant) {
        this.demandes = demandes; this.prix = prix; this.caisse = caisse; this.capRestant = capRestant;
    }

    public void encode(FriendlyByteBuf b) {
        b.writeVarIntArray(demandes);
        b.writeVarIntArray(prix);
        b.writeVarInt(caisse);
        b.writeVarInt(capRestant);
    }

    public static OpenNegociantPacket decode(FriendlyByteBuf b) {
        return new OpenNegociantPacket(b.readVarIntArray(), b.readVarIntArray(), b.readVarInt(), b.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> NegociantScreen.open(this)));
        ctx.get().setPacketHandled(true);
    }
}
