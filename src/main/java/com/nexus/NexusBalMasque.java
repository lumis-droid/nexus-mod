package com.nexus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.datafixers.util.Pair;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddPlayerPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;

/** Bal masqué : cache les pseudos ET échange les apparences (skins) entre les joueurs connectés.
 *  Les textures étant signées par Mojang, on ne peut que se REPARTIR les skins existants — chacun
 *  reçoit celui d'un autre joueur, personne ne garde le sien. Tout est restauré à la fin. */
public final class NexusBalMasque {
    static final String TEAM = "nexus_bal";
    /** Skin d'origine de chaque joueur masqué (uniquement en mémoire : un relog récupère un profil neuf). */
    private static final Map<UUID, Property> ORIGINAUX = new HashMap<>();

    private NexusBalMasque() {}

    /** Masque tout le monde : skins permutés (rotation sur liste mélangée) + pseudos cachés. */
    public static void mask(MinecraftServer server) {
        List<ServerPlayer> ps = new ArrayList<>(server.getPlayerList().getPlayers());
        ORIGINAUX.clear();
        for (ServerPlayer p : ps) {
            Property tex = textures(p);
            if (tex != null) ORIGINAUX.put(p.getUUID(), tex);
        }
        if (ps.size() >= 2) {
            Collections.shuffle(ps);
            for (int i = 0; i < ps.size(); i++) {
                ServerPlayer p = ps.get(i), source = ps.get((i + 1) % ps.size());
                applique(p, ORIGINAUX.get(source.getUUID()));
            }
        }
        anonymise(server, ps);
        for (ServerPlayer p : ps) refresh(p);
        for (ServerPlayer p : ps)
            p.sendSystemMessage(Component.literal("🎭 §dLe bal est ouvert… tu portes l'apparence de quelqu'un d'autre !"));
    }

    /** Rend à chacun son skin et son pseudo. (Les équipes sont vidées par NexusDecret.) */
    public static void unmask(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Property tex = ORIGINAUX.get(p.getUUID());
            if (tex == null) continue;
            applique(p, tex);
            refresh(p);
        }
        ORIGINAUX.clear();
    }

    /** Un retardataire rejoint le bal : on le masque avec le skin d'un joueur au hasard. */
    public static void onLogin(ServerPlayer sp) {
        Property mien = textures(sp);
        if (mien != null) ORIGINAUX.put(sp.getUUID(), mien);
        List<Property> autres = new ArrayList<>();
        for (Map.Entry<UUID, Property> e : ORIGINAUX.entrySet())
            if (!e.getKey().equals(sp.getUUID())) autres.add(e.getValue());
        if (!autres.isEmpty()) {
            applique(sp, autres.get(sp.serverLevel().random.nextInt(autres.size())));
            refresh(sp);
        }
        anonymise(sp.server, List.of(sp));
        sp.sendSystemMessage(Component.literal("🎭 §dLe bal masqué bat son plein — tu arrives incognito !"));
    }

    public static void onLogout(ServerPlayer sp) {
        ORIGINAUX.remove(sp.getUUID());
    }


    private static void anonymise(MinecraftServer server, Collection<ServerPlayer> ps) {
        Scoreboard sb = server.getScoreboard();
        PlayerTeam team = sb.getPlayerTeam(TEAM);
        if (team == null) team = sb.addPlayerTeam(TEAM);
        team.setNameTagVisibility(Team.Visibility.NEVER);
        team.setPlayerPrefix(Component.literal("🎭 "));
        for (ServerPlayer p : ps) sb.addPlayerToTeam(p.getScoreboardName(), team);
    }

    private static Property textures(ServerPlayer p) {
        Collection<Property> c = p.getGameProfile().getProperties().get("textures");
        return c.isEmpty() ? null : c.iterator().next();
    }

    private static void applique(ServerPlayer p, Property tex) {
        if (tex == null) return;
        PropertyMap pm = p.getGameProfile().getProperties();
        pm.removeAll("textures");
        pm.put("textures", tex);
    }

    /** Fait re-télécharger le profil de p par tous les clients : tab list + entité en jeu. */
    private static void refresh(ServerPlayer p) {
        var retire = new ClientboundPlayerInfoRemovePacket(List.of(p.getUUID()));
        var ajoute = ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(p));
        for (ServerPlayer viewer : p.server.getPlayerList().getPlayers()) {
            viewer.connection.send(retire);
            viewer.connection.send(ajoute);
            if (viewer == p || viewer.level() != p.level() || viewer.distanceToSqr(p) > 240 * 240) continue;
            viewer.connection.send(new ClientboundRemoveEntitiesPacket(p.getId()));
            viewer.connection.send(new ClientboundAddPlayerPacket(p));
            var data = p.getEntityData().getNonDefaultValues();
            if (data != null) viewer.connection.send(new ClientboundSetEntityDataPacket(p.getId(), data));
            List<Pair<EquipmentSlot, ItemStack>> eq = new ArrayList<>();
            for (EquipmentSlot s : EquipmentSlot.values()) {
                ItemStack st = p.getItemBySlot(s);
                if (!st.isEmpty()) eq.add(Pair.of(s, st));
            }
            if (!eq.isEmpty()) viewer.connection.send(new ClientboundSetEquipmentPacket(p.getId(), eq));
            viewer.connection.send(new ClientboundRotateHeadPacket(p, (byte) Mth.floor(p.yHeadRot * 256f / 360f)));
        }
    }
}
