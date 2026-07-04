package com.nexus;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;

/** Décrets municipaux : le maire (ou le Consul du jour) lance 1 décret loufoque par jour depuis le Pupitre.
 *  Un seul décret actif à la fois ; effet 1 h (configurable) ; cooldown 20 h (configurable) ; historique persistant. */
public final class NexusDecret {
    public static final int GRAVITE = 0, FEU = 1, POULETS = 2, TITRES = 3, BAL = 4,
            PROCLAMATION = 5, MIROIR = 6, CONSUL = 7, REMANIEMENT = 8, LIVRAISON = 9, ROULETTE = 10;

    public record Def(int id, String emoji, String nom, String desc, boolean instant, net.minecraft.world.item.Item icone) {}

    public static final List<Def> DEFS = List.of(
            new Def(GRAVITE, "🌙", "Gravité lunaire", "Pendant 1 h, tout le monde bondit à 3 blocs de haut et retombe comme une plume.", false, Items.FEATHER),
            new Def(FEU, "🎆", "Festival pyrotechnique", "Pendant 1 h, un feu d'artifice éclate au-dessus de chaque joueur toutes les 5 minutes.", false, Items.FIREWORK_ROCKET),
            new Def(POULETS, "🐔", "Pluie de poulets", "Pendant 1 h, il pleut des poulets au-dessus des joueurs. Ils se dissipent à la fin.", false, Items.EGG),
            new Def(TITRES, "📜", "Titres de noblesse", "Pendant 1 h, chaque joueur reçoit un titre ridicule devant son nom.", false, Items.NAME_TAG),
            new Def(BAL, "🎭", "Bal masqué", "Pendant 1 h : pseudos cachés et chacun reçoit l'apparence d'un autre joueur !", false, Items.CARVED_PUMPKIN),
            new Def(PROCLAMATION, "🔊", "Proclamation", "PENDANT 1 H, TOUT LE CHAT EST CONVERTI EN MAJUSCULES !", false, Items.BELL),
            new Def(MIROIR, "🪞", "Loi du miroir", "Pendant 1 h, les messages du chat s'affichent à l'envers.", false, Items.GLASS_PANE),
            new Def(CONSUL, "👑", "Consul d'un jour", "Un joueur tiré au sort reçoit la couronne et le droit de lancer le prochain décret.", true, Items.GOLDEN_HELMET),
            new Def(REMANIEMENT, "🔀", "Grand remaniement", "Les positions de tous les joueurs connectés sont échangées immédiatement !", true, Items.ENDER_PEARL),
            new Def(LIVRAISON, "📦", "Erreur de livraison", "Pendant 1 h, chaque joueur reçoit un colis surprise toutes les 10 minutes.", false, Items.CHEST),
            new Def(ROULETTE, "🎲", "Roulette municipale", "Le hasard choisit le décret à ta place. Courage.", true, Items.COMPASS));

    private static final String[] TITRES_NOMS = {
            "Duc du Gravier", "Baronne des Patates", "Archichancelier du Poulailler", "Vicomte de la Boue",
            "Marquise du Caillou", "Grand Intendant des Orties", "Chevalier de la Motte", "Sultan du Sable",
            "Doyenne des Limaces", "Empereur du Compost", "Connétable des Navets", "Altesse des Flaques",
            "Prince de la Brouette", "Comtesse du Lombric", "Régent des Cailloux Pointus", "Bailli de la Gadoue" };
    private static final ChatFormatting[] TITRES_COULEURS = {
            ChatFormatting.YELLOW, ChatFormatting.LIGHT_PURPLE, ChatFormatting.AQUA,
            ChatFormatting.GREEN, ChatFormatting.RED, ChatFormatting.GOLD };

    /** Colis de l'Erreur de livraison : volontairement hétéroclite. */
    private static final Object[][] LIVRAISON_LOOT = {
            { Items.BREAD, 3 }, { Items.COOKIE, 8 }, { Items.POISONOUS_POTATO, 1 }, { Items.STICK, 1 },
            { Items.GOLD_INGOT, 2 }, { Items.IRON_INGOT, 3 }, { Items.CAKE, 1 }, { Items.TORCH, 16 },
            { Items.BONE, 4 }, { Items.ARROW, 8 }, { Items.SLIME_BALL, 3 }, { Items.NAME_TAG, 1 },
            { Items.SADDLE, 1 }, { Items.EXPERIENCE_BOTTLE, 3 }, { Items.EMERALD, 1 }, { Items.DIAMOND, 1 },
            { Items.PUMPKIN, 1 }, { Items.LADDER, 4 }, { Items.MUSIC_DISC_CAT, 1 }, { Items.POTATO, 12 } };

    private static final String TAG_POULET = "nexus_pluie";
    private static final String TEAM_CONSUL = "nexus_consul";
    private static final String TEAM_TITRE_PREFIX = "nexus_titre_";
    private static int titreSeq = 0;
    private static final List<String> titresPool = new ArrayList<>();

    private NexusDecret() {}

    public static boolean actif(MinecraftServer server, int id) {
        return NexusElectionData.get(server).decret == id;
    }


    /** Lance un décret depuis le Pupitre ou /decret. Toutes les vérifications sont ici. */
    public static void lance(MinecraftServer server, ServerPlayer sp, int id) {
        NexusElectionData d = NexusElectionData.get(server);
        long now = System.currentTimeMillis();
        if (id < 0 || id >= DEFS.size()) return;
        boolean estMaire = d.mayor != null && d.mayor.equals(sp.getUUID());
        boolean estConsul = d.consul != null && d.consul.equals(sp.getUUID());
        if (!estMaire && !estConsul) {
            sp.displayClientMessage(Component.literal("§cSeul le maire (ou le Consul du jour) peut décréter."), false);
            return;
        }
        if (d.decret >= 0) {
            sp.displayClientMessage(Component.literal("§cUn décret est déjà en vigueur : " + DEFS.get(d.decret).emoji() + " "
                    + DEFS.get(d.decret).nom() + " §7(encore " + fmtMs(d.decretFin - now) + ")."), false);
            return;
        }
        if (d.consul != null && estMaire && !estConsul) {
            sp.displayClientMessage(Component.literal("§e👑 Le Consul " + d.consulName + " a la main pour le prochain décret !"), false);
            return;
        }
        if (!estConsul && now < d.decretProchain) {
            sp.displayClientMessage(Component.literal("§cProchain décret possible dans §e" + fmtMs(d.decretProchain - now) + "§c."), false);
            return;
        }

        int effectif = id;
        boolean roulette = id == ROULETTE;
        if (roulette) {
            effectif = server.overworld().random.nextInt(ROULETTE);
            NexusElection.broadcast(server, Component.literal("🎲 " + sp.getScoreboardName()
                    + " fait tourner la roulette municipale…").withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        if ((effectif == REMANIEMENT || effectif == CONSUL || effectif == BAL) && server.getPlayerList().getPlayers().size() < 2) {
            sp.displayClientMessage(Component.literal("§cCe décret" + (roulette ? " (tiré au sort)" : "")
                    + " demande au moins 2 joueurs connectés."), false);
            return;
        }

        if (estConsul) retireConsul(server, d, false);
        else d.decretProchain = now + NexusConfig.DECRET_COOLDOWN_HEURES.get() * 3600_000L;
        d.decretPar = sp.getScoreboardName();
        String date = new SimpleDateFormat("dd/MM HH:mm").format(new Date(now));
        Def def = DEFS.get(effectif);
        d.decretHistorique.add(0, "§f" + def.emoji() + " " + def.nom() + " §8— §7" + sp.getScoreboardName() + " §8(" + date + ")");
        while (d.decretHistorique.size() > 10) d.decretHistorique.remove(d.decretHistorique.size() - 1);

        NexusElection.broadcast(server, Component.literal("═══════ 📜 DÉCRET MUNICIPAL ═══════").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        NexusElection.broadcast(server, Component.literal(def.emoji() + " ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(def.nom()).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal("  — décrété par " + sp.getScoreboardName()).withStyle(ChatFormatting.GRAY)));
        NexusElection.broadcast(server, Component.literal("« " + def.desc() + " »").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            p.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 0.6f, 1.1f);

        if (def.instant()) {
            switch (effectif) {
                case CONSUL -> designeConsul(server, d, sp);
                case REMANIEMENT -> remaniement(server);
            }
        } else {
            d.decret = effectif;
            d.decretFin = now + NexusConfig.DECRET_DUREE_MINUTES.get() * 60_000L;
            switch (effectif) {
                case TITRES -> { for (ServerPlayer p : server.getPlayerList().getPlayers()) attribueTitre(server, p); }
                case BAL -> NexusBalMasque.mask(server);
                case FEU -> feuxSalve(server);
                case LIVRAISON -> livraison(server);
            }
        }
        d.setDirty();
    }


    public static void tick(MinecraftServer server) {
        NexusElectionData d = NexusElectionData.get(server);
        long now = System.currentTimeMillis();
        if (d.consul != null && now >= d.consulFin) retireConsul(server, d, true);
        if (d.decret < 0) return;
        if (now >= d.decretFin) { termine(server); return; }
        long sec = server.getTickCount() / 20;
        switch (d.decret) {
            case GRAVITE -> {
                if (sec % 5 == 0)
                    for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                        p.addEffect(new MobEffectInstance(MobEffects.JUMP, 240, 2, true, false, false));
                        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 240, 0, true, false, false));
                    }
            }
            case FEU -> { if (sec % 300 == 0) feuxSalve(server); }
            case POULETS -> { if (sec % 90 == 0) poulets(server); }
            case LIVRAISON -> { if (sec % 600 == 0) livraison(server); }
        }
    }

    /** Fin d'effet : nettoie tout ce que le décret a posé. */
    public static void termine(MinecraftServer server) {
        NexusElectionData d = NexusElectionData.get(server);
        if (d.decret < 0) return;
        Def def = DEFS.get(d.decret);
        switch (d.decret) {
            case BAL -> NexusBalMasque.unmask(server);
            case POULETS -> dissipePoulets(server);
        }
        if (d.decret == BAL || d.decret == TITRES) nettoieEquipes(server);
        d.decret = -1;
        d.decretFin = 0;
        d.setDirty();
        NexusElection.broadcast(server, Component.literal("📜 Le décret « " + def.nom() + " » prend fin.").withStyle(ChatFormatting.GRAY));
    }

    /** Au démarrage du serveur : purge les équipes d'un décret qui n'a pas survécu au redémarrage. */
    public static void onServerStarted(MinecraftServer server) {
        NexusElectionData d = NexusElectionData.get(server);
        if (d.decret == BAL || d.decret == TITRES) return;
        nettoieEquipes(server);
    }

    /** À la connexion : applique au retardataire le décret en cours. */
    public static void onLogin(ServerPlayer sp) {
        MinecraftServer server = sp.server;
        NexusElectionData d = NexusElectionData.get(server);
        if (d.decret < 0) return;
        Def def = DEFS.get(d.decret);
        sp.sendSystemMessage(Component.literal("📜 Décret en vigueur : " + def.emoji() + " §e" + def.nom()
                + "§r §7(encore " + fmtMs(d.decretFin - System.currentTimeMillis()) + ")").withStyle(ChatFormatting.GOLD));
        switch (d.decret) {
            case TITRES -> attribueTitre(server, sp);
            case BAL -> NexusBalMasque.onLogin(sp);
        }
    }

    /** Transforme un message de chat selon le décret actif (null = inchangé). */
    public static Component transformeChat(MinecraftServer server, String raw) {
        NexusElectionData d = NexusElectionData.get(server);
        if (d.decret == PROCLAMATION) {
            String up = raw.toUpperCase(Locale.FRENCH);
            return Component.literal(up.endsWith("!") || up.endsWith("?") ? up : up + " !");
        }
        if (d.decret == MIROIR) return Component.literal(new StringBuilder(raw).reverse().toString());
        return null;
    }


    private static void feuxSalve(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            ServerLevel sl = p.serverLevel();
            RandomSource r = sl.random;
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            CompoundTag fw = rocket.getOrCreateTagElement("Fireworks");
            fw.putByte("Flight", (byte) (1 + r.nextInt(2)));
            CompoundTag ex = new CompoundTag();
            ex.putByte("Type", (byte) r.nextInt(5));
            int[][] palettes = { { 0xF3A927, 0xE05CC0 }, { 0x7A5CC8, 0x49B4B4 }, { 0x5FCF6A, 0xF3A927 }, { 0xE05CC0, 0x49B4B4 } };
            ex.putIntArray("Colors", palettes[r.nextInt(palettes.length)]);
            ex.putBoolean("Flicker", r.nextBoolean());
            ex.putBoolean("Trail", r.nextBoolean());
            ListTag exs = new ListTag();
            exs.add(ex);
            fw.put("Explosions", exs);
            sl.addFreshEntity(new FireworkRocketEntity(sl, p.getX() + r.nextInt(5) - 2, p.getY() + 1, p.getZ() + r.nextInt(5) - 2, rocket));
        }
    }

    private static void poulets(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            ServerLevel sl = p.serverLevel();
            RandomSource r = sl.random;
            List<? extends Chicken> proches = sl.getEntities(EntityTypeTest.forClass(Chicken.class),
                    p.getBoundingBox().inflate(32), c -> c.getTags().contains(TAG_POULET));
            if (proches.size() >= 10) continue;
            for (int i = 0; i < 2; i++) {
                Chicken c = EntityType.CHICKEN.create(sl);
                if (c == null) continue;
                double x = p.getX() + r.nextInt(17) - 8, z = p.getZ() + r.nextInt(17) - 8;
                c.moveTo(x, p.getY() + 12 + r.nextInt(6), z, r.nextFloat() * 360f, 0);
                c.addTag(TAG_POULET);
                sl.addFreshEntity(c);
            }
            sl.playSound(null, p.blockPosition(), SoundEvents.CHICKEN_AMBIENT, SoundSource.NEUTRAL, 1f, 0.9f);
        }
    }

    private static void dissipePoulets(MinecraftServer server) {
        for (ServerLevel sl : server.getAllLevels())
            for (Chicken c : new ArrayList<>(sl.getEntities(EntityTypeTest.forClass(Chicken.class),
                    ch -> ch.getTags().contains(TAG_POULET)))) {
                sl.sendParticles(ParticleTypes.POOF, c.getX(), c.getY() + 0.3, c.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
                c.discard();
            }
    }

    private static void livraison(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            RandomSource r = p.serverLevel().random;
            Object[] pick = LIVRAISON_LOOT[r.nextInt(LIVRAISON_LOOT.length)];
            ItemStack s = new ItemStack((net.minecraft.world.item.Item) pick[0], (Integer) pick[1]);
            String nom = s.getHoverName().getString();
            if (!p.getInventory().add(s)) p.drop(s, false);
            p.displayClientMessage(Component.literal("📦 §7Livraison municipale : §f" + pick[1] + "× " + nom
                    + " §8(le maire a mal rempli le bon de commande)"), false);
            p.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8f, 0.7f);
        }
    }

    private static void remaniement(MinecraftServer server) {
        List<ServerPlayer> ps = new ArrayList<>(server.getPlayerList().getPlayers());
        record Pose(ServerLevel level, Vec3 pos, float yaw, float pitch) {}
        Collections.shuffle(ps);
        List<Pose> poses = new ArrayList<>();
        for (ServerPlayer p : ps) poses.add(new Pose(p.serverLevel(), p.position(), p.getYRot(), p.getXRot()));
        for (int i = 0; i < ps.size(); i++) {
            ServerPlayer p = ps.get(i);
            Pose cible = poses.get((i + 1) % poses.size());
            p.serverLevel().sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1, p.getZ(), 30, 0.3, 0.6, 0.3, 0.1);
            p.teleportTo(cible.level(), cible.pos().x, cible.pos().y, cible.pos().z, cible.yaw(), cible.pitch());
            cible.level().playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 0.8f);
            p.displayClientMessage(Component.literal("🔀 §dTu as été remanié·e ! Bonne chance."), false);
        }
    }

    private static void designeConsul(MinecraftServer server, NexusElectionData d, ServerPlayer lanceur) {
        List<ServerPlayer> ps = new ArrayList<>(server.getPlayerList().getPlayers());
        ps.removeIf(p -> p.getUUID().equals(lanceur.getUUID()));
        if (ps.isEmpty()) ps.add(lanceur);
        ServerPlayer elu = ps.get(server.overworld().random.nextInt(ps.size()));
        d.consul = elu.getUUID();
        d.consulName = elu.getScoreboardName();
        d.consulFin = System.currentTimeMillis() + 24 * 3600_000L;
        Scoreboard sb = server.getScoreboard();
        PlayerTeam team = sb.getPlayerTeam(TEAM_CONSUL);
        if (team == null) team = sb.addPlayerTeam(TEAM_CONSUL);
        team.setPlayerPrefix(Component.literal("[Consul] ").withStyle(ChatFormatting.LIGHT_PURPLE));
        team.setColor(ChatFormatting.LIGHT_PURPLE);
        sb.addPlayerToTeam(elu.getScoreboardName(), team);
        ItemStack couronne = new ItemStack(Items.GOLDEN_HELMET);
        couronne.setHoverName(Component.literal("Couronne du Consul").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        couronne.enchant(Enchantments.UNBREAKING, 1);
        if (!elu.getInventory().add(couronne)) elu.drop(couronne, false);
        NexusElection.broadcast(server, Component.literal("👑 Le sort a désigné ").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal(elu.getScoreboardName()).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" Consul d'un jour : le PROCHAIN décret lui appartient ! (24 h max)").withStyle(ChatFormatting.LIGHT_PURPLE)));
        elu.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1.2f);
        d.setDirty();
    }

    private static void retireConsul(MinecraftServer server, NexusElectionData d, boolean annonce) {
        if (d.consul == null) return;
        Scoreboard sb = server.getScoreboard();
        PlayerTeam team = sb.getPlayerTeam(TEAM_CONSUL);
        if (team != null)
            for (String m : team.getPlayers().toArray(new String[0])) sb.removePlayerFromTeam(m, team);
        if (annonce)
            NexusElection.broadcast(server, Component.literal("👑 Le consulat de " + d.consulName + " expire sans décret… dommage.").withStyle(ChatFormatting.GRAY));
        d.consul = null;
        d.consulName = "";
        d.consulFin = 0;
        d.setDirty();
    }

    private static void attribueTitre(MinecraftServer server, ServerPlayer p) {
        if (titresPool.isEmpty()) {
            Collections.addAll(titresPool, TITRES_NOMS);
            Collections.shuffle(titresPool);
        }
        String titre = titresPool.remove(titresPool.size() - 1);
        ChatFormatting couleur = TITRES_COULEURS[server.overworld().random.nextInt(TITRES_COULEURS.length)];
        Scoreboard sb = server.getScoreboard();
        PlayerTeam team = sb.addPlayerTeam(TEAM_TITRE_PREFIX + (titreSeq++));
        team.setPlayerPrefix(Component.literal("[" + titre + "] ").withStyle(couleur));
        team.setColor(couleur);
        sb.addPlayerToTeam(p.getScoreboardName(), team);
        p.displayClientMessage(Component.literal("📜 Tu es désormais §l" + titre + "§r. Porte-le avec fierté."), false);
    }

    /** Vide les équipes du Bal masqué et des Titres, puis redonne son préfixe au maire. */
    private static void nettoieEquipes(MinecraftServer server) {
        Scoreboard sb = server.getScoreboard();
        for (PlayerTeam team : new ArrayList<>(sb.getPlayerTeams())) {
            String n = team.getName();
            if (!n.startsWith(TEAM_TITRE_PREFIX) && !n.equals(NexusBalMasque.TEAM)) continue;
            for (String m : team.getPlayers().toArray(new String[0])) sb.removePlayerFromTeam(m, team);
            sb.removePlayerTeam(team);
        }
        NexusElection.reapplyMayorTitle(server);
    }


    /** Clic sur le Pupitre : le maire (décret disponible) tire 3 cartes ; sneak ou spectateur = écran d'info. */
    public static void utilisePupitre(ServerPlayer sp, net.minecraft.core.BlockPos pos) {
        if (sp.isShiftKeyDown()) { openPupitre(sp); return; }
        MinecraftServer server = sp.server;
        NexusElectionData d = NexusElectionData.get(server);
        long now = System.currentTimeMillis();
        boolean estMaire = d.mayor != null && d.mayor.equals(sp.getUUID());
        boolean estConsul = d.consul != null && d.consul.equals(sp.getUUID());
        boolean dispo = (estMaire || estConsul) && d.decret < 0
                && (estConsul || (d.consul == null && now >= d.decretProchain));
        if (dispo) lanceDraft(server, sp, pos);
        else openPupitre(sp);
    }

    /** Le tirage : 3 décrets distincts au hasard (jamais la Roulette) jaillissent au-dessus du Pupitre. */
    private static void lanceDraft(MinecraftServer server, ServerPlayer sp, net.minecraft.core.BlockPos pos) {
        ServerLevel sl = sp.serverLevel();
        if (!sl.getEntitiesOfClass(DecretCarteEntity.class,
                new net.minecraft.world.phys.AABB(pos).inflate(8)).isEmpty()) {
            sp.displayClientMessage(Component.literal("§e✋ Choisis l'une des cartes qui flottent ! §7(sneak-clic : consulter)"), false);
            return;
        }
        List<Integer> pool = new ArrayList<>();
        for (Def def : DEFS) if (def.id() != ROULETTE) pool.add(def.id());
        Collections.shuffle(pool, new java.util.Random(sl.random.nextLong()));
        net.minecraft.world.phys.Vec3 centre = net.minecraft.world.phys.Vec3.atCenterOf(pos);
        net.minecraft.world.phys.Vec3 vers = new net.minecraft.world.phys.Vec3(
                sp.getX() - centre.x, 0, sp.getZ() - centre.z).normalize();
        net.minecraft.world.phys.Vec3 perp = new net.minecraft.world.phys.Vec3(-vers.z, 0, vers.x);
        for (int i = 0; i < 3; i++) {
            Def def = DEFS.get(pool.get(i));
            DecretCarteEntity carte = NexusMod.DECRET_CARTE.get().create(sl);
            if (carte == null) continue;
            double lat = (i - 1) * 1.25;
            carte.setDecret(def.id());
            carte.moveTo(centre.x + vers.x * 0.4 + perp.x * lat, centre.y + 1.2, centre.z + vers.z * 0.4 + perp.z * lat, 0, 0);
            carte.setCustomName(Component.literal(def.emoji() + " " + def.nom()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            carte.setCustomNameVisible(true);
            carte.setGlowingTag(true);
            sl.addFreshEntity(carte);
            sl.sendParticles(ParticleTypes.ENCHANT, carte.getX(), carte.getY() + 0.5, carte.getZ(), 25, 0.3, 0.4, 0.3, 0.6);
        }
        sl.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.2f, 0.8f);
        sl.playSound(null, pos, SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.BLOCKS, 0.8f, 1.4f);
        NexusElection.broadcast(server, Component.literal("📜 " + sp.getScoreboardName()
                + " consulte le registre municipal… §eTrois décrets s'offrent à lui !").withStyle(ChatFormatting.GOLD));
        sp.displayClientMessage(Component.literal("§6Clique la carte de ton choix — tu as 60 secondes."), false);
    }

    /** Le maire (ou Consul) clique une carte : le décret est proclamé, les autres cartes se dissipent. */
    public static void choisitCarte(ServerPlayer sp, DecretCarteEntity carte) {
        MinecraftServer server = sp.server;
        NexusElectionData d = NexusElectionData.get(server);
        boolean estMaire = d.mayor != null && d.mayor.equals(sp.getUUID());
        boolean estConsul = d.consul != null && d.consul.equals(sp.getUUID());
        if (!estMaire && !estConsul) {
            sp.displayClientMessage(Component.literal("§cSeul le maire choisit son décret."), true);
            return;
        }
        int id = carte.getDecret();
        ServerLevel sl = (ServerLevel) carte.level();
        for (DecretCarteEntity c : sl.getEntitiesOfClass(DecretCarteEntity.class, carte.getBoundingBox().inflate(8))) {
            sl.sendParticles(ParticleTypes.POOF, c.getX(), c.getY() + 0.4, c.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
            if (c != carte) c.discard();
        }
        sl.sendParticles(ParticleTypes.ENCHANT, carte.getX(), carte.getY() + 0.5, carte.getZ(), 40, 0.3, 0.5, 0.3, 1.0);
        carte.discard();
        lance(server, sp, id);
    }

    /** Ouvre l'écran du Pupitre chez le joueur, avec un instantané de l'état. */
    public static void openPupitre(ServerPlayer sp) {
        NexusElectionData d = NexusElectionData.get(sp.server);
        long now = System.currentTimeMillis();
        boolean estMaire = d.mayor != null && d.mayor.equals(sp.getUUID());
        boolean estConsul = d.consul != null && d.consul.equals(sp.getUUID());
        long cooldown = estConsul ? 0 : Math.max(0, d.decretProchain - now);
        NexusNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> sp),
                new OpenPupitrePacket(estMaire || estConsul, d.decret,
                        d.decret >= 0 ? Math.max(0, d.decretFin - now) : 0, cooldown,
                        d.decretPar == null ? "" : d.decretPar,
                        d.mayorName == null ? "" : d.mayorName,
                        d.consulName == null ? "" : d.consulName,
                        new ArrayList<>(d.decretHistorique)));
    }

    static String fmtMs(long ms) {
        long min = Math.max(0, ms) / 60_000L;
        if (min < 1) return "moins d'une minute";
        if (min < 60) return min + " min";
        return (min / 60) + " h " + (min % 60 > 0 ? String.format("%02d min", min % 60) : "").trim();
    }
}
