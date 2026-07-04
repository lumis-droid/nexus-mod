package com.nexus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public class DuelKitMenu extends AbstractContainerMenu {
    public final ItemStackHandler kit;
    private static final int KIT = NexusDuel.KIT_SLOTS;

    public DuelKitMenu(int id, Inventory playerInv, ItemStackHandler kit) {
        super(NexusMod.DUEL_MENU.get(), id);
        this.kit = kit;
        for (int i = 0; i < 9 && i < KIT; i++) addSlot(new SlotItemHandler(kit, i, 8 + i * 18, 20));
        for (int i = 9; i < KIT; i++) addSlot(new SlotItemHandler(kit, i, 8 + (i - 9) * 18, 40));
        int invY = 70;
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
        for (int col = 0; col < 9; col++)
            addSlot(new Slot(playerInv, col, 8 + col * 18, invY + 58));
    }

    public DuelKitMenu(int id, Inventory playerInv, FriendlyByteBuf buf) {
        this(id, playerInv, new ItemStackHandler(KIT));
    }

    @Override public boolean stillValid(Player player) {
        NexusDuel.Duel d = NexusDuel.duelOf(player.getUUID());
        return d != null && d.phase == 0;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer sp) NexusDuel.onKitClosed(sp);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            int end = this.slots.size();
            if (index < KIT) { if (!moveItemStackTo(stack, KIT, end, true)) return ItemStack.EMPTY; }
            else if (!moveItemStackTo(stack, 0, KIT, false)) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        }
        return result;
    }
}
