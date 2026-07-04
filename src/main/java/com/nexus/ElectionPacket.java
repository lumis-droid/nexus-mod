package com.nexus;

import java.util.UUID;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

/** Action envoyée par les écrans d'élection.
 *  1 = se présenter, 2 = se retirer, 3 = prendre un bulletin, 4 = cocher un candidat sur le bulletin tenu. */
public class ElectionPacket {
    private final int action;
    private final UUID target;

    public ElectionPacket(int action, UUID target) { this.action = action; this.target = target; }

    public void encode(FriendlyByteBuf b) {
        b.writeInt(action);
        b.writeBoolean(target != null);
        if (target != null) b.writeUUID(target);
    }
    public static ElectionPacket decode(FriendlyByteBuf b) {
        int a = b.readInt();
        UUID t = b.readBoolean() ? b.readUUID() : null;
        return new ElectionPacket(a, t);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null) return;
            NexusElectionData d = NexusElectionData.get(p.server);
            if (!d.open) { msg(p, "§cAucune élection en cours."); return; }

            switch (action) {
                case 1 -> {
                    if (d.candidates.containsKey(p.getUUID())) { msg(p, "§eTu es déjà candidat."); return; }
                    d.candidates.put(p.getUUID(), p.getScoreboardName());
                    d.setDirty();
                    NexusElection.broadcast(p.server, Component.literal("✋ ").withStyle(ChatFormatting.GOLD)
                            .append(Component.literal(p.getScoreboardName()).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                            .append(Component.literal(" se présente à la mairie !").withStyle(ChatFormatting.GOLD)));
                }
                case 2 -> {
                    if (d.candidates.remove(p.getUUID()) != null) {
                        d.votes.values().removeIf(v -> v.equals(p.getUUID()));
                        d.setDirty();
                        NexusElection.broadcast(p.server, Component.literal("💨 " + p.getScoreboardName() + " retire sa candidature.").withStyle(ChatFormatting.GRAY));
                    }
                }
                case 3 -> {
                    ItemStack bulletin = BulletinItem.pour(p, d.electionId);
                    if (!p.getInventory().add(bulletin)) p.drop(bulletin, false);
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.ITEM_PICKUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.4f);
                    msg(p, "§6📄 Bulletin pris ! §7Clic droit pour choisir, puis jette-le dans l'Urne.");
                }
                case 4 -> {
                    if (target == null || !d.candidates.containsKey(target)) { msg(p, "§cCe candidat n'existe plus."); return; }
                    if (target.equals(p.getUUID())) { msg(p, "§cOn ne vote pas pour soi-même !"); return; }
                    ItemStack held = p.getItemInHand(InteractionHand.MAIN_HAND);
                    if (!held.is(NexusMod.BULLETIN.get())) held = p.getItemInHand(InteractionHand.OFF_HAND);
                    if (!held.is(NexusMod.BULLETIN.get())) { msg(p, "§cIl faut tenir ton bulletin en main."); return; }
                    var t = held.getOrCreateTag();
                    if (t.getInt("Election") != d.electionId) { msg(p, "§cBulletin périmé : reprends-en un à l'Urne."); return; }
                    t.putUUID("Cand", target);
                    t.putString("CandName", d.candidates.get(target));
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.2f);
                    msg(p, "§a✔ Bulletin rempli pour §f" + d.candidates.get(target) + "§a. Jette-le (Q) dans l'Urne !");
                }
                default -> { return; }
            }
            if (action == 1 || action == 2) UrneVoteBlock.openElection(p);
        });
        ctx.get().setPacketHandled(true);
    }

    private static void msg(ServerPlayer p, String s) {
        p.displayClientMessage(Component.literal(s).withStyle(ChatFormatting.RESET), false);
    }
}
