package com.nexus;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.mojang.datafixers.util.Pair;

import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;

/**
 * Mode "vanish" admin : le joueur disparait pour les autres (corps invisible,
 * equipement cache, pseudo masque, pas de collision). Etat en memoire (reset au redemarrage).
 */
public class NexusVanish {
    public static final Set<UUID> VANISHED = new HashSet<>();
    private static final String TEAM = "nexus_vanish";

    public static boolean isVanished(UUID id) { return VANISHED.contains(id); }

    public static void enable(ServerPlayer p) {
        VANISHED.add(p.getUUID());
        p.setInvisible(true);
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));
        applyTeam(p, true);
        for (ServerPlayer other : others(p)) other.connection.send(emptyEquip(p));
    }

    public static void disable(ServerPlayer p) {
        VANISHED.remove(p.getUUID());
        p.setInvisible(false);
        p.removeEffect(MobEffects.INVISIBILITY);
        applyTeam(p, false);
        for (ServerPlayer other : others(p)) other.connection.send(realEquip(p));
    }

    /** (Re)cache l'equipement du joueur invisible aupres d'un viewer qui vient de le tracker. */
    public static void hideEquipFor(ServerPlayer viewer, ServerPlayer vanished) {
        viewer.connection.send(emptyEquip(vanished));
    }

    private static List<ServerPlayer> others(ServerPlayer p) {
        List<ServerPlayer> list = new ArrayList<>(p.getServer().getPlayerList().getPlayers());
        list.remove(p);
        return list;
    }

    private static ClientboundSetEquipmentPacket emptyEquip(ServerPlayer p) {
        List<Pair<EquipmentSlot, ItemStack>> l = new ArrayList<>();
        for (EquipmentSlot s : EquipmentSlot.values()) l.add(Pair.of(s, ItemStack.EMPTY));
        return new ClientboundSetEquipmentPacket(p.getId(), l);
    }

    private static ClientboundSetEquipmentPacket realEquip(ServerPlayer p) {
        List<Pair<EquipmentSlot, ItemStack>> l = new ArrayList<>();
        for (EquipmentSlot s : EquipmentSlot.values()) l.add(Pair.of(s, p.getItemBySlot(s)));
        return new ClientboundSetEquipmentPacket(p.getId(), l);
    }

    private static void applyTeam(ServerPlayer p, boolean join) {
        MinecraftServer srv = p.getServer();
        if (srv == null) return;
        Scoreboard sb = srv.getScoreboard();
        PlayerTeam team = sb.getPlayerTeam(TEAM);
        if (team == null) {
            team = sb.addPlayerTeam(TEAM);
            team.setNameTagVisibility(Team.Visibility.NEVER);
            team.setCollisionRule(Team.CollisionRule.NEVER);
        }
        String name = p.getScoreboardName();
        if (join) {
            sb.addPlayerToTeam(name, team);
        } else if (sb.getPlayersTeam(name) == team) {
            sb.removePlayerFromTeam(name, team);
        }
    }
}
