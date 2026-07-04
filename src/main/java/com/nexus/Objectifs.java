package com.nexus;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Objectifs d'élevage du Carnet : progression par joueur (NBT persistant) + récompenses à réclamer. */
public final class Objectifs {
    /** Un objectif : clé de stat, cible, libellé, récompense. */
    public record Objectif(String key, int target, String label, Supplier<Item> reward, int rewardCount) {}

    public static final List<Objectif> LISTE = List.of(
            new Objectif("cap",         1,  "Attrape ton premier Microp",            () -> NexusMod.PIECE_GLUANTE.get(), 10),
            new Objectif("cap",         10, "Attrape 10 Microps",                    () -> NexusMod.CROCS.get(), 16),
            new Objectif("cap_motif",   1,  "Attrape un Microp à motif",             () -> NexusMod.GELEE_MICROP.get(), 5),
            new Objectif("cap_shiny",   1,  "Attrape un Microp ✦ Shiny",             () -> NexusMod.POUSSIERE_ETOILE.get(), 1),
            new Objectif("cap_otarie",  1,  "Attrape une Otarie",                    () -> NexusMod.ECLAT_PRISMATIQUE.get(), 2),
            new Objectif("cap_luciole", 1,  "Attrape une Luciole",                   () -> NexusMod.NECTAR_LUNAIRE.get(), 2),
            new Objectif("cap_caillou", 1,  "Attrape un Caillou",                    () -> NexusMod.ECLAT_PRISMATIQUE.get(), 2),
            new Objectif("hatch",       1,  "Fais éclore un œuf de Microp",          () -> NexusMod.CROCS.get(), 8),
            new Objectif("gen3",        1,  "Fais éclore un Microp de génération 3+",() -> NexusMod.PIECE_GLUANTE.get(), 25),
            new Objectif("exp",         5,  "Termine 5 expéditions",                 () -> NexusMod.PERLE_ABYSSALE.get(), 1),
            new Objectif("exp_abysse",  1,  "Termine une expédition dans l'Abysse",  () -> NexusMod.PIECE_GLUANTE.get(), 30),
            new Objectif("scan_lvl10",  1,  "Scanne un Microp niveau 10",            () -> NexusMod.ECLAT_PRISMATIQUE.get(), 3),
            new Objectif("soin",        1,  "Soigne un Microp malade",               () -> NexusMod.GELEE_MICROP.get(), 8)
    );

    private static final String KEY_STATS = "nexus_objectifs";
    private static final String KEY_CLAIMED = "nexus_objectifs_claimed";

    private Objectifs() {}

    private static CompoundTag persist(Player p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG); }

    /** Incrémente une stat d'élevage (ne fait rien si le joueur est null). */
    public static void inc(ServerPlayer p, String key, int n) {
        if (p == null) return;
        CompoundTag persist = persist(p);
        CompoundTag stats = persist.getCompound(KEY_STATS);
        stats.putInt(key, stats.getInt(key) + n);
        persist.put(KEY_STATS, stats);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persist);
    }

    public static int stat(Player p, String key) { return persist(p).getCompound(KEY_STATS).getInt(key); }
    public static int claimedMask(Player p) { return persist(p).getInt(KEY_CLAIMED); }

    /** Progression de chaque objectif (bornée à la cible), pour l'envoi au client. */
    public static int[] progress(Player p) {
        int[] out = new int[LISTE.size()];
        for (int i = 0; i < LISTE.size(); i++) out[i] = Math.min(LISTE.get(i).target(), stat(p, LISTE.get(i).key()));
        return out;
    }

    /** Statistiques brutes d'éleveur (page Stats du Carnet) : capturés, éclos, expéditions, shinies, soins. */
    public static int[] rawStats(Player p) {
        return new int[] { stat(p, "cap"), stat(p, "hatch"), stat(p, "exp"), stat(p, "cap_shiny"), stat(p, "soin") };
    }

    /** Réclame la récompense de l'objectif i : la donne UNE seule fois si la cible est atteinte. */
    public static boolean claim(ServerPlayer p, int i) {
        if (i < 0 || i >= LISTE.size()) return false;
        Objectif o = LISTE.get(i);
        if (stat(p, o.key()) < o.target()) return false;
        CompoundTag persist = persist(p);
        int mask = persist.getInt(KEY_CLAIMED);
        if ((mask & (1 << i)) != 0) return false;
        persist.putInt(KEY_CLAIMED, mask | (1 << i));
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persist);
        ItemStack reward = new ItemStack(o.reward().get(), o.rewardCount());
        if (!p.getInventory().add(reward)) p.drop(reward, false);
        p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.3f);
        p.displayClientMessage(net.minecraft.network.chat.Component.literal(
                "§6✦ Objectif accompli : §f" + o.label() + " §7→ §f" + o.rewardCount() + "× " + reward.getHoverName().getString()), false);
        return true;
    }
}
