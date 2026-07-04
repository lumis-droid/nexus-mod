package com.nexus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Journal des conteneurs : qui a posé, ouvert, refermé, pris ou déposé quoi, coffre par coffre.
 *  Le journal est attaché à la POSITION (il survit à la casse du bloc : impossible de l'effacer). */
public class CoffreLogData extends SavedData {
    public static final int MAX_PAR_COFFRE = 200;

    /** Une action : type 0 ouvert · 1 refermé (héritage) · 2 pris · 3 déposé · 4 posé · 5 détruit
     *  · 6 coup d'œil sans rien toucher (nb = durée en secondes). */
    public record Entree(long temps, String joueur, byte type, String item, int nb) {}

    public final Map<Long, List<Entree>> logs = new HashMap<>();

    public void ajoute(long pos, Entree e) {
        List<Entree> l = logs.computeIfAbsent(pos, k -> new ArrayList<>());
        l.add(e);
        while (l.size() > MAX_PAR_COFFRE) l.remove(0);
        setDirty();
    }

    public List<Entree> pour(long pos) { return logs.getOrDefault(pos, List.of()); }

    /** Session sans rien toucher : remplace le « ouvert » du joueur par un « coup d'œil » daté,
     *  au lieu d'empiler ouvert + refermé qui noient le journal. */
    public boolean fusionneOeil(long pos, String joueur, int secondes) {
        List<Entree> l = logs.get(pos);
        if (l == null) return false;
        for (int i = l.size() - 1; i >= 0 && i >= l.size() - 12; i--) {
            Entree e = l.get(i);
            if (e.type() == 0 && e.joueur().equals(joueur)) {
                l.set(i, new Entree(e.temps(), joueur, (byte) 6, "", secondes));
                setDirty();
                return true;
            }
        }
        return false;
    }

    public static CoffreLogData load(CompoundTag tag) {
        CoffreLogData d = new CoffreLogData();
        ListTag coffres = tag.getList("coffres", Tag.TAG_COMPOUND);
        for (int i = 0; i < coffres.size(); i++) {
            CompoundTag c = coffres.getCompound(i);
            List<Entree> l = new ArrayList<>();
            ListTag entrees = c.getList("e", Tag.TAG_COMPOUND);
            for (int j = 0; j < entrees.size(); j++) {
                CompoundTag t = entrees.getCompound(j);
                l.add(new Entree(t.getLong("t"), t.getString("j"), t.getByte("y"), t.getString("i"), t.getInt("n")));
            }
            d.logs.put(c.getLong("p"), l);
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag coffres = new ListTag();
        for (var e : logs.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putLong("p", e.getKey());
            ListTag entrees = new ListTag();
            for (Entree en : e.getValue()) {
                CompoundTag t = new CompoundTag();
                t.putLong("t", en.temps());
                t.putString("j", en.joueur());
                t.putByte("y", en.type());
                if (!en.item().isEmpty()) { t.putString("i", en.item()); t.putInt("n", en.nb()); }
                entrees.add(t);
            }
            c.put("e", entrees);
            coffres.add(c);
        }
        tag.put("coffres", coffres);
        return tag;
    }

    @SuppressWarnings("deprecation")
    public static CoffreLogData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(CoffreLogData::load, CoffreLogData::new, "nexus_coffre_logs");
    }
}
