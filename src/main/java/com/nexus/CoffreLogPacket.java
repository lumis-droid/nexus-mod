package com.nexus;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Serveur -> client : le journal complet d'un conteneur (ouvre l'écran de log). */
public class CoffreLogPacket {
    public final boolean existe;
    public final String nom;
    public final BlockPos pos;
    public final List<CoffreLogData.Entree> entrees;

    public CoffreLogPacket(boolean existe, String nom, BlockPos pos, List<CoffreLogData.Entree> entrees) {
        this.existe = existe; this.nom = nom; this.pos = pos; this.entrees = entrees;
    }

    public static CoffreLogPacket aucun() {
        return new CoffreLogPacket(false, "", BlockPos.ZERO, List.of());
    }

    public void encode(FriendlyByteBuf b) {
        b.writeBoolean(existe);
        b.writeUtf(nom);
        b.writeBlockPos(pos);
        b.writeVarInt(entrees.size());
        for (var e : entrees) {
            b.writeLong(e.temps());
            b.writeUtf(e.joueur());
            b.writeByte(e.type());
            b.writeUtf(e.item());
            b.writeVarInt(e.nb());
        }
    }

    public static CoffreLogPacket decode(FriendlyByteBuf b) {
        boolean existe = b.readBoolean();
        String nom = b.readUtf();
        BlockPos pos = b.readBlockPos();
        int n = b.readVarInt();
        List<CoffreLogData.Entree> l = new ArrayList<>(n);
        for (int i = 0; i < n; i++)
            l.add(new CoffreLogData.Entree(b.readLong(), b.readUtf(), b.readByte(), b.readUtf(), b.readVarInt()));
        return new CoffreLogPacket(existe, nom, pos, l);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CoffreLogScreen.open(this)));
        ctx.get().setPacketHandled(true);
    }
}
