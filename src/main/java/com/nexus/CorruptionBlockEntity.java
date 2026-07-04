package com.nexus;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Corruption : se propage et fait "glitcher" les blocs (1 bloc/minute, chaque bloc change chaque seconde),
 * pendant 15 min, puis se fige. Mémorise le bloc d'origine (pour restauration). Émet un son glitch et
 * inflige Nausée/Cécité/Faiblesse aux entités dans la zone. Épargne tout bloc avec inventaire.
 */
public class CorruptionBlockEntity extends BlockEntity {
    private static final int SEC = 20;
    private static final int SPREAD_PERIOD = 700;
    private static final int PERIOD_MED = 400;
    private static final int PERIOD_FAST = 200;
    private static final int MAX = 200;
    private static final int RANGE = 16;

    static final net.minecraft.world.level.block.Block[] POOL = {
            Blocks.STONE, Blocks.COBBLESTONE, Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.OAK_PLANKS, Blocks.OAK_LOG,
            Blocks.GLASS, Blocks.SANDSTONE, Blocks.ANDESITE, Blocks.NETHERRACK, Blocks.WHITE_WOOL, Blocks.RED_WOOL,
            Blocks.BLUE_WOOL, Blocks.LIME_WOOL, Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK, Blocks.DIAMOND_BLOCK,
            Blocks.EMERALD_BLOCK, Blocks.REDSTONE_BLOCK, Blocks.LAPIS_BLOCK, Blocks.SLIME_BLOCK, Blocks.GLOWSTONE,
            Blocks.PUMPKIN, Blocks.HAY_BLOCK, Blocks.BRICKS, Blocks.QUARTZ_BLOCK, Blocks.BOOKSHELF, Blocks.MELON,
            Blocks.MOSS_BLOCK, Blocks.PRISMARINE, Blocks.PURPUR_BLOCK, Blocks.TERRACOTTA, Blocks.WHITE_CONCRETE,
            Blocks.BLACK_CONCRETE, Blocks.MAGMA_BLOCK, Blocks.SNOW_BLOCK, Blocks.CLAY, Blocks.SPONGE
    };

    private int age = 0;
    private int spreadCd = SEC;
    private boolean seeded = false;

    /** Cadence courante selon la taille de la corruption (accélération progressive). */
    private int currentPeriod() {
        int n = corrupted.size();
        if (n >= 75) return PERIOD_FAST;
        if (n >= 25) return PERIOD_MED;
        return SPREAD_PERIOD;
    }
    private final List<BlockPos> corrupted = new ArrayList<>();
    private final List<BlockPos> frontier = new ArrayList<>();
    private final Set<Long> visited = new HashSet<>();

    public CorruptionBlockEntity(BlockPos p, BlockState s) { super(NexusMod.CORRUPTION_BE.get(), p, s); }

    public static void serverTick(Level lvl, BlockPos pos, BlockState st, CorruptionBlockEntity be) {
        if (!(lvl instanceof ServerLevel sl)) return;
        NexusSavedData data = NexusSavedData.get(sl);
        if (!be.seeded) {
            be.visited.add(pos.asLong());
            be.addNeighbors(sl, pos, pos);
            data.corruptionSources.add(pos.asLong()); data.setDirty();
            be.seeded = true;
        }
        be.age++;

        if (--be.spreadCd <= 0 && be.corrupted.size() < MAX) {
            be.spreadCd = be.currentPeriod();
            List<BlockPos> deferred = new ArrayList<>();
            int tries = 0;
            while (!be.frontier.isEmpty() && tries++ < 40) {
                BlockPos t = be.frontier.remove(sl.random.nextInt(be.frontier.size()));
                if (protectedByStabilizer(sl, t) || TotemVillageBlockEntity.inVillage(sl, t)) { deferred.add(t); continue; }
                if (be.corruptible(sl, pos, t)) {
                    String origin = ForgeRegistries.BLOCKS.getKey(sl.getBlockState(t).getBlock()).toString();
                    data.corrupted.put(t.asLong(), origin); data.setDirty();
                    be.corrupted.add(t); be.addNeighbors(sl, pos, t);
                    break;
                }
            }
            be.frontier.addAll(deferred);
            be.setChanged();
        }

        be.corrupted.removeIf(p -> !data.corrupted.containsKey(p.asLong()));

        if (be.age % 600 == 0 && !be.corrupted.isEmpty() && sl.random.nextBoolean()
                && !(TotemVillageBlockEntity.inVillage(sl, pos) && NexusSavedData.get(sl).totemLevel >= 3)) {
            AABB box = new AABB(pos).inflate(RANGE);
            int nb = sl.getEntitiesOfClass(GlitchMob.class, box).size() + sl.getEntitiesOfClass(GlitchSkeleton.class, box).size();
            if (nb < 2) {
                BlockPos b = be.corrupted.get(sl.random.nextInt(be.corrupted.size())).above();
                if (sl.getBlockState(b).isAir() && sl.getBlockState(b.above()).isAir()) {
                    net.minecraft.world.entity.Mob m = sl.random.nextBoolean()
                            ? NexusMod.GLITCH.get().create(sl) : NexusMod.GLITCH_SKELETON.get().create(sl);
                    if (m != null) {
                        m.moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, sl.random.nextFloat() * 360f, 0);
                        m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(b), net.minecraft.world.entity.MobSpawnType.SPAWNER, null, null);
                        sl.addFreshEntity(m);
                    }
                }
            }
        }
    }

    /**
     * Tick GLOBAL (chaque seconde, depuis NexusEvents) : fait buguer TOUS les blocs corrompus du monde,
     * même si le noyau d'origine a été cassé — la corruption persiste jusqu'au Purificateur. Applique aussi
     * l'effet Corruption aux joueurs à 3 blocs ou moins (déclenche les cœurs corrompus + le bug d'écran).
     */
    public static void globalTick(net.minecraft.server.MinecraftServer server) {
        for (ServerLevel sl : server.getAllLevels()) {
            NexusSavedData data = NexusSavedData.get(sl);
            if (data.corrupted.isEmpty()) continue;
            List<BlockPos> active = new ArrayList<>();
            List<Long> stale = new ArrayList<>();
            for (long key : data.corrupted.keySet()) {
                BlockPos p = BlockPos.of(key);
                if (!sl.isLoaded(p)) continue;
                BlockState s = sl.getBlockState(p);
                if (s.getBlock() == NexusMod.CORRUPTION.get()) { active.add(p); continue; }
                if (s.isAir() || s.getBlock() == Blocks.BEDROCK || s.getBlock() == Blocks.BARRIER || sl.getBlockEntity(p) != null) {
                    stale.add(key);
                    continue;
                }
                sl.setBlock(p, POOL[sl.random.nextInt(POOL.length)].defaultBlockState(), 2);
                active.add(p);
            }
            if (!stale.isEmpty()) { for (long k : stale) data.corrupted.remove(k); data.setDirty(); }
            if (active.isEmpty()) continue;
            BlockPos any = active.get(sl.random.nextInt(active.size()));
            sl.sendParticles(ParticleTypes.PORTAL, any.getX() + 0.5, any.getY() + 0.5, any.getZ() + 0.5, 4, 0.4, 0.4, 0.4, 0.1);
            for (net.minecraft.world.entity.player.Player pl : sl.players()) {
                if (!pl.isAlive() || pl.isCreative() || pl.isSpectator()) continue;
                BlockPos pp = pl.blockPosition();
                for (BlockPos p : active) {
                    if (p.distSqr(pp) <= 9) {
                        pl.addEffect(new MobEffectInstance(NexusMod.CORRUPTION_EFFECT.get(), 60, 0, false, true, true));
                        break;
                    }
                }
            }
        }
    }

    private void addNeighbors(ServerLevel sl, BlockPos source, BlockPos from) {
        for (Direction d : Direction.values()) {
            BlockPos np = from.relative(d);
            long key = np.asLong();
            if (visited.contains(key)) continue;
            visited.add(key);
            if (corruptible(sl, source, np)) frontier.add(np);
        }
    }
    private static final int STAB_PROTECT = 8;

    /** Vrai si un Stabilisateur posé protège cette position (stoppe la propagation). */
    static boolean protectedByStabilizer(ServerLevel sl, BlockPos p) {
        for (long key : NexusSavedData.get(sl).stabilizers) {
            BlockPos s = BlockPos.of(key);
            if (Math.abs(p.getX() - s.getX()) <= STAB_PROTECT
                    && Math.abs(p.getY() - s.getY()) <= STAB_PROTECT
                    && Math.abs(p.getZ() - s.getZ()) <= STAB_PROTECT) return true;
        }
        return false;
    }

    private boolean corruptible(ServerLevel sl, BlockPos source, BlockPos p) {
        if (Math.abs(p.getX() - source.getX()) > RANGE || Math.abs(p.getY() - source.getY()) > RANGE || Math.abs(p.getZ() - source.getZ()) > RANGE) return false;
        BlockState s = sl.getBlockState(p);
        if (s.isAir()) return false;
        if (s.getBlock() == Blocks.BEDROCK || s.getBlock() == Blocks.BARRIER || s.getBlock() == NexusMod.CORRUPTION.get()) return false;
        if (s.getDestroySpeed(sl, p) < 0) return false;
        if (!s.getFluidState().isEmpty()) return false;
        if (sl.getBlockEntity(p) != null) return false;
        return true;
    }
    private BlockState randomVanilla(ServerLevel sl) { return POOL[sl.random.nextInt(POOL.length)].defaultBlockState(); }

    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); tag.putInt("age", age); }
    @Override public void load(CompoundTag tag) { super.load(tag); age = tag.getInt("age"); }
}
