package com.nexus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

/** La vie économique du village pendant les absences : le Négociant Orin (rachats du jour,
 *  caisse limitée), la Loterie (tirage 20h) et la Caravane (départ 20h, retour 20h le lendemain).
 *  Tous les montants en CENTIMES ; tous les paiements passent par la banque (/solde). */
public final class NexusVillage {
    static final Object[][] POOL = {
            { Items.DIAMOND, 15 }, { Items.EMERALD, 8 }, { Items.NETHERITE_SCRAP, 40 },
            { Items.ENDER_PEARL, 8 }, { Items.BLAZE_ROD, 6 }, { Items.GHAST_TEAR, 20 },
            { Items.IRON_BLOCK, 10 }, { Items.GOLD_BLOCK, 28 }, { Items.COAL_BLOCK, 5 },
            { Items.COPPER_BLOCK, 4 }, { Items.OBSIDIAN, 2 }, { Items.CRYING_OBSIDIAN, 6 },
            { Items.QUARTZ, 2 }, { Items.GLOWSTONE_DUST, 2 }, { Items.AMETHYST_SHARD, 3 },
            { Items.HAY_BLOCK, 3 }, { Items.SLIME_BALL, 3 }, { Items.HONEY_BOTTLE, 4 } };
    private static final int CAISSE_JOUR = 500;
    private static final int CAP_VENTE_JOUEUR = 150;
    private static final int DEMANDES_JOUR = 5;

    private static final int TICKET_PRIX = 40, TICKETS_MAX = 5;
    private static final int MISE_CLIC = 40, MISE_SNEAK = 100, MISE_CAP = 200;
    private static int tirageDelai = 0;

    private NexusVillage() {}

    private static int aujourdHui() {
        LocalDate d = LocalDate.now();
        return d.getYear() * 10000 + d.getMonthValue() * 100 + d.getDayOfMonth();
    }

    static String fmt(int centimes) {
        if (centimes >= 100) return (centimes / 100) + " Pièce" + (centimes >= 200 ? "s" : "") + (centimes % 100 > 0 ? " " + centimes % 100 + " c" : "");
        return centimes + " c";
    }

    private static void credite(ServerPlayer p, int centimes, String raison) {
        NexusEconomyData.get(p.server).add(p.getUUID(), centimes, p.getScoreboardName());
        p.sendSystemMessage(Component.literal("§6✦ +" + fmt(centimes) + " §7(" + raison + ") §8· solde : " + fmt((int) Math.min(Integer.MAX_VALUE, NexusEconomyData.get(p.server).get(p.getUUID())))));
    }

    private static boolean debite(ServerPlayer p, int centimes) {
        NexusEconomyData eco = NexusEconomyData.get(p.server);
        if (eco.get(p.getUUID()) < centimes) {
            p.sendSystemMessage(Component.literal("§cSolde insuffisant (" + fmt(centimes) + " requis). Dépose des pièces avec /deposer."));
            return false;
        }
        eco.add(p.getUUID(), -centimes, p.getScoreboardName());
        return true;
    }


    public static void tick(MinecraftServer server) {
        NexusVillageData d = NexusVillageData.get(server);
        int jour = aujourdHui();
        if (d.jour != jour) nouveauJour(server, d, jour);

        LocalDateTime now = LocalDateTime.now();
        boolean vingtHeures = now.getHour() == 20 && now.getMinute() == 0 && now.getSecond() < 2;
        if (vingtHeures && tirageDelai == 0 && !d.tickets.isEmpty()) {
            annonce(server, "🎰 §e§lLE TIRAGE COMMENCE… §7(" + d.tickets.size() + " tickets, cagnotte " + fmt(d.cagnotte) + ")");
            for (ServerPlayer p : server.getPlayerList().getPlayers())
                p.playNotifySound(SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.PLAYERS, 1f, 0.8f);
            tirageDelai = 5;
        } else if (tirageDelai > 0) {
            tirageDelai--;
            if (tirageDelai > 0)
                for (ServerPlayer p : server.getPlayerList().getPlayers())
                    p.playNotifySound(SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.PLAYERS, 0.8f, 1f + (5 - tirageDelai) * 0.1f);
            if (tirageDelai == 0) tirageLoterie(server, d);
        }
        if (vingtHeures) departCaravane(server, d);
        if (now.getMinute() == 30 && now.getSecond() < 2 && now.getHour() >= 12 && now.getHour() < 20 && d.cagnotte > 0)
            annonce(server, "🎰 §7Cagnotte du tirage de 20h : §6" + fmt(d.cagnotte) + " §7(borne de loterie, " + fmt(TICKET_PRIX) + " le ticket)");
        if (d.enVoyage && System.currentTimeMillis() >= d.retourMs) retourCaravane(server, d);
    }

    private static void nouveauJour(MinecraftServer server, NexusVillageData d, int jour) {
        d.jour = jour;
        d.caisse = CAISSE_JOUR;
        d.ventesJour.clear();
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < POOL.length; i++) idx.add(i);
        Collections.shuffle(idx, new java.util.Random(server.overworld().random.nextLong()));
        d.demandes = new int[DEMANDES_JOUR];
        for (int i = 0; i < DEMANDES_JOUR; i++) d.demandes[i] = idx.get(i);
        d.tickets.clear(); d.ticketsJoueur.clear(); d.ticketsVendus = 0;
        d.setDirty();
        annonce(server, "§6🌅 Nouveau jour au village ! " + demandesTexte(d));
    }

    static String demandesTexte(NexusVillageData d) {
        if (d.demandes.length < 3) return "";
        StringBuilder sb = new StringBuilder("§7Orin recherche : §6" + nomDe(d.demandes[0]) + " (prix DOUBLE !)§7");
        for (int i = 1; i < d.demandes.length; i++) sb.append(", ").append(nomDe(d.demandes[i]));
        return sb.append(".").toString();
    }

    private static String nomDe(int i) {
        return new ItemStack((Item) POOL[i][0]).getHoverName().getString();
    }

    /** Annonce du jour à la connexion. */
    public static void onLogin(ServerPlayer sp) {
        NexusVillageData d = NexusVillageData.get(sp.server);
        if (d.demandes.length >= 3)
            sp.sendSystemMessage(Component.literal("📈 " + demandesTexte(d) + " §8(caisse : " + fmt(d.caisse) + ")"));
        if (d.cagnotte > 0)
            sp.sendSystemMessage(Component.literal("🎰 §7Cagnotte de la loterie ce soir 20h : §6" + fmt(d.cagnotte)));
        if (d.enVoyage)
            sp.sendSystemMessage(Component.literal("🚚 §7La caravane est en route (" + fmt(d.cargaison) + " embarqués), retour à 20h."));
        if (d.parts.getOrDefault(sp.getUUID(), 0) > 0)
            sp.sendSystemMessage(Component.literal("🚚 §aTa part de la caravane t'attend : §6" + fmt(d.parts.get(sp.getUUID())) + "§a — clique le chariot !"));
    }


    /** Clic droit sur Orin : ouvre son comptoir (vraie interface de vente). */
    public static void ouvreNegociant(ServerPlayer sp) {
        NexusVillageData d = NexusVillageData.get(sp.server);
        if (d.demandes.length < 3) { tick(sp.server); d = NexusVillageData.get(sp.server); }
        if (d.demandes.length < 3) return;
        int[] prix = new int[d.demandes.length];
        for (int k = 0; k < d.demandes.length; k++) prix[k] = (Integer) POOL[d.demandes[k]][1] * (k == 0 ? 2 : 1);
        int capRestant = Math.max(0, CAP_VENTE_JOUEUR - d.ventesJour.getOrDefault(sp.getUUID(), 0));
        NexusNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> sp),
                new OpenNegociantPacket(d.demandes.clone(), prix, d.caisse, capRestant));
    }

    /** Vente depuis l'interface : `quantite` unités de la demande d'index donné (999 = tout). */
    public static void vend(ServerPlayer sp, int index, int quantite) {
        NexusVillageData d = NexusVillageData.get(sp.server);
        if (index < 0 || index >= d.demandes.length || quantite <= 0) return;
        Item item = (Item) POOL[d.demandes[index]][0];
        int prix = (Integer) POOL[d.demandes[index]][1] * (index == 0 ? 2 : 1);
        int capRestant = CAP_VENTE_JOUEUR - d.ventesJour.getOrDefault(sp.getUUID(), 0);
        if (capRestant < prix) { sp.sendSystemMessage(Component.literal("§6[Orin] §7Je t'en ai assez pris pour aujourd'hui, reviens demain !")); return; }
        if (d.caisse < prix) { sp.sendSystemMessage(Component.literal("§6[Orin] §cPlus un sou en caisse… revenez demain !")); return; }
        var inv = sp.getInventory();
        int possede = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) possede += inv.getItem(i).getCount();
        int n = Math.min(Math.min(quantite, possede), Math.min(d.caisse / prix, capRestant / prix));
        if (n <= 0) { sp.sendSystemMessage(Component.literal("§6[Orin] §7Tu n'as rien de tout ça sur toi !")); return; }
        int reste = n;
        for (int i = 0; i < inv.getContainerSize() && reste > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) { int take = Math.min(reste, s.getCount()); s.shrink(take); reste -= take; }
        }
        int total = n * prix;
        d.caisse -= total;
        d.ventesJour.merge(sp.getUUID(), total, Integer::sum);
        d.setDirty();
        credite(sp, total, "vente à Orin : " + n + "× " + nomDe(d.demandes[index]));
        sp.playNotifySound(SoundEvents.VILLAGER_TRADE, SoundSource.NEUTRAL, 1f, 1f);
        if (d.caisse < 10) annonce(sp.server, "§6[Orin] §cMa caisse est vide pour aujourd'hui ! Revenez demain.");
    }


    /** Clic sur la borne : ticket gagnant en main = encaisser ; sinon achat d'un ticket (sneak = infos). */
    public static void interactBorne(ServerPlayer sp, ItemStack enMain) {
        NexusVillageData d = NexusVillageData.get(sp.server);
        if (!enMain.isEmpty() && enMain.getItem() == NexusMod.TICKET_LOTERIE.get() && enMain.hasTag()) {
            int n = enMain.getTag().getInt("numero"), j = enMain.getTag().getInt("jour");
            if (d.gainNumero >= 0 && n == d.gainNumero && j == d.gainJour) {
                enMain.shrink(1);
                credite(sp, d.gainMontant, "LOTERIE GAGNÉE !");
                annonce(sp.server, "🎰 §6" + sp.getScoreboardName() + " §eencaisse la cagnotte : §6" + fmt(d.gainMontant) + " §e!");
                d.gainNumero = -1; d.gainMontant = 0;
                d.setDirty();
                sp.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
            } else {
                sp.sendSystemMessage(Component.literal("§7Ce ticket n'est pas gagnant… §8(gagnant actuel : "
                        + (d.gainNumero >= 0 ? "n°" + d.gainNumero : "aucun") + ")"));
            }
            return;
        }
        if (sp.isShiftKeyDown()) {
            sp.sendSystemMessage(Component.literal("🎰 §7Cagnotte : §6" + fmt(d.cagnotte) + " §7· tirage à §e20h§7. Tes tickets : §f"
                    + d.ticketsJoueur.getOrDefault(sp.getUUID(), 0) + "/" + TICKETS_MAX));
            if (d.gainNumero >= 0) sp.sendSystemMessage(Component.literal("§7Gain en attente : ticket §en°" + d.gainNumero + "§7 (" + fmt(d.gainMontant) + ")"));
            return;
        }
        int deja = d.ticketsJoueur.getOrDefault(sp.getUUID(), 0);
        if (deja >= TICKETS_MAX) { sp.sendSystemMessage(Component.literal("§cMaximum " + TICKETS_MAX + " tickets par jour !")); return; }
        if (!debite(sp, TICKET_PRIX)) return;
        int numero = ++d.ticketsVendus;
        d.tickets.put(numero, sp.getUUID());
        d.ticketsJoueur.put(sp.getUUID(), deja + 1);
        d.cagnotte += TICKET_PRIX;
        d.setDirty();
        ItemStack ticket = new ItemStack(NexusMod.TICKET_LOTERIE.get());
        ticket.getOrCreateTag().putInt("numero", numero);
        ticket.getOrCreateTag().putInt("jour", d.jour);
        ticket.setHoverName(Component.literal("Ticket n°" + numero).withStyle(ChatFormatting.GOLD));
        if (!sp.getInventory().add(ticket)) sp.drop(ticket, false);
        sp.sendSystemMessage(Component.literal("🎰 §eTicket n°" + numero + " §7acheté (" + fmt(TICKET_PRIX) + "). Cagnotte : §6" + fmt(d.cagnotte)));
        sp.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1f, 1.4f);
    }

    private static void tirageLoterie(MinecraftServer server, NexusVillageData d) {
        if (d.tickets.isEmpty()) return;
        if (d.gainNumero >= 0)
            annonce(server, "🎰 §7Le gain du ticket n°" + d.gainNumero + " n'a jamais été réclamé… la taxe municipale s'en empare.");
        List<Integer> nums = new ArrayList<>(d.tickets.keySet());
        int gagnant = nums.get(server.overworld().random.nextInt(nums.size()));
        UUID proprio = d.tickets.get(gagnant);
        int gain = d.cagnotte * 90 / 100;
        annonce(server, "🎰 §e§lTIRAGE DE LA LOTERIE §r§7(" + d.tickets.size() + " tickets, cagnotte " + fmt(d.cagnotte) + ")…");
        String nom = NexusEconomyData.get(server).names.getOrDefault(proprio, "?");
        annonce(server, "🎰 §6Le ticket gagnant est le §e§ln°" + gagnant + " §6(" + nom + ") ! §7Présentez-le à la borne pour encaisser §6" + fmt(gain) + "§7.");
        d.gainNumero = gagnant; d.gainJour = d.jour; d.gainMontant = gain;
        d.cagnotte = 0;
        d.setDirty();
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1f, 1.2f);
    }


    /** Clic sur le chariot : réclame ta part si tu en as une, sinon investis (10 c, sneak = 50 c). */
    public static void interactChariot(ServerPlayer sp) {
        NexusVillageData d = NexusVillageData.get(sp.server);
        int part = d.parts.getOrDefault(sp.getUUID(), 0);
        if (part > 0) {
            d.parts.remove(sp.getUUID());
            d.setDirty();
            credite(sp, part, "part de la caravane");
            sp.playNotifySound(SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 1f, 1f);
            return;
        }
        int mise = sp.isShiftKeyDown() ? MISE_SNEAK : MISE_CLIC;
        int deja = d.mises.getOrDefault(sp.getUUID(), 0);
        if (deja + mise > MISE_CAP) mise = MISE_CAP - deja;
        if (mise <= 0) { sp.sendSystemMessage(Component.literal("§cTu as atteint ta mise du jour (" + fmt(MISE_CAP) + ").")); return; }
        if (!debite(sp, mise)) return;
        d.mises.merge(sp.getUUID(), mise, Integer::sum);
        d.setDirty();
        int total = d.mises.values().stream().mapToInt(Integer::intValue).sum();
        sp.sendSystemMessage(Component.literal("🚚 §aInvesti : §6" + fmt(d.mises.get(sp.getUUID())) + "§a. Chargement total : §6" + fmt(total) + "§a. Départ 20h !"));
        sp.playNotifySound(SoundEvents.HORSE_SADDLE, SoundSource.NEUTRAL, 1f, 1f);
        majChargement(sp.server, d);
    }

    private static void majChargement(MinecraftServer server, NexusVillageData d) {
        if (d.chariot == null) return;
        int total = d.mises.values().stream().mapToInt(Integer::intValue).sum();
        if (server.overworld().getEntity(d.chariot) instanceof CaravaneEntity c)
            c.setCharge(total <= 0 ? 0 : total < 150 ? 1 : 2);
    }

    private static void departCaravane(MinecraftServer server, NexusVillageData d) {
        if (d.enVoyage || d.garage == null || d.mises.isEmpty()) return;
        int total = d.mises.values().stream().mapToInt(Integer::intValue).sum();
        d.cargaison = total;
        d.misesVoyage.clear(); d.misesVoyage.putAll(d.mises);
        d.mises.clear();
        d.enVoyage = true;
        d.retourMs = System.currentTimeMillis() + 24L * 3600_000L;
        d.setDirty();
        annonce(server, "🚚 §6La caravane s'ébranle ! §e" + fmt(total) + "§6 de marchandises à bord. Retour demain 20h.");
        if (d.chariot != null && server.overworld().getEntity(d.chariot) instanceof CaravaneEntity c) c.partir();
    }

    private static void retourCaravane(MinecraftServer server, NexusVillageData d) {
        d.enVoyage = false;
        var rand = server.overworld().random;
        int roll = rand.nextInt(100);
        int pct; String recit;
        if (roll < 5) { pct = 250; recit = "§6§lVOYAGE LÉGENDAIRE ! §eUn collectionneur a tout acheté au triple du prix."; }
        else if (roll < 25) { pct = 200; recit = "§aGros coup au comptoir de l'Est : la cargaison s'est arrachée !"; }
        else if (roll < 85) { pct = 140 + rand.nextInt(21); recit = "§7Bonne route, bonnes affaires. Le convoi rentre au complet."; }
        else { pct = 70; recit = "§cLa caravane a été attaquée au col ! Une partie de la cargaison est perdue…"; }
        d.dernierResultat = pct;
        for (var e : d.misesVoyage.entrySet())
            d.parts.merge(e.getKey(), Math.max(1, e.getValue() * pct / 100), Integer::sum);
        d.misesVoyage.clear();
        d.cargaison = 0;
        d.setDirty();
        annonce(server, "🚚 §6La caravane est de retour ! §r" + recit);
        annonce(server, "🚚 §7Rendement : §6×" + (pct / 100.0) + "§7. Cliquez le chariot pour récupérer votre part !");
        if (d.garage != null) {
            ServerLevel sl = server.overworld();
            CaravaneEntity c = d.chariot != null && sl.getEntity(d.chariot) instanceof CaravaneEntity old ? old : null;
            if (c == null) {
                c = NexusMod.CARAVANE.get().create(sl);
                if (c != null) {
                    double a = sl.random.nextDouble() * Math.PI * 2;
                    int x = d.garage.getX() + (int) (Math.cos(a) * 60), z = d.garage.getZ() + (int) (Math.sin(a) * 60);
                    c.moveTo(x + 0.5, sl.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z + 0.5, 0, 0);
                    sl.addFreshEntity(c);
                    d.chariot = c.getUUID();
                    d.setDirty();
                }
            }
            if (c != null) c.revenir(d.garage);
        }
    }

    /** /village demo : force le tirage + le départ de la caravane, retour dans 60 s (test). */
    public static void demo(MinecraftServer server) {
        NexusVillageData d = NexusVillageData.get(server);
        tirageLoterie(server, d);
        departCaravane(server, d);
        if (d.enVoyage) { d.retourMs = System.currentTimeMillis() + 60_000; d.setDirty(); }
        annonce(server, "§7(démo : retour de la caravane dans 60 s)");
    }

    /** /village jour : force la rotation quotidienne (nouvelles demandes, caisse pleine). */
    public static void forceJour(MinecraftServer server) {
        NexusVillageData d = NexusVillageData.get(server);
        nouveauJour(server, d, aujourdHui());
    }

    /** /village caravane : installe (ou déplace) le chariot ici. */
    public static void placeChariot(ServerPlayer sp) {
        NexusVillageData d = NexusVillageData.get(sp.server);
        ServerLevel sl = sp.serverLevel();
        if (d.chariot != null && sl.getEntity(d.chariot) != null) sl.getEntity(d.chariot).discard();
        CaravaneEntity c = NexusMod.CARAVANE.get().create(sl);
        if (c == null) return;
        c.moveTo(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot(), 0);
        sl.addFreshEntity(c);
        d.garage = sp.blockPosition();
        d.chariot = c.getUUID();
        d.setDirty();
        sp.sendSystemMessage(Component.literal("§a🚚 Chariot installé ici (garage défini)."));
    }

    static void annonce(MinecraftServer server, String m) {
        NexusElection.broadcast(server, Component.literal(m));
    }
}
