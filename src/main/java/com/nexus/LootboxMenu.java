package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public class LootboxMenu extends AbstractContainerMenu {
    public final LootboxEditorBlockEntity be;

    public LootboxMenu(int id, Inventory playerInv, LootboxEditorBlockEntity be) {
        super(NexusMod.LOOTBOX_MENU.get(), id);
        this.be = be;
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new SlotItemHandler(be.items, col + row * 9, 8 + col * 18, 18 + row * 18));
        int invY = 85;
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
        for (int col = 0; col < 9; col++)
            addSlot(new Slot(playerInv, col, 8 + col * 18, invY + 58));
    }

    public LootboxMenu(int id, Inventory playerInv, FriendlyByteBuf buf) {
        this(id, playerInv, get(playerInv, buf.readBlockPos()));
    }

    private static LootboxEditorBlockEntity get(Inventory inv, BlockPos pos) {
        return inv.player.level().getBlockEntity(pos) instanceof LootboxEditorBlockEntity l ? l : null;
    }

    @Override public boolean stillValid(Player player) { return be != null && !be.isRemoved(); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            int editorEnd = 27, invEnd = this.slots.size();
            if (index < editorEnd) {
                if (!moveItemStackTo(stack, editorEnd, invEnd, true)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, 0, editorEnd, false)) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        }
        return result;
    }
}
