package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Plaque de cuisson garnie (sortie de la Table à crocs) : se porte à la PINCE et se GLISSE
 *  dans la bouche du Four à crocs — elle y RESTE, visible, pendant toute la cuisson. */
public class MouleEntity extends Entity {
    private static final EntityDataAccessor<Integer> VARIETY = SynchedEntityData.defineId(MouleEntity.class, EntityDataSerializers.INT);
    private java.util.UUID owner;
    private String ownerName = "";
    private int count = 10;
    private BlockPos fourPos;
    private Player grabber;

    public MouleEntity(EntityType<?> type, Level level) { super(type, level); }

    public void setBatch(java.util.UUID owner, String ownerName, int variety, int count) {
        this.owner = owner; this.ownerName = ownerName == null ? "" : ownerName;
        entityData.set(VARIETY, variety); this.count = count;
    }
    public int getVariety() { return entityData.get(VARIETY); }
    public boolean isEnfournee() { return fourPos != null; }

    @Override protected void defineSynchedData() { entityData.define(VARIETY, 0); }
    @Override public boolean isPickable() { return true; }
    @Override public boolean isPushable() { return false; }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (isEnfournee()) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof PinceItem && grabber == null) {
            if (!level().isClientSide) { grabber = player; this.noPhysics = true; setNoGravity(true); }
            player.startUsingItem(hand);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.isEmpty() && !level().isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp)
            sp.displayClientMessage(Component.literal("§6🧇 Plaque garnie " + (getVariety() > 0 ? "§7(" + GamelleEntity.TYPE_NOMS[getVariety()] + ") " : "")
                    + "§7— porte-la à la §fpince de cuisine§7 et glisse-la dans la bouche du §6Four§7."), true);
        return InteractionResult.PASS;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (isEnfournee()) {
            if (!(level().getBlockState(fourPos).getBlock() instanceof FourACrocsBlock)) {
                fourPos = null; setNoGravity(false);
            } else {
                setNoGravity(true); this.noPhysics = true;
                setPos(fourPos.getX() + 0.5, fourPos.getY() + 3.2 / 16.0, fourPos.getZ() + 0.32);
                setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        if (grabber != null) {
            boolean stop = !grabber.isAlive() || distanceTo(grabber) > 8 || !grabber.isUsingItem() || !(grabber.getUseItem().getItem() instanceof PinceItem);
            if (stop) { Player g = grabber; grabber = null; this.noPhysics = false; onReleaseMove(g); }
            else {
                Vec3 t = grabber.getEyePosition().add(grabber.getViewVector(1f).scale(1.3)).add(0, -0.45, 0);
                setNoGravity(true); this.noPhysics = true;
                Vec3 np = position().add(t.subtract(position()).scale(0.45));
                setPos(np.x, np.y, np.z); setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        if (!onGround() && !isNoGravity()) setDeltaMovement(getDeltaMovement().add(0, -0.04, 0));
        move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(0.7));
    }

    /** Relâchée : si la bouche d'un Four à crocs est à portée, la plaque y GLISSE et y RESTE. */
    private void onReleaseMove(Player g) {
        if (!(level() instanceof ServerLevel sl)) return;
        BlockPos base = blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-1, -1, -1), base.offset(1, 1, 1))) {
            if (!(sl.getBlockState(p).getBlock() instanceof FourACrocsBlock)) continue;
            if (sl.getBlockEntity(p) instanceof FourACrocsBlockEntity four) {
                if (four.estLibre()) {
                    four.enfourner(owner, ownerName, getVariety(), count);
                    fourPos = p.immutable();
                    this.noPhysics = true; setNoGravity(true);
                    setYRot(0);
                    sl.playSound(null, p, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.8f, 0.7f);
                    sl.playSound(null, p, SoundEvents.BLAZE_AMBIENT, SoundSource.BLOCKS, 0.35f, 1.6f);
                    sl.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.35, 6, 0.18, 0.1, 0.08, 0.01);
                    if (g instanceof net.minecraft.server.level.ServerPlayer sp)
                        sp.displayClientMessage(Component.literal("§6🔥 Plaque enfournée ! §7Prête dans §f2 min§7…"), true);
                    return;
                } else if (g instanceof net.minecraft.server.level.ServerPlayer sp) {
                    sp.displayClientMessage(Component.literal("§eCe four est déjà occupé — attends la fin de la cuisson."), true);
                }
            }
        }
        setNoGravity(false);
    }

    /** Cassée : la fournée est perdue (on récupère juste l'herbe). Intouchable pendant la cuisson. */
    @Override
    public boolean hurt(DamageSource src, float amt) {
        if (isEnfournee()) return false;
        if (!level().isClientSide && src.getEntity() != null) {
            spawnAtLocation(new ItemStack(NexusMod.HERBE_CROCS.get()));
            level().playSound(null, blockPosition(), SoundEvents.WOOD_BREAK, SoundSource.NEUTRAL, 0.7f, 1.2f);
            discard();
            return true;
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
        ownerName = tag.getString("OwnerName");
        entityData.set(VARIETY, tag.getInt("Variety"));
        count = Math.max(1, tag.getInt("Count"));
        if (tag.contains("FourX")) fourPos = new BlockPos(tag.getInt("FourX"), tag.getInt("FourY"), tag.getInt("FourZ"));
    }
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putString("OwnerName", ownerName);
        tag.putInt("Variety", getVariety());
        tag.putInt("Count", count);
        if (fourPos != null) { tag.putInt("FourX", fourPos.getX()); tag.putInt("FourY", fourPos.getY()); tag.putInt("FourZ", fourPos.getZ()); }
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
