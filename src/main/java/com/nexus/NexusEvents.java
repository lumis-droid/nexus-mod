package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.core.particles.DustParticleOptions;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NexusMod.MODID)
public class NexusEvents {

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel sl)) return;
        if (NexusMiniJeux.onBreak(e)) return;
        long key = e.getPos().asLong();
        NexusSavedData data = NexusSavedData.get(sl);

        if (data.reinforced.contains(key)) {
            e.setCanceled(true);
            if (e.getPlayer() != null)
                e.getPlayer().displayClientMessage(
                    Component.translatable("message.nexus.unbreakable").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (data.noDrop.contains(key)) {
            e.setCanceled(true);
            sl.destroyBlock(e.getPos(), false);
            data.noDrop.remove(key);
            data.setDirty();
            NexusNetwork.syncDimension(sl);
            return;
        }
        if (data.corrupted.containsKey(key)) {
            e.setCanceled(true);
            sl.destroyBlock(e.getPos(), false);
            data.corrupted.remove(key);
            data.setDirty();
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate e) {
        if (!(e.getLevel() instanceof ServerLevel sl)) return;
        NexusSavedData data = NexusSavedData.get(sl);
        if (data.reinforced.isEmpty()) return;
        e.getAffectedBlocks().removeIf(pos -> data.reinforced.contains(pos.asLong()));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            NexusNetwork.syncToPlayer(sp);
            CorruptionData.applyMaxHealth(sp);
            NexusNetwork.syncCorruptionToPlayer(sp);
            if (NexusVanish.isVanished(sp.getUUID())) NexusVanish.enable(sp);
            NexusDecret.onLogin(sp);
            NexusVillage.onLogin(sp);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            NexusDuel.onLogout(sp);
            NexusBalMasque.onLogout(sp);
            NexusMiniJeux.onLogout(sp);
            NexusCoffreLog.onLogout(sp);
            NexusPouvoirs.onLogout(sp);
        }
    }

    @SubscribeEvent
    public static void onPvpMiniJeu(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
        NexusMiniJeux.onHurtJoueur(e);
    }

    @SubscribeEvent
    public static void onAttaqueMiniJeu(net.minecraftforge.event.entity.player.AttackEntityEvent e) {
        if (e.getEntity().level().isClientSide || !(e.getEntity() instanceof ServerPlayer sp)) return;
        if (NexusMiniJeux.onAttack(sp, e.getTarget())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRamassageMiniJeu(net.minecraftforge.event.entity.player.EntityItemPickupEvent e) {
        if (NexusMiniJeux.onPickup(e)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPoseMiniJeu(BlockEvent.EntityPlaceEvent e) {
        NexusMiniJeux.onPlace(e);
    }

    @SubscribeEvent
    public static void onChat(net.minecraftforge.event.ServerChatEvent e) {
        Component remplace = NexusDecret.transformeChat(e.getPlayer().server, e.getMessage().getString());
        if (remplace != null) e.setMessage(remplace);
    }

    @SubscribeEvent
    public static void onServerStarted(net.minecraftforge.event.server.ServerStartedEvent e) {
        NexusDecret.onServerStarted(e.getServer());
    }

    @SubscribeEvent
    public static void onBottleCorruption(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel sl)) return;
        if (!e.getItemStack().is(net.minecraft.world.item.Items.GLASS_BOTTLE)) return;
        long key = e.getPos().asLong();
        boolean isCorruption = sl.getBlockState(e.getPos()).is(NexusMod.CORRUPTION.get()) || NexusSavedData.get(sl).corrupted.containsKey(key);
        if (!isCorruption) return;
        var p = e.getEntity();
        if (!p.getAbilities().instabuild) e.getItemStack().shrink(1);
        net.minecraft.world.item.ItemStack bottled = new net.minecraft.world.item.ItemStack(NexusMod.CORRUPTION_BOUTEILLE.get());
        if (!p.getInventory().add(bottled)) p.drop(bottled, false);
        sl.playSound(null, e.getPos(), net.minecraft.sounds.SoundEvents.BOTTLE_FILL, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 0.6f);
        e.setCanceled(true);
        e.setCancellationResult(net.minecraft.world.InteractionResult.CONSUME);
    }

    @SubscribeEvent
    public static void onCorruptHit(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
        if (NexusMiniJeux.onMobHit(e)) return;
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        var src = e.getSource().getEntity();
        if (NexusQueteData.get(p.server).phase == 5) return;
        if (src instanceof GlitchMob || src instanceof GlitchSkeleton) {
            e.setCanceled(true);
            int cur = CorruptionData.get(p);
            if (cur < CorruptionData.baseHearts(p) - 1) {
                CorruptionData.set(p, cur + 1);
                CorruptionData.applyMaxHealth(p);
                NexusNetwork.syncCorruptionToPlayer(p);
            }
        }
    }

    @SubscribeEvent
    public static void onMobSpawn(net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn e) {
        if (!(e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy)) return;
        var type = e.getSpawnType();
        if (type == net.minecraft.world.entity.MobSpawnType.SPAWNER
                || type == net.minecraft.world.entity.MobSpawnType.SPAWN_EGG
                || type == net.minecraft.world.entity.MobSpawnType.COMMAND) return;
        net.minecraft.server.level.ServerLevel sl = e.getLevel().getLevel();
        if (NexusSavedData.get(sl).totemLevel >= 6
                && TotemVillageBlockEntity.inVillage(sl, net.minecraft.core.BlockPos.containing(e.getX(), e.getY(), e.getZ())))
            e.setSpawnCancelled(true);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onDuelDeath(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && NexusDuel.onDeath(sp)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onQueteMort(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
        NexusQuete.onDeath(e);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer target && e.getEntity() instanceof ServerPlayer viewer
                && target != viewer && NexusVanish.isVanished(target.getUUID())) {
            NexusVanish.hideEquipFor(viewer, target);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            NexusNetwork.syncToPlayer(sp);
            CorruptionData.applyMaxHealth(sp);
            NexusNetwork.syncCorruptionToPlayer(sp);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            CorruptionData.applyMaxHealth(sp);
            NexusNetwork.syncCorruptionToPlayer(sp);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent e) {
        NexusCommands.register(e.getDispatcher());
    }

    private static final double TP_THRESHOLD = 12.0;
    private static final double POS_STIFFNESS = 0.45;
    private static final double MAX_IMPULSE = 1.4;
    private static final double BRACE_MASS = 6.0;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        NexusTeleport.tick(server);
        NexusDuel.tick(server);
        if (server.getTickCount() % 100 == 0) NexusElection.tick(server);
        if (server.getTickCount() % 20 == 10) NexusDecret.tick(server);
        if (server.getTickCount() % 20 == 5) NexusQuete.tick(server);
        NexusQuete.tickDemolition(server);
        NexusQuete.tickMessages(server);
        NexusMiniJeux.tick(server);
        if (server.getTickCount() % 20 == 15) NexusVillage.tick(server);
        if (server.getTickCount() % 1200 == 200) MicrobeSpawner.tick(server);
        if (server.getTickCount() % 20 == 0) CorruptionBlockEntity.globalTick(server);
        if (server.getTickCount() % 20 == 0) NexusNetwork.syncBondsAll(server);
        NexusBondData data = NexusBondData.get(server);
        if (data.bonds.isEmpty()) return;
        double max = NexusConfig.ROPE_MAX.get();
        for (NexusBondData.Bond b : data.bonds) {
            Entity pa = resolve(server, b.a);
            Entity pb = resolve(server, b.b);
            if (pa == null || pb == null) { b.prevA = null; b.prevB = null; continue; }

            if (pa.level() != pb.level()) {
                bringTogether(pb, pa);
                b.prevA = pa.position(); b.prevB = pb.position();
                continue;
            }

            Vec3 posA = pa.position(), posB = pb.position();

            if (b.prevA != null && b.prevB != null) {
                double movedA = posA.distanceTo(b.prevA);
                double movedB = posB.distanceTo(b.prevB);
                if (movedA > TP_THRESHOLD || movedB > TP_THRESHOLD) {
                    if (movedA >= movedB) bringTogether(pb, pa); else bringTogether(pa, pb);
                    b.prevA = pa.position(); b.prevB = pb.position();
                    continue;
                }
            }
            b.prevA = posA; b.prevB = posB;

            double dist = posA.distanceTo(posB);


            if (dist > max) {
                Vec3 dir = posB.subtract(posA).scale(1.0 / dist);
                double over = dist - max;
                Vec3 velA = pa.getDeltaMovement(), velB = pb.getDeltaMovement();
                double relVel = velB.subtract(velA).dot(dir);
                double impulse = over * POS_STIFFNESS + Math.max(0, relVel);
                impulse = Math.min(impulse, MAX_IMPULSE);
                double massA = pa.isShiftKeyDown() ? BRACE_MASS : 1.0;
                double massB = pb.isShiftKeyDown() ? BRACE_MASS : 1.0;
                double invA = 1.0 / massA, invB = 1.0 / massB, invSum = invA + invB;
                Vec3 imp = dir.scale(impulse);
                addVel(pa, imp.scale(invA / invSum));
                addVel(pb, imp.scale(-invB / invSum));
            }
        }
    }

    /** Resout un UUID en entite : joueur connecte, sinon mob dans une des dimensions. */
    public static Entity resolve(MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p != null) return p;
        for (ServerLevel lvl : server.getAllLevels()) {
            Entity ent = lvl.getEntity(id);
            if (ent != null) return ent;
        }
        return null;
    }

    private static void addVel(Entity ent, Vec3 v) {
        ent.setDeltaMovement(ent.getDeltaMovement().add(v));
        ent.hurtMarked = true;
        ent.hasImpulse = true;
        if (ent instanceof ServerPlayer sp) sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
    }

    /** Rapproche "who" de "target" (gere le changement de dimension) et coupe son elan. */
    private static void bringTogether(Entity who, Entity target) {
        who.fallDistance = 0f;
        if (who instanceof ServerPlayer sp) {
            sp.teleportTo((ServerLevel) target.level(), target.getX(), target.getY(), target.getZ(), sp.getYRot(), sp.getXRot());
            sp.setDeltaMovement(Vec3.ZERO);
            sp.hurtMarked = true;
            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
        } else {
            if (who.level() != target.level()) who.changeDimension((ServerLevel) target.level());
            who.teleportTo(target.getX(), target.getY(), target.getZ());
            who.setDeltaMovement(Vec3.ZERO);
            who.hurtMarked = true;
        }
    }
}
