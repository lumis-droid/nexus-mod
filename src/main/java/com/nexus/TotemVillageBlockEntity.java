package com.nexus;

import java.util.ArrayList;

import org.joml.Vector3f;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Logique du Totem du Village (sur le bloc bas) : zone protégée, nettoyage, bonus joueurs, anneau de particules. */
public class TotemVillageBlockEntity extends BlockEntity {
    private static final DustParticleOptions YELLOW = new DustParticleOptions(new Vector3f(1f, 0.85f, 0.15f), 1.4f);

    private int ticks;
    private float ringAngle;

    public TotemVillageBlockEntity(BlockPos p, BlockState s) { super(NexusMod.TOTEM_VILLAGE_BE.get(), p, s); }

    /** Vrai si la position est dans la zone du Totem actif (cylindre horizontal, toute hauteur). */
    public static boolean inVillage(ServerLevel sl, BlockPos p) {
        NexusSavedData d = NexusSavedData.get(sl);
        if (d.totemPos == Long.MIN_VALUE || d.totemLevel <= 0) return false;
        BlockPos c = BlockPos.of(d.totemPos);
        int r = Totem.radius(d.totemLevel);
        double dx = p.getX() - c.getX(), dz = p.getZ() - c.getZ();
        return dx * dx + dz * dz <= (double) r * r;
    }

    public static void serverTick(Level lvl, BlockPos pos, BlockState st, TotemVillageBlockEntity be) {
        if (!(lvl instanceof ServerLevel sl)) return;
        NexusSavedData d = NexusSavedData.get(sl);
        long me = pos.asLong();
        if (d.totemPos == Long.MIN_VALUE) {
            d.totemPos = me; d.totemLevel = Math.max(1, d.totemLevel); d.setDirty();
        }
        boolean active = d.totemPos == me;
        be.ticks++;

        if (!active) {
            if (be.ticks % 40 == 0)
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.4, pos.getZ() + 0.5, 4, 0.2, 0.3, 0.2, 0.0);
            return;
        }

        int level = d.totemLevel;
        int r = Totem.radius(level);

        if (be.ticks % 3 == 0) be.showDome(sl, pos, r);

        if (be.ticks % 20 == 0) {
            if (level >= 2) purify(sl, d, pos, r, level >= 8 ? 14 : 6);
            buffPlayers(sl, pos, r, level, be.ticks);
        }
    }

    /** Retire un peu de corruption dans la zone (sources + blocs corrompus restaurés), limité pour éviter le lag. */
    private static void purify(ServerLevel sl, NexusSavedData d, BlockPos center, int r, int budgetMax) {
        int budget = budgetMax;
        for (long key : new ArrayList<>(d.corruptionSources)) {
            if (budget <= 0) break;
            BlockPos p = BlockPos.of(key);
            if (horizIn(p, center, r)) {
                if (sl.getBlockState(p).is(NexusMod.CORRUPTION.get())) sl.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                d.corruptionSources.remove(key); d.setDirty(); budget--;
            }
        }
        for (var e : new ArrayList<>(d.corrupted.entrySet())) {
            if (budget <= 0) break;
            BlockPos p = BlockPos.of(e.getKey());
            if (horizIn(p, center, r)) {
                sl.setBlock(p, PurificateurItem.originalState(e.getValue()), 3);
                d.corrupted.remove(e.getKey()); d.setDirty(); budget--;
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.02);
            }
        }
    }

    private static boolean horizIn(BlockPos p, BlockPos c, int r) {
        double dx = p.getX() - c.getX(), dz = p.getZ() - c.getZ();
        return dx * dx + dz * dz <= (double) r * r;
    }

    /** Bonus aux joueurs dans la zone : Régénération (niv 4+) et purification lente des cœurs (niv 5). */
    private static void buffPlayers(ServerLevel sl, BlockPos center, int r, int level, int ticks) {
        if (level < 4) return;
        for (ServerPlayer pl : sl.players()) {
            if (!pl.isAlive() || pl.isSpectator()) continue;
            if (!horizIn(pl.blockPosition(), center, r)) continue;
            pl.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false, true));
            if (level >= 7) pl.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, false, true));
            if (level >= 8) pl.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, false, false, true));
            if (level >= 5 && ticks % 600 == 0) {
                int c = CorruptionData.get(pl);
                if (c > 0) {
                    CorruptionData.set(pl, c - 1);
                    CorruptionData.applyMaxHealth(pl);
                    NexusNetwork.syncCorruptionToPlayer(pl);
                    pl.displayClientMessage(net.minecraft.network.chat.Component.literal("§e✦ Le Village purifie un de tes cœurs."), true);
                }
            }
        }
    }

    /** Dôme + anneau de particules jaunes : faible en continu, intense (dôme complet) quand on regarde le totem. */
    private void showDome(ServerLevel sl, BlockPos pos, int r) {
        Vec3 totem = new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        double baseY = pos.getY() + 0.4;
        double domeH = Math.min(r, 40);
        for (ServerPlayer pl : sl.players()) {
            double dx = pl.getX() - totem.x, dz = pl.getZ() - totem.z;
            if (dx * dx + dz * dz > (double) (r + 48) * (r + 48)) continue;
            boolean looking = isLookingAt(pl, totem);

            int ground = looking ? 28 : 8;
            for (int i = 0; i < ground; i++) {
                double a = ringAngle + i * (Math.PI * 2 / ground);
                sl.sendParticles(pl, YELLOW, true, totem.x + Math.cos(a) * r, baseY, totem.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }

            int arcs = looking ? 4 : 1;
            for (int k = 0; k < arcs; k++) {
                double az = ringAngle * 0.6 + k * (Math.PI * 2 / arcs);
                for (int j = 1; j <= 8; j++) {
                    double el = (Math.PI / 2) * j / 8.0;
                    double rr = Math.cos(el) * r;
                    double yy = baseY + Math.sin(el) * domeH;
                    sl.sendParticles(pl, YELLOW, true, totem.x + Math.cos(az) * rr, yy, totem.z + Math.sin(az) * rr, 1, 0, 0, 0, 0);
                }
            }

            for (int j = 0; j < 6; j++)
                sl.sendParticles(pl, YELLOW, true, totem.x, totem.y + j * 3.0, totem.z, 1, 0.03, 0.1, 0.03, 0.0);
        }
        ringAngle += 0.22f;
    }

    private static boolean isLookingAt(ServerPlayer pl, Vec3 target) {
        Vec3 look = pl.getViewVector(1f).normalize();
        Vec3 to = target.subtract(pl.getEyePosition(1f)).normalize();
        return look.dot(to) > 0.92;
    }
}
