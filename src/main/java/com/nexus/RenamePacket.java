package com.nexus;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : baptise un Microp via le Médaillon (consommé). */
public class RenamePacket {
    private final int entityId;
    private final String name;

    public RenamePacket(int entityId, String name) { this.entityId = entityId; this.name = name == null ? "" : name; }

    public void encode(FriendlyByteBuf b) { b.writeVarInt(entityId); b.writeUtf(name, 32); }
    public static RenamePacket decode(FriendlyByteBuf b) { return new RenamePacket(b.readVarInt(), b.readUtf(32)); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            String nom = name.replace("§", "").trim();
            if (nom.isEmpty() || nom.length() > 24) return;
            if (!(sp.serverLevel().getEntity(entityId) instanceof Microbe m) || sp.distanceToSqr(m) > 100) return;
            ItemStack med = ItemStack.EMPTY;
            for (InteractionHand h : InteractionHand.values())
                if (sp.getItemInHand(h).is(NexusMod.MEDAILLON.get())) { med = sp.getItemInHand(h); break; }
            if (med.isEmpty()) return;
            m.setCustomName(Component.literal(nom));
            m.setCustomNameVisible(true);
            if (!sp.isCreative()) med.shrink(1);
            sp.level().playSound(null, m.blockPosition(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
                    net.minecraft.sounds.SoundSource.NEUTRAL, 0.7f, 1.6f);
            sp.displayClientMessage(Component.literal("§a✦ Baptisé : §b" + nom + " §7(il ne disparaîtra jamais)"), true);
        });
        ctx.get().setPacketHandled(true);
    }
}
