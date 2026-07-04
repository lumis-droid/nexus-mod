package com.nexus;

import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

public class LootboxEditorPacket {
    private final int action;
    private final String name;
    private final int rolls;

    public LootboxEditorPacket(int action, String name, int rolls) { this.action = action; this.name = name; this.rolls = rolls; }
    public void encode(FriendlyByteBuf b) { b.writeInt(action); b.writeUtf(name); b.writeInt(rolls); }
    public static LootboxEditorPacket decode(FriendlyByteBuf b) { return new LootboxEditorPacket(b.readInt(), b.readUtf(), b.readInt()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null || !p.hasPermissions(2)) return;
            if (!(p.containerMenu instanceof LootboxMenu m) || m.be == null) return;
            String n = name.isBlank() ? "commune" : name.trim();
            m.be.typeName = n; m.be.rolls = Math.max(1, rolls); m.be.setChanged();
            NexusLootData data = NexusLootData.get(p.server);
            if (action == 0) {
                LootboxType lt = new LootboxType(); lt.rolls = Math.max(1, rolls);
                for (int i = 0; i < m.be.items.getSlots(); i++) {
                    ItemStack s = m.be.items.getStackInSlot(i);
                    if (!s.isEmpty()) { lt.items.add(s.copy()); lt.weights.add(s.getCount()); }
                }
                data.types.put(n, lt); data.setDirty();
                p.displayClientMessage(Component.translatable("message.nexus.lootbox_saved", n, lt.items.size()).withStyle(ChatFormatting.GREEN), false);
            } else {
                if (!data.types.containsKey(n)) {
                    p.displayClientMessage(Component.translatable("message.nexus.lootbox_savefirst").withStyle(ChatFormatting.RED), false);
                    return;
                }
                ItemStack box = new ItemStack(NexusMod.LOOTBOX.get(), 1);
                box.getOrCreateTag().putString("type", n);
                if (!p.getInventory().add(box)) p.drop(box, false);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
