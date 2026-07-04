package com.nexus;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Téléportation différée commune à /spawn /home /tpa :
 *  - warmup de 3 s : il faut rester immobile, sinon la tp est annulée ;
 *  - cooldown partagé de 3 min entre toutes les commandes de tp.
 * État 100% en mémoire (reset au redémarrage serveur).
 */
public class NexusTeleport {
    public static final int WARMUP_TICKS = 60;
    public static final int COOLDOWN_TICKS = 3600;
    private static final double MOVE_EPS = 0.5;

    private static final class Pending {
        final ServerLevel level; final double x, y, z; final float yaw, pitch; final String label;
        final Vec3 start; int ticks;
        Pending(ServerLevel level, double x, double y, double z, float yaw, float pitch, String label, Vec3 start) {
            this.level = level; this.x = x; this.y = y; this.z = z; this.yaw = yaw; this.pitch = pitch;
            this.label = label; this.start = start; this.ticks = WARMUP_TICKS;
        }
    }

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();

    /** Programme une tp avec warmup. Renvoie false (et prévient le joueur) si cooldown actif ou tp déjà en cours. */
    public static boolean request(ServerPlayer p, ServerLevel level, double x, double y, double z, float yaw, float pitch, String label) {
        if (NexusDuel.inDuelOrQueue(p.getUUID())) {
            p.displayClientMessage(Component.literal("§cImpossible de te téléporter pendant un duel.").withStyle(ChatFormatting.RED), true);
            return false;
        }
        long now = p.level().getGameTime();
        Long until = COOLDOWN.get(p.getUUID());
        if (until != null && now < until) {
            long secs = (until - now + 19) / 20;
            p.displayClientMessage(Component.literal("§cTéléportation en récupération : encore " + fmt(secs) + ".").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (PENDING.containsKey(p.getUUID())) {
            p.displayClientMessage(Component.literal("§eUne téléportation est déjà en préparation…"), true);
            return false;
        }
        PENDING.put(p.getUUID(), new Pending(level, x, y, z, yaw, pitch, label, p.position()));
        p.displayClientMessage(Component.literal("§eTéléportation dans 3 s — §6ne bouge pas§e. (" + label + ")").withStyle(ChatFormatting.YELLOW), false);
        return true;
    }

    /** Appelé chaque tick serveur. */
    public static void tick(MinecraftServer server) {
        if (PENDING.isEmpty()) return;
        Iterator<Map.Entry<UUID, Pending>> it = PENDING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Pending> e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Pending pd = e.getValue();
            if (p == null) { it.remove(); continue; }

            if (p.position().distanceToSqr(pd.start) > MOVE_EPS) {
                p.displayClientMessage(Component.literal("§cTéléportation annulée — tu as bougé.").withStyle(ChatFormatting.RED), true);
                com.mojang.logging.LogUtils.getLogger().info("[NexusTP] warmup annulé (mouvement) pour {} ({})", p.getScoreboardName(), pd.label);
                it.remove();
                continue;
            }

            if (--pd.ticks > 0) {
                if (pd.ticks % 5 == 0 && p.level() instanceof ServerLevel sl)
                    sl.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1.0, p.getZ(), 6, 0.3, 0.5, 0.3, 0.04);
                continue;
            }

            p.teleportTo(pd.level, pd.x, pd.y, pd.z, pd.yaw, pd.pitch);
            pd.level.playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 1f);
            pd.level.sendParticles(ParticleTypes.REVERSE_PORTAL, pd.x, pd.y + 1.0, pd.z, 20, 0.3, 0.5, 0.3, 0.1);
            p.displayClientMessage(Component.literal("§dTéléporté (" + pd.label + ").").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            COOLDOWN.put(e.getKey(), p.level().getGameTime() + COOLDOWN_TICKS);
            it.remove();
        }
    }

    private static String fmt(long secs) {
        long m = secs / 60, s = secs % 60;
        return m > 0 ? (m + " min " + s + " s") : (s + " s");
    }
}
