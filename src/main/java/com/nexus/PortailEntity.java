package com.nexus;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

/** Portail vers Microps Land : une petite ARCHE posable dans l'enclos (déplaçable à la pince).
 *  Caisse pleine = choisir une destination d'expédition ; main vide = récupérer les rentrés. */
public class PortailEntity extends Entity {
    public static final int MAX = 5;
    private final List<CompoundTag> out = new ArrayList<>();
    private Player grabber;

    public PortailEntity(EntityType<? extends PortailEntity> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData() {}
    public int count() { return out.size(); }
    public boolean isFull() { return out.size() >= MAX; }

    @Override public boolean isPickable() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean isAttackable() { return true; }

    /** Départ d'expédition (transfert depuis un vieux bloc portail inclus). */
    void addExpedition(CompoundTag t) { out.add(t); }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof PinceItem && grabber == null) {
            if (!player.isShiftKeyDown()) return InteractionResult.PASS;
            if (!level().isClientSide) { grabber = player; this.noPhysics = true; setNoGravity(true); }
            player.startUsingItem(hand);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (level().isClientSide || !(player instanceof ServerPlayer sp) || !(level() instanceof ServerLevel sl))
            return InteractionResult.sidedSuccess(level().isClientSide);
        long now = level().getGameTime();

        if (held.is(NexusMod.CAISSE_ITEM.get()) && !CaisseItem.isEmpty(held)) {
            if (isFull()) {
                sp.displayClientMessage(Component.literal("§ePortail plein (" + MAX + " Microps déjà en expédition).").withStyle(ChatFormatting.YELLOW), true);
                return InteractionResult.CONSUME;
            }
            int gene = CaisseItem.getGene(held);
            NexusNetwork.openPortail(sp, getId(), Genome.hasTrait(gene, Genome.T_QUEUE), count(), MAX);
            return InteractionResult.CONSUME;
        }
        if (!held.isEmpty()) return InteractionResult.PASS;

        List<CompoundTag> done = new ArrayList<>();
        out.removeIf(t -> { if (t.getLong("Ret") <= now) { done.add(t); return true; } return false; });
        if (!done.isEmpty()) {
            for (CompoundTag t : done)
                Expedition.resolve(sl, blockPosition(), t.getCompound("Snap"), t.getInt("Dest"), sp);
            sl.playSound(null, blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6f, 1.3f);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.0, getZ(), 12, 0.4, 0.4, 0.4, 0.0);
            Objectifs.inc(sp, "exp", done.size());
            for (CompoundTag t : done) if (t.getInt("Dest") == Expedition.ABYSSE) Objectifs.inc(sp, "exp_abysse", 1);
            return InteractionResult.CONSUME;
        }
        if (count() > 0) {
            long best = Long.MAX_VALUE;
            for (CompoundTag t : out) { long r = t.getLong("Ret") - now; if (r > 0 && r < best) best = r; }
            int mins = (int) Math.ceil(best / 1200.0);
            sp.displayClientMessage(Component.literal("§7" + count() + " Microp(s) en expédition. Prochain retour dans ~" + Math.max(1, mins) + " min.").withStyle(ChatFormatting.GRAY), true);
        } else {
            sp.displayClientMessage(Component.literal("§7Clic droit avec une §fCaisse pleine§7 pour choisir une destination d'expédition.").withStyle(ChatFormatting.GRAY), true);
        }
        return InteractionResult.CONSUME;
    }

    /** Départ effectif (validé par le paquet de choix de destination). */
    void depart(ServerPlayer sp, int dest) {
        if (!(level() instanceof ServerLevel sl)) return;
        ItemStack held = ItemStack.EMPTY;
        for (InteractionHand h : InteractionHand.values()) {
            ItemStack s = sp.getItemInHand(h);
            if (s.is(NexusMod.CAISSE_ITEM.get()) && !CaisseItem.isEmpty(s)) { held = s; break; }
        }
        if (held.isEmpty() || isFull() || dest < 0 || dest > Expedition.ABYSSE) return;
        CompoundTag snap = CaisseItem.getSnap(held);
        if (dest == Expedition.ABYSSE && !Genome.hasTrait(MicropSnapshot.gene(snap), Genome.T_QUEUE)) {
            sp.displayClientMessage(Component.literal("§cIl faut une §bqueue d'otarie §cpour plonger dans l'Abysse nacrée !").withStyle(ChatFormatting.RED), true);
            return;
        }
        CompoundTag t = new CompoundTag();
        t.put("Snap", snap.copy()); t.putInt("Dest", dest); t.putLong("Ret", sl.getGameTime() + Expedition.DUREES[dest]);
        out.add(t);
        if (!sp.isCreative()) held.shrink(1);
        sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7f, 1.6f);
        sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.0, getZ(), 40, 0.3, 0.6, 0.3, 0.3);
        sp.displayClientMessage(Component.literal("§a✦ Expédition vers " + Expedition.COULEURS[dest] + Expedition.NOMS[dest]
                + "§a — retour dans " + Expedition.duree(dest) + ". §7(" + count() + "/" + MAX + ")").withStyle(ChatFormatting.GREEN), true);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            var r = level().random;
            if (r.nextInt(3) == 0)
                level().addParticle(ParticleTypes.PORTAL,
                        getX() + (r.nextDouble() - 0.5) * 0.7, getY() + 0.3 + r.nextDouble() * 1.1, getZ() + (r.nextDouble() - 0.5) * 0.2,
                        (r.nextDouble() - 0.5) * 0.2, r.nextDouble() * 0.15, (r.nextDouble() - 0.5) * 0.2);
            return;
        }
        if (grabber != null) {
            boolean stop = !grabber.isAlive() || distanceTo(grabber) > 8 || !grabber.isUsingItem() || !(grabber.getUseItem().getItem() instanceof PinceItem);
            if (stop) { grabber = null; this.noPhysics = false; onReleaseMove(); }
            else {
                Vec3 t = grabber.getEyePosition().add(grabber.getViewVector(1f).scale(1.6)).add(0, -0.8, 0);
                setNoGravity(true); this.noPhysics = true;
                Vec3 np = position().add(t.subtract(position()).scale(0.45));
                setPos(np.x, np.y, np.z); setDeltaMovement(Vec3.ZERO);
                setYRot(grabber.getYRot());
            }
        }
    }

    private void onReleaseMove() {
        for (int dy = 1; dy >= -2; dy--)
            if (level().getBlockState(blockPosition().offset(0, dy, 0)).getBlock() instanceof VivariumBlock) { setNoGravity(true); return; }
        setNoGravity(false);
    }

    @Override
    public boolean hurt(DamageSource src, float amt) {
        if (!level().isClientSide && src.getEntity() instanceof Player p) {
            if (!out.isEmpty()) {
                if (p instanceof ServerPlayer sp)
                    sp.displayClientMessage(Component.literal("§e" + count() + " Microp(s) encore en expédition — attends leur retour avant de démonter le portail.").withStyle(ChatFormatting.YELLOW), true);
                return true;
            }
            spawnAtLocation(new ItemStack(NexusMod.PORTAIL_MICROPS_ITEM.get()));
            discard();
            return true;
        }
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ListTag list = new ListTag();
        for (CompoundTag t : out) list.add(t.copy());
        tag.put("Out", list);
    }
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        out.clear();
        ListTag list = tag.getList("Out", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) out.add(list.getCompound(i));
    }
}
