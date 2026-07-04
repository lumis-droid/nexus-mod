package com.nexus;

import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : achète l'article d'index donné à la Boutique. */
public class BoutiqueBuyPacket {
    private final int index;
    public BoutiqueBuyPacket(int index) { this.index = index; }

    public void encode(FriendlyByteBuf b) { b.writeVarInt(index); }
    public static BoutiqueBuyPacket decode(FriendlyByteBuf b) { return new BoutiqueBuyPacket(b.readVarInt()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null || index < 0 || index >= Boutique.ARTICLES.size()) return;
            Boutique.Article a = Boutique.ARTICLES.get(index);
            Item ca = a.costA().get(), cb = a.costB().get();
            if (count(p, ca) < a.nA() || count(p, cb) < a.nB()) {
                p.displayClientMessage(Component.literal("§cRessources insuffisantes : il faut " + a.nA() + " " + name(ca) + " + " + a.nB() + " " + name(cb) + ".").withStyle(ChatFormatting.RED), true);
                return;
            }
            remove(p, ca, a.nA()); remove(p, cb, a.nB());
            ItemStack res = new ItemStack(a.result().get(), a.nOut());
            if (!p.getInventory().add(res)) p.drop(res, false);
            p.level().playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.4f);
            p.displayClientMessage(Component.literal("§a✦ Acheté : §f" + res.getHoverName().getString()).withStyle(ChatFormatting.GREEN), true);
        });
        ctx.get().setPacketHandled(true);
    }

    private static String name(Item i) { return new ItemStack(i).getHoverName().getString(); }
    private static int count(ServerPlayer p, Item item) {
        int n = 0; var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) n += inv.getItem(i).getCount();
        return n;
    }
    private static void remove(ServerPlayer p, Item item, int amount) {
        int left = amount; var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) { int take = Math.min(left, s.getCount()); s.shrink(take); left -= take; }
        }
    }
}
