package com.nexus;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;

/** Les VRAIS pouvoirs des Nyoxites : capacités passives (mécaniques, pas des potions)
 *  et capacité active déclenchée par la touche Pouvoir (R). Une seule Nyoxite portée. */
@Mod.EventBusSubscriber(modid = NexusMod.MODID)
public class NexusPouvoirs {

    /** prochaine utilisation autorisée (gameTime) par joueur. */
    private static final Map<UUID, Long> RECHARGE = new HashMap<>();
    /** immunité de chute temporaire (gameTime limite) : Ruée et Double saut du Zéphyr. */
    private static final Map<UUID, Long> SANS_CHUTE = new HashMap<>();
    /** joueurs actuellement fantômes (Spectre accroupi immobile). */
    private static final Map<UUID, Boolean> FANTOME = new HashMap<>();

    /** La Nyoxite portée dans le slot Curios « nyoxite » (null si aucune). */
    public static NyoxiteArtefactItem.Pouvoir equipee(LivingEntity e) {
        var inv = CuriosApi.getCuriosInventory(e).resolve();
        if (inv.isEmpty()) return null;
        for (var slot : inv.get().findCurios("nyoxite"))
            if (slot.stack().getItem() instanceof NyoxiteArtefactItem n) return n.pouvoir();
        return null;
    }


    private static final Map<NyoxiteArtefactItem.Pouvoir, Integer> COOLDOWNS = Map.of(
            NyoxiteArtefactItem.Pouvoir.COLOSSE, 25 * 20,
            NyoxiteArtefactItem.Pouvoir.ZEPHYR, 8 * 20,
            NyoxiteArtefactItem.Pouvoir.SALAMANDRE, 15 * 20,
            NyoxiteArtefactItem.Pouvoir.VIE, 45 * 20,
            NyoxiteArtefactItem.Pouvoir.SPECTRE, 20 * 20,
            NyoxiteArtefactItem.Pouvoir.ABYSSE, 12 * 20,
            NyoxiteArtefactItem.Pouvoir.TROUBLE, 3 * 20);

    public static void activePouvoir(ServerPlayer p) {
        NyoxiteArtefactItem.Pouvoir pv = equipee(p);
        if (pv == null) {
            p.displayClientMessage(Component.literal("§8Aucune Nyoxite équipée."), true);
            return;
        }
        long now = p.serverLevel().getGameTime();
        long pret = RECHARGE.getOrDefault(p.getUUID(), 0L);
        if (now < pret) {
            p.displayClientMessage(Component.literal("§7Pouvoir en recharge… §f" + ((pret - now) / 20 + 1) + " s"), true);
            return;
        }
        boolean lance = switch (pv) {
            case COLOSSE -> frappeSismique(p);
            case ZEPHYR -> ruee(p);
            case SALAMANDRE -> souffleArdent(p);
            case VIE -> eclosion(p);
            case SPECTRE -> pasSpectral(p);
            case ABYSSE -> poigneAbyssale(p);
            case TROUBLE -> trouble(p);
        };
        if (lance) RECHARGE.put(p.getUUID(), now + COOLDOWNS.get(pv));
    }

    /** Colosse : onde de choc qui projette tout à 8 blocs, fissures au sol. */
    private static boolean frappeSismique(ServerPlayer p) {
        ServerLevel sl = p.serverLevel();
        List<LivingEntity> cibles = sl.getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().inflate(8), e -> e != p && e.distanceTo(p) <= 8);
        for (LivingEntity e : cibles) {
            Vec3 dir = e.position().subtract(p.position()).normalize();
            e.setDeltaMovement(dir.x * 1.5, 0.65, dir.z * 1.5);
            e.hurtMarked = true;
            if (!(e instanceof Player)) e.hurt(sl.damageSources().playerAttack(p), 4f);
        }
        var sous = sl.getBlockState(p.blockPosition().below());
        for (int r = 2; r <= 8; r += 2)
            for (int a = 0; a < r * 4; a++) {
                double ang = Math.PI * 2 * a / (r * 4);
                double x = p.getX() + Math.cos(ang) * r, z = p.getZ() + Math.sin(ang) * r;
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, sous),
                        x, p.getY() + 0.1, z, 3, 0.2, 0.1, 0.2, 0.05);
            }
        sl.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.8f, 0.7f);
        sl.playSound(null, p.blockPosition(), SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1f, 0.5f);
        p.displayClientMessage(Component.literal("§9🗿 Frappe sismique !"), true);
        return true;
    }

    /** Zéphyr : ruée fulgurante dans la direction du regard. */
    private static boolean ruee(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * 2.2, Math.max(0.3, look.y * 0.9 + 0.25), look.z * 2.2);
        p.hurtMarked = true;
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
        SANS_CHUTE.put(p.getUUID(), p.serverLevel().getGameTime() + 80);
        p.serverLevel().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.4, p.getZ(), 20, 0.3, 0.2, 0.3, 0.05);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.8f, 1.6f);
        p.displayClientMessage(Component.literal("§f🌪 Ruée !"), true);
        return true;
    }

    /** Salamandre : cône de flammes de 6 blocs devant soi. */
    private static boolean souffleArdent(ServerPlayer p) {
        ServerLevel sl = p.serverLevel();
        Vec3 oeil = p.getEyePosition(), look = p.getLookAngle();
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(7), c -> c != p)) {
            Vec3 vers = e.getEyePosition().subtract(oeil);
            if (vers.length() <= 6.5 && vers.normalize().dot(look) > 0.55) {
                e.setSecondsOnFire(6);
                e.hurt(sl.damageSources().playerAttack(p), 3f);
            }
        }
        for (int i = 0; i < 40; i++) {
            double d = 0.8 + (i % 10) * 0.6;
            Vec3 dev = look.scale(d).add((sl.random.nextDouble() - 0.5) * d * 0.5, (sl.random.nextDouble() - 0.5) * d * 0.4, (sl.random.nextDouble() - 0.5) * d * 0.5);
            sl.sendParticles(ParticleTypes.FLAME, oeil.x + dev.x, oeil.y + dev.y, oeil.z + dev.z, 1, 0, 0, 0, 0.02);
        }
        sl.playSound(null, p.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1f, 0.8f);
        p.displayClientMessage(Component.literal("§6🔥 Souffle ardent !"), true);
        return true;
    }

    /** Puits de vie : vague de soin pour soi et les alliés proches, au prix de la faim. */
    private static boolean eclosion(ServerPlayer p) {
        ServerLevel sl = p.serverLevel();
        if (p.getFoodData().getFoodLevel() < 6) {
            p.displayClientMessage(Component.literal("§cTrop affamé pour donner de la vie (6 🍗 minimum)."), true);
            return false;
        }
        p.getFoodData().setFoodLevel(p.getFoodData().getFoodLevel() - 6);
        for (Player cible : sl.getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(8))) {
            cible.heal(6f);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, cible.getX(), cible.getY() + 1, cible.getZ(), 16, 0.4, 0.6, 0.4, 0.1);
        }
        sl.sendParticles(ParticleTypes.COMPOSTER, p.getX(), p.getY() + 0.3, p.getZ(), 50, 4, 0.5, 4, 0.02);
        sl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 0.8f);
        p.displayClientMessage(Component.literal("§a💚 Éclosion : la vie déborde !"), true);
        return true;
    }

    /** Spectre : clignement de 8 blocs à travers les murs. */
    private static boolean pasSpectral(ServerPlayer p) {
        ServerLevel sl = p.serverLevel();
        Vec3 look = p.getLookAngle();
        for (double d = 8; d >= 1.5; d -= 0.5) {
            Vec3 dest = p.position().add(look.scale(d));
            BlockPos pieds = BlockPos.containing(dest), tete = pieds.above();
            if (sl.getBlockState(pieds).getCollisionShape(sl, pieds).isEmpty()
                    && sl.getBlockState(tete).getCollisionShape(sl, tete).isEmpty()) {
                sl.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1, p.getZ(), 30, 0.3, 0.6, 0.3, 0.1);
                p.teleportTo(dest.x, dest.y, dest.z);
                p.fallDistance = 0;
                sl.sendParticles(ParticleTypes.PORTAL, dest.x, dest.y + 1, dest.z, 30, 0.3, 0.6, 0.3, 0.1);
                sl.playSound(null, BlockPos.containing(dest), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.2f);
                p.displayClientMessage(Component.literal("§5👻 Pas spectral."), true);
                return true;
            }
        }
        p.displayClientMessage(Component.literal("§8Aucun passage : tout est plein devant vous."), true);
        return false;
    }

    /** Abysse : un courant saisit la créature visée et l'attire jusqu'à vous. */
    private static boolean poigneAbyssale(ServerPlayer p) {
        ServerLevel sl = p.serverLevel();
        Vec3 oeil = p.getEyePosition(), look = p.getLookAngle();
        for (double d = 1.5; d <= 12; d += 0.5) {
            Vec3 pt = oeil.add(look.scale(d));
            List<LivingEntity> hits = sl.getEntitiesOfClass(LivingEntity.class,
                    new AABB(pt, pt).inflate(1.0), e -> e != p);
            if (hits.isEmpty()) continue;
            LivingEntity cible = hits.get(0);
            Vec3 dir = p.position().subtract(cible.position()).normalize();
            cible.setDeltaMovement(dir.scale(Math.min(1.8, d * 0.22)).add(0, 0.35, 0));
            cible.hurtMarked = true;
            for (double k = 0; k <= d; k += 0.5) {
                Vec3 lp = oeil.add(look.scale(k));
                sl.sendParticles(ParticleTypes.BUBBLE_POP, lp.x, lp.y, lp.z, 2, 0.1, 0.1, 0.1, 0.01);
            }
            sl.playSound(null, p.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 1f, 0.7f);
            p.displayClientMessage(Component.literal("§3🌊 Poigne abyssale : " + cible.getName().getString() + " est happé !"), true);
            return true;
        }
        p.displayClientMessage(Component.literal("§8Rien à saisir dans votre ligne de mire."), true);
        return false;
    }

    /** Trouble : elle ne fait… rien. Enfin, presque. */
    private static boolean trouble(ServerPlayer p) {
        ServerLevel sl = p.serverLevel();
        if (sl.random.nextInt(100) == 0) {
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.6, 0.4, 0.02);
            sl.playSound(null, p.blockPosition(), SoundEvents.FOX_TELEPORT, SoundSource.PLAYERS, 1f, 0.6f);
            p.displayClientMessage(Component.literal("§8💨 Pouf. Voilà. C'est tout."), true);
        } else {
            p.displayClientMessage(Component.literal("§8La Nyoxite trouble reste muette."), true);
        }
        return true;
    }

    /** Double saut du Zéphyr : le client a déjà donné l'élan, le serveur valide et habille. */
    public static void doubleSaut(ServerPlayer p) {
        if (equipee(p) != NyoxiteArtefactItem.Pouvoir.ZEPHYR) return;
        SANS_CHUTE.put(p.getUUID(), p.serverLevel().getGameTime() + 100);
        p.serverLevel().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 12, 0.25, 0.1, 0.25, 0.04);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.7f, 1.6f);
    }


    @SubscribeEvent
    public static void onTickJoueur(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        NyoxiteArtefactItem.Pouvoir pv = p.tickCount % 5 == 0 ? equipee(p) : null;
        if (pv == null) {
            if (p.tickCount % 5 == 0 && FANTOME.remove(p.getUUID()) != null && !p.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY))
                p.setInvisible(false);
            return;
        }
        switch (pv) {
            case SALAMANDRE -> { if (p.getRemainingFireTicks() > 0) p.setRemainingFireTicks(0); }
            case ABYSSE -> {
                if (p.getAirSupply() < p.getMaxAirSupply()) p.setAirSupply(p.getMaxAirSupply());
                if (p.isSwimming()) {
                    Vec3 d = p.getDeltaMovement();
                    if (d.length() < 1.1) { p.setDeltaMovement(d.scale(1.18)); p.hurtMarked = true; }
                }
            }
            case SPECTRE -> {
                boolean immobile = p.isShiftKeyDown()
                        && p.position().distanceToSqr(p.xOld, p.yOld, p.zOld) < 0.0004;
                boolean etait = FANTOME.getOrDefault(p.getUUID(), false);
                if (immobile && !etait) {
                    p.setInvisible(true);
                    FANTOME.put(p.getUUID(), true);
                    for (Mob m : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24)))
                        if (m.getTarget() == p) m.setTarget(null);
                    p.serverLevel().sendParticles(ParticleTypes.SMOKE, p.getX(), p.getY() + 1, p.getZ(), 8, 0.2, 0.4, 0.2, 0.01);
                } else if (!immobile && etait) {
                    if (!p.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY)) p.setInvisible(false);
                    FANTOME.put(p.getUUID(), false);
                }
            }
            default -> {}
        }
    }

    /** Colosse : aucun recul, jamais. */
    @SubscribeEvent
    public static void onRecul(LivingKnockBackEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && equipee(p) == NyoxiteArtefactItem.Pouvoir.COLOSSE)
            e.setCanceled(true);
    }

    /** Colosse : pas de dégâts de chute · Zéphyr : pas de chute après Ruée/double saut. */
    @SubscribeEvent
    public static void onChute(LivingFallEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        NyoxiteArtefactItem.Pouvoir pv = equipee(p);
        if (pv == NyoxiteArtefactItem.Pouvoir.COLOSSE) { e.setCanceled(true); return; }
        if (pv == NyoxiteArtefactItem.Pouvoir.ZEPHYR
                && p.serverLevel().getGameTime() < SANS_CHUTE.getOrDefault(p.getUUID(), 0L))
            e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDegats(LivingHurtEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            NyoxiteArtefactItem.Pouvoir pv = equipee(p);
            if (pv == NyoxiteArtefactItem.Pouvoir.SALAMANDRE) {
                if (e.getSource().is(DamageTypeTags.IS_FIRE)) { e.setCanceled(true); return; }
                if (e.getSource().getDirectEntity() instanceof LivingEntity agresseur)
                    agresseur.setSecondsOnFire(3);
            }
        }
        if (e.getSource().getEntity() instanceof ServerPlayer attaquant
                && equipee(attaquant) == NyoxiteArtefactItem.Pouvoir.VIE
                && e.getEntity() != attaquant) {
            attaquant.heal(1f);
        }
    }

    /** Abysse : minage sous l'eau à pleine vitesse. */
    @SubscribeEvent
    public static void onVitesseMinage(PlayerEvent.BreakSpeed e) {
        if (e.getEntity().isEyeInFluidType(net.minecraftforge.common.ForgeMod.WATER_TYPE.get())
                && equipee(e.getEntity()) == NyoxiteArtefactItem.Pouvoir.ABYSSE)
            e.setNewSpeed(e.getNewSpeed() * 5f);
    }

    public static void onLogout(ServerPlayer p) {
        RECHARGE.remove(p.getUUID());
        SANS_CHUTE.remove(p.getUUID());
        FANTOME.remove(p.getUUID());
    }
}
