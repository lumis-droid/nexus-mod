package com.nexus;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/** Logique partagée de l'élection : ouverture, clôture automatique, dépouillement, mandat. */
public class NexusElection {
    private static final String TEAM = "nexus_maire";

    /** Ouvre une élection (durée = config voteHeures). keepCandidates = second tour. */
    public static void start(MinecraftServer server, boolean keepCandidates) {
        NexusElectionData d = NexusElectionData.get(server);
        if (!keepCandidates) d.candidates.clear();
        d.votes.clear();
        d.open = true;
        d.electionId++;
        d.voteEnd = System.currentTimeMillis() + NexusConfig.ELECTION_VOTE_HEURES.get() * 3600_000L;
        d.setDirty();
        int h = NexusConfig.ELECTION_VOTE_HEURES.get();
        broadcast(server, Component.literal("🗳 Une élection de maire est ouverte pour " + h + " h ! Présente-toi et glisse ton bulletin dans l'Urne de vote.").withStyle(ChatFormatting.GOLD));
        sound(server, 1.2f);
    }

    /** Clôture auto + fin de mandat (appelé toutes les ~5 s par le tick serveur). */
    public static void tick(MinecraftServer server) {
        NexusElectionData d = NexusElectionData.get(server);
        long now = System.currentTimeMillis();
        if (d.open && d.voteEnd > 0 && now >= d.voteEnd) { close(server); return; }
        if (!d.open && d.mandatEnd > 0 && now >= d.mandatEnd) {
            d.mandatEnd = 0; d.setDirty();
            broadcast(server, Component.literal("🗓 Le mandat du maire " + (d.mayorName == null ? "?" : d.mayorName) + " arrive à son terme !").withStyle(ChatFormatting.GOLD));
            start(server, false);
        }
    }

    /** Clôt l'élection : DÉPOUILLEMENT théâtral (podium), désigne le maire, lance son mandat. */
    public static void close(MinecraftServer server) {
        NexusElectionData d = NexusElectionData.get(server);
        List<Map.Entry<UUID, Integer>> res = d.results();
        d.open = false;
        d.voteEnd = 0;

        if (res.isEmpty() || res.get(0).getValue() == 0) {
            if (d.mayorName != null) {
                d.mandatEnd = System.currentTimeMillis() + NexusConfig.ELECTION_MANDAT_JOURS.get() * 86400_000L;
                broadcast(server, Component.literal("🗳 Aucun vote… Le maire " + d.mayorName + " est prolongé d'office !").withStyle(ChatFormatting.YELLOW));
            } else {
                broadcast(server, Component.literal("🗳 L'élection est close : aucun vote, pas de maire. (/election start pour retenter)").withStyle(ChatFormatting.YELLOW));
            }
            d.setDirty();
            return;
        }
        int top = res.get(0).getValue();
        List<UUID> tied = res.stream().filter(e -> e.getValue() == top).map(Map.Entry::getKey).toList();
        if (tied.size() > 1) {
            StringBuilder qui = new StringBuilder();
            d.candidates.keySet().retainAll(tied);
            for (UUID t : tied) qui.append(qui.length() > 0 ? "§6 et §e" : "§e").append(d.candidates.get(t));
            broadcast(server, Component.literal("🗳 Égalité parfaite (" + top + " voix) ! §lSECOND TOUR§r§6 entre " + qui + "§6 — reprenez vos bulletins !").withStyle(ChatFormatting.GOLD));
            start(server, true);
            return;
        }

        broadcast(server, Component.literal("═══════ 🗳 DÉPOUILLEMENT ═══════").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        broadcast(server, Component.literal(d.votes.size() + " bulletins dans l'urne…").withStyle(ChatFormatting.GRAY));
        String[] medailles = { "🥇", "🥈", "🥉" };
        for (int i = 0; i < res.size() && i < 3; i++) {
            var e = res.get(i);
            broadcast(server, Component.literal(medailles[i] + " ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(d.candidates.getOrDefault(e.getKey(), "?")).withStyle(i == 0 ? ChatFormatting.YELLOW : ChatFormatting.WHITE))
                    .append(Component.literal("  —  " + e.getValue() + " voix").withStyle(ChatFormatting.GRAY)));
        }

        UUID winner = res.get(0).getKey();
        String name = d.candidates.getOrDefault(winner, "?");
        clearTitle(server);
        d.mayor = winner; d.mayorName = name;
        d.mandatEnd = System.currentTimeMillis() + NexusConfig.ELECTION_MANDAT_JOURS.get() * 86400_000L;
        applyTitle(server, name);
        d.setDirty();

        broadcast(server, Component.literal("👑 Le nouveau maire est ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(name).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" ! Mandat de " + NexusConfig.ELECTION_MANDAT_JOURS.get() + " jours.").withStyle(ChatFormatting.GOLD)));
        sound(server, 1.0f);
    }

    /** Applique le préfixe "[Maire] " au joueur (via une équipe de scoreboard). */
    private static void applyTitle(MinecraftServer server, String playerName) {
        Scoreboard sb = server.getScoreboard();
        PlayerTeam team = sb.getPlayerTeam(TEAM);
        if (team == null) team = sb.addPlayerTeam(TEAM);
        team.setPlayerPrefix(Component.literal("[Maire] ").withStyle(ChatFormatting.GOLD));
        team.setColor(ChatFormatting.GOLD);
        sb.addPlayerToTeam(playerName, team);
    }

    /** Redonne son préfixe au maire en poste (après un décret qui a chamboulé les équipes). */
    public static void reapplyMayorTitle(MinecraftServer server) {
        NexusElectionData d = NexusElectionData.get(server);
        if (d.mayorName != null && !d.mayorName.isEmpty()) applyTitle(server, d.mayorName);
    }

    /** Retire le titre de l'ancien maire. */
    public static void clearTitle(MinecraftServer server) {
        Scoreboard sb = server.getScoreboard();
        PlayerTeam team = sb.getPlayerTeam(TEAM);
        if (team == null) return;
        for (String member : team.getPlayers().toArray(new String[0]))
            sb.removePlayerFromTeam(member, team);
    }

    static void broadcast(MinecraftServer server, Component msg) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) p.sendSystemMessage(msg);
    }
    private static void sound(MinecraftServer server, float pitch) {
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, pitch);
    }
}
