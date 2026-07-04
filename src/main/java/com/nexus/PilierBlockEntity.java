package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PilierBlockEntity extends BlockEntity {
    private ItemStack held = ItemStack.EMPTY;
    public int tick = 0;
    public boolean active = false;
    public boolean wasActive = false;
    public float clientAnim = 0f;
    public final List<Long> glass = new ArrayList<>();
    public final List<Long> pendingGlass = new ArrayList<>();
    public int seq = 0;
    public int warp = 0;
    public final List<Long> arena = new ArrayList<>();
    public final List<Long> pendingArena = new ArrayList<>();
    public boolean arenaInit = false;
    public int lift = 0;
    public int combatTick = 0;
    public int wave = 0;
    public boolean combatDone = false;

    public PilierBlockEntity(BlockPos pos, BlockState state) { super(NexusMod.PILIER_BE.get(), pos, state); }

    public ItemStack getHeld() { return held; }
    public void setHeld(ItemStack s) {
        this.held = s == null ? ItemStack.EMPTY : s.copy();
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        if (!held.isEmpty()) tag.put("held", held.save(new CompoundTag()));
        tag.putBoolean("active", active);
        if (!glass.isEmpty()) {
            long[] arr = new long[glass.size()];
            for (int i = 0; i < arr.length; i++) arr[i] = glass.get(i);
            tag.putLongArray("glass", arr);
        }
        if (!pendingGlass.isEmpty()) {
            long[] arr2 = new long[pendingGlass.size()];
            for (int i = 0; i < arr2.length; i++) arr2[i] = pendingGlass.get(i);
            tag.putLongArray("pending", arr2);
        }
        if (!arena.isEmpty()) {
            long[] a3 = new long[arena.size()];
            for (int i = 0; i < a3.length; i++) a3[i] = arena.get(i);
            tag.putLongArray("arena", a3);
        }
        if (!pendingArena.isEmpty()) {
            long[] a4 = new long[pendingArena.size()];
            for (int i = 0; i < a4.length; i++) a4[i] = pendingArena.get(i);
            tag.putLongArray("pendingArena", a4);
        }
        tag.putBoolean("arenaInit", arenaInit);
        tag.putInt("lift", lift);
        tag.putInt("combatTick", combatTick);
        tag.putInt("wave", wave);
        tag.putBoolean("combatDone", combatDone);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        held = tag.contains("held") ? ItemStack.of(tag.getCompound("held")) : ItemStack.EMPTY;
        active = tag.getBoolean("active");
        wasActive = active;
        glass.clear();
        for (long l : tag.getLongArray("glass")) glass.add(l);
        pendingGlass.clear();
        for (long l : tag.getLongArray("pending")) pendingGlass.add(l);
        arena.clear();
        for (long l : tag.getLongArray("arena")) arena.add(l);
        pendingArena.clear();
        for (long l : tag.getLongArray("pendingArena")) pendingArena.add(l);
        arenaInit = tag.getBoolean("arenaInit");
        lift = tag.getInt("lift");
        combatTick = tag.getInt("combatTick");
        wave = tag.getInt("wave");
        combatDone = tag.getBoolean("combatDone");
        seq = 100000; warp = 100000;
    }
    @Override public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(TotemLogic.SPHERE_RADIUS + 2).expandTowards(0, TotemLogic.SPHERE_HEIGHT + 26, 0);
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
