package com.nexus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Duels 1v1. Modèle SANS stockage d'inventaire (sécurité) : le mod ne sauvegarde ni ne rend les items.
 * Les joueurs rangent leur stuff dans un coffre eux-mêmes ; la mort est annulée (rien ne tombe, aucune perte).
 * Les conteneurs (sacs/shulkers) sont interdits en duel.
 */
public class NexusDuel {
    public static final int KIT_SLOTS = 11;
    public static final int MAX_ITEMS = 11;
    private static final int COUNTDOWN = 3;
    private static final int CEIL = 5;
    private static final int DIRT_GIVEN = 30;

    public static class Duel {
        public final UUID a, b;
        public int phase = 0;
        public boolean readyA, readyB;
        public final ItemStackHandler kitA = new ItemStackHandler(KIT_SLOTS);
        public final ItemStackHandler kitB = new ItemStackHandler(KIT_SLOTS);
        public int timer;
        Duel(UUID a, UUID b) { this.a = a; this.b = b; }
    }

    private static final List<UUID> QUEUE = new ArrayList<>();
    private static final Map<UUID, Duel> BY_PLAYER = new HashMap<>();
    private static final Map<UUID, Long> WARN = new HashMap<>();

    public static Duel duelOf(UUID id) { return BY_PLAYER.get(id); }
    public static boolean inDuelOrQueue(UUID id) { return BY_PLAYER.containsKey(id) || QUEUE.contains(id); }
    public static ItemStackHandler kitFor(Duel d, UUID id) { return id.equals(d.a) ? d.kitA : d.kitB; }
    public static void setReady(ServerPlayer p) {}
    public static void onKitClosed(ServerPlayer p) {}

    public static void toggleQueue(ServerPlayer p) {
        NexusDuelData data = NexusDuelData.get(p.server);
        if (!data.arenaReady()) { msg(p, "§cL'arène n'est pas configurée (/duel arena)."); return; }
        if (BY_PLAYER.containsKey(p.getUUID())) { msg(p, "§eTu es déjà en duel."); return; }
        if (QUEUE.contains(p.getUUID())) { QUEUE.remove(p.getUUID()); msg(p, "§7Tu as quitté la file de duel."); return; }
        QUEUE.add(p.getUUID());
        msg(p, "§aTu attends un adversaire dans la file de duel…");
        if (QUEUE.size() >= 2) { UUID a = QUEUE.remove(0), b = QUEUE.remove(0); startDuel(p.server, a, b); }
    }

    public static void checkReadyBlocks(MinecraftServer server) {
        NexusDuelData data = NexusDuelData.get(server);
        if (data.ready1 == null || data.ready2 == null) return;
        ServerLevel lvl = level(server, data.dim);
        if (lvl == null) return;
        ServerPlayer p1 = standingOn(lvl, data.ready1), p2 = standingOn(lvl, data.ready2);
        setOccupied(lvl, data.ready1, p1 != null);
        setOccupied(lvl, data.ready2, p2 != null);
        if (p1 != null && p2 != null && p1 != p2 && !inDuelOrQueue(p1.getUUID()) && !inDuelOrQueue(p2.getUUID()))
            startDuel(server, p1.getUUID(), p2.getUUID());
    }
    private static ServerPlayer standingOn(ServerLevel lvl, BlockPos block) {
        BlockPos on = block.above();
        for (ServerPlayer p : lvl.players()) if (p.blockPosition().equals(on)) return p;
        return null;
    }
    private static void setOccupied(ServerLevel lvl, BlockPos pos, boolean val) {
        var st = lvl.getBlockState(pos);
        if (st.getBlock() == NexusMod.PRET.get() && st.getValue(PretBlock.OCCUPIED) != val)
            lvl.setBlock(pos, st.setValue(PretBlock.OCCUPIED, val), 3);
    }

    private static void startDuel(MinecraftServer server, UUID a, UUID b) {
        ServerPlayer pa = server.getPlayerList().getPlayer(a), pb = server.getPlayerList().getPlayer(b);
        if (pa == null || pb == null) return;
        boolean ok = true;
        for (ServerPlayer p : new ServerPlayer[]{pa, pb}) {
            String bad = firstForbidden(p);
            if (bad != null) { warnThrottled(p, "§c⚠ Range tes conteneurs (sacs/shulkers) dans un coffre. Trouvé : §f" + bad); ok = false; }
            else if (countItems(p) > MAX_ITEMS) { warnThrottled(p, "§c⚠ Trop d'objets (" + countItems(p) + "/" + MAX_ITEMS + "). Garde 11 objets max, range le reste dans un coffre."); ok = false; }
        }
        if (!ok) return;
        Duel d = new Duel(a, b);
        BY_PLAYER.put(a, d); BY_PLAYER.put(b, d);
        beginFight(server, d);
    }

    private static void beginFight(MinecraftServer server, Duel d) {
        ServerPlayer pa = server.getPlayerList().getPlayer(d.a), pb = server.getPlayerList().getPlayer(d.b);
        if (pa == null || pb == null) { cancel(server, d, "§7Duel annulé."); return; }
        NexusDuelData data = NexusDuelData.get(server);
        ServerLevel lvl = level(server, data.dim);
        prepare(pa); prepare(pb);
        if (lvl != null && data.pos1 != null) pa.teleportTo(lvl, data.pos1.getX() + 0.5, data.pos1.getY(), data.pos1.getZ() + 0.5, faceYaw(data.pos1, data.center), 0);
        if (lvl != null && data.pos2 != null) pb.teleportTo(lvl, data.pos2.getX() + 0.5, data.pos2.getY(), data.pos2.getZ() + 0.5, faceYaw(data.pos2, data.center), 0);
        d.phase = 1; d.timer = COUNTDOWN * 20;
        freeze(pa, true); freeze(pb, true);
        announce(pa, pb, "§6⚔ Le duel commence ! Préparez-vous…");
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 5 == 0) checkReadyBlocks(server);
        if (BY_PLAYER.isEmpty()) return;
        NexusDuelData data = NexusDuelData.get(server);
        java.util.Set<Duel> duels = new java.util.LinkedHashSet<>(BY_PLAYER.values());
        for (Duel d : duels) {
            ServerPlayer pa = server.getPlayerList().getPlayer(d.a), pb = server.getPlayerList().getPlayer(d.b);
            if (d.phase == 1 || d.phase == 2) {
                if (pa == null || pb == null) { cancel(server, d, "§7Duel interrompu."); continue; }
                contain(pa, data, server); contain(pb, data, server);
                if (server.getTickCount() % 4 == 0) borderParticles(server, data);
            }
            if (d.phase == 1) {
                if (d.timer % 20 == 0) { int s = d.timer / 20; if (s > 0) { title(pa, "§e" + s); title(pb, "§e" + s); ping(pa); ping(pb); } }
                if (--d.timer <= 0) {
                    d.phase = 2; freeze(pa, false); freeze(pb, false);
                    title(pa, "§a§lCOMBAT !"); title(pb, "§a§lCOMBAT !");
                    giveDirt(pa); giveDirt(pb);
                    announce(pa, pb, "§e+" + DIRT_GIVEN + " blocs de terre — tu peux build ! (retirés à la fin)");
                }
            }
        }
    }

    private static void contain(ServerPlayer p, NexusDuelData data, MinecraftServer server) {
        if (data.center == null) return;
        ServerLevel arena = level(server, data.dim);
        if (arena == null) return;
        double cx = data.center.getX() + 0.5, cz = data.center.getZ() + 0.5;
        if (p.level() != arena) { p.teleportTo(arena, cx, data.center.getY() + 1, cz, p.getYRot(), 0); p.setDeltaMovement(0, 0, 0); return; }
        double dx = p.getX() - cx, dz = p.getZ() - cz, r = data.radius;
        if (Math.abs(dx) > r || Math.abs(dz) > r) {
            double len = Math.sqrt(dx * dx + dz * dz); if (len < 0.001) len = 0.001;
            p.setDeltaMovement(-dx / len * 0.8, 0.15, -dz / len * 0.8);
            p.hurtMarked = true; p.hasImpulse = true;
            p.connection.send(new ClientboundSetEntityMotionPacket(p));
            if (Math.abs(dx) > r + 4 || Math.abs(dz) > r + 4) { p.teleportTo(arena, cx, data.center.getY() + 1, cz, p.getYRot(), 0); p.setDeltaMovement(0, 0, 0); }
        }
        double maxY = data.center.getY() + CEIL;
        if (p.getY() > maxY) {
            p.setDeltaMovement(p.getDeltaMovement().x * 0.5, -0.6, p.getDeltaMovement().z * 0.5);
            p.hurtMarked = true;
            p.connection.send(new ClientboundSetEntityMotionPacket(p));
            if (p.getY() > maxY + 4) { p.teleportTo(arena, cx, data.center.getY() + 1, cz, p.getYRot(), 0); p.setDeltaMovement(0, 0, 0); }
        }
    }

    private static void borderParticles(MinecraftServer server, NexusDuelData data) {
        ServerLevel lvl = level(server, data.dim);
        if (lvl == null || data.center == null) return;
        int r = data.radius; var c = data.center;
        var dust = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1f, 0.25f, 0.25f), 1.4f);
        for (int i = -r; i <= r; i++) for (int h = 1; h <= CEIL; h++) {
            double y = c.getY() + h;
            lvl.sendParticles(dust, c.getX() + i + 0.5, y, c.getZ() - r + 0.5, 1, 0, 0, 0, 0);
            lvl.sendParticles(dust, c.getX() + i + 0.5, y, c.getZ() + r + 0.5, 1, 0, 0, 0, 0);
            lvl.sendParticles(dust, c.getX() - r + 0.5, y, c.getZ() + i + 0.5, 1, 0, 0, 0, 0);
            lvl.sendParticles(dust, c.getX() + r + 0.5, y, c.getZ() + i + 0.5, 1, 0, 0, 0, 0);
        }
        double ceilY = c.getY() + CEIL;
        for (int i = -r; i <= r; i += 2) for (int j = -r; j <= r; j += 2)
            lvl.sendParticles(dust, c.getX() + i + 0.5, ceilY, c.getZ() + j + 0.5, 1, 0, 0, 0, 0);
    }

    /** Mort interceptée d'un combattant → il perd (aucune perte d'item, la mort est annulée). */
    public static boolean onDeath(ServerPlayer p) {
        Duel d = BY_PLAYER.get(p.getUUID());
        if (d == null) return false;
        if (d.phase == 2) { UUID winner = p.getUUID().equals(d.a) ? d.b : d.a; finish(p.server, d, winner, p.getUUID()); }
        else cancel(p.server, d, "§7Duel annulé.");
        return true;
    }

    public static void onLogout(ServerPlayer p) {
        QUEUE.remove(p.getUUID());
        Duel d = BY_PLAYER.get(p.getUUID());
        if (d == null) return;
        if (d.phase == 2) { UUID winner = p.getUUID().equals(d.a) ? d.b : d.a; finish(p.server, d, winner, p.getUUID()); }
        else cancel(p.server, d, "§7Duel interrompu.");
    }

    public static void adminStop(MinecraftServer server) {
        QUEUE.clear();
        for (Duel d : new java.util.LinkedHashSet<>(BY_PLAYER.values()))
            cancel(server, d, "§cLe duel a été arrêté par un administrateur.");
    }

    private static void finish(MinecraftServer server, Duel d, UUID winner, UUID loser) {
        clear(d);
        NexusDuelData data = NexusDuelData.get(server);
        ServerPlayer w = server.getPlayerList().getPlayer(winner), l = server.getPlayerList().getPlayer(loser);
        clearArena(server, data);
        sendOut(server, data, w); sendOut(server, data, l);
        String wn = w != null ? w.getScoreboardName() : "?";
        Component m = Component.literal("⚔ Duel terminé : ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(wn).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                .append(Component.literal(" gagne !").withStyle(ChatFormatting.GOLD));
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) sp.sendSystemMessage(m);
        if (w != null) { title(w, "§a§lVICTOIRE"); w.level().playSound(null, w.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1.2f); }
        if (l != null) title(l, "§c§lDÉFAITE");
    }

    private static void cancel(MinecraftServer server, Duel d, String reason) {
        clear(d);
        NexusDuelData data = NexusDuelData.get(server);
        ServerPlayer pa = server.getPlayerList().getPlayer(d.a), pb = server.getPlayerList().getPlayer(d.b);
        clearArena(server, data);
        sendOut(server, data, pa); sendOut(server, data, pb);
        if (pa != null) msg(pa, reason); if (pb != null) msg(pb, reason);
    }

    private static void clear(Duel d) { d.phase = -1; BY_PLAYER.remove(d.a); BY_PLAYER.remove(d.b); }

    /** Soigne et sort le joueur de l'île flottante (vers la tribune) pour éviter une chute. */
    private static void sendOut(MinecraftServer server, NexusDuelData data, ServerPlayer p) {
        if (p == null) return;
        removeDirt(p);
        p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20); p.removeAllEffects(); p.clearFire();
        p.setDeltaMovement(0, 0, 0);
        ServerLevel lvl = level(server, data.dim);
        if (lvl != null && data.spectator != null)
            p.teleportTo(lvl, data.spectator.getX() + 0.5, data.spectator.getY(), data.spectator.getZ() + 0.5, p.getYRot(), 0);
    }

    private static void prepare(ServerPlayer p) {
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        p.removeAllEffects();
        p.clearFire();
        p.setDeltaMovement(0, 0, 0);
    }
    private static void freeze(ServerPlayer p, boolean on) {
        if (on) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 250, false, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.JUMP, 200, 250, false, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 250, false, false, false));
        } else {
            p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN); p.removeEffect(MobEffects.JUMP); p.removeEffect(MobEffects.WEAKNESS);
        }
    }

    /** Renvoie le nom du 1er objet interdit (conteneur) trouvé, ou null. */
    private static String firstForbidden(ServerPlayer p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (isContainer(s)) return s.getHoverName().getString();
        }
        return null;
    }
    private static boolean isContainer(ItemStack s) {
        if (s.isEmpty()) return false;
        Item it = s.getItem();
        if (it instanceof BundleItem) return true;
        if (it instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock) return true;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(it);
        if (key != null) {
            String ns = key.getNamespace(), path = key.getPath();
            if (ns.equals("sophisticatedbackpacks")) return true;
            if (path.contains("backpack") || path.contains("pouch") || path.contains("satchel")) return true;
        }
        CompoundTag tag = s.getTag();
        if (tag != null) {
            if (tag.contains("Items") || tag.contains("Inventory") || tag.contains("contents")) return true;
            if (tag.contains("BlockEntityTag") && tag.getCompound("BlockEntityTag").contains("Items")) return true;
        }
        return false;
    }
    private static void warnThrottled(ServerPlayer p, String text) {
        if (p == null) return;
        long now = p.level().getGameTime();
        Long last = WARN.get(p.getUUID());
        if (last != null && now - last < 40) return;
        WARN.put(p.getUUID(), now);
        msg(p, text);
    }
    /** Nombre d'objets portés (cases non vides : inventaire + armure + main gauche). */
    public static int countItems(net.minecraft.world.entity.player.Player p) {
        int n = 0; var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (!inv.getItem(i).isEmpty()) n++;
        return n;
    }
    private static void giveDirt(ServerPlayer p) {
        if (p == null) return;
        ItemStack dirt = new ItemStack(Items.DIRT, DIRT_GIVEN);
        if (!p.getInventory().add(dirt)) p.drop(dirt, false);
    }
    private static void removeDirt(ServerPlayer p) {
        if (p == null) return;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(Items.DIRT)) inv.setItem(i, ItemStack.EMPTY);
    }
    /** Retire TOUS les blocs posés par les joueurs dans la zone (garde la structure de l'arène). */
    private static void clearArena(MinecraftServer server, NexusDuelData data) {
        ServerLevel lvl = level(server, data.dim);
        if (lvl == null || data.center == null) return;
        int r = data.radius, cy = data.center.getY();
        var AIR = Blocks.AIR.defaultBlockState();
        for (int x = data.center.getX() - r; x <= data.center.getX() + r; x++)
            for (int z = data.center.getZ() - r; z <= data.center.getZ() + r; z++)
                for (int y = cy - 1; y <= cy + CEIL + 2; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    var b = lvl.getBlockState(pos).getBlock();
                    if (b == Blocks.AIR || b == Blocks.SMOOTH_STONE || b == Blocks.BARRIER
                            || b == NexusMod.PRET.get() || b == NexusMod.ARENE.get() || b == NexusMod.SPECTATEUR.get()) continue;
                    lvl.setBlock(pos, AIR, 2);
                }
    }

    private static float faceYaw(BlockPos from, BlockPos center) {
        if (center == null) return 0f;
        double dx = (center.getX() + 0.5) - (from.getX() + 0.5);
        double dz = (center.getZ() + 0.5) - (from.getZ() + 0.5);
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }
    private static ServerLevel level(MinecraftServer server, String dim) {
        ResourceLocation rl = ResourceLocation.tryParse(dim);
        return rl == null ? server.overworld() : server.getLevel(ResourceKey.create(Registries.DIMENSION, rl));
    }
    private static void msg(ServerPlayer p, String s) { p.displayClientMessage(Component.literal(s), false); }
    private static void announce(ServerPlayer a, ServerPlayer b, String s) { msg(a, s); msg(b, s); }
    private static void title(ServerPlayer p, String s) { p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(s))); }
    private static void ping(ServerPlayer p) { p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 1f, 1.5f); }
}
