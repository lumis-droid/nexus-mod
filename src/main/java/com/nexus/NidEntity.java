package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Nid douillet : croisement DIRIGÉ. Dépose 2 Microps choisis (à la pince), ils paradent puis pondent
 *  leur œuf sur le nid. Clic main vide = prédiction des gènes du petit. Sneak+clic = récupérer les parents. */
public class NidEntity extends Entity {
    public static final int COURTSHIP = 1200;
    private static final EntityDataAccessor<Integer> GENE_A = SynchedEntityData.defineId(NidEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GENE_B = SynchedEntityData.defineId(NidEntity.class, EntityDataSerializers.INT);
    private CompoundTag slotA = null, slotB = null;
    private int courtship = 0;
    private Player grabber;

    public NidEntity(EntityType<? extends NidEntity> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData() { entityData.define(GENE_A, -1); entityData.define(GENE_B, -1); }
    public int getGeneA() { return entityData.get(GENE_A); }
    public int getGeneB() { return entityData.get(GENE_B); }
    public boolean isCourting() { return slotA != null && slotB != null; }

    @Override public boolean isPickable() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean isAttackable() { return true; }

    /** Installe un Microp (relâché à la pince au-dessus du nid). */
    boolean install(Microbe m, Player by) {
        ServerPlayer sp = by instanceof ServerPlayer s ? s : null;
        if (m.isBaby()) { msg(sp, "§eUn bébé ne peut pas nicher — il doit d'abord grandir."); return false; }
        if (m.isSick()) { msg(sp, "§eCe Microp est §2☠ malade§e : soigne-le avant de le faire nicher."); return false; }
        CompoundTag snap = MicropSnapshot.capture(m);
        if (slotA == null) { slotA = snap; entityData.set(GENE_A, MicropSnapshot.gene(snap)); }
        else if (slotB == null) { slotB = snap; entityData.set(GENE_B, MicropSnapshot.gene(snap)); }
        else { msg(sp, "§eLe nid est déjà complet (2 Microps)."); return false; }
        m.discard();
        courtship = 0;
        level().playSound(null, blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.NEUTRAL, 0.7f, 1.5f);
        if (slotB == null) msg(sp, "§a✦ Premier Microp installé au nid. Ajoute son partenaire !");
        else msg(sp, "§a✦ Le couple est au nid — la parade commence… §7(clic = prédiction des gènes)");
        return true;
    }

    private static void msg(ServerPlayer sp, String s) {
        if (sp != null) sp.displayClientMessage(Component.literal(s), true);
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
        if (!held.isEmpty()) return InteractionResult.PASS;
        if (level().isClientSide || !(player instanceof ServerPlayer sp)) return InteractionResult.sidedSuccess(level().isClientSide);

        if (player.isShiftKeyDown()) {
            int n = eject();
            sp.displayClientMessage(Component.literal(n > 0 ? "§a✦ " + n + " Microp(s) récupéré(s) du nid." : "§7Le nid est vide."), true);
            return InteractionResult.CONSUME;
        }
        if (slotA == null) { sp.displayClientMessage(Component.literal("§7Nid vide. Dépose 2 Microps adultes avec la §fpince§7."), true); return InteractionResult.CONSUME; }
        if (slotB == null) { sp.displayClientMessage(Component.literal("§7Un Microp attend au nid… ajoute son partenaire à la §fpince§7."), true); return InteractionResult.CONSUME; }
        prediction(sp);
        return InteractionResult.CONSUME;
    }

    /** Prédiction des gènes du petit (chat). */
    private void prediction(ServerPlayer sp) {
        int aA1 = al(slotA, "AlA"), aA2 = al(slotA, "AlB"), bA1 = al(slotB, "AlA"), bA2 = al(slotB, "AlB");
        sp.sendSystemMessage(Component.literal("§d🪺 §lNid douillet §r§7— " + who(slotA) + " §7× " + who(slotB)));
        int trA = Genome.traits(aA1) | Genome.traits(aA2), trB = Genome.traits(bA1) | Genome.traits(bA2);
        StringBuilder tl = new StringBuilder();
        int[] bits = { Genome.T_QUEUE, Genome.T_VENTRE, Genome.T_LUEUR, Genome.T_LANTERNE, Genome.T_CARAPACE, Genome.T_ROC };
        for (int i = 0; i < bits.length; i++) {
            int avec = ((trA & bits[i]) != 0 ? 1 : 0) + ((trB & bits[i]) != 0 ? 1 : 0);
            if (avec > 0) tl.append("§b").append(Genome.TRAIT_NAMES[i]).append("§7 : §f")
                    .append(Math.round(Genome.traitChance(avec) * 100)).append("%   ");
        }
        double motifA = ((Genome.pattern(aA1) != 0 ? 1 : 0) + (Genome.pattern(aA2) != 0 ? 1 : 0)) / 2.0;
        double motifB = ((Genome.pattern(bA1) != 0 ? 1 : 0) + (Genome.pattern(bA2) != 0 ? 1 : 0)) / 2.0;
        int motif = (int) Math.round(motifA * motifB * 100);
        int happyAvg = (slotA.getInt("Happy") + slotB.getInt("Happy")) / 2;
        int shinyParents = (Genome.shiny(MicropSnapshot.gene(slotA)) ? 1 : 0) + (Genome.shiny(MicropSnapshot.gene(slotB)) ? 1 : 0);
        double shiny = Math.min(1, 0.01 + happyAvg / 100.0 * 0.04 + shinyParents * 0.25);
        if (tl.length() > 0) sp.sendSystemMessage(Component.literal(tl.toString().trim()));
        sp.sendSystemMessage(Component.literal("§7Motif : §f" + motif + "%   §7Shiny : §e~" + Math.round(shiny * 100) + "%"));
        if (relatedSnaps(slotA, slotB))
            sp.sendSystemMessage(Component.literal("§c⚠ Apparentés : le petit sera consanguin (bonheur limité, mutations ×2) !"));
        int cdA = slotA.getInt("BreedCd"), cdB = slotB.getInt("BreedCd");
        if (cdA > 0 || cdB > 0)
            sp.sendSystemMessage(Component.literal("§7En attente de la recharge de ponte : §f~" + (Math.max(cdA, cdB) / 1200 + 1) + " min"));
        else
            sp.sendSystemMessage(Component.literal("§7Parade en cours : §f" + Math.max(1, (COURTSHIP - courtship) / 20) + " s §7avant la ponte…"));
    }

    private static int al(CompoundTag t, String k) { return t.contains(k) ? t.getInt(k) : MicropSnapshot.gene(t); }
    private static String who(CompoundTag t) {
        String n = MicropSnapshot.name(t);
        if (!n.isEmpty()) return "§b" + n;
        int g = MicropSnapshot.gene(t);
        String tr = Genome.traitsLabel(g);
        return "§f" + MicrobeData.NAMES[Genome.color(g)] + (tr.isEmpty() ? "" : " §b(" + tr + ")");
    }
    /** Apparentés (via les IDs de lignée des instantanés). */
    private static boolean relatedSnaps(CompoundTag a, CompoundTag b) {
        int aId = a.getInt("LinId"), bId = b.getInt("LinId");
        int aPA = a.getInt("PAId"), aPB = a.getInt("PBId"), bPA = b.getInt("PAId"), bPB = b.getInt("PBId");
        if (aId != 0 && (aId == bPA || aId == bPB)) return true;
        if (bId != 0 && (bId == aPA || bId == aPB)) return true;
        if (aPA != 0 && (aPA == bPA || aPA == bPB)) return true;
        if (aPB != 0 && (aPB == bPA || aPB == bPB)) return true;
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (grabber != null) {
            boolean stop = !grabber.isAlive() || distanceTo(grabber) > 8 || !grabber.isUsingItem() || !(grabber.getUseItem().getItem() instanceof PinceItem);
            if (stop) { grabber = null; this.noPhysics = false; onReleaseMove(); }
            else {
                Vec3 t = grabber.getEyePosition().add(grabber.getViewVector(1f).scale(1.5)).add(0, -0.5, 0);
                setNoGravity(true); this.noPhysics = true;
                Vec3 np = position().add(t.subtract(position()).scale(0.45));
                setPos(np.x, np.y, np.z); setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        if (slotA != null && slotB != null && level() instanceof ServerLevel sl) {
            tickCooldown(slotA); tickCooldown(slotB);
            if (slotA.getInt("BreedCd") <= 0 && slotB.getInt("BreedCd") <= 0) {
                courtship++;
                if (courtship % 25 == 0)
                    sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, getX(), getY() + 0.45, getZ(), 1, 0.2, 0.15, 0.2, 0.0);
                if (courtship >= COURTSHIP) hatch(sl);
            }
        }
    }

    private static void tickCooldown(CompoundTag t) {
        int cd = t.getInt("BreedCd");
        if (cd > 0) t.putInt("BreedCd", cd - 1);
    }

    /** Ponte : œuf hérité des 2 instantanés, parents relâchés avec recharge. */
    private void hatch(ServerLevel sl) {
        RandomSource r = sl.random;
        int aA1 = al(slotA, "AlA"), aA2 = al(slotA, "AlB"), bA1 = al(slotB, "AlA"), bA2 = al(slotB, "AlB");
        boolean inbredA = slotA.getBoolean("Inbred"), inbredB = slotB.getBoolean("Inbred");
        boolean childInbred = relatedSnaps(slotA, slotB);
        int[] pair = Genome.inheritPair(aA1, aA2, bA1, bA2, r, inbredA ? 2 : 1, inbredB ? 2 : 1);
        int geneA = MicropSnapshot.gene(slotA), geneB = MicropSnapshot.gene(slotB);
        int happyAvg = (slotA.getInt("Happy") + slotB.getInt("Happy")) / 2;
        int shinyParents = (Genome.shiny(geneA) ? 1 : 0) + (Genome.shiny(geneB) ? 1 : 0);
        double chance = 0.01 + happyAvg / 100.0 * 0.04 + shinyParents * 0.25;
        if (childInbred) chance = Math.min(chance, 0.01);
        if (r.nextDouble() < chance) pair[0] = Genome.withShiny(pair[0], true);
        int gen = Math.max(slotA.getInt("Generation"), slotB.getInt("Generation")) + 1;
        int[] grands = { slotA.getInt("ParentA"), slotA.getInt("ParentB"), slotB.getInt("ParentA"), slotB.getInt("ParentB") };
        ItemStack egg = OeufMicropItem.make(pair, geneA, geneB, slotA.getInt("LinId"), slotB.getInt("LinId"), gen, childInbred, grands);
        net.minecraft.world.entity.item.ItemEntity ie = new net.minecraft.world.entity.item.ItemEntity(sl, getX(), getY() + 0.35, getZ(), egg);
        ie.setDeltaMovement(0, 0.1, 0);
        sl.addFreshEntity(ie);
        slotA.putInt("BreedCd", 24000); slotB.putInt("BreedCd", 24000);
        eject();
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, getX(), getY() + 0.4, getZ(), 12, 0.3, 0.3, 0.3, 0.0);
        sl.playSound(null, blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.NEUTRAL, 0.6f, 1.7f);
    }

    /** Relâche les Microps du nid (dans le vivarium sous le nid si possible). Renvoie le nombre relâché. */
    private int eject() {
        if (!(level() instanceof ServerLevel sl)) return 0;
        int n = 0;
        for (CompoundTag snap : new CompoundTag[] { slotA, slotB }) {
            if (snap == null) continue;
            Microbe m = MicropSnapshot.spawn(sl, snap, getX() + (n == 0 ? -0.4 : 0.4), getY() + 0.1, getZ());
            if (m != null) {
                for (int dy = 0; dy >= -2; dy--) {
                    net.minecraft.core.BlockPos bp = blockPosition().offset(0, dy, 0);
                    if (sl.getBlockState(bp).getBlock() instanceof VivariumBlock viv && viv.accept(sl, bp, m, null)) break;
                }
                n++;
            }
        }
        slotA = null; slotB = null; courtship = 0;
        entityData.set(GENE_A, -1); entityData.set(GENE_B, -1);
        return n;
    }

    private void onReleaseMove() {
        for (int dy = 1; dy >= -2; dy--)
            if (level().getBlockState(blockPosition().offset(0, dy, 0)).getBlock() instanceof VivariumBlock) { setNoGravity(true); return; }
        setNoGravity(false);
    }

    @Override
    public boolean hurt(DamageSource src, float amt) {
        if (!level().isClientSide && src.getEntity() != null) {
            eject();
            spawnAtLocation(new ItemStack(NexusMod.NID_ITEM.get()));
            discard();
            return true;
        }
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        if (slotA != null) t.put("SlotA", slotA.copy());
        if (slotB != null) t.put("SlotB", slotB.copy());
        t.putInt("Courtship", courtship);
    }
    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        slotA = t.contains("SlotA") ? t.getCompound("SlotA") : null;
        slotB = t.contains("SlotB") ? t.getCompound("SlotB") : null;
        courtship = t.getInt("Courtship");
        entityData.set(GENE_A, slotA == null ? -1 : MicropSnapshot.gene(slotA));
        entityData.set(GENE_B, slotB == null ? -1 : MicropSnapshot.gene(slotB));
    }
}
