package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Quête « L'Assistant » : Kaelen, l'assistant du Pr. Vex, est rongé par la corruption.
 *  Le remède se cache, chiffré, dans le journal du laboratoire que les joueurs ont récupéré.
 *  Il demande qu'on le lui DONNE pour le déchiffrer… mais le journal réveille ce qui dort en lui. */
public final class NexusQuete {
    private static final String VOIX = "§5[Kaelen] §f";
    private static final int TRANSFORMATION_TICKS = 400;
    private static final int MUSIQUE_TICKS = 190 * 20;
    private static long prochaineMusique = 0;

    private NexusQuete() {}

    /** Lance/relance la musique du combat en 2D (non positionnelle) chez tous les joueurs. */
    private static void jouerMusique(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                    net.minecraftforge.registries.ForgeRegistries.SOUND_EVENTS.getHolder(NexusMod.MUSIC_KAELEN.get()).get(),
                    net.minecraft.sounds.SoundSource.RECORDS,
                    p.getX(), p.getY(), p.getZ(), 1_000_000f, 1f, p.getRandom().nextLong()));
    }

    /** Coupe la musique du combat chez tous les joueurs. */
    public static void arreterMusique(MinecraftServer server) {
        var stop = new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(
                new net.minecraft.resources.ResourceLocation(NexusMod.MODID, "music.kaelen_fight"),
                net.minecraft.sounds.SoundSource.RECORDS);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) p.connection.send(stop);
        prochaineMusique = 0;
    }


    public static void parler(ServerPlayer sp, AssistantVillager pnj) {
        MinecraftServer server = sp.server;
        NexusQueteData d = NexusQueteData.get(server);
        switch (d.phase) {
            case 0 -> {
                d.phase = 1;
                d.assistant = pnj.getUUID();
                d.setDirty();
                dialogue(sp,
                        "Attendez ! Ne partez pas… §7*il tousse*§f",
                        "Je m'appelle Kaelen. J'étais l'assistant du professeur Vex, au laboratoire que vous avez exploré.",
                        "Cette corruption me ronge de l'intérieur. Il me reste peu de temps.",
                        "Le professeur avait trouvé un §aremède§f. Il l'a chiffré dans son §6journal§f. Celui que vous avez rapporté.",
                        "Pour le déchiffrer, je dois bâtir un lecteur. Apportez-moi d'abord §e1 Étoile du Nether§f. Le cœur d'un Wither.");
                son(sp, 0.8f);
            }
            case 1 -> {
                if (!prend(sp, Items.NETHER_STAR, 1)) {
                    dialogue(sp, "§e1 Étoile du Nether§f… Seul le cœur d'un Wither peut alimenter mon lecteur. Je sais ce que je demande.");
                    return;
                }
                d.phase = 2;
                d.setDirty();
                dialogue(sp,
                        "Elle bat encore… §7parfait.§f",
                        "Maintenant : §31 Nyxite§f. Le métal qui chante. Les profondeurs en regorgent.");
                son(sp, 1.0f);
            }
            case 2 -> {
                if (!prend(sp, NexusMod.NYXITE.get(), 1)) {
                    dialogue(sp, "§31 Nyxite§f. Sans le métal qui chante, les pages resteront muettes.");
                    return;
                }
                d.phase = 3;
                d.setDirty();
                dialogue(sp,
                        "Le lecteur est prêt.",
                        "Il ne manque plus que §6le journal§f. Le carnet brun du laboratoire.",
                        "Ce moment vous concerne tous. §eRassemblez tout le village autour de moi§f avant de me le remettre.");
                son(sp, 1.2f);
            }
            case 3 -> {
                var online = server.getPlayerList().getPlayers().stream().filter(p -> !p.isSpectator()).toList();
                long proches = online.stream().filter(p -> p.level() == pnj.level() && p.distanceToSqr(pnj) < 16 * 16).count();
                if (proches < online.size()) {
                    dialogue(sp, "§ePas encore. Tout le village doit être témoin. §7(" + proches + "/" + online.size() + " présents à moins de 16 blocs)");
                    return;
                }
                if (!prendLivreLabo(sp)) {
                    dialogue(sp, "Le §6journal§f… le carnet brun « Notes du laboratoire ». Vous l'avez forcément gardé.");
                    return;
                }
                lanceTransformation(server, sp, pnj);
            }
            case 4 -> dialogue(sp, "§5…le remède… §d…il était là… §5depuis le début…");
            default -> dialogue(sp, "…");
        }
    }

    /** Le journal du labo = le guide Patchouli « Notes du laboratoire » (nexus:lore_nexus).
     *  Détecté par l'id de l'item + le NBT Patchouli, sans dépendre de son API à la compilation. */
    public static final String LIVRE_ID = "nexus:lore_nexus";

    public static boolean estJournalLabo(ItemStack s) {
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem());
        if (id == null || !id.toString().equals("patchouli:guide_book")) return false;
        var tag = s.getTag();
        return tag != null && LIVRE_ID.equals(tag.getString("patchouli:book"));
    }

    /** Fabrique un exemplaire du journal Patchouli (pour /quete livre). Null si Patchouli est absent. */
    public static ItemStack fabriqueJournal() {
        var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new net.minecraft.resources.ResourceLocation("patchouli", "guide_book"));
        if (item == null) return null;
        ItemStack s = new ItemStack(item);
        s.getOrCreateTag().putString("patchouli:book", LIVRE_ID);
        return s;
    }

    private static boolean prendLivreLabo(ServerPlayer sp) {
        var inv = sp.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (estJournalLabo(inv.getItem(i))) { inv.getItem(i).shrink(1); return true; }
        }
        return false;
    }

    /** Il ouvre le journal : 20 s de bascule sous l'orage. */
    private static void lanceTransformation(MinecraftServer server, ServerPlayer sp, AssistantVillager pnj) {
        NexusQueteData d = NexusQueteData.get(server);
        ServerLevel sl = sp.serverLevel();
        d.phase = 4;
        d.assistant = pnj.getUUID();
        d.transformTick = sl.getGameTime() + TRANSFORMATION_TICKS;
        d.setDirty();
        sl.setWeatherParameters(0, 20 * 60 * 10, true, true);
        dialogue(sp, "Vous l'avez vraiment apporté. §7Merci. Merci mille fois.");
        annonce(server, "§7Kaelen ouvre le journal d'une main fébrile et se met à lire…");
        battement(server, 0.7f);
    }


    public static void tick(MinecraftServer server) {
        NexusQueteData d = NexusQueteData.get(server);
        if (d.phase == 5) {
            if (server.getTickCount() >= prochaineMusique) {
                jouerMusique(server);
                prochaineMusique = server.getTickCount() + MUSIQUE_TICKS;
            }
            return;
        }
        if (d.phase != 4 || d.assistant == null) return;
        ServerLevel sl = server.overworld();
        Entity e = sl.getEntity(d.assistant);
        if (e == null) { d.transformTick += 20; d.setDirty(); return; }

        long reste = d.transformTick - sl.getGameTime();
        sl.sendParticles(ParticleTypes.PORTAL, e.getX(), e.getY() + 1, e.getZ(), 30, 0.4, 0.9, 0.4, 0.2);
        sl.sendParticles(ParticleTypes.SCULK_SOUL, e.getX(), e.getY() + 0.3, e.getZ(), 5, 0.3, 0.6, 0.3, 0.04);
        sl.playSound(null, e.blockPosition(), SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.HOSTILE, 1.6f, 0.5f);
        battement(server, 0.7f + (1f - reste / (float) TRANSFORMATION_TICKS) * 0.7f);

        if (reste > 300 && reste <= 320)
            annonce(server, "§5[Kaelen] §f« Le remède… ce ne sont pas des mots. C'est une §oformule§f. »");
        else if (reste > 220 && reste <= 240)
            annonce(server, "§5[Kaelen] §f« Vex ne cherchait pas à me guérir. Il cherchait à me §lCONTENIR§f. »");
        else if (reste > 140 && reste <= 160)
            titreTous(server, "§5§lLA DERNIÈRE PAGE", "§7La corruption n'était pas en lui. §oElle ÉTAIT lui.");
        else if (reste > 60 && reste <= 80)
            annonce(server, "§5[?????] §fÉcoutez-le. Le chant. §d§lIL SE RÉVEILLE.");
        else if (reste <= 0)
            transforme(server, sl, e);
    }

    /** Foudre — Kaelen n'est plus. L'Écho se lève. */
    private static void transforme(MinecraftServer server, ServerLevel sl, Entity pnj) {
        NexusQueteData d = NexusQueteData.get(server);
        Vec3 pos = pnj.position();
        pnj.discard();

        LightningBolt foudre = EntityType.LIGHTNING_BOLT.create(sl);
        if (foudre != null) { foudre.moveTo(pos); foudre.setVisualOnly(true); sl.addFreshEntity(foudre); }

        KaelenBoss boss = NexusMod.KAELEN_BOSS.get().create(sl);
        if (boss == null) { d.phase = 6; d.setDirty(); return; }
        boss.moveTo(pos.x, pos.y, pos.z, sl.random.nextFloat() * 360f, 0);
        boss.setCustomName(Component.literal("L'Écho de Kaelen").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        boss.setCustomNameVisible(false);
        boss.setNoAi(true);
        sl.addFreshEntity(boss);
        boss.construireArene(sl);

        d.boss = boss.getUUID();
        d.assistant = null;
        d.phase = 5;
        d.setDirty();
        titreTous(server, "§5§lKAELEN N'EST PLUS", "§dL'Écho se dresse. Abattez-le.");
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            p.playNotifySound(SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1f, 1.2f);
        prochaineMusique = 0;
        jouerMusique(server);
    }

    /** Démolition progressive de l'arène après la victoire : les colonnes s'effritent du ciel
     *  vers le sol, une couche tous les 2 ticks. Appelé CHAQUE tick serveur (early-exit sinon). */
    public static void tickDemolition(MinecraftServer server) {
        NexusQueteData d = NexusQueteData.get(server);
        if (d.demolCentre == 0) return;
        if (server.getTickCount() % 2 != 0) return;
        ServerLevel sl = server.overworld();
        net.minecraft.core.BlockPos centre = net.minecraft.core.BlockPos.of(d.demolCentre);
        KaelenBoss.effaceCouche(sl, centre, d.demolNiveau);
        if (d.demolNiveau % 6 == 0 && d.demolNiveau >= 0) {
            sl.playSound(null, centre.above(Math.max(0, d.demolNiveau - 1)), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.5f, 0.7f);
            sl.sendParticles(ParticleTypes.END_ROD, centre.getX() + 0.5, centre.getY() + Math.max(0, d.demolNiveau - 1), centre.getZ() + 0.5, 12, 10, 0.5, 10, 0.02);
        }
        d.demolNiveau--;
        if (d.demolNiveau < -1) {
            d.demolCentre = 0;
            NexusNetwork.syncDimension(sl);
            annonce(server, "§7Les dernières lueurs de l'arène se dissolvent dans l'aube.");
        }
        d.setDirty();
    }


    public static void onDeath(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
        if (!(e.getEntity().level() instanceof ServerLevel sl)) return;
        MinecraftServer server = sl.getServer();
        NexusQueteData d = NexusQueteData.get(server);
        if (d.phase == 5 && d.boss != null && e.getEntity().getUUID().equals(d.boss)) {
            ServerPlayer tueur = e.getSource().getEntity() instanceof ServerPlayer k ? k : null;
            victoire(server, sl, e.getEntity(), tueur);
        }
    }

    private static void victoire(MinecraftServer server, ServerLevel sl, Entity boss, ServerPlayer tueur) {
        NexusQueteData d = NexusQueteData.get(server);
        d.phase = 6;
        d.boss = null;

        arreterMusique(server);
        sl.setWeatherParameters(20 * 60 * 20, 0, false, false);
        if (boss instanceof KaelenBoss kb && kb.getAreneCentre() != null) {
            d.demolCentre = kb.getAreneCentre().asLong();
            d.demolNiveau = KaelenBoss.DEMOL_TOP;
        }
        titreTous(server, "§d§lL'ASSISTANT EST TOMBÉ", "§7Le village respire.");
        annonce(server, "§d§l═══ L'ÉCHO S'ÉTEINT ═══");
        annonce(server, "§7Là où Kaelen se tenait, une §elueur dorée§7 palpite. §oLe remède existait, après tout.");

        for (int i = 0; i < 3; i++) {
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            CompoundTag fw = rocket.getOrCreateTagElement("Fireworks");
            fw.putByte("Flight", (byte) 1);
            CompoundTag ex = new CompoundTag();
            ex.putByte("Type", (byte) 1);
            ex.putIntArray("Colors", new int[] { 0x7A5CC8, 0xE05CC0 });
            ex.putBoolean("Trail", true);
            ListTag exs = new ListTag();
            exs.add(ex);
            fw.put("Explosions", exs);
            sl.addFreshEntity(new FireworkRocketEntity(sl, boss.getX() + i - 1, boss.getY() + 1, boss.getZ() + (i == 1 ? 1 : -1), rocket));
        }

        var classement = KaelenBoss.DEGATS.entrySet().stream()
                .sorted((a, b) -> Float.compare(b.getValue(), a.getValue())).limit(3).toList();
        if (!classement.isEmpty()) {
            annonce(server, "§6§l✦ Chasseurs de l'Écho ✦");
            String[] medailles = { "🥇", "🥈", "🥉" };
            for (int i = 0; i < classement.size(); i++)
                annonce(server, "§6" + medailles[i] + " §e" + classement.get(i).getKey()
                        + " §7: " + String.format("%.0f", classement.get(i).getValue() / 2f) + " ♥ infligés");
        }

        java.util.List<ServerPlayer> combattants = new java.util.ArrayList<>(
                sl.getPlayers(p -> p.distanceToSqr(boss) < 48 * 48));
        if (tueur != null && !combattants.contains(tueur)) combattants.add(tueur);
        for (ServerPlayer p : combattants) {
            if (d.recompenses.add(p.getUUID())) {
                donne(p, new ItemStack(NexusMod.ARTEFACT_AURORE.get()));
                donne(p, new ItemStack(NexusMod.PIECE.get(), 1));
                p.giveExperiencePoints(100);
                p.sendSystemMessage(Component.literal("§6✦ Tu reçois : §eArtefact de l'Aurore§6, 1 Pièce et 100 XP.").withStyle(ChatFormatting.GOLD));
            }
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1f);
        }
        if (tueur != null) {
            donne(tueur, new ItemStack(NexusMod.PAGE_JOURNAL.get()));
            annonce(server, "§e" + tueur.getScoreboardName() + " §7ramasse la page du journal : §e« Acte I »§7.");
        } else {
            sl.addFreshEntity(new ItemEntity(sl, boss.getX(), boss.getY() + 0.5, boss.getZ(), new ItemStack(NexusMod.PAGE_JOURNAL.get())));
        }
        annonce(server, "§8« Aurore où l'or rencontre l'aube… » §7L'Acte II attend son heure.");
        d.setDirty();
    }


    /** Title plein écran pour tous les joueurs connectés. */
    public static void titreTous(MinecraftServer server, String titre, String sousTitre) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sousTitre)));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(titre)));
        }
    }

    private static void battement(MinecraftServer server, float pitch) {
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.3f, pitch);
    }

    private static void say(ServerPlayer p, String msg) {
        p.sendSystemMessage(Component.literal(VOIX + msg));
    }

    private static final java.util.ArrayDeque<Object[]> FILE_DIALOGUE = new java.util.ArrayDeque<>();
    private static final int ESPACEMENT_TICKS = 45;

    private static void dialogue(ServerPlayer sp, String... lignes) {
        long due = sp.server.getTickCount();
        for (Object[] o : FILE_DIALOGUE)
            if (o[0].equals(sp.getUUID())) due = Math.max(due, (Long) o[2]);
        for (String ligne : lignes) {
            FILE_DIALOGUE.add(new Object[] { sp.getUUID(), ligne, due });
            due += ESPACEMENT_TICKS;
        }
    }

    /** Appelé chaque tick serveur : délivre les répliques arrivées à échéance. */
    public static void tickMessages(MinecraftServer server) {
        if (FILE_DIALOGUE.isEmpty()) return;
        long now = server.getTickCount();
        var it = FILE_DIALOGUE.iterator();
        while (it.hasNext()) {
            Object[] o = it.next();
            if ((Long) o[2] > now) continue;
            it.remove();
            ServerPlayer p = server.getPlayerList().getPlayer((java.util.UUID) o[0]);
            if (p != null) {
                p.sendSystemMessage(Component.literal(VOIX + o[1]));
                p.playNotifySound(SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, 0.6f, 0.95f);
            }
        }
    }

    private static void annonce(MinecraftServer server, String msg) {
        NexusElection.broadcast(server, Component.literal(msg));
    }

    private static void son(ServerPlayer p, float pitch) {
        p.playNotifySound(SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, 1f, pitch);
    }

    private static void donne(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) p.drop(s, false);
    }

    /** Vérifie que le joueur a n exemplaires, les consomme et renvoie true. */
    private static boolean prend(ServerPlayer p, net.minecraft.world.item.Item item, int n) {
        var inv = p.getInventory();
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) total += inv.getItem(i).getCount();
        if (total < n) return false;
        int reste = n;
        for (int i = 0; i < inv.getContainerSize() && reste > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) { int take = Math.min(reste, s.getCount()); s.shrink(take); reste -= take; }
        }
        return true;
    }
}
