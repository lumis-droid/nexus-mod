package com.nexus;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

public class StandCoreBlockEntity extends BlockEntity implements MenuProvider {
    public final ItemStackHandler trades = new ItemStackHandler(18) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    public String merchantName = "Marchand";
    public int profession = 0;
    public int skinIndex = 0;
    private UUID merchantId;
    private UUID hologramId;
    private int timer = 0;
    private long lastRestock = 0;

    public StandCoreBlockEntity(BlockPos pos, BlockState state) { super(NexusMod.STAND_CORE_BE.get(), pos, state); }

    @Override public Component getDisplayName() { return Component.translatable("block.nexus.stand_core"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) { return new StandMenu(id, inv, this); }

    public void fillOffers(MerchantOffers o) {
        for (int i = 0; i < 6; i++) {
            ItemStack a = trades.getStackInSlot(i * 3), b = trades.getStackInSlot(i * 3 + 1), sell = trades.getStackInSlot(i * 3 + 2);
            if (!a.isEmpty() && !sell.isEmpty())
                o.add(new MerchantOffer(a.copy(), b.isEmpty() ? ItemStack.EMPTY : b.copy(), sell.copy(), NexusConfig.MAX_TRADE_USES.get(), 0, 0f));
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StandCoreBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (be.timer-- > 0) return;
        be.timer = 20;
        boolean formed = be.structureFormed(sl);
        Entity m = be.merchantId != null ? sl.getEntity(be.merchantId) : null;
        if (formed) {
            if (m == null || !m.isAlive()) { be.spawnMerchant(sl); m = be.merchantId != null ? sl.getEntity(be.merchantId) : null; }
            int rs = NexusConfig.RESTOCK_SECONDS.get();
            if (rs > 0 && m instanceof MerchantVillager mv && sl.getGameTime() - be.lastRestock >= rs * 20L) {
                mv.rebuildOffers(); be.lastRestock = sl.getGameTime();
            }
        } else if (m != null || be.hologramId != null) {
            be.removeMerchant(sl);
        }
    }

    private boolean structureFormed(ServerLevel sl) {
        NexusStandData d = NexusStandData.get(sl.getServer());
        if (d.shapes.isEmpty()) return !sl.getBlockState(worldPosition.below()).isAir();
        for (var shape : d.shapes) if (matches(sl, shape)) return true;
        return false;
    }

    private boolean matches(ServerLevel sl, java.util.Map<Long, String> shape) {
        int rotations = NexusConfig.STRUCTURE_ROTATION.get() ? 4 : 1;
        for (int rot = 0; rot < rotations; rot++) {
            boolean ok = true;
            for (var e : shape.entrySet()) {
                BlockPos off = BlockPos.of(e.getKey());
                int dx = off.getX(), dy = off.getY(), dz = off.getZ(), rx = dx, rz = dz;
                switch (rot) {
                    case 1 -> { rx = -dz; rz = dx; }
                    case 2 -> { rx = -dx; rz = -dz; }
                    case 3 -> { rx = dz;  rz = -dx; }
                }
                BlockPos p = worldPosition.offset(rx, dy, rz);
                var b = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.tryParse(e.getValue())).orElse(null);
                if (b == null || sl.getBlockState(p).getBlock() != b) { ok = false; break; }
            }
            if (ok) return true;
        }
        return false;
    }

    private void spawnMerchant(ServerLevel sl) {
        MerchantVillager v = NexusMod.MERCHANT.get().create(sl);
        if (v == null) return;
        v.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, sl.random.nextFloat() * 360f, 0f);
        v.setCore(worldPosition);
        v.setPersistenceRequired();
        v.setNoAi(true);
        v.setVillagerData(v.getVillagerData().setProfession(NexusProfessions.byIndex(profession)));
        v.setSkin(skinIndex);
        v.setSilent(true);
        if (!merchantName.isBlank()) { v.setCustomName(Component.literal(merchantName)); v.setCustomNameVisible(false); }
        v.setInvulnerable(NexusConfig.MERCHANT_INVULNERABLE.get());
        v.setYRot(180f); v.setYHeadRot(180f); v.setYBodyRot(180f);
        sl.addFreshEntity(v);
        merchantId = v.getUUID();
        ArmorStand h = EntityType.ARMOR_STAND.create(sl);
        if (h != null) {
            h.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 2.15, worldPosition.getZ() + 0.5, 0f, 0f);
            h.setInvisible(true); h.setNoGravity(true); h.setNoBasePlate(true); h.setInvulnerable(true); h.setSilent(true);
            h.setCustomName(Component.literal("✦ " + (merchantName.isBlank() ? "Marchand" : merchantName) + " ✦").withStyle(ChatFormatting.GOLD));
            h.setCustomNameVisible(true);
            sl.addFreshEntity(h);
            hologramId = h.getUUID();
        }
        sl.playSound(null, worldPosition, SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8f, 1.0f);
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5, worldPosition.getY() + 1.3, worldPosition.getZ() + 0.5, 14, 0.4, 0.6, 0.4, 0.05);
        setChanged();
    }

    public void removeMerchant(ServerLevel sl) {
        if (merchantId != null) { Entity m = sl.getEntity(merchantId); if (m != null) m.discard(); merchantId = null; }
        if (hologramId != null) { Entity h = sl.getEntity(hologramId); if (h != null) h.discard(); hologramId = null; }
        setChanged();
    }

    public void onRemovedFromWorld(ServerLevel sl) { removeMerchant(sl); }

    @Override protected void saveAdditional(CompoundTag tag) {
        tag.put("trades", trades.serializeNBT());
        tag.putString("name", merchantName);
        tag.putInt("prof", profession);
        tag.putInt("skin", skinIndex);
        if (merchantId != null) tag.putUUID("merchant", merchantId);
        if (hologramId != null) tag.putUUID("holo", hologramId);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("trades")) trades.deserializeNBT(tag.getCompound("trades"));
        if (tag.contains("name")) merchantName = tag.getString("name");
        if (tag.contains("prof")) profession = tag.getInt("prof");
        if (tag.contains("skin")) skinIndex = tag.getInt("skin");
        if (tag.hasUUID("merchant")) merchantId = tag.getUUID("merchant");
        if (tag.hasUUID("holo")) hologramId = tag.getUUID("holo");
    }
    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
