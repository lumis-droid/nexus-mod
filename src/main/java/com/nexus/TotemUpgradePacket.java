package com.nexus;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : demande d'améliorer le Totem du Village. */
public class TotemUpgradePacket {
    private final BlockPos pos;
    public TotemUpgradePacket(BlockPos pos) { this.pos = pos; }

    public void encode(FriendlyByteBuf b) { b.writeBlockPos(pos); }
    public static TotemUpgradePacket decode(FriendlyByteBuf b) { return new TotemUpgradePacket(b.readBlockPos()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null) return;
            ServerLevel sl = p.serverLevel();
            NexusSavedData d = NexusSavedData.get(sl);
            if (d.totemPos != pos.asLong() || d.totemLevel <= 0) {
                p.displayClientMessage(Component.literal("§7Ce totem n'est pas le Village actif.").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            if (d.totemLevel >= Totem.MAX_LEVEL) {
                p.displayClientMessage(Component.literal("§eLe Village est déjà au niveau maximum.").withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            List<ItemStack> cost = Totem.upgradeCost(d.totemLevel);
            if (!hasAll(p, cost)) {
                p.displayClientMessage(Component.literal("§cRessources insuffisantes pour améliorer le Village.").withStyle(ChatFormatting.RED), true);
                return;
            }
            consume(p, cost);
            d.totemLevel++; d.setDirty();
            p.displayClientMessage(Component.literal("§a✦ Village amélioré au niveau " + d.totemLevel + " (rayon " + Totem.radius(d.totemLevel) + ").").withStyle(ChatFormatting.GREEN), true);
            sl.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1f, 1.2f);
            NexusNetwork.openTotem(p, pos, d.totemLevel, true);
        });
        ctx.get().setPacketHandled(true);
    }

    private static int count(ServerPlayer p, ItemStack want) {
        int n = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(want.getItem())) n += s.getCount();
        }
        return n;
    }
    private static boolean hasAll(ServerPlayer p, List<ItemStack> cost) {
        for (ItemStack c : cost) if (count(p, c) < c.getCount()) return false;
        return true;
    }
    private static void consume(ServerPlayer p, List<ItemStack> cost) {
        for (ItemStack c : cost) {
            int need = c.getCount();
            var inv = p.getInventory();
            for (int i = 0; i < inv.getContainerSize() && need > 0; i++) {
                ItemStack s = inv.getItem(i);
                if (s.is(c.getItem())) { int take = Math.min(need, s.getCount()); s.shrink(take); need -= take; }
            }
        }
    }
}
