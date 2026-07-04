package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Microp : minuscule créature passive à collectionner. 5 couleurs + variante brillante (shiny). */
public class Microbe extends PathfinderMob {
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(Microbe.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SHINY = SynchedEntityData.defineId(Microbe.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(Microbe.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HAPPY = SynchedEntityData.defineId(Microbe.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PATTERN = SynchedEntityData.defineId(Microbe.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACCENT = SynchedEntityData.defineId(Microbe.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(Microbe.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TEMPER = SynchedEntityData.defineId(Microbe.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRAITS = SynchedEntityData.defineId(Microbe.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> EATING = SynchedEntityData.defineId(Microbe.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> HAT = SynchedEntityData.defineId(Microbe.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MALADIE = SynchedEntityData.defineId(Microbe.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ICONES = SynchedEntityData.defineId(Microbe.class, EntityDataSerializers.INT);
    public static final int IC_FAIM = 1, IC_AMOUR = 2, IC_DODO = 4;
    public boolean icone(int bit) { return (entityData.get(ICONES) & bit) != 0; }
    /** La nuit en enclos : il se repose (posture tassée + 💤). */
    public boolean isDodo() { return icone(IC_DODO); }
    public static final int MAX_LEVEL = 10;
    private int xp;
    private int inLove = 0, breedCd = 0;
    private int hunger = 80;
    private int babyTicks = 0;
    private int lampBoost = 0;
    public int getHunger() { return hunger; }
    public void setHunger(int h) { hunger = Mth.clamp(h, 0, 100); }
    public int getXp() { return xp; }
    public void setXp(int x) { xp = Math.max(0, x); }
    public boolean isHungry() { return hunger < 25; }
    /** Aura de la Lampe à spores : élève la cible de bonheur tant que le Microp reste dans son halo. */
    public void lampGlow(int ticks) { lampBoost = Math.max(lampBoost, ticks); }

    public static final int M_RHUME = 1, M_FIEVRE = 2;
    public static final String[] MALADIE_NOMS = { "", "Rhume des spores", "Fièvre lunaire" };
    public boolean isSick() { return entityData.get(MALADIE) > 0; }
    public int getMaladie() { return entityData.get(MALADIE); }
    public void setMaladie(int m) { entityData.set(MALADIE, Mth.clamp(m, 0, 2)); }
    public void setSick(boolean s) { setMaladie(s ? M_RHUME : 0); }
    private int vitaTicks = 0;
    public boolean isVitamine() { return vitaTicks > 0; }
    public int getVita() { return vitaTicks; }
    public void setVita(int t) { vitaTicks = Math.max(0, t); }
    /** Soigné au Remède : guérit + petit regain de moral. */
    public void cure() {
        setMaladie(0);
        setHappiness(Math.max(getHappiness(), 50));
        hunger = Math.max(hunger, 60);
        if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.4, getZ(), 10, 0.25, 0.3, 0.25, 0.0);
            sl.playSound(null, blockPosition(), SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.NEUTRAL, 0.5f, 1.9f);
        }
    }
    public boolean isBaby() { return babyTicks > 0; }
    public void setBaby(int ticks) { babyTicks = Math.max(0, ticks); refreshDimensions(); }
    public static final int BABY_TICKS = 6000;

    private int parentA = -1, parentB = -1;
    private int[] grands = { -1, -1, -1, -1 };
    private int generation = 0;
    private boolean inbred = false;
    private int lineageId = 0;
    private int parentAId = 0, parentBId = 0;
    public int getParentA() { return parentA; }
    public int getParentB() { return parentB; }
    public int[] getGrands() { return grands; }
    public void setGrands(int[] g) { if (g != null && g.length == 4) grands = g.clone(); }
    public int getGeneration() { return generation; }
    public boolean isInbred() { return inbred; }
    public int getLineageId() { ensureLineageId(); return lineageId; }
    public int getParentAId() { return parentAId; }
    public int getParentBId() { return parentBId; }
    public void setLineage(int a, int b, int gen, boolean inb) { parentA = a; parentB = b; generation = gen; inbred = inb; }
    public void setIdentity(int self, int pA, int pB) { if (self != 0) lineageId = self; parentAId = pA; parentBId = pB; }
    private void ensureLineageId() { while (lineageId == 0) lineageId = random.nextInt(); }
    /** Deux Microps sont apparentés : lien parent ↔ enfant ou frère/sœur (via les IDs de lignée). */
    static boolean related(Microbe x, Microbe y) {
        int xid = x.getLineageId(), yid = y.getLineageId();
        if (xid == y.parentAId || xid == y.parentBId) return true;
        if (yid == x.parentAId || yid == x.parentBId) return true;
        if (x.parentAId != 0 && (x.parentAId == y.parentAId || x.parentAId == y.parentBId)) return true;
        if (x.parentBId != 0 && (x.parentBId == y.parentAId || x.parentBId == y.parentBId)) return true;
        return false;
    }
    public int getHappiness() { return entityData.get(HAPPY); }
    public void setHappiness(int h) { entityData.set(HAPPY, Mth.clamp(h, 0, 100)); }

    /** Prêt à se reproduire : adulte, en bonne santé, amoureux, hors recharge, dans un vivarium et libre. */
    public boolean isReadyToBreed() { return !isBaby() && !isSick() && inLove > 0 && breedCd <= 0 && isInVivarium() && grabber == null; }
    /** Appelé quand le Microp mange : rassasie, et s'il est adulte, heureux + bien nourri dans un vivarium, il devient « amoureux ». */
    public void onFed() {
        hunger = Math.min(100, hunger + 25);
        if (!isBaby() && !isSick() && breedCd <= 0 && getHappiness() >= 60 && hunger >= 60 && isInVivarium()) inLove = 2400;
    }
    void resetLove() { inLove = 0; }
    void setBreedCd(int t) { breedCd = t; }
    int getBreedCd() { return breedCd; }
    /** Borne de fertilité : accélère la recharge de ponte. */
    public void boostFertility() { if (breedCd > 0) breedCd = Math.max(0, breedCd - 40); }
    /** Ponte : crée un œuf au point de rencontre et lance la recharge des deux parents. Appelé par la parade.
     *  Hérédité à 2 allèles : un gamète de chaque parent (mutations ×2 pour un parent consanguin). */
    void breed(Microbe other) {
        if (!(level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
        boolean childInbred = related(this, other);
        int[] pair = Genome.inheritPair(getAlleleA(), getAlleleB(), other.getAlleleA(), other.getAlleleB(), random,
                inbred ? 2 : 1, other.inbred ? 2 : 1);
        int happyAvg = (getHappiness() + other.getHappiness()) / 2;
        int shinyParents = (isShiny() ? 1 : 0) + (other.isShiny() ? 1 : 0);
        double chance = 0.01 + happyAvg / 100.0 * 0.04 + shinyParents * 0.25;
        if (childInbred) chance = Math.min(chance, 0.01);
        if (random.nextDouble() < chance) pair[0] = Genome.withShiny(pair[0], true);
        int childGen = Math.max(generation, other.generation) + 1;
        int[] childGrands = { parentA, parentB, other.parentA, other.parentB };
        double mx = (getX() + other.getX()) / 2, my = Math.max(getY(), other.getY()) + 0.2, mz = (getZ() + other.getZ()) / 2;
        net.minecraft.world.entity.item.ItemEntity ie = new net.minecraft.world.entity.item.ItemEntity(sl, mx, my, mz,
                OeufMicropItem.make(pair, getGenome(), other.getGenome(), getLineageId(), other.getLineageId(),
                        childGen, childInbred, childGrands));
        ie.setDeltaMovement(0, 0.12, 0);
        sl.addFreshEntity(ie);
        inLove = 0; breedCd = 24000; other.resetLove(); other.setBreedCd(24000);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, mx, my + 0.3, mz, 10, 0.3, 0.3, 0.3, 0.0);
        sl.playSound(null, blockPosition(), SoundEvents.SLIME_SQUISH, net.minecraft.sounds.SoundSource.NEUTRAL, 0.5f, 1.7f);
    }

    private net.minecraft.world.entity.player.Player grabber;
    private boolean hasBox = false;
    private int bMinX, bMinZ, bMaxX, bMaxZ;
    public void setGrabber(net.minecraft.world.entity.player.Player p) { this.grabber = p; clearVivarium(); }
    public boolean isGrabbed() { return grabber != null; }
    public void setVivarium(int minX, int minZ, int maxX, int maxZ) { hasBox = true; bMinX = minX; bMinZ = minZ; bMaxX = maxX; bMaxZ = maxZ; }
    public void clearVivarium() { hasBox = false; }
    public boolean isInVivarium() { return hasBox; }
    public int getEncoded() { return getColor() + (isShiny() ? 10 : 0); }

    public Microbe(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); setMaxUpStep(1.0f); }

    @Override
    public void tick() {
        super.tick();
        if (grabber != null && !level().isClientSide) {
            boolean stop = !grabber.isAlive() || distanceTo(grabber) > 8
                    || !grabber.isUsingItem() || !(grabber.getUseItem().getItem() instanceof PinceItem);
            if (stop) {
                net.minecraft.world.entity.player.Player g = grabber;
                grabber = null; setNoGravity(false); this.noPhysics = false; setInvulnerable(false);
                onReleaseGrab(g);
            } else {
                net.minecraft.world.phys.Vec3 t = grabber.getEyePosition().add(grabber.getViewVector(1f).scale(1.1)).add(0, -0.25, 0);
                setNoGravity(true);
                this.noPhysics = true;
                setInvulnerable(true);
                setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                net.minecraft.world.phys.Vec3 np = position().add(t.subtract(position()).scale(0.45));
                setPos(np.x, np.y, np.z);
                setYRot(grabber.getYRot());
                hasImpulse = true;
            }
        }
        if (grabber == null && hasBox && !level().isClientSide) {
            double minx = bMinX + 0.25, maxx = bMaxX + 0.75, minz = bMinZ + 0.25, maxz = bMaxZ + 0.75;
            double x = getX(), z = getZ(); boolean clamp = false;
            if (x < minx) { x = minx; clamp = true; } else if (x > maxx) { x = maxx; clamp = true; }
            if (z < minz) { z = minz; clamp = true; } else if (z > maxz) { z = maxz; clamp = true; }
            if (clamp) { setPos(x, getY(), z); setDeltaMovement(0, getDeltaMovement().y, 0); }
        }
        if (grabber == null && !level().isClientSide) {
            setJumping(false);
            if (onGround() && getDeltaMovement().y > 0.0) setDeltaMovement(getDeltaMovement().x, 0, getDeltaMovement().z);
        }
    }

    /** Relâché de la pince : sur un Nid douillet -> installé ; sur un Emballeur chargé -> emballé en Caisse ;
     *  au-dessus d'un Vivarium -> placé dedans. */
    private void onReleaseGrab(net.minecraft.world.entity.player.Player g) {
        for (NidEntity nid : level().getEntitiesOfClass(NidEntity.class, getBoundingBox().inflate(1.0))) {
            if (nid.install(this, g)) return;
            break;
        }
        net.minecraft.core.BlockPos base = blockPosition();
        for (int dy = 1; dy >= -2; dy--) {
            net.minecraft.core.BlockPos p = base.offset(0, dy, 0);
            net.minecraft.world.level.block.state.BlockState st = level().getBlockState(p);
            if (st.is(NexusMod.EMBALLEUR.get()) && st.getValue(EmballeurBlock.LOADED) && !st.getValue(EmballeurBlock.PACKING)) {
                if (level().getBlockEntity(p) instanceof EmballeurBlockEntity be) {
                    be.startPacking(CaisseItem.filled(MicropSnapshot.capture(this)));
                    level().setBlock(p, st.setValue(EmballeurBlock.LOADED, false).setValue(EmballeurBlock.PACKING, true), 3);
                    level().playSound(null, p, net.minecraft.sounds.SoundEvents.PISTON_CONTRACT, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 0.7f);
                    if (level() instanceof net.minecraft.server.level.ServerLevel esl)
                        esl.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.02);
                    discard();
                }
                return;
            }
            if (st.getBlock() instanceof VivariumBlock viv && level() instanceof net.minecraft.server.level.ServerLevel sl) {
                if (!viv.accept(sl, p, this, g)) moveTo(g.getX(), g.getY(), g.getZ(), getYRot(), 0);
                return;
            }
        }
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 2.0).add(Attributes.MOVEMENT_SPEED, 0.22);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(2, new MicrobePlayGoal(this));
        goalSelector.addGoal(2, new MicrobeEatGoal(this));
        goalSelector.addGoal(2, new MicrobeFollowGoal(this));
        goalSelector.addGoal(1, new MicrobeBreedGoal(this));
        goalSelector.addGoal(2, new MicrobeBabyFollowGoal(this));
        goalSelector.addGoal(3, new MicrobeStrollGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0) {
            @Override public boolean canUse() { return !Microbe.this.isInVivarium() && super.canUse(); }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0) {
            @Override public boolean canUse() { return !Microbe.this.isInVivarium() && super.canUse(); }
        });
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(COLOR, 0); entityData.define(SHINY, false); entityData.define(LEVEL, 1); entityData.define(HAPPY, 50);
        entityData.define(PATTERN, 0); entityData.define(ACCENT, 0); entityData.define(SIZE, 3); entityData.define(TEMPER, 0);
        entityData.define(TRAITS, 0); entityData.define(EATING, false); entityData.define(HAT, 0);
        entityData.define(MALADIE, 0);
        entityData.define(ICONES, 0);
    }
    public int getPattern() { return entityData.get(PATTERN); }
    public void setPattern(int p) { entityData.set(PATTERN, Mth.clamp(p, 0, Genome.PATTERNS - 1)); }
    public int getAccent() { return entityData.get(ACCENT); }
    public void setAccent(int a) { entityData.set(ACCENT, Mth.clamp(a, 0, MicrobeData.COLORS - 1)); }
    public int getSizeGene() { return entityData.get(SIZE); }
    public void setSizeGene(int s) { entityData.set(SIZE, Mth.clamp(s, 0, Genome.SIZE_STEPS - 1)); }
    public int getTemper() { return entityData.get(TEMPER); }
    public void setTemper(int t) { entityData.set(TEMPER, Mth.clamp(t, 0, Genome.TEMPERS - 1)); }
    public int getTraits() { return entityData.get(TRAITS); }
    public void setTraits(int t) { entityData.set(TRAITS, t & Genome.TRAITS_ALL); }
    public boolean hasQueue() { return (getTraits() & Genome.T_QUEUE) != 0; }
    public boolean hasVentre() { return (getTraits() & Genome.T_VENTRE) != 0; }
    public boolean hasLueur() { return (getTraits() & Genome.T_LUEUR) != 0; }
    public boolean hasLanterne() { return (getTraits() & Genome.T_LANTERNE) != 0; }
    public boolean hasCarapace() { return (getTraits() & Genome.T_CARAPACE) != 0; }
    public boolean hasRoc() { return (getTraits() & Genome.T_ROC) != 0; }
    /** Microps à part entière (robe dédiée) : les 2 traits de l'espèce réunis. */
    public boolean isOtarie() { return hasQueue() && hasVentre(); }
    public boolean isLuciole() { return hasLueur() && hasLanterne(); }
    public boolean isCaillou() { return hasCarapace() && hasRoc(); }
    public int getHat() { return entityData.get(HAT); }
    public void setHat(int h) { entityData.set(HAT, Math.max(0, Math.min(5, h))); }
    public boolean isEating() { return entityData.get(EATING); }
    void setEating(boolean e) { entityData.set(EATING, e); }
    /** Génome compact EXPRIMÉ (le phénotype visible : couleur + shiny + motif + accent + taille + tempérament + espèce). */
    public int getGenome() { return Genome.pack(getColor(), isShiny(), getPattern(), getAccent(), getSizeGene(), getTemper(), getTraits()); }
    public void applyGenome(int g) {
        setColor(Genome.color(g)); setShiny(Genome.shiny(g)); setPattern(Genome.pattern(g));
        setAccent(Genome.accent(g)); setSizeGene(Genome.size(g)); setTemper(Genome.temper(g)); setTraits(Genome.traits(g));
    }
    private int alleleA = -1, alleleB = -1;
    public int getAlleleA() { return alleleA < 0 ? getGenome() : alleleA; }
    public int getAlleleB() { return alleleB < 0 ? getGenome() : alleleB; }
    /** Applique une paire d'allèles : mémorise le patrimoine et exprime le phénotype. */
    public void applyGenomePair(int a, int b) {
        alleleA = a; alleleB = b;
        applyGenome(Genome.express(a, b));
    }
    /** Vitesse de base selon le tempérament (Vif rapide, Timide lent, sinon normal). */
    private void applyTemperSpeed() {
        var attr = getAttribute(Attributes.MOVEMENT_SPEED);
        if (attr != null) attr.setBaseValue(switch (getTemper()) { case 3 -> 0.19; case 4 -> 0.28; default -> 0.22; });
    }
    public int getMicropLevel() { return entityData.get(LEVEL); }
    public void setMicropLevel(int l) { entityData.set(LEVEL, Mth.clamp(l, 1, MAX_LEVEL)); }
    static int xpNeeded(int level) { return 10 + level * 6; }
    /** Gagne de l'XP en mangeant ; monte de niveau (grossit légèrement, particules).
     *  Un VÉTÉRAN (niveau max) ne gaspille plus rien : l'XP se change en bonheur. */
    public void addXp(int n) {
        if (getMicropLevel() >= MAX_LEVEL) {
            setHappiness(getHappiness() + Math.max(1, n / 3));
            return;
        }
        xp += n;
        while (getMicropLevel() < MAX_LEVEL && xp >= xpNeeded(getMicropLevel())) {
            xp -= xpNeeded(getMicropLevel());
            setMicropLevel(getMicropLevel() + 1);
            if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, getX(), getY() + 0.4, getZ(), 5, 0.2, 0.3, 0.2, 0.0);
                sl.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.NEUTRAL, 0.5f, 1.8f);
                spawnAtLocation(new net.minecraft.world.item.ItemStack(NexusMod.PIECE_GLUANTE.get()));
            }
        }
    }
    public int getColor() { return entityData.get(COLOR); }
    public void setColor(int c) { entityData.set(COLOR, Mth.clamp(c, 0, MicrobeData.COLORS - 1)); }
    public boolean isShiny() { return entityData.get(SHINY); }
    public void setShiny(boolean s) { entityData.set(SHINY, s); }

    /** Confine le microp autour d'un vivarium (vraie IA, il s'y balade). */
    public void setHome(BlockPos home, int radius) { this.restrictTo(home, radius); }

    /** Point de balade : de CELLULE en CELLULE de l'habitat (jamais à travers un mur, même en L).
     *  Les cellules voisines sont favorisées -> il explore tout l'habitat relié pas à pas. */
    double[] roamTarget(net.minecraft.util.RandomSource r) {
        BlockPos cell = blockPosition();
        if (!(level().getBlockState(cell).getBlock() instanceof VivariumBlock)
                && level().getBlockState(cell.below()).getBlock() instanceof VivariumBlock) cell = cell.below();
        if (hasBox && level().getBlockState(cell).getBlock() instanceof VivariumBlock) {
            java.util.List<BlockPos> options = new java.util.ArrayList<>();
            options.add(cell);
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos n = cell.relative(d);
                if (level().getBlockState(n).getBlock() instanceof VivariumBlock) { options.add(n); options.add(n); }
            }
            BlockPos t = options.get(r.nextInt(options.size()));
            return new double[] { t.getX() + 0.5 + (r.nextDouble() - 0.5) * 0.5, getY(), t.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.5 };
        }
        BlockPos c = getRestrictCenter();
        int rad = Math.max(1, (int) getRestrictRadius());
        return new double[] { c.getX() + 0.5 + (r.nextDouble() * 2 - 1) * rad, getY(), c.getZ() + 0.5 + (r.nextDouble() * 2 - 1) * rad };
    }

    /** Clic droit main vide : « scanne » le Microp (accroupi = fiche complète, debout = résumé dans le chat). */
    @Override
    public net.minecraft.world.InteractionResult mobInteract(net.minecraft.world.entity.player.Player p, net.minecraft.world.InteractionHand hand) {
        if (!p.getItemInHand(hand).isEmpty() || isGrabbed()) return super.mobInteract(p, hand);
        if (!level().isClientSide && p instanceof net.minecraft.server.level.ServerPlayer sp) {
            if (sp.isShiftKeyDown()) {
                NexusNetwork.openScan(sp, this);
                return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
            }
            sp.sendSystemMessage(net.minecraft.network.chat.Component.literal("§b═ Microp " + describe(getGenome()) + (isBaby() ? " §d(bébé)" : "") + (isSick() ? " §2☠ " + MALADIE_NOMS[getMaladie()] : "") + " §b═"));
            sp.sendSystemMessage(net.minecraft.network.chat.Component.literal("§7Niveau §a" + getMicropLevel() + "§7/" + MAX_LEVEL + (getMicropLevel() >= MAX_LEVEL ? " §6⭐ Vétéran" : "") + "  §7Bonheur §d" + getHappiness() + "%  §7Rareté " + Genome.rarityLabel(getGenome())));
            sp.sendSystemMessage(net.minecraft.network.chat.Component.literal("§7Génération : §f" + generation));
            if (parentA != -1 || parentB != -1)
                sp.sendSystemMessage(net.minecraft.network.chat.Component.literal("§7Parents : §f" + describe(parentA) + " §7× §f" + describe(parentB)));
            else
                sp.sendSystemMessage(net.minecraft.network.chat.Component.literal("§7Parents : §8sauvage (aucun)"));
            java.util.List<String> carried = Genome.carried(getAlleleA(), getAlleleB());
            if (!carried.isEmpty())
                sp.sendSystemMessage(net.minecraft.network.chat.Component.literal("§7Porteur (gène caché) : §d" + String.join("§7, §d", carried)));
            if (inbred) sp.sendSystemMessage(net.minecraft.network.chat.Component.literal("§c⚠ Consanguin §7(bonheur limité, mutations ×2)"));
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }
    /** Petit libellé d'un génome (pour la lignée). */
    private static String describe(int g) {
        if (g < 0) return "?";
        String s = MicrobeData.NAMES[Genome.color(g)];
        String tr = Genome.traitsLabel(g);
        if (!tr.isEmpty()) s += " §b(" + tr + ")§f";
        if (Genome.pattern(g) != 0) s += " " + Genome.PATTERN_NAMES[Genome.pattern(g)];
        if (Genome.shiny(g)) s += " §e✦";
        return s;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor lvl, DifficultyInstance diff, MobSpawnType reason, SpawnGroupData data, CompoundTag tag) {
        if (tag != null && tag.contains("AlA")) {
            applyGenomePair(tag.getInt("AlA"), tag.getInt("AlB"));
        } else if (tag != null && tag.contains("Gene")) {
            int g = tag.getInt("Gene");
            applyGenomePair(g, g);
        } else if (tag == null || !tag.contains("Color")) {
            BlockPos ici = blockPosition();
            boolean ciel = lvl.canSeeSky(ici.above());
            boolean pluie = lvl.getLevel().isRaining() && ciel;
            int[] pair = Genome.wildPair(this.random, !level().isDay(), pluie, !ciel && ici.getY() < 60);
            applyGenomePair(pair[0], pair[1]);
        }
        ensureLineageId();
        applyTemperSpeed();
        return super.finalizeSpawn(lvl, diff, reason, data, tag);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Color", getColor());
        tag.putBoolean("Shiny", isShiny());
        if (this.hasRestriction()) {
            BlockPos r = this.getRestrictCenter();
            tag.putInt("HomeX", r.getX()); tag.putInt("HomeY", r.getY()); tag.putInt("HomeZ", r.getZ());
            tag.putFloat("HomeR", this.getRestrictRadius());
        }
        if (hasBox) { tag.putBoolean("HasBox", true); tag.putInt("bMinX", bMinX); tag.putInt("bMinZ", bMinZ); tag.putInt("bMaxX", bMaxX); tag.putInt("bMaxZ", bMaxZ); }
        tag.putInt("Level", getMicropLevel()); tag.putInt("Xp", xp); tag.putInt("Happy", getHappiness());
        tag.putInt("InLove", inLove); tag.putInt("BreedCd", breedCd);
        tag.putInt("Pattern", getPattern()); tag.putInt("Accent", getAccent()); tag.putInt("Size", getSizeGene()); tag.putInt("Temper", getTemper());
        tag.putInt("Traits", getTraits());
        tag.putInt("Hat", getHat());
        tag.putInt("Hunger", hunger);
        tag.putInt("BabyTicks", babyTicks);
        tag.putInt("ParentA", parentA); tag.putInt("ParentB", parentB); tag.putInt("Generation", generation); tag.putBoolean("Inbred", inbred);
        tag.putInt("AlA", getAlleleA()); tag.putInt("AlB", getAlleleB());
        tag.putInt("LinId", getLineageId()); tag.putInt("PAId", parentAId); tag.putInt("PBId", parentBId);
        tag.putIntArray("Grands", grands);
        tag.putInt("Maladie", getMaladie());
        tag.putInt("Vita", vitaTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setColor(tag.getInt("Color"));
        setShiny(tag.getBoolean("Shiny"));
        if (tag.contains("HomeX")) this.restrictTo(new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ")), (int) tag.getFloat("HomeR"));
        if (tag.getBoolean("HasBox")) setVivarium(tag.getInt("bMinX"), tag.getInt("bMinZ"), tag.getInt("bMaxX"), tag.getInt("bMaxZ"));
        if (tag.contains("Level")) setMicropLevel(tag.getInt("Level"));
        xp = tag.getInt("Xp");
        if (tag.contains("Happy")) setHappiness(tag.getInt("Happy"));
        inLove = tag.getInt("InLove"); breedCd = tag.getInt("BreedCd");
        setPattern(tag.getInt("Pattern"));
        setAccent(tag.contains("Accent") ? tag.getInt("Accent") : getColor());
        setSizeGene(tag.contains("Size") ? tag.getInt("Size") : 3);
        setTemper(tag.getInt("Temper"));
        if (tag.contains("Traits")) setTraits(tag.getInt("Traits"));
        else if (tag.getInt("Species") == 1) setTraits(Genome.T_QUEUE | Genome.T_VENTRE);
        hunger = tag.contains("Hunger") ? tag.getInt("Hunger") : 80;
        babyTicks = tag.getInt("BabyTicks");
        parentA = tag.contains("ParentA") ? tag.getInt("ParentA") : -1;
        parentB = tag.contains("ParentB") ? tag.getInt("ParentB") : -1;
        generation = tag.getInt("Generation");
        inbred = tag.getBoolean("Inbred");
        if (tag.contains("AlA")) { alleleA = tag.getInt("AlA"); alleleB = tag.getInt("AlB"); }
        else { alleleA = getGenome(); alleleB = alleleA; }
        lineageId = tag.getInt("LinId");
        parentAId = tag.getInt("PAId"); parentBId = tag.getInt("PBId");
        int[] g = tag.getIntArray("Grands");
        if (g.length == 4) grands = g;
        setMaladie(tag.contains("Maladie") ? tag.getInt("Maladie") : (tag.getBoolean("Sick") ? M_RHUME : 0));
        vitaTicks = tag.getInt("Vita");
        setHat(tag.getInt("Hat"));
        if (generation == 0 && hasLueur() && !hasLanterne()) {
            setTraits(getTraits() | Genome.T_LANTERNE);
            if (alleleA >= 0) alleleA = Genome.addTraits(alleleA, Genome.T_LANTERNE);
            if (alleleB >= 0) alleleB = Genome.addTraits(alleleB, Genome.T_LANTERNE);
        }
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SLIME_SQUISH_SMALL; }
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource s) { return SoundEvents.SLIME_HURT_SMALL; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SLIME_DEATH_SMALL; }
    @Override protected float getSoundVolume() { return 0.25f; }
    @Override public int getAmbientSoundInterval() {
        return switch (getTemper()) { case 1 -> 110; case 3 -> 280; case 0 -> 220; default -> 160; };
    }
    @Override public float getVoicePitch() { return 1.2f + getColor() * 0.12f + getTemper() * 0.03f; }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 200 == 0 && hunger > 0) hunger = Math.max(0, hunger - (getTemper() == 2 ? 2 : 1));

        if (vitaTicks > 0) vitaTicks--;
        if (!isSick() && !isBaby() && !hasCarapace() && vitaTicks <= 0
                && tickCount % 200 == 0 && (isHungry() || getHappiness() < 30)) {
            int oneIn = (inbred ? 130 : 400) * (decoMaison ? 2 : 1);
            if (this.random.nextInt(oneIn) == 0) {
                setMaladie(!level().isDay() && this.random.nextBoolean() ? M_FIEVRE : M_RHUME);
                if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
                    sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SNEEZE, getX(), getY() + 0.4, getZ(), 8, 0.2, 0.2, 0.2, 0.02);
                    sl.playSound(null, blockPosition(), SoundEvents.SLIME_HURT_SMALL, net.minecraft.sounds.SoundSource.NEUTRAL, 0.6f, 0.7f);
                }
            }
        }
        if (getMaladie() == M_RHUME && level() instanceof net.minecraft.server.level.ServerLevel sickLvl) {
            if (tickCount % 90 == 0) {
                sickLvl.sendParticles(net.minecraft.core.particles.ParticleTypes.SNEEZE, getX(), getY() + 0.35, getZ(), 3, 0.15, 0.1, 0.15, 0.02);
                if (this.random.nextInt(3) == 0)
                    sickLvl.playSound(null, blockPosition(), SoundEvents.PANDA_SNEEZE, net.minecraft.sounds.SoundSource.NEUTRAL, 0.35f, 1.6f);
            }
            if (tickCount % 100 == 0)
                addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 140, 1, false, false));
        }
        if (getMaladie() == M_FIEVRE && !level().isDay() && tickCount % 70 == 0 && level() instanceof net.minecraft.server.level.ServerLevel fevLvl)
            fevLvl.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, getX(), getY() + 0.45, getZ(), 2, 0.12, 0.12, 0.12, 0.01);

        if (lampBoost > 0) lampBoost--;
        if (tickCount % 20 == 0) {
            int ic = 0;
            if (isHungry()) ic |= IC_FAIM;
            if (inLove > 0 && breedCd <= 0 && !isSick() && !isBaby()) ic |= IC_AMOUR;
            if (!level().isDay() && isInVivarium() && !hasLueur() && getMaladie() != M_FIEVRE) ic |= IC_DODO;
            entityData.set(ICONES, ic);
        }
        if (isDodo() && tickCount % 220 == 0 && level() instanceof net.minecraft.server.level.ServerLevel zl)
            zl.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, getX(), getY() + 0.5, getZ(), 1, 0.05, 0.05, 0.05, 0.005);
        if (hasLueur() && !level().isDay() && tickCount % 30 == 0 && level() instanceof net.minecraft.server.level.ServerLevel gl2)
            gl2.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, getX(), getY() + 0.35, getZ(), 1, 0.12, 0.1, 0.12, 0.005);
        if (tickCount % 100 == 0) {
            var decos = level().getEntitiesOfClass(DecorationEntity.class, getBoundingBox().inflate(6));
            decos.sort(java.util.Comparator.comparingDouble(this::distanceToSqr));
            decoMaison = decoArbre = decoRocher = decoEau = decoTapis = decoChemin = decoToboggan = decoChampi = false;
            int active = Math.min(4, decos.size());
            for (int i = 0; i < active; i++) {
                switch (decos.get(i).getVariant()) {
                    case 0 -> decoMaison = true;
                    case 1 -> decoArbre = true;
                    case 2 -> decoRocher = true;
                    case 3, 5 -> decoEau = true;
                    case 4 -> decoTapis = true;
                    case 6 -> decoChemin = true;
                    case 7 -> { decoEau = true; decoChemin = true; }
                    case 8 -> decoToboggan = true;
                    case 9 -> decoChampi = true;
                }
            }
            int floor = floorType();
            int target = 25 + active * 12;
            if (decoChemin) target += 4;
            if (floor == VivariumBlock.SOL_FLEURI) target += 6;
            if (floor == VivariumBlock.SOL_SABLE && (getTemper() == 1 || getTemper() == 4)) target += 8;
            if (getTemper() == 0) target += 6;
            if (lampBoost > 0) target += 12;
            if (hasQueue() || hasVentre()) target += (decoEau || floor == VivariumBlock.SOL_BASSIN || waterNearby()) ? 15 : -5;
            if (hasLueur() && lampBoost > 0) target += 8;
            target = Math.min(100, target);
            if (isHungry()) target = Math.min(target, 30);
            if (inbred) target = Math.min(target, 60);
            if (isSick()) target = Math.min(target, 25);
            if (getMaladie() == M_FIEVRE && !level().isDay()) target = Math.min(target, 12);
            setHappiness(getHappiness() + Mth.clamp(target - getHappiness(), -3, 4));
            if (decoToboggan && getTemper() == 1) target += 6;
            if (decoChampi && !level().isDay()) target += 10;
            if (decoChampi && hasLueur()) target += 8;
            if (decoRocher && !isBaby() && this.random.nextInt(6) == 0) addXp(1);
            if (decoToboggan && getTemper() == 1 && !isBaby() && this.random.nextInt(5) == 0) addXp(1);
        }
        if (tickCount % 200 == 100 && (isSick() || isHungry()) && isInVivarium()
                && level().getNearestPlayer(this, 10) instanceof net.minecraft.server.level.ServerPlayer near) {
            long now = level().getGameTime();
            Long last = ALERTES.get(near.getUUID());
            if (last == null || now - last > 600) {
                ALERTES.put(near.getUUID(), now);
                near.displayClientMessage(net.minecraft.network.chat.Component.literal("§e⚠ Un Microp de l'enclos a besoin de toi : "
                        + (isSick() ? "§2☠ " + MALADIE_NOMS[getMaladie()] : "§6affamé") + " §7(sneak+clic sur l'enclos = bilan)"), true);
            }
        }

        if (level() instanceof net.minecraft.server.level.ServerLevel moodLvl) {
            if (getHappiness() >= 85 && tickCount % 200 == 0)
                moodLvl.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, getX(), getY() + 0.45, getZ(), 1, 0.1, 0.1, 0.1, 0.0);
            else if (isHungry() && tickCount % 160 == 0)
                moodLvl.sendParticles(net.minecraft.core.particles.ParticleTypes.ANGRY_VILLAGER, getX(), getY() + 0.45, getZ(), 1, 0.1, 0.1, 0.1, 0.0);
        }

        if (babyTicks > 0) {
            babyTicks--;
            if (babyTicks > 0 && tickCount % 4 == 0 && (decoTapis || floorType() == VivariumBlock.SOL_COPEAUX)) babyTicks--;
            if (babyTicks == 0 && level() instanceof net.minecraft.server.level.ServerLevel gl) {
                refreshDimensions();
                gl.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, getX(), getY() + 0.4, getZ(), 4, 0.2, 0.3, 0.2, 0.0);
                gl.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.SLIME_SQUISH_SMALL, net.minecraft.sounds.SoundSource.NEUTRAL, 0.5f, 1.0f);
            }
        }

        if (inLove > 0) inLove--;
        if (breedCd > 0) breedCd--;

        int interval = Math.max(800, 2400 - getHappiness() * 14);
        if (getTemper() == 2) interval = (int) (interval * 0.7);
        if (decoArbre) interval = (int) (interval * 0.9);
        if (hasRestriction() && !isHungry() && !isSick() && this.random.nextInt(interval) == 0) {
            net.minecraft.world.item.Item dye = switch (getColor()) {
                case 0 -> net.minecraft.world.item.Items.RED_DYE;
                case 1 -> net.minecraft.world.item.Items.GREEN_DYE;
                case 2 -> net.minecraft.world.item.Items.BLUE_DYE;
                case 3 -> net.minecraft.world.item.Items.YELLOW_DYE;
                default -> net.minecraft.world.item.Items.PURPLE_DYE;
            };
            spawnAtLocation(new net.minecraft.world.item.ItemStack(dye));
        }
    }

    private boolean decoMaison, decoArbre, decoRocher, decoEau, decoTapis, decoChemin, decoToboggan, decoChampi;
    private static final java.util.Map<java.util.UUID, Long> ALERTES = new java.util.HashMap<>();

    /** Sol thématique du bloc d'enclos sous le Microp (-1 si hors enclos). */
    private int floorType() {
        net.minecraft.world.level.block.state.BlockState st = level().getBlockState(blockPosition());
        if (st.getBlock() instanceof VivariumBlock) return st.getValue(VivariumBlock.SOL);
        st = level().getBlockState(blockPosition().below());
        if (st.getBlock() instanceof VivariumBlock) return st.getValue(VivariumBlock.SOL);
        return -1;
    }

    /** De l'eau à proximité (rayon 3, hauteur ±1) : la joie des Otaries. */
    private boolean waterNearby() {
        BlockPos c = blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-3, -1, -3), c.offset(3, 1, 3)))
            if (level().getFluidState(p).is(net.minecraft.tags.FluidTags.WATER)) return true;
        return false;
    }

    @Override public int getExperienceReward() { return 0; }
    /** Les sauvages se dépeuplent normalement ; ceux d'un vivarium (ou nommés) ne disparaissent JAMAIS. */
    @Override public boolean removeWhenFarAway(double d) { return !isInVivarium() && !hasRestriction() && !hasCustomName(); }
}
