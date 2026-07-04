package com.nexus;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

/** Suivi serveur du journal des conteneurs : on photographie le contenu à l'ouverture,
 *  on re-photographie à la fermeture, et la différence dit ce que le joueur a pris ou déposé
 *  (couvre les shift-clics, les glisser-déposer, tout). */
@Mod.EventBusSubscriber(modid = NexusMod.MODID)
public class NexusCoffreLog {
    /** Dernier bloc-conteneur cliqué par chaque joueur (le menu ne connaît pas sa position). */
    private static final Map<UUID, BlockPos> CANDIDAT = new HashMap<>();
    /** Conteneur actuellement ouvert par chaque joueur, et photo du contenu à l'ouverture. */
    private static final Map<UUID, BlockPos> OUVERTS = new HashMap<>();
    private static final Map<UUID, Map<String, Integer>> AVANT = new HashMap<>();
    private static final Map<UUID, Long> DEPUIS = new HashMap<>();

    @SubscribeEvent
    public static void onClicConteneur(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel sl)) return;
        if (sl.getBlockState(e.getPos()).getBlock() instanceof EnderChestBlock) return;
        if (sl.getBlockEntity(e.getPos()) instanceof Container)
            CANDIDAT.put(e.getEntity().getUUID(), normalise(sl, e.getPos()));
    }

    @SubscribeEvent
    public static void onOuvre(PlayerContainerEvent.Open e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        BlockPos pos = CANDIDAT.remove(sp.getUUID());
        if (pos == null || !(sp.level() instanceof ServerLevel sl)) return;
        if (!(sl.getBlockEntity(pos) instanceof Container)) return;
        OUVERTS.put(sp.getUUID(), pos);
        AVANT.put(sp.getUUID(), instantane(e.getContainer()));
        DEPUIS.put(sp.getUUID(), System.currentTimeMillis());
        CoffreLogData.get(sl).ajoute(pos.asLong(),
                new CoffreLogData.Entree(System.currentTimeMillis(), sp.getGameProfile().getName(), (byte) 0, "", 0));
    }

    @SubscribeEvent
    public static void onFerme(PlayerContainerEvent.Close e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        BlockPos pos = OUVERTS.remove(sp.getUUID());
        Map<String, Integer> avant = AVANT.remove(sp.getUUID());
        Long depuis = DEPUIS.remove(sp.getUUID());
        if (pos == null || avant == null || !(sp.level() instanceof ServerLevel sl)) return;

        CoffreLogData data = CoffreLogData.get(sl);
        long now = System.currentTimeMillis();
        String nom = sp.getGameProfile().getName();
        Map<String, Integer> apres = instantane(e.getContainer());

        var items = new java.util.TreeSet<>(avant.keySet());
        items.addAll(apres.keySet());
        boolean rien = true;
        for (String id : items) {
            int delta = apres.getOrDefault(id, 0) - avant.getOrDefault(id, 0);
            if (delta < 0) { data.ajoute(pos.asLong(), new CoffreLogData.Entree(now, nom, (byte) 2, id, -delta)); rien = false; }
            else if (delta > 0) { data.ajoute(pos.asLong(), new CoffreLogData.Entree(now, nom, (byte) 3, id, delta)); rien = false; }
        }
        if (rien) {
            int secondes = depuis == null ? 0 : (int) Math.max(1, (now - depuis) / 1000);
            if (!data.fusionneOeil(pos.asLong(), nom, secondes))
                data.ajoute(pos.asLong(), new CoffreLogData.Entree(now, nom, (byte) 6, "", secondes));
        }

        for (var en : OUVERTS.entrySet())
            if (en.getValue().equals(pos)) AVANT.put(en.getKey(), apres);
    }

    @SubscribeEvent
    public static void onPoseConteneur(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getLevel() instanceof ServerLevel sl)) return;
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        if (sl.getBlockState(e.getPos()).getBlock() instanceof EnderChestBlock) return;
        if (!(sl.getBlockEntity(e.getPos()) instanceof Container)) return;
        CoffreLogData.get(sl).ajoute(normalise(sl, e.getPos()).asLong(),
                new CoffreLogData.Entree(System.currentTimeMillis(), sp.getGameProfile().getName(), (byte) 4, "", 0));
    }

    @SubscribeEvent
    public static void onCasseConteneur(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel sl)) return;
        if (sl.getBlockState(e.getPos()).getBlock() instanceof EnderChestBlock) return;
        if (!(sl.getBlockEntity(e.getPos()) instanceof Container)) return;
        CoffreLogData.get(sl).ajoute(normalise(sl, e.getPos()).asLong(),
                new CoffreLogData.Entree(System.currentTimeMillis(), e.getPlayer().getGameProfile().getName(), (byte) 5, "", 0));
    }

    /** Le joueur (conteneur ouvert) clique le bouton Log : on lui envoie le journal. */
    public static void demande(ServerPlayer sp) {
        BlockPos pos = OUVERTS.get(sp.getUUID());
        if (pos == null || !(sp.level() instanceof ServerLevel sl)) {
            NexusNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), CoffreLogPacket.aucun());
            return;
        }
        String nom = sl.getBlockState(pos).getBlock().getName().getString();
        if (sl.getBlockEntity(pos) instanceof BaseContainerBlockEntity bce) nom = bce.getDisplayName().getString();
        NexusNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new CoffreLogPacket(true, nom, pos, CoffreLogData.get(sl).pour(pos.asLong())));
    }

    public static void onLogout(ServerPlayer sp) {
        CANDIDAT.remove(sp.getUUID());
        OUVERTS.remove(sp.getUUID());
        AVANT.remove(sp.getUUID());
        DEPUIS.remove(sp.getUUID());
    }

    /** Compte les items des slots du CONTENEUR uniquement (pas l'inventaire du joueur). */
    private static Map<String, Integer> instantane(AbstractContainerMenu menu) {
        Map<String, Integer> m = new HashMap<>();
        for (Slot s : menu.slots) {
            if (s.container instanceof Inventory) continue;
            var st = s.getItem();
            if (st.isEmpty()) continue;
            m.merge(String.valueOf(ForgeRegistries.ITEMS.getKey(st.getItem())), st.getCount(), Integer::sum);
        }
        return m;
    }

    /** Grand coffre : les deux moitiés partagent le même journal (position canonique = la plus petite). */
    private static BlockPos normalise(ServerLevel sl, BlockPos pos) {
        BlockState st = sl.getBlockState(pos);
        if (st.getBlock() instanceof ChestBlock && st.hasProperty(ChestBlock.TYPE)
                && st.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos autre = pos.relative(ChestBlock.getConnectedDirection(st));
            if (autre.asLong() < pos.asLong()) return autre;
        }
        return pos;
    }
}
