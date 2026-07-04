package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** La fournée en train de cuire : propriétaire, variété, quantité, temps restant. */
public class FourACrocsBlockEntity extends BlockEntity {
    public static final int CUISSON = 2400;

    private java.util.UUID owner;
    private String ownerName = "";
    private int variety = 0;
    private int count = 0;
    private int ticks = 0;
    private boolean pret = false;

    public FourACrocsBlockEntity(BlockPos pos, BlockState state) { super(NexusMod.FOUR_CROCS_BE.get(), pos, state); }

    public boolean estLibre() { return ticks <= 0 && !pret; }

    /** Le Moule garni vient d'être glissé dans la bouche. */
    public void enfourner(java.util.UUID owner, String ownerName, int variety, int count) {
        this.owner = owner; this.ownerName = ownerName == null ? "" : ownerName;
        this.variety = variety; this.count = Math.max(1, count);
        this.ticks = CUISSON; this.pret = false;
        setChanged();
        if (level != null) level.setBlock(worldPosition, getBlockState().setValue(FourACrocsBlock.LIT, true), 3);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FourACrocsBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (be.ticks > 0) {
            be.ticks--;
            if (be.ticks % 30 == 0)
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 1.15, pos.getZ() + 0.5, 1, 0.06, 0.05, 0.06, 0.004);
            if (be.ticks % 90 == 0)
                sl.playSound(null, pos, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.5f, 1.0f);
            if (be.ticks == 0) {
                be.pret = true;
                be.setChanged();
                sl.setBlock(pos, state.setValue(FourACrocsBlock.LIT, false), 3);
                sl.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.9f, 1.8f);
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 10, 0.3, 0.25, 0.3, 0.0);
                ServerPlayer sp = be.owner != null ? sl.getServer().getPlayerList().getPlayer(be.owner) : null;
                if (sp != null) sp.displayClientMessage(Component.literal("§6🔔 Ta fournée de Crocs " + GamelleEntity.TYPE_NOMS[be.variety] + " est cuite !"), true);
            }
        } else if (be.pret && sl.getGameTime() % 50 == 0) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SMALL_FLAME, pos.getX() + 0.5, pos.getY() + 0.55, pos.getZ() + 0.2, 1, 0.08, 0.05, 0.02, 0.002);
        }
    }

    /** Clic droit : état du four / récupération de la fournée (réservée à son artisan). */
    public void interagir(ServerPlayer sp) {
        if (ticks > 0) {
            sp.displayClientMessage(Component.literal("§6🔥 Cuisson en cours… §f" + (ticks / 20) + " s §7— fournée de §e" + ownerName), true);
            return;
        }
        if (pret) {
            if (owner != null && !owner.equals(sp.getUUID())) {
                sp.displayClientMessage(Component.literal("§eCette fournée appartient à §f" + ownerName + "§e — pas touche !"), true);
                return;
            }
            ItemStack crocs = new ItemStack(GamelleEntity.itemOf(variety), count);
            if (!sp.getInventory().add(crocs)) sp.drop(crocs, false);
            if (level instanceof ServerLevel lvl)
                for (MouleEntity m : lvl.getEntitiesOfClass(MouleEntity.class, new net.minecraft.world.phys.AABB(worldPosition).inflate(0.5)))
                    if (m.isEnfournee()) m.discard();
            sp.displayClientMessage(Component.literal("§a✦ Fournée récupérée : §f" + count + "× Crocs " + GamelleEntity.TYPE_NOMS[variety]
                    + (count >= 12 ? " §6— fournée PARFAITE !" : "") + "§a."), false);
            if (level instanceof ServerLevel sl) {
                sl.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6f, 1.5f);
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5, worldPosition.getY() + 0.9, worldPosition.getZ() + 0.5, 8, 0.25, 0.2, 0.25, 0.0);
            }
            owner = null; ownerName = ""; variety = 0; count = 0; pret = false;
            setChanged();
            return;
        }
        sp.displayClientMessage(Component.literal("§7Four vide. Glisse un §6Moule garni§7 (à la §fpince§7) dans sa bouche."), true);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        ownerName = tag.getString("OwnerName");
        variety = tag.getInt("Variety");
        count = tag.getInt("Count");
        ticks = tag.getInt("Ticks");
        pret = tag.getBoolean("Pret");
    }
    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putString("OwnerName", ownerName);
        tag.putInt("Variety", variety);
        tag.putInt("Count", count);
        tag.putInt("Ticks", ticks);
        tag.putBoolean("Pret", pret);
    }
}
