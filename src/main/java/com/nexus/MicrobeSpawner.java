package com.nexus;

import java.util.Comparator;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** SEULE source de Microps sauvages (plus aucun spawn de génération de monde) :
 *  population totalement bornée — impossible d'envahir la map.
 *  Toutes les ~60 s, autour de chaque joueur (rayon 64) :
 *   - plus de 7 sauvages -> les plus lointains se dissipent (poof) ;
 *   - moins de 3 sauvages -> un petit groupe (1-2) apparaît à 24-48 blocs.
 *  Les contextes naturels s'appliquent : Otarie le jour, Luciole la nuit, Caillou sous la pluie. */
public final class MicrobeSpawner {
    private static final int SPAWN_SI_MOINS_DE = 3;
    private static final int DISSIPE_AU_DELA_DE = 6;

    private MicrobeSpawner() {}

    public static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            ServerLevel sl = p.serverLevel();
            if (!sl.dimension().equals(Level.OVERWORLD)) continue;
            List<Microbe> sauvages = sl.getEntitiesOfClass(Microbe.class, p.getBoundingBox().inflate(64),
                    m -> !m.isInVivarium() && !m.hasRestriction() && !m.hasCustomName() && !m.isGrabbed());

            if (sauvages.size() > DISSIPE_AU_DELA_DE) {
                sauvages.sort(Comparator.comparingDouble((Microbe m) -> p.distanceToSqr(m)).reversed());
                int retirer = sauvages.size() - DISSIPE_AU_DELA_DE;
                for (int i = 0; i < retirer; i++) {
                    Microbe m = sauvages.get(i);
                    sl.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, m.getX(), m.getY() + 0.3, m.getZ(), 4, 0.15, 0.15, 0.15, 0.01);
                    m.discard();
                }
                continue;
            }
            if (sauvages.size() >= SPAWN_SI_MOINS_DE) continue;

            RandomSource r = sl.random;
            for (int essai = 0; essai < 12; essai++) {
                double ang = r.nextDouble() * Math.PI * 2;
                double dist = 24 + r.nextDouble() * 24;
                BlockPos colonne = BlockPos.containing(p.getX() + Math.cos(ang) * dist, 0, p.getZ() + Math.sin(ang) * dist);
                if (!sl.isLoaded(colonne.atY(sl.getSeaLevel()))) continue;
                BlockPos pos = sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, colonne);
                if (!sl.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON)) continue;
                if (!sl.getBlockState(pos).getCollisionShape(sl, pos).isEmpty()) continue;

                int groupe = 1 + r.nextInt(2);
                for (int i = 0; i < groupe; i++) {
                    Microbe m = NexusMod.MICROBE.get().create(sl);
                    if (m == null) continue;
                    m.moveTo(pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 2.5, pos.getY(),
                             pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 2.5, r.nextFloat() * 360f, 0);
                    m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null, null);
                    sl.addFreshEntity(m);
                }
                break;
            }
        }
    }
}
