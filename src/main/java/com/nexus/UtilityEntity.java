package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Utilitaire d'élevage POSABLE dans l'enclos (déplaçable en sneak+pince) :
 *  Distributeur de Crocs, Lampe à spores, Incubateur, Borne de fertilité. */
public class UtilityEntity extends Entity {
    public static final int DISTRIBUTEUR = 0, LAMPE = 1, INCUBATEUR = 2, FERTILITE = 3;
    public static final int CROCS_MAX = 128;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(UtilityEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CROCS = SynchedEntityData.defineId(UtilityEntity.class, EntityDataSerializers.INT);
    private Player grabber;

    public UtilityEntity(EntityType<? extends UtilityEntity> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData() { entityData.define(KIND, 0); entityData.define(CROCS, 0); }
    public int kind() { return entityData.get(KIND); }
    public void setKind(int k) { entityData.set(KIND, Math.max(0, Math.min(3, k))); }
    public int getCrocs() { return entityData.get(CROCS); }
    public void setCrocs(int c) { entityData.set(CROCS, Math.max(0, Math.min(CROCS_MAX, c))); }

    @Override public boolean isPickable() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean isAttackable() { return true; }

    static ItemStack itemFor(int kind) {
        return new ItemStack(switch (kind) {
            case LAMPE -> NexusMod.LAMPE_SPORES_ITEM.get();
            case INCUBATEUR -> NexusMod.INCUBATEUR_ITEM.get();
            case FERTILITE -> NexusMod.BORNE_FERTILITE_ITEM.get();
            default -> NexusMod.DISTRIBUTEUR_ITEM.get();
        });
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof PinceItem && grabber == null) {
            if (!player.isShiftKeyDown()) return InteractionResult.PASS;
            if (!level().isClientSide) { grabber = player; this.noPhysics = true; setNoGravity(true); }
            player.startUsingItem(hand);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (level().isClientSide || !(player instanceof ServerPlayer sp)) return InteractionResult.sidedSuccess(level().isClientSide);
        if (kind() == DISTRIBUTEUR && held.is(NexusMod.CROCS.get())) {
            int add = Math.min(held.getCount(), CROCS_MAX - getCrocs());
            if (add <= 0) sp.displayClientMessage(Component.literal("§eDistributeur plein (" + CROCS_MAX + ").").withStyle(ChatFormatting.YELLOW), true);
            else {
                setCrocs(getCrocs() + add);
                if (!sp.isCreative()) held.shrink(add);
                level().playSound(null, blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 0.6f, 1.2f);
                sp.displayClientMessage(Component.literal("§7Distributeur : §f" + getCrocs() + "§7/" + CROCS_MAX + " Crocs. §8(remplit les gamelles proches)").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResult.CONSUME;
        }
        if (!held.isEmpty()) return InteractionResult.PASS;
        sp.displayClientMessage(Component.literal("§7" + switch (kind()) {
            case LAMPE -> "Lampe à spores : halo apaisant (+bonheur) pour les Microps proches.";
            case INCUBATEUR -> "Incubateur : couve les œufs posés à proximité (3× plus vite).";
            case FERTILITE -> "Borne de fertilité : la recharge de ponte des Microps proches défile plus vite.";
            default -> "Distributeur : §f" + getCrocs() + "§7/" + CROCS_MAX + " Crocs. §8Clic droit avec des Crocs pour remplir.";
        }).withStyle(ChatFormatting.GRAY), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            var r = level().random;
            switch (kind()) {
                case LAMPE -> { if (r.nextInt(6) == 0) level().addParticle(ParticleTypes.END_ROD,
                        getX() + (r.nextDouble() - 0.5) * 0.5, getY() + 0.8 + r.nextDouble() * 0.3, getZ() + (r.nextDouble() - 0.5) * 0.5, 0, 0.01, 0); }
                case INCUBATEUR -> { if (r.nextInt(14) == 0) level().addParticle(ParticleTypes.SMALL_FLAME,
                        getX() + (r.nextDouble() - 0.5) * 0.3, getY() + 0.55, getZ() + (r.nextDouble() - 0.5) * 0.3, 0, 0.01, 0); }
                case FERTILITE -> { if (r.nextInt(30) == 0) level().addParticle(ParticleTypes.HEART,
                        getX() + (r.nextDouble() - 0.5) * 0.4, getY() + 0.8, getZ() + (r.nextDouble() - 0.5) * 0.4, 0, 0.02, 0); }
            }
            return;
        }
        if (grabber != null) {
            boolean stop = !grabber.isAlive() || distanceTo(grabber) > 8 || !grabber.isUsingItem() || !(grabber.getUseItem().getItem() instanceof PinceItem);
            if (stop) { grabber = null; this.noPhysics = false; onReleaseMove(); }
            else {
                Vec3 t = grabber.getEyePosition().add(grabber.getViewVector(1f).scale(1.5)).add(0, -0.6, 0);
                setNoGravity(true); this.noPhysics = true;
                Vec3 np = position().add(t.subtract(position()).scale(0.45));
                setPos(np.x, np.y, np.z); setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        if (!(level() instanceof ServerLevel sl)) return;
        long t = level().getGameTime();
        switch (kind()) {
            case DISTRIBUTEUR -> {
                if (t % 40 == 0 && getCrocs() > 0)
                    for (GamelleEntity g : level().getEntitiesOfClass(GamelleEntity.class, new AABB(blockPosition()).inflate(5))) {
                        if (g.getCrocs() < GamelleEntity.MAX && (g.getCrocs() == 0 || g.getVariete() == 0)) {
                            g.setVariete(0); g.setCrocs(g.getCrocs() + 1); setCrocs(getCrocs() - 1); break;
                        }
                    }
            }
            case LAMPE -> {
                if (t % 60 == 0)
                    for (Microbe m : level().getEntitiesOfClass(Microbe.class, new AABB(blockPosition()).inflate(6)))
                        m.lampGlow(140);
            }
            case INCUBATEUR -> {
                if (t % 20 == 0)
                    for (ItemEntity ie : level().getEntitiesOfClass(ItemEntity.class, new AABB(blockPosition()).inflate(4)))
                        if (ie.isAlive() && ie.getItem().getItem() instanceof OeufMicropItem) {
                            var st = level().getBlockState(ie.blockPosition().below());
                            boolean copeaux = (st.getBlock() instanceof VivariumBlock && st.getValue(VivariumBlock.SOL) == VivariumBlock.SOL_COPEAUX)
                                    || (level().getBlockState(ie.blockPosition()).getBlock() instanceof VivariumBlock
                                        && level().getBlockState(ie.blockPosition()).getValue(VivariumBlock.SOL) == VivariumBlock.SOL_COPEAUX);
                            if (OeufMicropItem.incubate(sl, ie, copeaux ? 26 : 20)) break;
                        }
            }
            case FERTILITE -> {
                if (t % 20 == 0)
                    for (Microbe m : level().getEntitiesOfClass(Microbe.class, new AABB(blockPosition()).inflate(5)))
                        m.boostFertility();
            }
        }
    }

    private void onReleaseMove() {
        for (int dy = 1; dy >= -2; dy--) {
            if (level().getBlockState(blockPosition().offset(0, dy, 0)).getBlock() instanceof VivariumBlock) {
                net.minecraft.core.BlockPos base = blockPosition().offset(0, dy, 0);
                for (int r = 1; r <= 4; r++)
                    for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                        net.minecraft.core.BlockPos out = base.relative(d, r);
                        if (!(level().getBlockState(out).getBlock() instanceof VivariumBlock)
                                && level().getBlockState(out).isAir()
                                && !level().getBlockState(out.below()).isAir()) {
                            setPos(out.getX() + 0.5, out.getY() + 0.02, out.getZ() + 0.5);
                            setNoGravity(false);
                            return;
                        }
                    }
                setNoGravity(false);
                return;
            }
        }
        setNoGravity(false);
    }

    @Override
    public boolean hurt(DamageSource src, float amt) {
        if (!level().isClientSide && src.getEntity() != null) {
            spawnAtLocation(itemFor(kind()));
            if (kind() == DISTRIBUTEUR && getCrocs() > 0) spawnAtLocation(new ItemStack(NexusMod.CROCS.get(), getCrocs()));
            discard();
            return true;
        }
        return false;
    }

    @Override protected void addAdditionalSaveData(CompoundTag t) { t.putInt("Kind", kind()); t.putInt("Crocs", getCrocs()); }
    @Override protected void readAdditionalSaveData(CompoundTag t) { setKind(t.getInt("Kind")); setCrocs(t.getInt("Crocs")); }
}
