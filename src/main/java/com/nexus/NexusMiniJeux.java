package com.nexus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/** Journée mini-jeux : Spleef, La Traque (loup glacé) et la Guerre des couleurs.
 *  Aucun nouveau bloc/item/entité/packet : tout est vanilla côté logique serveur,
 *  donc un client à jour reste compatible avec un serveur qui ne l'est pas encore.
 *  /minijeu join|leave|status (tous) · /minijeu start <jeu>|stop (admin). */
public final class NexusMiniJeux {
    public static final int AUCUN = 0, SPLEEF = 1, TRAQUE = 2, COULEURS = 3, SUMO = 4, NEIGE = 5, COLLINE = 6;
    private static final String[] NOMS = { "?", "❄ Spleef", "👾 La Traque", "🎨 Guerre des couleurs",
            "🥊 Sumo", "☃ Bataille de boules de neige", "👑 Roi de la Colline" };

    private static int jeu = AUCUN;
    private static int phase = 0;
    private static final Set<UUID> inscrits = new LinkedHashSet<>();
    private static final Set<UUID> vivants = new HashSet<>();
    private static final List<UUID> elimines = new ArrayList<>();
    private static BlockPos centre;
    private static ServerLevel monde;
    private static int compteARebours = 0;
    private static long finPartie = 0;
    private static long dureeTicks = 0;
    private static ServerBossEvent barre;

    private static final Set<Long> neige = new HashSet<>();
    private static int yPlateforme;
    private static final String PELLE_NOM = "Pelle de Spleef";

    private static final Set<UUID> glitchs = new HashSet<>();
    private static final Map<UUID, Integer> horsZone = new HashMap<>();
    private static final Set<UUID> mobsTraque = new HashSet<>();
    private static boolean traqueSolo = false;
    private static final int ZONE_TRAQUE = 48;
    private static final String TAG_MOB = "nexus_mj_mob";
    private static final String TAG_BONUS = "nexus_mj_bonus";
    private static final Set<UUID> bouclier = new HashSet<>();
    private static int prochainBonus = 0;
    private static long derniereConversion = 0;
    private static final Object[][] BONUS = {
            { Items.FEATHER, "Plume de célérité" },
            { Items.SUGAR, "Poudre d'invisibilité" },
            { Items.RABBIT_FOOT, "Patte de lapin" },
            { Items.ICE, "Cœur de givre" },
            { Items.TOTEM_OF_UNDYING, "Seconde chance" } };

    private static final Map<UUID, Boolean> enAir = new HashMap<>();

    private static final String BATON_SUMO = "Bâton de Sumo";
    private static final String BATON_ROI = "Bâton du Roi";
    private static final String BOULE_NOM = "Boule de bataille";
    private static final Map<UUID, Integer> colline = new HashMap<>();
    private static final int COLLINE_OBJECTIF = 60, COLLINE_RAYON = 3;

    private static final Map<Long, BlockState> peint = new HashMap<>();
    private static final Set<UUID> rouges = new HashSet<>(), bleus = new HashSet<>();
    private static int scoreRouge = 0, scoreBleu = 0;
    private static List<Map.Entry<Long, BlockState>> aRestaurer = null;
    private static int restIdx = 0;
    private static final int PEINTURE_MAX = 20000;

    private NexusMiniJeux() {}


    public static void join(ServerPlayer p) {
        if (jeu != AUCUN) { msg(p, "§cUne partie est déjà en cours."); return; }
        if (inscrits.add(p.getUUID())) {
            annonce(p.server, "§a🎮 " + p.getScoreboardName() + " s'inscrit aux mini-jeux ! §7(" + inscrits.size() + " inscrits)");
            p.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 1f, 1.4f);
        } else msg(p, "§7Tu es déjà inscrit.");
    }

    public static void leave(ServerPlayer p) {
        if (inscrits.remove(p.getUUID())) {
            msg(p, "§7Désinscrit.");
            if (jeu != AUCUN) retireDuJeu(p.server, p.getUUID());
        } else msg(p, "§7Tu n'étais pas inscrit.");
    }

    public static void status(ServerPlayer p) {
        if (jeu == AUCUN) msg(p, "§7Aucune partie. Inscrits : §f" + inscrits.size() + " §7(/minijeu join)");
        else msg(p, "§6" + NOMS[jeu] + " §7en cours : " + vivants.size() + " en lice.");
    }

    public static void start(ServerPlayer admin, int type) {
        if (jeu != AUCUN) { msg(admin, "§cUne partie est déjà en cours (/minijeu stop)."); return; }
        inscrits.removeIf(u -> admin.server.getPlayerList().getPlayer(u) == null);
        if (inscrits.isEmpty()) { msg(admin, "§cAucun inscrit. (/minijeu join)"); return; }
        jeu = type;
        phase = 1;
        compteARebours = 120;
        centre = admin.blockPosition();
        monde = admin.serverLevel();
        vivants.clear(); vivants.addAll(inscrits);
        elimines.clear();
        switch (type) {
            case SPLEEF -> prepareSpleef(admin.server);
            case TRAQUE -> annonce(admin.server, "§5👾 §lLA TRAQUE §r§7: restez dans les §f" + ZONE_TRAQUE + " blocs§7 autour d'ici. L'un de vous va… changer.");
            case COULEURS -> prepareCouleurs(admin.server);
            case SUMO -> prepareSumo(admin.server);
            case NEIGE -> prepareNeige(admin.server);
            case COLLINE -> prepareColline(admin.server);
        }
        annonce(admin.server, "§6" + NOMS[type] + " §ecommence dans 5 secondes !");
    }

    public static void stop(MinecraftServer server) {
        if (jeu == AUCUN) return;
        annonce(server, "§7Partie interrompue par un admin.");
        nettoie(server, false);
    }


    private static void prepareSpleef(MinecraftServer server) {
        yPlateforme = centre.getY() - 1;
        neige.clear();
        int r = 12;
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) continue;
                BlockPos p = new BlockPos(centre.getX() + dx, yPlateforme, centre.getZ() + dz);
                if (monde.getBlockState(p).canBeReplaced()) {
                    monde.setBlock(p, Blocks.SNOW_BLOCK.defaultBlockState(), 2);
                    neige.add(p.asLong());
                }
            }
        int i = 0, n = inscrits.size();
        for (UUID u : inscrits) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p == null) continue;
            double a = Math.PI * 2 * i++ / Math.max(1, n);
            p.teleportTo(monde, centre.getX() + 0.5 + Math.cos(a) * 8, yPlateforme + 1, centre.getZ() + 0.5 + Math.sin(a) * 8, (float) Math.toDegrees(a) + 90f, 0);
            ItemStack pelle = new ItemStack(Items.DIAMOND_SHOVEL);
            pelle.enchant(Enchantments.BLOCK_EFFICIENCY, 5);
            pelle.enchant(Enchantments.UNBREAKING, 3);
            pelle.setHoverName(Component.literal(PELLE_NOM).withStyle(ChatFormatting.AQUA));
            if (!p.getInventory().add(pelle)) p.drop(pelle, false);
        }
    }

    private static void prepareCouleurs(MinecraftServer server) {
        rouges.clear(); bleus.clear();
        peint.clear(); scoreRouge = 0; scoreBleu = 0;
        List<UUID> liste = new ArrayList<>(inscrits);
        Collections.shuffle(liste);
        Scoreboard sb = server.getScoreboard();
        PlayerTeam tr = equipe(sb, "nexus_mj_r", ChatFormatting.RED, "§c■ ");
        PlayerTeam tb = equipe(sb, "nexus_mj_b", ChatFormatting.BLUE, "§9■ ");
        for (int i = 0; i < liste.size(); i++) {
            ServerPlayer p = server.getPlayerList().getPlayer(liste.get(i));
            if (p == null) continue;
            if (i % 2 == 0) { rouges.add(p.getUUID()); sb.addPlayerToTeam(p.getScoreboardName(), tr); titre(p, "§c■ ÉQUIPE ROUGE", "§7Peins le sol en marchant !"); }
            else { bleus.add(p.getUUID()); sb.addPlayerToTeam(p.getScoreboardName(), tb); titre(p, "§9■ ÉQUIPE BLEUE", "§7Peins le sol en marchant !"); }
        }
    }

    private static void donneOutil(ServerPlayer p, net.minecraft.world.item.Item item, String nom,
                                   net.minecraft.world.item.enchantment.Enchantment ench, int niveau) {
        ItemStack outil = new ItemStack(item);
        if (ench != null) outil.enchant(ench, niveau);
        outil.setHoverName(Component.literal(nom).withStyle(ChatFormatting.AQUA));
        if (!p.getInventory().add(outil)) p.drop(outil, false);
    }

    /** Sumo : plateforme de pierre lisse INDESTRUCTIBLE au-dessus du vide + bâton Recul II. */
    private static void prepareSumo(MinecraftServer server) {
        yPlateforme = centre.getY() - 1;
        neige.clear();
        int r = 9;
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) continue;
                BlockPos p = new BlockPos(centre.getX() + dx, yPlateforme, centre.getZ() + dz);
                if (monde.getBlockState(p).canBeReplaced()) {
                    monde.setBlock(p, Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                    neige.add(p.asLong());
                }
            }
        int i = 0, n = inscrits.size();
        for (UUID u : inscrits) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p == null) continue;
            double a = Math.PI * 2 * i++ / Math.max(1, n);
            p.teleportTo(monde, centre.getX() + 0.5 + Math.cos(a) * 6, yPlateforme + 1, centre.getZ() + 0.5 + Math.sin(a) * 6, (float) Math.toDegrees(a) + 90f, 0);
            donneOutil(p, Items.STICK, BATON_SUMO, Enchantments.KNOCKBACK, 2);
        }
    }

    /** Boules de neige : 2 équipes, munitions infinies, une touche = gelé. */
    private static void prepareNeige(MinecraftServer server) {
        rouges.clear(); bleus.clear();
        List<UUID> liste = new ArrayList<>(inscrits);
        Collections.shuffle(liste);
        Scoreboard sb = server.getScoreboard();
        PlayerTeam tr = equipe(sb, "nexus_mj_r", ChatFormatting.RED, "§c☃ ");
        PlayerTeam tb = equipe(sb, "nexus_mj_b", ChatFormatting.BLUE, "§9☃ ");
        for (int i = 0; i < liste.size(); i++) {
            ServerPlayer p = server.getPlayerList().getPlayer(liste.get(i));
            if (p == null) continue;
            if (i % 2 == 0) { rouges.add(p.getUUID()); sb.addPlayerToTeam(p.getScoreboardName(), tr); titre(p, "§c☃ ÉQUIPE ROUGE", "§7Une touche et c'est gelé !"); }
            else { bleus.add(p.getUUID()); sb.addPlayerToTeam(p.getScoreboardName(), tb); titre(p, "§9☃ ÉQUIPE BLEUE", "§7Une touche et c'est gelé !"); }
        }
    }

    /** Roi de la Colline : la zone est au point de lancement, bâton Recul I pour déloger. */
    private static void prepareColline(MinecraftServer server) {
        colline.clear();
        for (UUID u : inscrits) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p != null) donneOutil(p, Items.STICK, BATON_ROI, Enchantments.KNOCKBACK, 1);
        }
        annonce(server, "§6👑 §lROI DE LA COLLINE §r§7: reste dans le cercle doré pour marquer. §e" + COLLINE_OBJECTIF + " s§7 pour gagner. Seul dans la zone, sinon c'est contesté !");
    }

    private static PlayerTeam equipe(Scoreboard sb, String nom, ChatFormatting couleur, String prefix) {
        PlayerTeam t = sb.getPlayerTeam(nom);
        if (t == null) t = sb.addPlayerTeam(nom);
        t.setColor(couleur);
        t.setPlayerPrefix(Component.literal(prefix));
        t.setAllowFriendlyFire(false);
        return t;
    }


    public static void tick(MinecraftServer server) {
        if (jeu == AUCUN) return;

        if (phase == 3) {
            for (int i = 0; i < 400 && aRestaurer != null && restIdx < aRestaurer.size(); i++, restIdx++) {
                var e = aRestaurer.get(restIdx);
                monde.setBlock(BlockPos.of(e.getKey()), e.getValue(), 2);
            }
            if (aRestaurer == null || restIdx >= aRestaurer.size()) resetTotal();
            return;
        }

        if (phase == 1) {
            compteARebours--;
            if (compteARebours == 60 || compteARebours == 40 || compteARebours == 20)
                titreTous(server, "§e" + (compteARebours / 20), "§6" + NOMS[jeu]);
            if (compteARebours <= 0) go(server);
            return;
        }

        long reste = finPartie - monde.getGameTime();
        if (barre != null) {
            barre.setProgress(Math.max(0f, reste / (float) dureeTicks));
            barre.setName(Component.literal(nomBarre(reste)));
        }
        if (reste <= 0) { finTemps(server); return; }

        switch (jeu) {
            case SPLEEF -> {
                if (reste == dureeTicks / 2) retrecit(server, 9);
                if (reste == dureeTicks / 4) retrecit(server, 6);
                for (UUID u : new ArrayList<>(vivants)) {
                    ServerPlayer p = server.getPlayerList().getPlayer(u);
                    if (p == null) { retireDuJeu(server, u); continue; }
                    if (p.getY() < yPlateforme - 5) elimine(server, p);
                }
                if (vivants.size() <= (inscrits.size() > 1 ? 1 : 0)) finSpleef(server);
            }
            case TRAQUE -> {
                if (monde.getGameTime() % 40 == 0)
                    for (UUID u : glitchs) {
                        ServerPlayer g = server.getPlayerList().getPlayer(u);
                        if (g != null) g.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, true, false, false));
                    }
                if (monde.getGameTime() % 10 == 0)
                    for (UUID u : glitchs) {
                        ServerPlayer g = server.getPlayerList().getPlayer(u);
                        if (g != null) monde.sendParticles(ParticleTypes.PORTAL, g.getX(), g.getY() + 0.4, g.getZ(), 3, 0.15, 0.2, 0.15, 0.02);
                    }
                if (monde.getGameTime() % 40 == 0)
                    for (UUID u : mobsTraque) {
                        if (monde.getEntity(u) instanceof GlitchMob m && m.blockPosition().distSqr(centre) > (long) ZONE_TRAQUE * ZONE_TRAQUE)
                            m.teleportTo(centre.getX() + 0.5, centre.getY(), centre.getZ() + 0.5);
                    }
                if (monde.getGameTime() % 600 == 0 && !vivants.isEmpty()) {
                    annonce(server, "§5📡 §dImpulsion radar : les survivants sont révélés !");
                    for (UUID u : vivants) {
                        ServerPlayer p = server.getPlayerList().getPlayer(u);
                        if (p != null) p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false, false));
                    }
                }
                if (monde.getGameTime() - derniereConversion > 900) {
                    derniereConversion = monde.getGameTime();
                    annonce(server, "§5👾 §c§lLE GLITCH ENRAGE ! §r§7(Vitesse II pendant 10 s)");
                    for (UUID u : glitchs) {
                        ServerPlayer g = server.getPlayerList().getPlayer(u);
                        if (g != null) g.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1, false, false, true));
                    }
                    for (UUID u : mobsTraque)
                        if (monde.getEntity(u) instanceof GlitchMob m)
                            m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1, false, false, true));
                }
                if (--prochainBonus <= 0) {
                    prochainBonus = 500 + monde.random.nextInt(300);
                    spawnBonus(server);
                }
                for (UUID u : new ArrayList<>(vivants)) {
                    ServerPlayer p = server.getPlayerList().getPlayer(u);
                    if (p == null) { retireDuJeu(server, u); continue; }
                    if (p.blockPosition().distSqr(centre) > (long) ZONE_TRAQUE * ZONE_TRAQUE) {
                        int t = horsZone.merge(u, 1, Integer::sum);
                        if (t % 20 == 1) titre(p, "§c⚠ REVIENS DANS LA ZONE", "§7" + (5 - t / 20) + " s avant conversion !");
                        if (t > 100) convertit(server, p);
                    } else horsZone.remove(u);
                }
                if (vivants.isEmpty()) finTraque(server, true);
            }
            case COULEURS -> {
                for (UUID u : vivants) {
                    ServerPlayer p = server.getPlayerList().getPlayer(u);
                    if (p == null) continue;
                    boolean rouge = rouges.contains(u);
                    if (!rouge && !bleus.contains(u)) continue;
                    if (!p.onGround()) { enAir.put(u, true); continue; }
                    BlockPos sous = BlockPos.containing(p.getX(), p.getY() - 0.6, p.getZ());
                    if (Boolean.TRUE.equals(enAir.get(u))) {
                        enAir.put(u, false);
                        for (int dx = -1; dx <= 1; dx++)
                            for (int dz = -1; dz <= 1; dz++)
                                peint(monde, sous.offset(dx, 0, dz), rouge);
                        monde.playSound(null, sous, SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 0.7f, rouge ? 0.8f : 1.2f);
                    } else {
                        peint(monde, sous, rouge);
                    }
                }
            }
            case SUMO -> {
                for (UUID u : new ArrayList<>(vivants)) {
                    ServerPlayer p = server.getPlayerList().getPlayer(u);
                    if (p == null) { retireDuJeu(server, u); continue; }
                    if (p.getY() < yPlateforme - 4) elimine(server, p);
                }
                if (vivants.size() <= (inscrits.size() > 1 ? 1 : 0)) finSumo(server);
            }
            case NEIGE -> {
                if (monde.getGameTime() % 20 == 0)
                    for (UUID u : vivants) {
                        ServerPlayer p = server.getPlayerList().getPlayer(u);
                        if (p == null) continue;
                        int n = 0;
                        var inv = p.getInventory();
                        for (int i = 0; i < inv.getContainerSize(); i++)
                            if (inv.getItem(i).is(Items.SNOWBALL) && BOULE_NOM.equals(inv.getItem(i).getHoverName().getString()))
                                n += inv.getItem(i).getCount();
                        if (n < 8) {
                            ItemStack boules = new ItemStack(Items.SNOWBALL, 8 - n);
                            boules.setHoverName(Component.literal(BOULE_NOM).withStyle(ChatFormatting.AQUA));
                            if (!p.getInventory().add(boules)) p.drop(boules, false);
                        }
                    }
                for (UUID u : new ArrayList<>(vivants)) {
                    ServerPlayer p = server.getPlayerList().getPlayer(u);
                    if (p == null) { retireDuJeu(server, u); continue; }
                    if (p.blockPosition().distSqr(centre) > (long) ZONE_TRAQUE * ZONE_TRAQUE) {
                        int t = horsZone.merge(u, 1, Integer::sum);
                        if (t % 20 == 1) titre(p, "§c⚠ REVIENS DANS LA ZONE", "§7" + (5 - t / 20) + " s avant d'être gelé !");
                        if (t > 100) gele(server, p, null);
                    } else horsZone.remove(u);
                }
                boolean rougesVivants = vivants.stream().anyMatch(rouges::contains);
                boolean bleusVivants = vivants.stream().anyMatch(bleus::contains);
                if (!rougesVivants || !bleusVivants) finNeige(server);
            }
            case COLLINE -> {
                if (monde.getGameTime() % 8 == 0)
                    for (int i = 0; i < 14; i++) {
                        double a = Math.PI * 2 * i / 14;
                        monde.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1f, 0.85f, 0.2f), 1.1f),
                                centre.getX() + 0.5 + Math.cos(a) * COLLINE_RAYON, centre.getY() + 0.2, centre.getZ() + 0.5 + Math.sin(a) * COLLINE_RAYON, 1, 0, 0.1, 0, 0);
                    }
                if (monde.getGameTime() % 20 == 0) {
                    List<ServerPlayer> dedans = new ArrayList<>();
                    for (UUID u : vivants) {
                        ServerPlayer p = server.getPlayerList().getPlayer(u);
                        if (p == null) continue;
                        double dx = p.getX() - centre.getX() - 0.5, dz = p.getZ() - centre.getZ() - 0.5;
                        if (dx * dx + dz * dz < COLLINE_RAYON * COLLINE_RAYON && Math.abs(p.getY() - centre.getY()) < 4)
                            dedans.add(p);
                    }
                    if (dedans.size() == 1) {
                        ServerPlayer roi = dedans.get(0);
                        int s = colline.merge(roi.getUUID(), 1, Integer::sum);
                        monde.sendParticles(ParticleTypes.HAPPY_VILLAGER, roi.getX(), roi.getY() + 1, roi.getZ(), 2, 0.2, 0.3, 0.2, 0.01);
                        if (s == COLLINE_OBJECTIF) { finColline(server, roi); return; }
                        if (s == COLLINE_OBJECTIF - 10)
                            annonce(server, "§6👑 " + roi.getScoreboardName() + " §eest à §c10 secondes§e de la couronne !");
                    } else if (dedans.size() > 1 && monde.getGameTime() % 100 == 0) {
                        annonce(server, "§7⚔ La colline est §ccontestée§7 (" + dedans.size() + " prétendants) — personne ne marque !");
                    }
                }
            }
        }
    }

    /** Spleef : fait fondre l'anneau extérieur de la plateforme. */
    private static void retrecit(MinecraftServer server, int rayon) {
        annonce(server, "§b❄ §lLA PLATEFORME RÉTRÉCIT ! §r§7(rayon " + rayon + ")");
        for (long l : new ArrayList<>(neige)) {
            BlockPos p = BlockPos.of(l);
            int dx = p.getX() - centre.getX(), dz = p.getZ() - centre.getZ();
            if (dx * dx + dz * dz > rayon * rayon) {
                monde.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                monde.sendParticles(ParticleTypes.SNOWFLAKE, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, 0.3, 0.2, 0.3, 0.02);
                neige.remove(l);
            }
        }
        monde.playSound(null, centre, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.5f, 1.4f);
    }

    private static void go(MinecraftServer server) {
        phase = 2;
        dureeTicks = jeu == SPLEEF || jeu == SUMO ? 20 * 240 : jeu == COLLINE ? 20 * 360 : 20 * 180;
        finPartie = monde.getGameTime() + dureeTicks;
        titreTous(server, "§a§lGO !", "§6" + NOMS[jeu]);
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1f, 1.6f);
        barre = new ServerBossEvent(Component.literal(NOMS[jeu]),
                jeu == COULEURS ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        for (UUID u : inscrits) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p != null) barre.addPlayer(p);
        }
        if (jeu == TRAQUE) {
            derniereConversion = monde.getGameTime();
            prochainBonus = 400;
            bouclier.clear();
            traqueSolo = vivants.size() == 1;
            if (traqueSolo) {
                spawnTraqueurs(server, 3);
                annonce(server, "§5👾 §lMODE SURVIE §r§7: trois Échos ont flairé une proie. §eSurvis 3 minutes !");
            } else {
                List<UUID> l = new ArrayList<>(vivants);
                ServerPlayer g = server.getPlayerList().getPlayer(l.get(monde.random.nextInt(l.size())));
                if (g != null) {
                    convertit(server, g);
                    g.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 6, false, false, true));
                    g.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0, false, false, false));
                    for (UUID u : vivants) {
                        ServerPlayer p = server.getPlayerList().getPlayer(u);
                        if (p != null) titre(p, "§c§lFUYEZ !", "§7Le Glitch se libère dans 10 secondes…");
                    }
                }
            }
        }
    }

    /** Mode survie : des GlitchMobs rapides qui ne lâchent jamais leur proie. */
    private static void spawnTraqueurs(MinecraftServer server, int n) {
        for (int i = 0; i < n; i++) {
            GlitchMob m = NexusMod.GLITCH.get().create(monde);
            if (m == null) continue;
            double a = Math.PI * 2 * i / n;
            m.moveTo(centre.getX() + 0.5 + Math.cos(a) * 12, centre.getY(), centre.getZ() + 0.5 + Math.sin(a) * 12, 0, 0);
            m.addTag(TAG_MOB);
            m.setPersistenceRequired();
            var speed = m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.setBaseValue(0.33);
            m.setGlowingTag(true);
            monde.sendParticles(ParticleTypes.PORTAL, m.getX(), m.getY() + 1, m.getZ(), 20, 0.3, 0.5, 0.3, 0.2);
            monde.addFreshEntity(m);
            mobsTraque.add(m.getUUID());
        }
        monde.playSound(null, centre, SoundEvents.ENDERMAN_STARE, SoundSource.HOSTILE, 1.5f, 0.6f);
    }

    private static String nomBarre(long reste) {
        long s = Math.max(0, reste / 20);
        String temps = (s / 60) + ":" + String.format("%02d", s % 60);
        if (jeu == COULEURS) {
            int total = Math.max(1, scoreRouge + scoreBleu);
            return "§c■ " + (scoreRouge * 100 / total) + "%  §f" + temps + "  §9" + (scoreBleu * 100 / total) + "% ■";
        }
        if (jeu == TRAQUE) return "§5👾 La Traque §f" + temps + " §7· " + vivants.size() + " survivant(s)";
        if (jeu == SUMO) return "§6🥊 Sumo §f" + temps + " §7· " + vivants.size() + " sur la plateforme";
        if (jeu == NEIGE) {
            long r = vivants.stream().filter(rouges::contains).count(), b = vivants.stream().filter(bleus::contains).count();
            return "§c☃ " + r + "  §f" + temps + "  §9" + b + " ☃";
        }
        if (jeu == COLLINE) {
            var lead = colline.entrySet().stream().max(Map.Entry.comparingByValue()).orElse(null);
            String nom = lead == null ? "personne" : String.valueOf(NexusEconomyData.get(monde.getServer()).names.getOrDefault(lead.getKey(), "?"));
            int sec = lead == null ? 0 : lead.getValue();
            return "§6👑 " + nom + " §e" + sec + "/" + COLLINE_OBJECTIF + " s §f" + temps;
        }
        return "§b❄ Spleef §f" + temps + " §7· " + vivants.size() + " en lice";
    }


    /** Depuis NexusEvents.onBreak : gère la neige du Spleef. Renvoie true si l'event est consommé. */
    public static boolean onBreak(net.minecraftforge.event.level.BlockEvent.BreakEvent e) {
        if ((jeu != SPLEEF && jeu != SUMO) || !neige.contains(e.getPos().asLong())) return false;
        e.setCanceled(true);
        if (jeu == SUMO) return true;
        if (phase == 2 && e.getPlayer() instanceof ServerPlayer sp && vivants.contains(sp.getUUID())) {
            ((ServerLevel) e.getLevel()).destroyBlock(e.getPos(), false);
            neige.remove(e.getPos().asLong());
        }
        return true;
    }

    private static void elimine(MinecraftServer server, ServerPlayer p) {
        vivants.remove(p.getUUID());
        elimines.add(p.getUUID());
        horsZone.remove(p.getUUID());
        int bordX = centre.getX() + 18, bordZ = centre.getZ();
        int y = monde.getHeight(Heightmap.Types.MOTION_BLOCKING, bordX, bordZ);
        p.teleportTo(monde, bordX + 0.5, y, bordZ + 0.5, p.getYRot(), 0);
        annonce(server, "§c☠ " + p.getScoreboardName() + " est tombé ! §7(" + vivants.size() + " restants)");
        p.playNotifySound(SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1f, 0.8f);
    }

    private static void finSpleef(MinecraftServer server) {
        ServerPlayer gagnant = vivants.isEmpty() ? null : server.getPlayerList().getPlayer(vivants.iterator().next());
        if (gagnant != null) {
            titreTous(server, "§b§l" + gagnant.getScoreboardName(), "§eremporte le Spleef !");
            recompense(gagnant, 40);
        }
        List<UUID> podium = new ArrayList<>();
        if (gagnant != null) podium.add(gagnant.getUUID());
        for (int i = elimines.size() - 1; i >= 0 && podium.size() < 3; i--) podium.add(elimines.get(i));
        montrePodium(server, podium);
        nettoie(server, true);
    }


    /** Depuis NexusEvents (AttackEntityEvent) : un Glitch qui frappe un survivant le convertit. */
    public static boolean onAttack(ServerPlayer attaquant, net.minecraft.world.entity.Entity cible) {
        if (jeu != TRAQUE || phase != 2) return false;
        if (!glitchs.contains(attaquant.getUUID())) return false;
        if (!(cible instanceof ServerPlayer sp) || !vivants.contains(sp.getUUID())) return true;
        convertit(attaquant.server, sp);
        return true;
    }

    /** Fait apparaître un bonus lumineux à une position aléatoire de la zone. */
    private static void spawnBonus(MinecraftServer server) {
        Object[] type = BONUS[monde.random.nextInt(BONUS.length)];
        double a = monde.random.nextDouble() * Math.PI * 2;
        double dist = 8 + monde.random.nextDouble() * (ZONE_TRAQUE - 14);
        int bx = (int) Math.round(centre.getX() + Math.cos(a) * dist);
        int bz = (int) Math.round(centre.getZ() + Math.sin(a) * dist);
        int by = monde.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
        ItemStack stack = new ItemStack((net.minecraft.world.item.Item) type[0]);
        stack.setHoverName(Component.literal((String) type[1]).withStyle(ChatFormatting.LIGHT_PURPLE));
        var ie = new net.minecraft.world.entity.item.ItemEntity(monde, bx + 0.5, by + 1, bz + 0.5, stack);
        ie.addTag(TAG_BONUS);
        ie.setGlowingTag(true);
        ie.setExtendedLifetime();
        ie.setDeltaMovement(0, 0.2, 0);
        monde.addFreshEntity(ie);
        for (int i = 0; i < 8; i++)
            monde.sendParticles(ParticleTypes.END_ROD, bx + 0.5, by + 1 + i * 1.5, bz + 0.5, 2, 0.1, 0.3, 0.1, 0.01);
        annonce(server, "§d✨ Un bonus est apparu quelque part dans la zone : §5" + type[1] + "§d !");
        monde.playSound(null, new BlockPos(bx, by, bz), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.5f, 0.7f);
    }

    /** Depuis NexusEvents (EntityItemPickupEvent) : ramassage d'un bonus de la Traque. */
    public static boolean onPickup(net.minecraftforge.event.entity.player.EntityItemPickupEvent e) {
        if (jeu != TRAQUE || phase != 2 || !e.getItem().getTags().contains(TAG_BONUS)) return false;
        if (!(e.getEntity() instanceof ServerPlayer sp)) return true;
        boolean survivant = vivants.contains(sp.getUUID());
        boolean glitch = glitchs.contains(sp.getUUID());
        if (!survivant && !glitch) return true;
        String nom = e.getItem().getItem().getHoverName().getString();
        e.getItem().discard();
        MinecraftServer server = sp.server;
        switch (nom) {
            case "Plume de célérité" -> {
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1, false, false, true));
                bonusMsg(server, sp, "🪶 Plume de célérité", "§7(Vitesse II, 15 s)");
            }
            case "Poudre d'invisibilité" -> {
                sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0, false, false, true));
                bonusMsg(server, sp, "🫥 Poudre d'invisibilité", "§7(10 s)");
            }
            case "Patte de lapin" -> {
                sp.addEffect(new MobEffectInstance(MobEffects.JUMP, 300, 1, false, false, true));
                bonusMsg(server, sp, "🐇 Patte de lapin", "§7(Saut II, 15 s)");
            }
            case "Cœur de givre" -> {
                int geles = 0;
                for (UUID u : (survivant ? glitchs : vivants)) {
                    ServerPlayer cible = server.getPlayerList().getPlayer(u);
                    if (cible != null && cible.distanceToSqr(sp) < 12 * 12) {
                        cible.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3, false, false, true));
                        monde.sendParticles(ParticleTypes.SNOWFLAKE, cible.getX(), cible.getY() + 1, cible.getZ(), 20, 0.3, 0.6, 0.3, 0.04);
                        geles++;
                    }
                }
                if (survivant)
                    for (UUID u : mobsTraque)
                        if (monde.getEntity(u) instanceof GlitchMob m && m.distanceToSqr(sp) < 12 * 12) {
                            m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3, false, false, true));
                            geles++;
                        }
                bonusMsg(server, sp, "🧊 Cœur de givre", "§7(" + geles + " adversaire(s) gelé(s) 5 s)");
            }
            case "Seconde chance" -> {
                if (survivant) {
                    bouclier.add(sp.getUUID());
                    bonusMsg(server, sp, "💛 Seconde chance", "§7(la prochaine capture sera esquivée !)");
                } else {
                    sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0, false, false, true));
                    bonusMsg(server, sp, "💛 Totem brisé", "§7(le Glitch le broie : Vitesse I, 10 s)");
                }
            }
        }
        sp.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.5f);
        return true;
    }

    private static void bonusMsg(MinecraftServer server, ServerPlayer sp, String bonus, String detail) {
        annonce(server, "§d✨ " + sp.getScoreboardName() + " ramasse §5" + bonus + " §d" + detail);
    }

    private static void convertit(MinecraftServer server, ServerPlayer p) {
        if (bouclier.remove(p.getUUID())) {
            double a = monde.random.nextDouble() * Math.PI * 2;
            int ex = (int) Math.round(p.getX() + Math.cos(a) * 10);
            int ez = (int) Math.round(p.getZ() + Math.sin(a) * 10);
            p.teleportTo(ex + 0.5, monde.getHeight(Heightmap.Types.MOTION_BLOCKING, ex, ez), ez + 0.5);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 0, false, false, true));
            monde.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 25, 0.3, 0.6, 0.3, 0.3);
            annonce(server, "§e💛 " + p.getScoreboardName() + " esquive la capture grâce à sa Seconde chance !");
            titre(p, "§e💛 ESQUIVÉ !", "§7Cours !");
            derniereConversion = monde.getGameTime();
            return;
        }
        vivants.remove(p.getUUID());
        elimines.add(p.getUUID());
        horsZone.remove(p.getUUID());
        glitchs.add(p.getUUID());
        p.setGlowingTag(true);
        Scoreboard sb = server.getScoreboard();
        sb.addPlayerToTeam(p.getScoreboardName(), equipe(sb, "nexus_mj_g", ChatFormatting.DARK_PURPLE, "§5👾 "));
        titre(p, "§5§lTU ES LE GLITCH", "§dAttrape-les tous !");
        annonce(server, "§5👾 " + p.getScoreboardName() + " a été assimilé ! §7(" + vivants.size() + " survivants)");
        monde.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1, p.getZ(), 30, 0.3, 0.8, 0.3, 0.3);
        p.playNotifySound(SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 0.6f);
    }

    private static void finTraque(MinecraftServer server, boolean tousAssimiles) {
        if (tousAssimiles) {
            titreTous(server, "§5§lLE GLITCH GAGNE", "§dTout le monde a été assimilé.");
        } else {
            titreTous(server, "§a§lLES SURVIVANTS GAGNENT", "§e" + vivants.size() + " ont tenu bon !");
            boolean dernier = vivants.size() == 1;
            for (UUID u : vivants) {
                ServerPlayer p = server.getPlayerList().getPlayer(u);
                if (p == null) continue;
                if (dernier) { titre(p, "§6§lDERNIER SURVIVANT", "§e+40 c !"); recompense(p, 40); }
                else recompense(p, 20);
            }
        }
        nettoie(server, true);
    }

    /** Depuis NexusEvents (LivingHurtEvent) : un Écho (mode survie) qui touche un survivant l'assimile. */
    public static boolean onMobHit(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
        if (jeu != TRAQUE || phase != 2) return false;
        if (!(e.getSource().getEntity() instanceof GlitchMob gm) || !gm.getTags().contains(TAG_MOB)) return false;
        e.setCanceled(true);
        if (e.getEntity() instanceof ServerPlayer sp && vivants.contains(sp.getUUID())) convertit(sp.server, sp);
        return true;
    }

    /** Depuis NexusEvents : pas de pose de blocs pour les joueurs en plein Spleef. */
    public static boolean onPlace(net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent e) {
        if ((jeu != SPLEEF && jeu != SUMO) || phase != 2) return false;
        if (e.getEntity() instanceof ServerPlayer sp && vivants.contains(sp.getUUID())) {
            e.setCanceled(true);
            msg(sp, "§cPas de pose de blocs pendant ce mini-jeu !");
            return true;
        }
        return false;
    }


    private static final Set<net.minecraft.world.level.block.Block> PEINTURABLE = Set.of(
            Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.DIRT_PATH,
            Blocks.STONE, Blocks.ANDESITE, Blocks.DIORITE, Blocks.GRANITE, Blocks.MOSS_BLOCK,
            Blocks.SAND, Blocks.GRAVEL, Blocks.MYCELIUM);

    private static void peint(ServerLevel sl, BlockPos pos, boolean rouge) {
        BlockState st = sl.getBlockState(pos);
        if (st.is(rouge ? Blocks.RED_WOOL : Blocks.BLUE_WOOL)) return;
        if (st.is(rouge ? Blocks.BLUE_WOOL : Blocks.RED_WOOL)) {
            sl.setBlock(pos, (rouge ? Blocks.RED_WOOL : Blocks.BLUE_WOOL).defaultBlockState(), 2);
            if (rouge) { scoreRouge++; scoreBleu--; } else { scoreBleu++; scoreRouge--; }
            return;
        }
        if (!PEINTURABLE.contains(st.getBlock()) || peint.size() >= PEINTURE_MAX) return;
        peint.putIfAbsent(pos.asLong(), st);
        sl.setBlock(pos, (rouge ? Blocks.RED_WOOL : Blocks.BLUE_WOOL).defaultBlockState(), 2);
        if (rouge) scoreRouge++; else scoreBleu++;
    }

    private static void finCouleurs(MinecraftServer server) {
        boolean rougeGagne = scoreRouge > scoreBleu;
        boolean egalite = scoreRouge == scoreBleu;
        if (egalite) titreTous(server, "§e§lÉGALITÉ !", "§c" + scoreRouge + " §7contre §9" + scoreBleu);
        else titreTous(server, rougeGagne ? "§c§lLES ROUGES GAGNENT !" : "§9§lLES BLEUS GAGNENT !",
                "§c" + scoreRouge + " §7blocs contre §9" + scoreBleu);
        annonce(server, "§6🎨 Score final : §c■ " + scoreRouge + " §7/ §9■ " + scoreBleu);
        if (!egalite) {
            for (int i = 0; i < 3; i++) {
                ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
                var fw = rocket.getOrCreateTagElement("Fireworks");
                fw.putByte("Flight", (byte) 1);
                var ex = new net.minecraft.nbt.CompoundTag();
                ex.putByte("Type", (byte) 1);
                ex.putIntArray("Colors", new int[] { rougeGagne ? 0xE04040 : 0x4060E0 });
                ex.putBoolean("Trail", true);
                var exs = new net.minecraft.nbt.ListTag();
                exs.add(ex);
                fw.put("Explosions", exs);
                monde.addFreshEntity(new net.minecraft.world.entity.projectile.FireworkRocketEntity(
                        monde, centre.getX() + i - 1, centre.getY() + 1, centre.getZ() + (i == 1 ? 1 : -1), rocket));
            }
        }
        for (UUID u : (egalite ? vivants : (rougeGagne ? rouges : bleus))) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p != null) recompense(p, egalite ? 10 : 20);
        }
        nettoie(server, true);
    }


    /** Depuis NexusEvents (LivingHurtEvent) : gère le PvP des mini-jeux.
     *  Sumo/Colline : recul conservé mais AUCUN dégât · Neige : une boule adverse = gelé. */
    public static boolean onHurtJoueur(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
        if (phase != 2 || !(e.getEntity() instanceof ServerPlayer cible) || !vivants.contains(cible.getUUID())) return false;
        if (jeu == SUMO || jeu == COLLINE) {
            if (e.getSource().getEntity() instanceof ServerPlayer att && vivants.contains(att.getUUID())) {
                e.setAmount(0f);
                return true;
            }
            return false;
        }
        if (jeu == NEIGE) {
            if (e.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.Snowball sb
                    && sb.getOwner() instanceof ServerPlayer tireur && vivants.contains(tireur.getUUID())) {
                boolean memeEquipe = rouges.contains(tireur.getUUID()) == rouges.contains(cible.getUUID());
                e.setCanceled(true);
                if (!memeEquipe && tireur != cible) gele(tireur.server, cible, tireur);
                return true;
            }
            if (e.getSource().getEntity() instanceof ServerPlayer att && vivants.contains(att.getUUID())) {
                e.setAmount(0f);
                return true;
            }
        }
        return false;
    }

    private static void gele(MinecraftServer server, ServerPlayer p, ServerPlayer par) {
        vivants.remove(p.getUUID());
        elimines.add(p.getUUID());
        horsZone.remove(p.getUUID());
        monde.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 1, p.getZ(), 25, 0.3, 0.6, 0.3, 0.05);
        p.playNotifySound(SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1f, 1f);
        int r = (int) vivants.stream().filter(rouges::contains).count();
        int b = (int) vivants.stream().filter(bleus::contains).count();
        annonce(server, "§b☃ " + p.getScoreboardName() + " §7est gelé" + (par != null ? " par §f" + par.getScoreboardName() : "")
                + " ! §8(§c" + r + " §8/ §9" + b + "§8 restants)");
        titre(p, "§b☃ GELÉ !", par != null ? "§7par " + par.getScoreboardName() : "§7hors zone");
    }

    private static void finSumo(MinecraftServer server) {
        ServerPlayer gagnant = vivants.isEmpty() ? null : server.getPlayerList().getPlayer(vivants.iterator().next());
        if (gagnant != null) {
            titreTous(server, "§6§l" + gagnant.getScoreboardName(), "§eremporte le Sumo !");
            recompense(gagnant, 40);
        }
        List<UUID> podium = new ArrayList<>();
        if (gagnant != null) podium.add(gagnant.getUUID());
        for (int i = elimines.size() - 1; i >= 0 && podium.size() < 3; i--) podium.add(elimines.get(i));
        montrePodium(server, podium);
        nettoie(server, true);
    }

    private static void finNeige(MinecraftServer server) {
        boolean rougesVivants = vivants.stream().anyMatch(rouges::contains);
        boolean bleusVivants = vivants.stream().anyMatch(bleus::contains);
        if (rougesVivants == bleusVivants) {
            long r = vivants.stream().filter(rouges::contains).count(), b = vivants.stream().filter(bleus::contains).count();
            rougesVivants = r > b; bleusVivants = b > r;
        }
        if (!rougesVivants && !bleusVivants) titreTous(server, "§e§lÉGALITÉ GLACIALE !", "§7Personne ne l'emporte.");
        else {
            boolean rouge = rougesVivants;
            titreTous(server, rouge ? "§c§lLES ROUGES GAGNENT !" : "§9§lLES BLEUS GAGNENT !", "§b☃ La bataille est finie.");
            for (UUID u : (rouge ? rouges : bleus)) {
                ServerPlayer p = server.getPlayerList().getPlayer(u);
                if (p != null) recompense(p, 20);
            }
        }
        nettoie(server, true);
    }

    private static void finColline(MinecraftServer server, ServerPlayer roi) {
        if (roi == null) {
            UUID meilleur = colline.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
            if (meilleur != null) roi = server.getPlayerList().getPlayer(meilleur);
        }
        if (roi != null) {
            titreTous(server, "§6§l👑 " + roi.getScoreboardName(), "§eest couronné Roi de la Colline !");
            recompense(roi, 40);
        }
        var top = colline.entrySet().stream().sorted((a, b) -> Integer.compare(b.getValue(), a.getValue())).limit(3).toList();
        String[] medailles = { "🥇", "🥈", "🥉" };
        for (int i = 0; i < top.size(); i++) {
            ServerPlayer p = server.getPlayerList().getPlayer(top.get(i).getKey());
            annonce(server, "§6" + medailles[i] + " §e" + (p != null ? p.getScoreboardName() : "?") + " §7: " + top.get(i).getValue() + " s sur la colline");
            if (p != null && i > 0) recompense(p, i == 1 ? 20 : 10);
        }
        nettoie(server, true);
    }


    private static void finTemps(MinecraftServer server) {
        switch (jeu) {
            case SPLEEF -> finSpleef(server);
            case TRAQUE -> finTraque(server, false);
            case COULEURS -> finCouleurs(server);
            case SUMO -> finSumo(server);
            case NEIGE -> finNeige(server);
            case COLLINE -> finColline(server, null);
        }
    }

    private static void montrePodium(MinecraftServer server, List<UUID> podium) {
        String[] medailles = { "🥇", "🥈", "🥉" };
        int[] gains = { 40, 20, 10 };
        for (int i = 0; i < podium.size() && i < 3; i++) {
            ServerPlayer p = server.getPlayerList().getPlayer(podium.get(i));
            String nom = p != null ? p.getScoreboardName() : "?";
            annonce(server, "§6" + medailles[i] + " §e" + nom);
            if (p != null && i > 0) recompense(p, gains[i]);
        }
    }

    private static void recompense(ServerPlayer p, int centimes) {
        NexusEconomyData.get(p.server).add(p.getUUID(), centimes, p.getScoreboardName());
        p.sendSystemMessage(Component.literal("§6✦ +" + centimes + " c §7(sur ton compte, /solde)"));
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1.2f);
    }

    private static void retireDuJeu(MinecraftServer server, UUID u) {
        vivants.remove(u);
        glitchs.remove(u);
        rouges.remove(u); bleus.remove(u);
        horsZone.remove(u);
    }

    /** Remet tout en état. restaurer = lisser la restauration des blocs sur plusieurs ticks. */
    private static void nettoie(MinecraftServer server, boolean restaurer) {
        Scoreboard sb = server.getScoreboard();
        for (UUID u : inscrits) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p == null) continue;
            p.setGlowingTag(false);
            var inv = p.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (!inv.getItem(i).hasCustomHoverName()) continue;
                String nomItem = inv.getItem(i).getHoverName().getString();
                if (PELLE_NOM.equals(nomItem) || BATON_SUMO.equals(nomItem) || BATON_ROI.equals(nomItem) || BOULE_NOM.equals(nomItem))
                    inv.setItem(i, ItemStack.EMPTY);
            }
        }
        for (String t : new String[] { "nexus_mj_r", "nexus_mj_b", "nexus_mj_g" }) {
            PlayerTeam team = sb.getPlayerTeam(t);
            if (team != null) {
                for (String m : team.getPlayers().toArray(new String[0])) sb.removePlayerFromTeam(m, team);
                sb.removePlayerTeam(team);
            }
        }
        NexusElection.reapplyMayorTitle(server);
        if (barre != null) { barre.removeAllPlayers(); barre = null; }

        if (monde != null)
            for (UUID u : mobsTraque)
                if (monde.getEntity(u) instanceof GlitchMob m) {
                    monde.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 0.5, m.getZ(), 8, 0.2, 0.3, 0.2, 0.02);
                    m.discard();
                }
        if (monde != null && centre != null)
            for (var ie : monde.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(centre).inflate(ZONE_TRAQUE + 16)))
                if (ie.getTags().contains(TAG_BONUS)) ie.discard();
        bouclier.clear();
        mobsTraque.clear();
        traqueSolo = false;
        enAir.clear();

        Map<Long, BlockState> restaur = new HashMap<>();
        for (long l : neige) restaur.put(l, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        restaur.putAll(peint);
        neige.clear(); peint.clear();
        glitchs.clear(); horsZone.clear(); rouges.clear(); bleus.clear();
        colline.clear();
        vivants.clear(); elimines.clear();
        scoreRouge = 0; scoreBleu = 0;

        if (!restaur.isEmpty() && monde != null) {
            aRestaurer = new ArrayList<>(restaur.entrySet());
            restIdx = 0;
            phase = 3;
        } else {
            resetTotal();
        }
    }

    private static void resetTotal() {
        jeu = AUCUN; phase = 0;
        aRestaurer = null; restIdx = 0;
        centre = null; monde = null;
    }

    public static void onLogout(ServerPlayer p) {
        if (jeu != AUCUN) retireDuJeu(p.server, p.getUUID());
        inscrits.remove(p.getUUID());
    }


    private static void msg(ServerPlayer p, String m) { p.sendSystemMessage(Component.literal(m)); }

    private static void annonce(MinecraftServer server, String m) {
        NexusElection.broadcast(server, Component.literal(m));
    }

    private static void titre(ServerPlayer p, String t, String st) {
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(5, 40, 10));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal(st)));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(t)));
    }

    private static void titreTous(MinecraftServer server, String t, String st) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) titre(p, t, st);
    }
}
