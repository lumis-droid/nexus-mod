package com.nexus;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;

/**
 * Instantané NBT complet d'un Microp : génome (2 allèles), niveau, XP, bonheur, faim, nom,
 * identité de lignée et généalogie. Utilisé par la Caisse, le Pot, l'Œuf et le Portail
 * pour qu'AUCUNE donnée ne soit perdue au transport.
 */
public final class MicropSnapshot {
    private MicropSnapshot() {}

    /** Capture tout l'état d'un Microp vivant. */
    public static CompoundTag capture(Microbe m) {
        CompoundTag t = new CompoundTag();
        t.putInt("Gene", m.getGenome());
        t.putInt("AlA", m.getAlleleA()); t.putInt("AlB", m.getAlleleB());
        t.putInt("Level", m.getMicropLevel()); t.putInt("Xp", m.getXp());
        t.putInt("Happy", m.getHappiness()); t.putInt("Hunger", m.getHunger());
        String nm = m.hasCustomName() ? m.getCustomName().getString() : "";
        if (!nm.isEmpty()) t.putString("Name", nm);
        t.putInt("LinId", m.getLineageId());
        t.putInt("PAId", m.getParentAId()); t.putInt("PBId", m.getParentBId());
        t.putInt("ParentA", m.getParentA()); t.putInt("ParentB", m.getParentB());
        t.putIntArray("Grands", m.getGrands());
        t.putInt("Generation", m.getGeneration()); t.putBoolean("Inbred", m.isInbred());
        t.putInt("Maladie", m.getMaladie());
        t.putInt("Vita", m.getVita());
        t.putInt("BreedCd", m.getBreedCd());
        t.putInt("Hat", m.getHat());
        if (m.isBaby()) t.putInt("BabyTicks", 1);
        return t;
    }

    /** Restaure un instantané sur un Microp fraîchement créé (après finalizeSpawn). */
    public static void apply(CompoundTag t, Microbe m) {
        if (t == null) return;
        m.setMicropLevel(Math.max(1, t.getInt("Level")));
        m.setXp(t.getInt("Xp"));
        if (t.contains("Happy")) m.setHappiness(t.getInt("Happy"));
        if (t.contains("Hunger")) m.setHunger(t.getInt("Hunger"));
        String nm = t.getString("Name");
        if (!nm.isEmpty()) { m.setCustomName(Component.literal(nm)); m.setCustomNameVisible(true); }
        m.setIdentity(t.getInt("LinId"), t.getInt("PAId"), t.getInt("PBId"));
        m.setLineage(t.contains("ParentA") ? t.getInt("ParentA") : -1,
                     t.contains("ParentB") ? t.getInt("ParentB") : -1,
                     t.getInt("Generation"), t.getBoolean("Inbred"));
        int[] g = t.getIntArray("Grands");
        if (g.length == 4) m.setGrands(g);
        m.setMaladie(t.contains("Maladie") ? t.getInt("Maladie") : (t.getBoolean("Sick") ? Microbe.M_RHUME : 0));
        m.setVita(t.getInt("Vita"));
        m.setBreedCd(t.getInt("BreedCd"));
        m.setHat(t.getInt("Hat"));
    }

    /** Fait apparaître un Microp depuis un instantané (génome appliqué via finalizeSpawn + état restauré). */
    public static Microbe spawn(ServerLevel sl, CompoundTag snap, double x, double y, double z) {
        Microbe m = NexusMod.MICROBE.get().create(sl);
        if (m == null) return null;
        m.moveTo(x, y, z, sl.random.nextFloat() * 360f, 0);
        m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null, geneTag(snap));
        apply(snap, m);
        sl.addFreshEntity(m);
        return m;
    }

    /** Tag génome seul (pour finalizeSpawn) : allèles si présents, sinon gène simple. */
    public static CompoundTag geneTag(CompoundTag snap) {
        CompoundTag t = new CompoundTag();
        if (snap.contains("AlA")) { t.putInt("AlA", snap.getInt("AlA")); t.putInt("AlB", snap.getInt("AlB")); }
        else t.putInt("Gene", snap.getInt("Gene"));
        return t;
    }

    /** Instantané minimal depuis un simple génome (anciens conteneurs). */
    public static CompoundTag fromGene(int gene, int level, int happy, String name) {
        CompoundTag t = new CompoundTag();
        t.putInt("Gene", gene); t.putInt("AlA", gene); t.putInt("AlB", gene);
        t.putInt("Level", Math.max(1, level)); t.putInt("Happy", happy);
        if (name != null && !name.isEmpty()) t.putString("Name", name);
        return t;
    }

    public static int gene(CompoundTag t) { return t == null || !t.contains("Gene") ? -1 : t.getInt("Gene"); }
    public static int level(CompoundTag t) { return t == null || !t.contains("Level") ? 1 : t.getInt("Level"); }
    public static int happy(CompoundTag t) { return t == null ? 0 : t.getInt("Happy"); }
    public static String name(CompoundTag t) { return t == null ? "" : t.getString("Name"); }

    /** Ajoute de l'XP à un instantané (expéditions) : gère les montées de niveau. Renvoie le nb de niveaux gagnés. */
    public static int addXp(CompoundTag t, int add) {
        int level = level(t), xp = t.getInt("Xp"), gained = 0;
        xp += add;
        while (level < Microbe.MAX_LEVEL && xp >= Microbe.xpNeeded(level)) {
            xp -= Microbe.xpNeeded(level); level++; gained++;
        }
        if (level >= Microbe.MAX_LEVEL) xp = 0;
        t.putInt("Level", level); t.putInt("Xp", xp);
        return gained;
    }
}
