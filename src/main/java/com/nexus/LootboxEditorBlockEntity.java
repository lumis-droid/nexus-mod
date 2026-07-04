package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

public class LootboxEditorBlockEntity extends BlockEntity implements MenuProvider {
    public final ItemStackHandler items = new ItemStackHandler(27) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    public String typeName = "commune";
    public int rolls = 3;

    public LootboxEditorBlockEntity(BlockPos pos, BlockState state) {
        super(NexusMod.LOOTBOX_EDITOR_BE.get(), pos, state);
    }

    @Override public Component getDisplayName() { return Component.translatable("block.nexus.lootbox_editor"); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new LootboxMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        tag.put("items", items.serializeNBT());
        tag.putString("type", typeName);
        tag.putInt("rolls", rolls);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("items")) items.deserializeNBT(tag.getCompound("items"));
        if (tag.contains("type")) typeName = tag.getString("type");
        if (tag.contains("rolls")) rolls = tag.getInt("rolls");
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
