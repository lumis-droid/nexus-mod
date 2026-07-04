package com.nexus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** L'Écho de Kaelen — colosse de corruption (modèle custom animé, ~3,5 blocs).
 *  Boss bar violette (ciel assombri), intro : il ÉMERGE du sol en grandissant (3 s, intangible).
 *  Kit : mêlée lourde, Ondes déferlantes qui courent au sol, Blink, Hurlement statique,
 *  zones de corruption qui détonent, 2 vagues d'invocations (66/33 %), enrage final (ondes en éventail).
 *  Il construit son ARÈNE (piliers d'obsidienne pleureuse + verre violet) et la range à sa mort.
 *  Ne drop rien lui-même : NexusQuete distribue récompenses et podium. */
public class KaelenBoss extends Monster {
    /** Dégâts infligés par joueur (nom → total), lus par NexusQuete pour le podium. */
    public static final Map<String, Float> DEGATS = new HashMap<>();

    private static final float CAP_COUP = 15f;
    private static final DustParticleOptions POUSSIERE = new DustParticleOptions(new Vector3f(0.55f, 0.2f, 0.9f), 1.3f);
    private static final EntityDataAccessor<Integer> DATA_INTRO = SynchedEntityData.defineId(KaelenBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ENRAGE = SynchedEntityData.defineId(KaelenBoss.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.literal("L'Écho de Kaelen").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    private int cdBlink = 120, cdHurlement = 260, cdZones = 200, cdOnde = 120;
    private boolean vague66 = false, vague33 = false;
    private final List<double[]> zones = new ArrayList<>();
    private final List<double[]> ondes = new ArrayList<>();
    private BlockPos areneCentre = null;
    private int areneBuild = -1;
    private int porteAngleDeg = 0;
    private boolean porteFermee = false;
    private int fermetureDans = -1;
    static final int ARENE_R = 24, ARENE_MUR = 22, ARENE_PILIERS = 12, ARENE_PILIER_H = 60;
    public static final int DEMOL_TOP = ARENE_PILIER_H + 1;

    public KaelenBoss(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        bossEvent.setDarkenScreen(true);
        DEGATS.clear();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400.0)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.8);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_INTRO, 60);
        entityData.define(DATA_ENRAGE, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }


    public boolean isEnrage() { return entityData.get(DATA_ENRAGE); }

    /** 0 → 1 pendant l'apparition (le renderer le fait grandir du sol). */
    public float introProgress(float partialTick) {
        int i = entityData.get(DATA_INTRO);
        return i <= 0 ? 1f : Mth.clamp((60 - i + partialTick) / 60f, 0f, 1f);
    }


    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public int getExperienceReward() { return 0; }
    @Override public boolean fireImmune() { return true; }
    @Override public boolean canAttack(LivingEntity cible) { return cible instanceof Player && super.canAttack(cible); }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WARDEN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WARDEN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WARDEN_DEATH; }
    @Override public float getVoicePitch() { return 0.7f; }
    @Override protected float getSoundVolume() { return 1.6f; }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (entityData.get(DATA_INTRO) > 0) return false;
        if (src.is(DamageTypeTags.IS_FALL) || src.is(DamageTypeTags.IS_DROWNING)
                || src.getMsgId().equals("inWall")) return false;
        float reel = Math.min(amount, CAP_COUP);
        boolean ok = super.hurt(src, reel);
        if (ok && src.getEntity() instanceof ServerPlayer p)
            DEGATS.merge(p.getScoreboardName(), reel, Float::sum);
        return ok;
    }

    @Override
    public boolean doHurtTarget(Entity cible) {
        boolean ok = super.doHurtTarget(cible);
        if (ok && level() instanceof ServerLevel sl) {
            sl.playSound(null, blockPosition(), SoundEvents.RAVAGER_ATTACK, SoundSource.HOSTILE, 1.4f, 0.7f);
            sl.sendParticles(ParticleTypes.CRIT, cible.getX(), cible.getY() + 1, cible.getZ(), 12, 0.4, 0.4, 0.4, 0.2);
        }
        return ok;
    }

    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); bossEvent.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); bossEvent.removePlayer(p); }


    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl)) return;

        if (areneCentre != null && areneBuild >= 0 && areneBuild <= ARENE_PILIER_H + 1 && tickCount % 2 == 0)
            monteArene(sl);

        int intro = entityData.get(DATA_INTRO);
        if (intro > 0) {
            entityData.set(DATA_INTRO, intro - 1);
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            bossEvent.setProgress((60 - intro) / 60f);
            double r = 4.0 * intro / 60.0 + 0.5;
            for (int i = 0; i < 6; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                sl.sendParticles(ParticleTypes.SCULK_SOUL, getX() + Math.cos(a) * r, getY() + random.nextDouble() * 3.0, getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0.02);
            }
            if (intro - 1 <= 0) {
                setNoAi(false);
                sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.6f, 0.6f);
                sl.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getY() + 2, getZ(), 1, 0, 0, 0, 0);
            }
            return;
        }

        bossEvent.setProgress(getHealth() / getMaxHealth());
        long now = sl.getGameTime();
        float pct = getHealth() / getMaxHealth();
        boolean enrage = entityData.get(DATA_ENRAGE);

        if (tickCount % 5 == 0) {
            sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.6, getZ(), 5, 0.5, 1.0, 0.5, 0.08);
            if (enrage) sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.6, getZ(), 3, 0.4, 0.6, 0.4, 0.01);
        }
        if (areneCentre != null && tickCount % 3 == 0) {
            double yy = areneCentre.getY() + (tickCount * 2 % 64);
            sl.sendParticles(ParticleTypes.SCULK_SOUL, areneCentre.getX() + 0.5, yy, areneCentre.getZ() + 0.5, 2, 0.3, 0.4, 0.3, 0.0);
            sl.sendParticles(POUSSIERE, areneCentre.getX() + 0.5, yy, areneCentre.getZ() + 0.5, 1, 0.2, 0.3, 0.2, 0.0);
        }

        if (pct < 0.66f && !vague66) { vague66 = true; invoque(sl, false); }
        if (pct < 0.33f && !vague33) {
            vague33 = true;
            entityData.set(DATA_ENRAGE, true);
            invoque(sl, true);
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.36);
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(13);
            NexusQuete.titreTous(sl.getServer(), "§4§lPHASE FINALE", "§5L'Écho hurle.");
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1.6f, 0.9f);
        }

        if (--cdOnde <= 0 && getTarget() instanceof Player cible && distanceToSqr(cible) > 5 * 5) {
            cdOnde = enrage ? 90 : 140;
            Vec3 dir = new Vec3(cible.getX() - getX(), 0, cible.getZ() - getZ()).normalize();
            if (enrage) {
                for (int i = -1; i <= 1; i++) {
                    double a = Math.atan2(dir.z, dir.x) + i * 0.45;
                    ondes.add(new double[] { getX(), getZ(), Math.cos(a), Math.sin(a), 26 });
                }
            } else {
                ondes.add(new double[] { getX(), getZ(), dir.x, dir.z, 26 });
            }
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 1.5f, 1.1f);
        }
        for (var it = ondes.iterator(); it.hasNext();) {
            double[] o = it.next();
            o[0] += o[2] * 0.85; o[1] += o[3] * 0.85; o[4]--;
            int oy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) o[0], (int) o[1]);
            sl.sendParticles(POUSSIERE, o[0], oy + 0.3, o[1], 4, 0.35, 0.15, 0.35, 0);
            sl.sendParticles(ParticleTypes.SCULK_CHARGE_POP, o[0], oy + 0.2, o[1], 2, 0.2, 0.1, 0.2, 0.02);
            for (ServerPlayer p : sl.getPlayers(p -> !p.isCreative() && !p.isSpectator()
                    && Math.abs(p.getY() - oy) < 3 && p.distanceToSqr(o[0], p.getY(), o[1]) < 1.7 * 1.7)) {
                p.hurt(damageSources().magic(), 7f);
                p.setDeltaMovement(o[2] * 0.8, 0.75, o[3] * 0.8);
                p.hurtMarked = true;
            }
            if (o[4] <= 0) it.remove();
        }

        if (--cdBlink <= 0 && getTarget() instanceof Player cible && distanceToSqr(cible) > 100) {
            cdBlink = enrage ? 120 : 180;
            Vec3 avant = position();
            for (int essai = 0; essai < 5; essai++) {
                double a = random.nextDouble() * Math.PI * 2;
                if (randomTeleport(cible.getX() + Math.cos(a) * 3.0, cible.getY(), cible.getZ() + Math.sin(a) * 3.0, false)) {
                    sl.sendParticles(ParticleTypes.PORTAL, avant.x, avant.y + 1.5, avant.z, 50, 0.4, 1.2, 0.4, 0.4);
                    sl.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.5, getZ(), 50, 0.4, 1.2, 0.4, 0.4);
                    sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.6f, 0.5f);
                    break;
                }
            }
        }

        if (--cdHurlement <= 0) {
            List<ServerPlayer> proches = sl.getPlayers(p -> p.distanceToSqr(this) < 9 * 9 && !p.isCreative() && !p.isSpectator());
            if (!proches.isEmpty()) {
                cdHurlement = enrage ? 170 : 260;
                sl.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getY() + 2, getZ(), 1, 0, 0, 0, 0);
                sl.playSound(null, blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 2f, 0.6f);
                for (ServerPlayer p : proches) {
                    p.hurt(damageSources().magic(), enrage ? 6f : 4f);
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                    Vec3 pousse = p.position().subtract(position()).normalize();
                    p.setDeltaMovement(pousse.x * 1.3, 0.6, pousse.z * 1.3);
                    p.hurtMarked = true;
                }
            }
        }

        if (--cdZones <= 0 && pct < 0.85f) {
            cdZones = enrage ? 150 : 230;
            for (ServerPlayer p : sl.getPlayers(p -> p.distanceToSqr(this) < 24 * 24 && !p.isCreative() && !p.isSpectator()))
                zones.add(new double[] { p.getX(), p.getY(), p.getZ(), now + 30 });
            if (!zones.isEmpty())
                sl.playSound(null, blockPosition(), SoundEvents.SCULK_CLICKING, SoundSource.HOSTILE, 2f, 0.5f);
        }
        for (var it = zones.iterator(); it.hasNext();) {
            double[] z = it.next();
            if (now < (long) z[3]) {
                for (int i = 0; i < 10; i++) {
                    double a = Math.PI * 2 * i / 10;
                    sl.sendParticles(POUSSIERE, z[0] + Math.cos(a) * 1.6, z[1] + 0.1, z[2] + Math.sin(a) * 1.6, 1, 0, 0, 0, 0);
                }
            } else {
                it.remove();
                sl.sendParticles(ParticleTypes.EXPLOSION, z[0], z[1] + 0.5, z[2], 2, 0.3, 0.3, 0.3, 0);
                sl.sendParticles(ParticleTypes.SCULK_SOUL, z[0], z[1] + 0.5, z[2], 15, 0.6, 0.6, 0.6, 0.08);
                sl.playSound(null, BlockPos.containing(z[0], z[1], z[2]), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2f, 1.3f);
                for (ServerPlayer p : sl.getPlayers(p -> p.distanceToSqr(z[0], z[1], z[2]) < 3 * 3 && !p.isCreative() && !p.isSpectator())) {
                    p.hurt(damageSources().magic(), 6f);
                    p.setDeltaMovement(p.getDeltaMovement().x, 0.7, p.getDeltaMovement().z);
                    p.hurtMarked = true;
                }
            }
        }

        if (!porteFermee && fermetureDans > 0 && --fermetureDans == 0 && areneCentre != null)
            fermePorte(sl);

        if (areneCentre != null && tickCount % 30 == 0) {
            int cx = areneCentre.getX(), cz = areneCentre.getZ(), baseY = areneCentre.getY();
            for (int k = tickCount / 30 % 2; k < ARENE_PILIERS; k += 2) {
                int[] xz = pilier(cx, cz, k);
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, xz[0] + 0.5, baseY + ARENE_PILIER_H + 1.6, xz[1] + 0.5, 2, 0.15, 0.25, 0.15, 0.01);
            }
            for (int i = 0; i < 4; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * (ARENE_R - 4);
                sl.sendParticles(ParticleTypes.SCULK_SOUL, cx + Math.cos(a) * r, baseY + 12 + random.nextDouble() * 8, cz + Math.sin(a) * r, 1, 0, 0, 0, 0.01);
            }
        }
        if (tickCount % 240 == 0)
            sl.playSound(null, blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2.2f, 0.55f);

        if (tickCount % 40 == 0 && getHealth() < getMaxHealth()
                && sl.getPlayers(p -> p.distanceToSqr(this) < 32 * 32 && !p.isSpectator()).isEmpty())
            heal(1f);
    }

    private void invoque(ServerLevel sl, boolean squelettes) {
        sl.playSound(null, blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1.2f, 1.2f);
        for (int i = 0; i < 3; i++) {
            Mob m = squelettes ? NexusMod.GLITCH_SKELETON.get().create(sl) : NexusMod.GLITCH.get().create(sl);
            if (m == null) continue;
            double a = random.nextDouble() * Math.PI * 2;
            m.moveTo(getX() + Math.cos(a) * 3, getY(), getZ() + Math.sin(a) * 3, random.nextFloat() * 360f, 0);
            sl.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
            sl.addFreshEntity(m);
        }
        sl.playSound(null, blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.5f, 0.8f);
    }


    /** Arme la construction (montée couche par couche dans aiStep). La porte s'ouvre face au joueur le plus proche. */
    public void construireArene(ServerLevel sl) {
        areneCentre = blockPosition();
        areneBuild = 0;
        Player proche = sl.getNearestPlayer(this, 24);
        porteAngleDeg = proche != null
                ? (int) Math.toDegrees(Math.atan2(proche.getZ() - getZ(), proche.getX() - getX())) : 0;
        sl.playSound(null, areneCentre, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1.4f, 0.5f);
        sl.playSound(null, areneCentre, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1f, 0.7f);
    }

    public BlockPos getAreneCentre() { return areneCentre; }

    /** Anneau CONTIGU (sans trou) : échantillonnage dense dédupliqué en cellules entières. */
    static java.util.List<int[]> anneau(int cx, int cz) {
        java.util.LinkedHashSet<Long> vus = new java.util.LinkedHashSet<>();
        java.util.List<int[]> out = new java.util.ArrayList<>();
        int n = ARENE_R * 24;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            int x = cx + (int) Math.round(Math.cos(a) * ARENE_R);
            int z = cz + (int) Math.round(Math.sin(a) * ARENE_R);
            if (vus.add((((long) x) << 32) ^ (z & 0xffffffffL))) out.add(new int[] { x, z });
        }
        return out;
    }

    static int[] pilier(int cx, int cz, int k) {
        double a = Math.PI * 2 * k / ARENE_PILIERS;
        return new int[] { cx + (int) Math.round(Math.cos(a) * ARENE_R), cz + (int) Math.round(Math.sin(a) * ARENE_R) };
    }

    /** Cette colonne fait-elle partie de l'embrasure de la porte ? (~3 blocs de large) */
    private boolean estPorte(int x, int z, int cx, int cz) {
        double a = Math.toDegrees(Math.atan2(z - cz, x - cx));
        double delta = ((a - porteAngleDeg) % 360 + 540) % 360 - 180;
        return Math.abs(delta) < 4.0;
    }

    /** Monte UNE couche : fondations jusqu'au sol local (hermétique), mur, porte ouverte, colonnes. */
    private void monteArene(ServerLevel sl) {
        int cx = areneCentre.getX(), cz = areneCentre.getZ(), baseY = areneCentre.getY();
        int plafond = sl.getMaxBuildHeight() - 1;
        int lvl = areneBuild;
        int y = baseY - 1 + lvl;
        if (lvl > ARENE_PILIER_H + 1 || y > plafond) {
            areneBuild = ARENE_PILIER_H + 2;
            fermetureDans = 200;
            NexusNetwork.syncDimension(sl);
            return;
        }

        if (lvl <= ARENE_MUR) {
            for (int[] xz : anneau(cx, cz)) {
                boolean porte = lvl <= 3 && estPorte(xz[0], xz[1], cx, cz);
                if (lvl == 0)
                    for (int fy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING, xz[0], xz[1]) - 1; fy < baseY - 1; fy++)
                        if (!porte) pose(sl, xz[0], fy, xz[1], Blocks.PURPLE_STAINED_GLASS.defaultBlockState());
                if (!porte) pose(sl, xz[0], y, xz[1], Blocks.PURPLE_STAINED_GLASS.defaultBlockState());
            }
        }

        for (int k = 0; k < ARENE_PILIERS; k++) {
            int[] xz = pilier(cx, cz, k);
            if (lvl <= ARENE_PILIER_H) pose(sl, xz[0], y, xz[1], Blocks.CRYING_OBSIDIAN.defaultBlockState());
            else pose(sl, xz[0], y, xz[1], Blocks.AMETHYST_BLOCK.defaultBlockState());
        }

        if (lvl % 4 == 0)
            sl.playSound(null, new BlockPos(cx, y, cz), SoundEvents.NETHER_BRICKS_PLACE, SoundSource.HOSTILE, 2f, 0.5f);
        for (int k = 0; k < ARENE_PILIERS; k += 3) {
            int[] xz = pilier(cx, cz, k);
            sl.sendParticles(POUSSIERE, xz[0] + 0.5, y + 0.5, xz[1] + 0.5, 3, 0.2, 0.2, 0.2, 0.01);
        }
        NexusSavedData.get(sl).setDirty();
        areneBuild++;
    }

    /** Scelle l'embrasure : plus personne n'entre, plus personne ne sort. */
    private void fermePorte(ServerLevel sl) {
        porteFermee = true;
        int cx = areneCentre.getX(), cz = areneCentre.getZ(), baseY = areneCentre.getY();
        for (int[] xz : anneau(cx, cz)) {
            if (!estPorte(xz[0], xz[1], cx, cz)) continue;
            for (ServerPlayer p : sl.getPlayers(p -> Math.abs(p.getX() - xz[0] - 0.5) < 1.5
                    && Math.abs(p.getZ() - xz[1] - 0.5) < 1.5 && Math.abs(p.getY() - baseY) < 4)) {
                net.minecraft.world.phys.Vec3 dedans = new net.minecraft.world.phys.Vec3(cx - p.getX(), 0, cz - p.getZ()).normalize();
                p.teleportTo(p.getX() + dedans.x * 2, p.getY(), p.getZ() + dedans.z * 2);
            }
            for (int lvl = 0; lvl <= 3; lvl++)
                pose(sl, xz[0], baseY - 1 + lvl, xz[1], Blocks.PURPLE_STAINED_GLASS.defaultBlockState());
        }
        NexusSavedData.get(sl).setDirty();
        NexusNetwork.syncDimension(sl);
        sl.playSound(null, areneCentre, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.5f, 0.5f);
        sl.playSound(null, areneCentre, SoundEvents.IRON_DOOR_CLOSE, SoundSource.HOSTILE, 1.5f, 0.4f);
        NexusElection.broadcast(sl.getServer(),
                Component.literal("§5§lL'arène se scelle. §dPlus personne n'entre. Plus personne ne sort."));
    }

    /** Pose un bloc d'arène (traverse plantes ET feuillages) et le rend INCASSABLE (système renforcé). */
    private static void pose(ServerLevel sl, int x, int y, int z, net.minecraft.world.level.block.state.BlockState st) {
        BlockPos p = new BlockPos(x, y, z);
        var actuel = sl.getBlockState(p);
        if (actuel.canBeReplaced() || actuel.is(net.minecraft.tags.BlockTags.LEAVES)) {
            sl.setBlock(p, st, 2);
            NexusSavedData.get(sl).reinforced.add(p.asLong());
        }
    }

    /** Retire l'arène instantanément (reset admin). La victoire passe par la démolition progressive. */
    private void restaureArene(ServerLevel sl) {
        if (areneCentre == null) return;
        for (int lvl = DEMOL_TOP; lvl >= -1; lvl--) effaceCouche(sl, areneCentre, lvl);
        NexusNetwork.syncDimension(sl);
        areneCentre = null;
        areneBuild = -1;
    }

    /** Efface UNE couche de l'arène (nos blocs signature uniquement) + libère le renforcement.
     *  lvl -1 = fondations (contrebas). Utilisé par le reset ET la démolition progressive de fin. */
    public static void effaceCouche(ServerLevel sl, BlockPos centre, int lvl) {
        int cx = centre.getX(), cz = centre.getZ(), baseY = centre.getY();
        int plafond = sl.getMaxBuildHeight() - 1;
        if (lvl >= 0) {
            int y = baseY - 1 + lvl;
            if (y > plafond) return;
            if (lvl <= ARENE_MUR) for (int[] xz : anneau(cx, cz)) efface(sl, xz[0], y, xz[1]);
            for (int k = 0; k < ARENE_PILIERS; k++) { int[] xz = pilier(cx, cz, k); efface(sl, xz[0], y, xz[1]); }
        } else {
            for (int[] xz : anneau(cx, cz))
                for (int y = baseY - 2; y >= baseY - 14; y--) efface(sl, xz[0], y, xz[1]);
        }
        NexusSavedData.get(sl).setDirty();
    }

    private static void efface(ServerLevel sl, int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        var st = sl.getBlockState(p);
        if (st.is(Blocks.PURPLE_STAINED_GLASS) || st.is(Blocks.CRYING_OBSIDIAN) || st.is(Blocks.AMETHYST_BLOCK)) {
            sl.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            NexusSavedData.get(sl).reinforced.remove(p.asLong());
        }
    }


    @Override
    public void die(DamageSource src) {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 1.5, getZ(), 120, 1.0, 1.8, 1.0, 0.2);
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY() + 1.5, getZ(), 80, 0.8, 1.4, 0.8, 0.3);
            for (int r = 4; r <= 12; r += 4)
                for (int i = 0; i < r * 6; i++) {
                    double a = Math.PI * 2 * i / (r * 6);
                    sl.sendParticles(ParticleTypes.EXPLOSION, getX() + Math.cos(a) * r, getY() + 0.5, getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
            sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2f, 0.5f);
        }
        super.die(src);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            if (reason == RemovalReason.DISCARDED) restaureArene(sl);
            bossEvent.removeAllPlayers();
        }
        super.remove(reason);
    }


    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("intro", entityData.get(DATA_INTRO));
        tag.putBoolean("vague66", vague66);
        tag.putBoolean("vague33", vague33);
        tag.putBoolean("enrage", entityData.get(DATA_ENRAGE));
        if (areneCentre != null) tag.putLong("areneCentre", areneCentre.asLong());
        tag.putInt("areneBuild", areneBuild);
        tag.putInt("porteAngle", porteAngleDeg);
        tag.putBoolean("porteFermee", porteFermee);
        tag.putInt("fermetureDans", fermetureDans);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_INTRO, tag.getInt("intro"));
        vague66 = tag.getBoolean("vague66");
        vague33 = tag.getBoolean("vague33");
        entityData.set(DATA_ENRAGE, tag.getBoolean("enrage"));
        if (tag.getBoolean("enrage")) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.36);
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(13);
        }
        areneCentre = tag.contains("areneCentre") ? BlockPos.of(tag.getLong("areneCentre")) : null;
        areneBuild = tag.contains("areneBuild") ? tag.getInt("areneBuild") : -1;
        porteAngleDeg = tag.getInt("porteAngle");
        porteFermee = tag.getBoolean("porteFermee");
        fermetureDans = tag.contains("fermetureDans") ? tag.getInt("fermetureDans") : -1;
        if (hasCustomName()) bossEvent.setName(getCustomName());
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        if (name != null) bossEvent.setName(name);
    }
}
