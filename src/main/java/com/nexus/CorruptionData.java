package com.nexus;

import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Cœurs corrompus d'un joueur : compteur PERSISTANT (stocké dans le NBT persistant du joueur,
 * survit à la mort et à la déconnexion). Indépendant de l'effet Corruption.
 * Chaque cœur corrompu rend un cœur INUTILISABLE : un modificateur réduit la vie max de 2 PV
 * par cœur corrompu. Les cœurs corrompus restent affichés (verrouillés) en bout de barre.
 * On laisse toujours au moins 1 cœur jouable.
 */
public final class CorruptionData {
    private static final String KEY = "nexus_corrupted_hearts";
    private static final UUID MH_UUID = UUID.fromString("7b9c2f10-3a4d-4e5f-9a1b-2c3d4e5f6a7b");
    private static final String MH_NAME = "nexus_corruption";

    public static int get(Player p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(KEY);
    }

    public static void set(Player p, int v) {
        CompoundTag persist = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persist.putInt(KEY, Math.max(0, v));
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persist);
    }

    /** Nombre total de cœurs « de base » (sans nos modificateurs) — sert de plafond. */
    public static int baseHearts(Player p) {
        AttributeInstance inst = p.getAttribute(Attributes.MAX_HEALTH);
        double base = inst != null ? inst.getBaseValue() : 20.0;
        return Mth.ceil(base / 2.0f);
    }

    /**
     * (Ré)applique le modificateur de vie max selon le nombre de cœurs corrompus.
     * À appeler côté SERVEUR après chaque changement, au login et au respawn.
     */
    public static void applyMaxHealth(Player p) {
        AttributeInstance inst = p.getAttribute(Attributes.MAX_HEALTH);
        if (inst == null) return;
        inst.removeModifier(MH_UUID);
        int max = Math.max(0, baseHearts(p) - 1);
        int hearts = Math.min(get(p), max);
        if (hearts != get(p)) set(p, hearts);
        if (hearts > 0) {
            inst.addPermanentModifier(new AttributeModifier(
                    MH_UUID, MH_NAME, -2.0 * hearts, AttributeModifier.Operation.ADDITION));
        }
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    private CorruptionData() {}
}
