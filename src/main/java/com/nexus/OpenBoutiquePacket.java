package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Serveur -> client : ouvre l'interface de la Boutique. */
public class OpenBoutiquePacket {
    public OpenBoutiquePacket() {}
    public void encode(FriendlyByteBuf b) {}
    public static OpenBoutiquePacket decode(FriendlyByteBuf b) { return new OpenBoutiquePacket(); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> BoutiqueScreen::open));
        ctx.get().setPacketHandled(true);
    }
}
