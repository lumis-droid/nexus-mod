package com.nexus;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class NexusNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(NexusMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        CHANNEL.registerMessage(0, SyncPositionsPacket.class,
                SyncPositionsPacket::encode, SyncPositionsPacket::decode, SyncPositionsPacket::handle);
        CHANNEL.registerMessage(1, LootboxEditorPacket.class,
                LootboxEditorPacket::encode, LootboxEditorPacket::decode, LootboxEditorPacket::handle);
        CHANNEL.registerMessage(2, StandPacket.class,
                StandPacket::encode, StandPacket::decode, StandPacket::handle);
        CHANNEL.registerMessage(3, RopeReelPacket.class,
                RopeReelPacket::encode, RopeReelPacket::decode, RopeReelPacket::handle);
        CHANNEL.registerMessage(4, SyncBondsPacket.class,
                SyncBondsPacket::encode, SyncBondsPacket::decode, SyncBondsPacket::handle);
        CHANNEL.registerMessage(5, ElectionPacket.class,
                ElectionPacket::encode, ElectionPacket::decode, ElectionPacket::handle);
        CHANNEL.registerMessage(6, DuelKitPacket.class,
                DuelKitPacket::encode, DuelKitPacket::decode, DuelKitPacket::handle);
        CHANNEL.registerMessage(7, SyncCorruptionPacket.class,
                SyncCorruptionPacket::encode, SyncCorruptionPacket::decode, SyncCorruptionPacket::handle);
        CHANNEL.registerMessage(8, OpenTotemPacket.class,
                OpenTotemPacket::encode, OpenTotemPacket::decode, OpenTotemPacket::handle);
        CHANNEL.registerMessage(9, TotemUpgradePacket.class,
                TotemUpgradePacket::encode, TotemUpgradePacket::decode, TotemUpgradePacket::handle);
        CHANNEL.registerMessage(10, OpenCarnetPacket.class,
                OpenCarnetPacket::encode, OpenCarnetPacket::decode, OpenCarnetPacket::handle);
        CHANNEL.registerMessage(11, OpenScanPacket.class,
                OpenScanPacket::encode, OpenScanPacket::decode, OpenScanPacket::handle);
        CHANNEL.registerMessage(12, OpenDecoPacket.class,
                OpenDecoPacket::encode, OpenDecoPacket::decode, OpenDecoPacket::handle);
        CHANNEL.registerMessage(13, DecoSelectPacket.class,
                DecoSelectPacket::encode, DecoSelectPacket::decode, DecoSelectPacket::handle);
        CHANNEL.registerMessage(14, OpenBoutiquePacket.class,
                OpenBoutiquePacket::encode, OpenBoutiquePacket::decode, OpenBoutiquePacket::handle);
        CHANNEL.registerMessage(15, BoutiqueBuyPacket.class,
                BoutiqueBuyPacket::encode, BoutiqueBuyPacket::decode, BoutiqueBuyPacket::handle);
        CHANNEL.registerMessage(16, OpenPortailPacket.class,
                OpenPortailPacket::encode, OpenPortailPacket::decode, OpenPortailPacket::handle);
        CHANNEL.registerMessage(17, PortailSendPacket.class,
                PortailSendPacket::encode, PortailSendPacket::decode, PortailSendPacket::handle);
        CHANNEL.registerMessage(18, ClaimObjectifPacket.class,
                ClaimObjectifPacket::encode, ClaimObjectifPacket::decode, ClaimObjectifPacket::handle);
        CHANNEL.registerMessage(19, OpenScanListPacket.class,
                OpenScanListPacket::encode, OpenScanListPacket::decode, OpenScanListPacket::handle);
        CHANNEL.registerMessage(20, ScanRequestPacket.class,
                ScanRequestPacket::encode, ScanRequestPacket::decode, ScanRequestPacket::handle);
        CHANNEL.registerMessage(21, RenamePacket.class,
                RenamePacket::encode, RenamePacket::decode, RenamePacket::handle);
        CHANNEL.registerMessage(22, OpenBulletinPacket.class,
                OpenBulletinPacket::encode, OpenBulletinPacket::decode, OpenBulletinPacket::handle);
        CHANNEL.registerMessage(23, OpenPupitrePacket.class,
                OpenPupitrePacket::encode, OpenPupitrePacket::decode, OpenPupitrePacket::handle);
        CHANNEL.registerMessage(24, DecretLancePacket.class,
                DecretLancePacket::encode, DecretLancePacket::decode, DecretLancePacket::handle);
        CHANNEL.registerMessage(25, OpenNegociantPacket.class,
                OpenNegociantPacket::encode, OpenNegociantPacket::decode, OpenNegociantPacket::handle);
        CHANNEL.registerMessage(26, NegociantVendPacket.class,
                NegociantVendPacket::encode, NegociantVendPacket::decode, NegociantVendPacket::handle);
        CHANNEL.registerMessage(27, CoffreLogRequestPacket.class,
                CoffreLogRequestPacket::encode, CoffreLogRequestPacket::decode, CoffreLogRequestPacket::handle);
        CHANNEL.registerMessage(28, CoffreLogPacket.class,
                CoffreLogPacket::encode, CoffreLogPacket::decode, CoffreLogPacket::handle);
        CHANNEL.registerMessage(29, PouvoirNyoxitePacket.class,
                PouvoirNyoxitePacket::encode, PouvoirNyoxitePacket::decode, PouvoirNyoxitePacket::handle);
        CHANNEL.registerMessage(30, DoubleSautPacket.class,
                DoubleSautPacket::encode, DoubleSautPacket::decode, DoubleSautPacket::handle);
    }

    /** Ouvre l'écran du bulletin (choix du candidat) chez le joueur — SANS lui-même (on ne vote pas pour soi). */
    public static void openBulletin(ServerPlayer p) {
        NexusElectionData d = NexusElectionData.get(p.server);
        java.util.List<OpenBulletinPacket.Cand> list = new java.util.ArrayList<>();
        for (var e : d.candidates.entrySet())
            if (!e.getKey().equals(p.getUUID())) list.add(new OpenBulletinPacket.Cand(e.getKey(), e.getValue()));
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new OpenBulletinPacket(list));
    }

    /** Client -> serveur : baptême d'un Microp via le Médaillon. */
    public static void sendRename(int entityId, String name) {
        CHANNEL.sendToServer(new RenamePacket(entityId, name));
    }

    /** La Station de scan propose la liste des Microps de l'enclos. */
    public static void openScanList(ServerPlayer p, java.util.List<Microbe> microps) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), OpenScanListPacket.of(microps));
    }
    /** Client -> serveur : Microp choisi dans la liste de scan. */
    public static void sendScanRequest(int entityId) {
        CHANNEL.sendToServer(new ScanRequestPacket(entityId));
    }

    /** Ouvre l'écran de choix de destination du Portail (arche). */
    public static void openPortail(ServerPlayer p, int entityId, boolean otarie, int count, int max) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new OpenPortailPacket(entityId, otarie, count, max));
    }
    /** Client -> serveur : destination d'expédition choisie. */
    public static void sendPortailDest(int entityId, int dest) {
        CHANNEL.sendToServer(new PortailSendPacket(entityId, dest));
    }
    /** Client -> serveur : réclame la récompense d'un objectif. */
    public static void sendClaimObjectif(int index) {
        CHANNEL.sendToServer(new ClaimObjectifPacket(index));
    }

    /** Ouvre l'interface de la Boutique chez le joueur. */
    public static void openBoutique(ServerPlayer p) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new OpenBoutiquePacket());
    }
    /** Client -> serveur : achat d'un article. */
    public static void sendBoutiqueBuy(int index) {
        CHANNEL.sendToServer(new BoutiqueBuyPacket(index));
    }

    /** Ouvre l'interface de la Table de décoration chez le joueur. */
    public static void openDeco(ServerPlayer p, net.minecraft.core.BlockPos pos, int selected) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new OpenDecoPacket(pos, selected));
    }
    /** Client -> serveur : choix de la déco. */
    public static void sendDecoSelect(net.minecraft.core.BlockPos pos, int variant) {
        CHANNEL.sendToServer(new DecoSelectPacket(pos, variant));
    }
    /** Client -> serveur : fabrique la déco choisie (bouton « Fabriquer » de l'atelier). */
    public static void sendDecoBuild(net.minecraft.core.BlockPos pos, int variant) {
        CHANNEL.sendToServer(new DecoSelectPacket(pos, variant, true));
    }

    /** Ouvre la fenêtre de scan chez le joueur pour un Microp vivant (génome + allèles + lignée + arbre). */
    public static void openScan(ServerPlayer p, Microbe m) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new OpenScanPacket(
                m.getGenome(), m.getAlleleA(), m.getAlleleB(), m.getMicropLevel(), m.getHappiness(),
                m.hasCustomName() ? m.getCustomName().getString() : "",
                m.getParentA(), m.getParentB(), m.getGrands(), m.getGeneration(), m.isInbred(), m.isBaby(), m.getMaladie()));
    }

    /** Ouvre le Carnet à Microps chez le joueur (collection + objectifs + guide + stats). */
    public static void openCarnet(ServerPlayer p) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new OpenCarnetPacket(
                MicrobeData.counts8(p), MicrobeData.shiny8(p), MicrobeData.patternsSeen(p),
                MicrobeData.traitsSeen(p),
                Objectifs.progress(p), Objectifs.claimedMask(p), Objectifs.rawStats(p)));
    }

    /** Envoie au joueur son nombre de cœurs corrompus (pour le HUD). */
    public static void syncCorruptionToPlayer(ServerPlayer p) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new SyncCorruptionPacket(CorruptionData.get(p)));
    }

    /** Ouvre l'interface du Totem du Village chez le joueur. */
    public static void openTotem(ServerPlayer p, net.minecraft.core.BlockPos pos, int level, boolean active) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new OpenTotemPacket(pos, level, active));
    }
    /** Client -> serveur : demande d'amélioration du totem. */
    public static void sendTotemUpgrade(net.minecraft.core.BlockPos pos) {
        CHANNEL.sendToServer(new TotemUpgradePacket(pos));
    }

    /** Appele depuis le client quand la touche "remonter le lien" est tenue. */
    public static void sendReel() {
        CHANNEL.sendToServer(new RopeReelPacket());
    }

    /** Diffuse la liste des liens de corde a tous les joueurs (pour le rendu de la laisse). */
    public static void syncBondsAll(MinecraftServer server) {
        SyncBondsPacket pkt = new SyncBondsPacket(NexusBondData.get(server).bonds);
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), pkt);
    }

    public static void syncToPlayer(ServerPlayer p) {
        ServerLevel sl = (ServerLevel) p.level();
        NexusSavedData d = NexusSavedData.get(sl);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new SyncPositionsPacket(d.reinforced, d.noDrop));
    }

    public static void syncDimension(ServerLevel sl) {
        NexusSavedData d = NexusSavedData.get(sl);
        SyncPositionsPacket pkt = new SyncPositionsPacket(d.reinforced, d.noDrop);
        for (ServerPlayer p : sl.players())
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), pkt);
    }
}
