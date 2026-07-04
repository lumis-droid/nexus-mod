package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public class StandMenu extends AbstractContainerMenu {
    public final StandCoreBlockEntity be;

    public StandMenu(int id, Inventory playerInv, StandCoreBlockEntity be) {
        super(NexusMod.STAND_MENU.get(), id);
        this.be = be;
        for (int r = 0; r < 6; r++) {
            addSlot(new SlotItemHandler(be.trades, r * 3,     8,  18 + r * 18));
            addSlot(new SlotItemHandler(be.trades, r * 3 + 1, 26, 18 + r * 18));
            addSlot(new SlotItemHandler(be.trades, r * 3 + 2, 80, 18 + r * 18));
        }
        int invY = 132;
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(playerInv, col, 8 + col * 18, invY + 58));
    }

    public StandMenu(int id, Inventory inv, FriendlyByteBuf buf) { this(id, inv, get(inv, buf.readBlockPos())); }
    private static StandCoreBlockEntity get(Inventory inv, BlockPos pos) {
        return inv.player.level().getBlockEntity(pos) instanceof StandCoreBlockEntity l ? l : null;
    }

    @Override public boolean stillValid(Player p) { return be != null && !be.isRemoved(); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem(); result = stack.copy();
            int editorEnd = 18, invEnd = this.slots.size();
            if (index < editorEnd) { if (!moveItemStackTo(stack, editorEnd, invEnd, true)) return ItemStack.EMPTY; }
            else if (!moveItemStackTo(stack, 0, editorEnd, false)) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        }
        return result;
    }
}
