package com.nexus;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

public class TotemLogic {
    public static final int SPHERE_HEIGHT = 8;
    public static final int SPHERE_RADIUS = 3;
    private static final int BUILD_BATCH = 2;

    private static final int WARP_TICKS = 300;
    private static final int WARP_PEAK = 700;

    private static final int ARENA_START = 400;
    private static final int ARENA_RADIUS = 18;
    private static final int ARENA_HEIGHT = 36;
    private static final int ARENA_DEPTH = 4;
    private static final int ARENA_BATCH = 24;

    private static final int LIFT_MAX = 18;
    private static final int LIFT_INTERVAL = 4;

    private static final int MAX_WAVES = 10;
    private static final int WAVE_INTERVAL = 220;
    private static final int RAY_INTERVAL = 45;
    private static final String[] EXTRA_MOBS = {
        "minecraft:husk", "minecraft:skeleton", "minecraft:stray", "minecraft:spider",
        "minecraft:zombified_piglin", "minecraft:witch", "minecraft:vindicator", "minecraft:phantom",
        "alexsmobs:bone_serpent", "alexsmobs:warped_mosco", "alexsmobs:guster",
        "alexsmobs:gorilla", "alexsmobs:crocodile", "alexsmobs:rattlesnake", "alexsmobs:dropbear"
    };

    public static void serverTick(Level level, BlockPos pos, BlockState state, PilierBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        be.tick++;

        boolean centerOk = be.getHeld().getItem() == NexusMod.ASTREON.get();
        int R = NexusConfig.TOTEM_RADIUS.get();
        BlockPos[] corners = { pos.offset(R, 0, R), pos.offset(R, 0, -R), pos.offset(-R, 0, R), pos.offset(-R, 0, -R) };
        ArtifactItem[] arts = new ArtifactItem[4];
        boolean active = centerOk;
        for (int i = 0; i < 4; i++) {
            if (sl.getBlockState(corners[i]).getBlock() == NexusMod.PILIER_ANCRAGE.get()
                    && sl.getBlockEntity(corners[i]) instanceof PilierBlockEntity cbe
                    && cbe.getHeld().getItem() instanceof ArtifactItem ai) {
                arts[i] = ai;
            } else {
                active = false;
            }
        }

        BlockPos center = pos.above(SPHERE_HEIGHT + be.lift);
        if (active != be.wasActive) {
            be.active = active;
            be.setChanged();
            sl.sendBlockUpdated(pos, state, state, 3);
            if (active) {
                startSequence(sl, pos.above(SPHERE_HEIGHT), be);
                sl.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1f, 0.6f);
                sl.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable("message.nexus.totem_active").withStyle(ChatFormatting.LIGHT_PURPLE), false);
            } else {
                removeStructures(sl, be);
                be.seq = 0; be.warp = 0; be.arenaInit = false; be.lift = 0;
                be.combatTick = 0; be.wave = 0; be.combatDone = false;
                sl.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1f, 1f);
            }
        }
        be.wasActive = active;
        be.active = active;
        if (!active) return;

        if (be.seq < 1_000_000) be.seq++;
        double px = pos.getX() + 0.5, py = pos.getY() + 1.25, pz = pos.getZ() + 0.5;
        double sx = center.getX() + 0.5, sy = center.getY() + 0.5, sz = center.getZ() + 0.5;

        if (!be.pendingGlass.isEmpty()) {
            int placed = 0;
            while (placed < BUILD_BATCH && !be.pendingGlass.isEmpty()) {
                BlockPos bp = BlockPos.of(be.pendingGlass.remove(0));
                if (sl.getBlockState(bp).isAir()) {
                    sl.setBlock(bp, Blocks.GLASS.defaultBlockState(), 3);
                    be.glass.add(bp.asLong());
                    sl.sendParticles(ParticleTypes.END_ROD, bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5, 2, 0.1, 0.1, 0.1, 0.01);
                    placed++;
                }
            }
            if (placed > 0) {
                sl.playSound(null, center, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.4f, 1.6f);
                be.setChanged();
            }
        }
        boolean built = be.pendingGlass.isEmpty();

        for (int i = 0; i < 4; i++) {
            ArtifactItem ai = arts[i];
            BlockPos cp = corners[i];
            double ex = cp.getX() + 0.5, ey = cp.getY() + 1.25, ez = cp.getZ() + 0.5;
            DustParticleOptions dust = new DustParticleOptions(new Vector3f(ai.r, ai.g, ai.b), 1.0f);
            int steps = Math.max(8, R * 4);
            for (int sIdx = 0; sIdx <= steps; sIdx++) {
                double tt = (double) sIdx / steps;
                double fx = ex + (px - ex) * tt;
                double fy = ey + (py - ey) * tt + Math.sin(tt * Math.PI) * 0.6;
                double fz = ez + (pz - ez) * tt;
                sl.sendParticles(dust, fx, fy, fz, 1, 0.02, 0.02, 0.02, 0.0);
            }
        }

        for (double yy = py + 0.2; yy < sy; yy += 0.5) {
            sl.sendParticles(ParticleTypes.END_ROD, px, yy, pz, 1, 0.02, 0.0, 0.02, 0.0);
        }
        sl.sendParticles(ParticleTypes.ENCHANT, sx, sy, sz, 3, 0.5, 0.5, 0.5, 0.02);

        if (built) {
            if (NexusConfig.TOTEM_TIME_WARP.get() && be.warp < WARP_TICKS) {
                be.warp++;
                double prog = (double) be.warp / WARP_TICKS;
                int extra = (int) (Math.sin(prog * Math.PI) * WARP_PEAK);
                if (extra > 0) {
                    sl.setDayTime(sl.getDayTime() + extra);
                    boolean cycle = sl.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DAYLIGHT);
                    ClientboundSetTimePacket pkt = new ClientboundSetTimePacket(sl.getGameTime(), sl.getDayTime(), cycle);
                    for (ServerPlayer p : sl.players()) p.connection.send(pkt);
                }
                be.setChanged();
            }

            int rays = 10;
            double rot = be.seq * 0.05;
            for (int k = 0; k < rays; k++) {
                double ang = rot + k * (Math.PI * 2 / rays);
                double tilt = Math.sin(be.seq * 0.03 + k) * 0.4;
                double dx = Math.cos(ang), dy = tilt, dz = Math.sin(ang);
                double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                dx /= len; dy /= len; dz /= len;
                for (double r = SPHERE_RADIUS; r <= SPHERE_RADIUS + 4.5; r += 0.5)
                    sl.sendParticles(ParticleTypes.END_ROD, sx + dx * r, sy + dy * r, sz + dz * r, 1, 0.0, 0.0, 0.0, 0.0);
            }

            if (NexusConfig.TOTEM_ARENA.get() && be.seq >= ARENA_START && !be.arenaInit) {
                prepareArena(sl, pos, be);
                be.arenaInit = true;
                sl.playSound(null, pos, SoundEvents.WITHER_SPAWN, SoundSource.BLOCKS, 1.2f, 0.6f);
            }
            if (!be.pendingArena.isEmpty()) {
                int placed = 0;
                while (placed < ARENA_BATCH && !be.pendingArena.isEmpty()) {
                    BlockPos bp = BlockPos.of(be.pendingArena.remove(0));
                    if (sl.getBlockState(bp).isAir()) {
                        sl.setBlock(bp, Blocks.BEDROCK.defaultBlockState(), 3);
                        be.arena.add(bp.asLong());
                        sl.sendParticles(ParticleTypes.CLOUD, bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5, 1, 0.1, 0.1, 0.1, 0.0);
                        placed++;
                    }
                }
                if (placed > 0) {
                    if (be.tick % 4 == 0) sl.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 1.0f, 0.5f);
                    be.setChanged();
                }
            }

            boolean arenaDone = be.arenaInit && be.pendingArena.isEmpty();
            if (arenaDone && be.lift < LIFT_MAX && be.seq % LIFT_INTERVAL == 0) {
                be.lift++;
                BlockPos newCenter = pos.above(SPHERE_HEIGHT + be.lift);
                moveSphere(sl, be, newCenter);
                sl.sendBlockUpdated(pos, state, state, 3);
                sl.playSound(null, newCenter, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.6f, 1.2f);
                sl.sendParticles(ParticleTypes.END_ROD, sx, newCenter.getY() - 0.5, sz, 6, 0.3, 0.3, 0.3, 0.02);
            }

            if (NexusConfig.TOTEM_COMBAT.get() && arenaDone && be.lift >= LIFT_MAX && !be.combatDone) {
                combatPhase(sl, pos, center, be);
            }
        }

        if (NexusConfig.TOTEM_BUFFS.get() && be.tick % 40 == 0) {
            int range = NexusConfig.TOTEM_RANGE.get();
            AABB area = new AABB(pos).inflate(range);
            for (Player pl : sl.getEntitiesOfClass(Player.class, area)) {
                pl.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0, true, false));
                pl.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 0, true, false));
                pl.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120, 0, true, false));
                pl.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 0, true, false));
            }
        }
    }

    /** Prepare la cinematique : liste ordonnee (bas->haut) des blocs de verre. */
    private static void startSequence(ServerLevel sl, BlockPos center, PilierBlockEntity be) {
        be.glass.clear(); be.pendingGlass.clear();
        be.arena.clear(); be.pendingArena.clear();
        be.seq = 0; be.warp = 0; be.arenaInit = false; be.lift = 0;
        be.combatTick = 0; be.wave = 0; be.combatDone = false;
        int R = SPHERE_RADIUS;
        List<int[]> cells = new ArrayList<>();
        for (int dx = -R - 1; dx <= R + 1; dx++)
            for (int dy = -R - 1; dy <= R + 1; dy++)
                for (int dz = -R - 1; dz <= R + 1; dz++) {
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d >= R - 0.5 && d <= R + 0.5) cells.add(new int[] { dx, dy, dz });
                }
        cells.sort((a, b) -> a[1] != b[1] ? Integer.compare(a[1], b[1])
                : Integer.compare(a[0] * a[0] + a[2] * a[2], b[0] * b[0] + b[2] * b[2]));
        for (int[] c : cells) {
            BlockPos bp = center.offset(c[0], c[1], c[2]);
            if (sl.getBlockState(bp).isAir()) be.pendingGlass.add(bp.asLong());
        }
        be.setChanged();
    }

    /** Prepare l'arene : anneau de bedrock CONTINU (sans trou), part sous le sol, monte de bas en haut. */
    private static void prepareArena(ServerLevel sl, BlockPos pillar, PilierBlockEntity be) {
        be.pendingArena.clear();
        int R = ARENA_RADIUS;
        List<int[]> ring = new ArrayList<>();
        for (int dx = -R - 1; dx <= R + 1; dx++)
            for (int dz = -R - 1; dz <= R + 1; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d >= R - 0.5 && d <= R + 0.5) ring.add(new int[] { dx, dz });
            }
        for (int dy = -ARENA_DEPTH; dy < ARENA_HEIGHT; dy++)
            for (int[] c : ring) {
                BlockPos bp = pillar.offset(c[0], dy, c[1]);
                if (sl.getBlockState(bp).isAir()) be.pendingArena.add(bp.asLong());
            }
        be.setChanged();
    }

    /** Deplace la sphere de verre vers un nouveau centre (retire l'ancienne coquille, pose la nouvelle). */
    private static void moveSphere(ServerLevel sl, PilierBlockEntity be, BlockPos center) {
        for (long l : be.glass) {
            BlockPos bp = BlockPos.of(l);
            if (sl.getBlockState(bp).is(Blocks.GLASS)) sl.setBlock(bp, Blocks.AIR.defaultBlockState(), 3);
        }
        be.glass.clear();
        int R = SPHERE_RADIUS;
        for (int dx = -R - 1; dx <= R + 1; dx++)
            for (int dy = -R - 1; dy <= R + 1; dy++)
                for (int dz = -R - 1; dz <= R + 1; dz++) {
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d >= R - 0.5 && d <= R + 0.5) {
                        BlockPos bp = center.offset(dx, dy, dz);
                        if (sl.getBlockState(bp).isAir()) {
                            sl.setBlock(bp, Blocks.GLASS.defaultBlockState(), 3);
                            be.glass.add(bp.asLong());
                        }
                    }
                }
        be.setChanged();
    }

    private static void combatPhase(ServerLevel sl, BlockPos pillar, BlockPos sphere, PilierBlockEntity be) {
        if (be.combatTick == 0 && be.wave == 0) {
            sl.getServer().getPlayerList().broadcastSystemMessage(
                Component.translatable("message.nexus.combat_start").withStyle(ChatFormatting.RED), false);
            sl.playSound(null, pillar, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.6f, 0.7f);
        }
        be.combatTick++;

        if (be.wave < MAX_WAVES && be.combatTick >= be.wave * WAVE_INTERVAL + 1) {
            spawnWave(sl, pillar, be, be.wave);
            be.wave++;
            sl.getServer().getPlayerList().broadcastSystemMessage(
                Component.translatable("message.nexus.combat_wave", be.wave, MAX_WAVES).withStyle(ChatFormatting.GOLD), false);
            be.setChanged();
        }

        if (be.wave >= MAX_WAVES && be.combatTick >= MAX_WAVES * WAVE_INTERVAL + 200) {
            be.combatDone = true;
            sl.getServer().getPlayerList().broadcastSystemMessage(
                Component.translatable("message.nexus.combat_end").withStyle(ChatFormatting.LIGHT_PURPLE), false);
            sl.playSound(null, pillar, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.6f, 1.2f);
            be.setChanged();
            return;
        }

        if (be.combatTick % RAY_INTERVAL == 0) rayAttack(sl, pillar, sphere, be);
    }

    private static void rayAttack(ServerLevel sl, BlockPos pillar, BlockPos sphere, PilierBlockEntity be) {
        AABB area = new AABB(pillar).inflate(ARENA_RADIUS + 1, 40, ARENA_RADIUS + 1);
        java.util.List<ServerPlayer> players = sl.getEntitiesOfClass(ServerPlayer.class, area,
            pl -> pl.isAlive() && !pl.isCreative() && !pl.isSpectator());
        if (players.isEmpty()) return;
        ServerPlayer tgt = players.get(sl.random.nextInt(players.size()));
        double cx = sphere.getX() + 0.5, cy = sphere.getY() + 0.5, cz = sphere.getZ() + 0.5;
        double tx = tgt.getX(), ty = tgt.getY() + 1.0, tz = tgt.getZ();
        DustParticleOptions red = new DustParticleOptions(new Vector3f(1f, 0.1f, 0.1f), 1.4f);
        int steps = 48;
        for (int i = 0; i <= steps; i++) {
            double tt = (double) i / steps;
            sl.sendParticles(red, cx + (tx - cx) * tt, cy + (ty - cy) * tt, cz + (tz - cz) * tt, 1, 0.02, 0.02, 0.02, 0.0);
        }
        tgt.hurt(sl.damageSources().magic(), 5f + be.wave);
        sl.playSound(null, tgt.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 1.2f, 1.5f);
    }

    private static void spawnWave(ServerLevel sl, BlockPos pillar, PilierBlockEntity be, int wave) {
        int count = 4 + wave * 2;
        for (int i = 0; i < count; i++) {
            EntityType<?> type = EntityType.ZOMBIE;
            if (sl.random.nextFloat() >= 0.55f) {
                EntityType<?> picked = null;
                for (int tryn = 0; tryn < 4 && picked == null; tryn++) {
                    String id = EXTRA_MOBS[sl.random.nextInt(EXTRA_MOBS.length)];
                    picked = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.tryParse(id)).orElse(null);
                }
                if (picked != null) type = picked;
            }
            if (!(type.create(sl) instanceof Mob m)) continue;
            double ang = sl.random.nextDouble() * Math.PI * 2;
            double r = 3 + sl.random.nextDouble() * (ARENA_RADIUS - 4);
            double x = pillar.getX() + 0.5 + Math.cos(ang) * r;
            double z = pillar.getZ() + 0.5 + Math.sin(ang) * r;
            m.moveTo(x, pillar.getY(), z, sl.random.nextFloat() * 360f, 0f);
            buffMob(m, wave);
            try { m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.EVENT, null, null); } catch (Exception ignored) {}
            m.setPersistenceRequired();
            sl.addFreshEntity(m);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, x, pillar.getY() + 0.5, z, 8, 0.2, 0.4, 0.2, 0.02);
        }
        sl.playSound(null, pillar, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1.0f, 1.0f);
    }

    private static void buffMob(Mob m, int wave) {
        setAttr(m, Attributes.MAX_HEALTH, 30 + wave * 8);
        m.setHealth(m.getMaxHealth());
        setAttr(m, Attributes.ATTACK_DAMAGE, 6 + wave * 1.5);
        setAttr(m, Attributes.ARMOR, 4 + wave);
        setAttr(m, Attributes.FOLLOW_RANGE, 48);
        AttributeInstance spd = m.getAttribute(Attributes.MOVEMENT_SPEED);
        if (spd != null) spd.setBaseValue(spd.getBaseValue() * 1.15);
        m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 999999, Math.min(wave / 3, 4), false, false));
        m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 999999, Math.min(wave / 4, 2), false, false));
        m.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 999999, 0, false, false));
        if (wave >= 3) m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 999999, 0, false, false));
    }

    private static void setAttr(Mob m, Attribute a, double v) {
        AttributeInstance inst = m.getAttribute(a);
        if (inst != null) inst.setBaseValue(v);
    }

    /** Retire exactement le verre ET le bedrock poses (s'ils sont toujours la). */
    public static void removeStructures(ServerLevel sl, PilierBlockEntity be) {
        for (long l : be.glass) {
            BlockPos bp = BlockPos.of(l);
            if (sl.getBlockState(bp).is(Blocks.GLASS)) sl.setBlock(bp, Blocks.AIR.defaultBlockState(), 3);
        }
        for (long l : be.arena) {
            BlockPos bp = BlockPos.of(l);
            if (sl.getBlockState(bp).is(Blocks.BEDROCK)) sl.setBlock(bp, Blocks.AIR.defaultBlockState(), 3);
        }
        be.glass.clear(); be.pendingGlass.clear();
        be.arena.clear(); be.pendingArena.clear();
        be.setChanged();
    }
}
