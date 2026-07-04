package com.nexus;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class NexusClientData {
    public static final Set<Long> reinforced = new HashSet<>();
    public static final Set<Long> noDrop = new HashSet<>();
    /** Liens de corde connus du client (paires d'UUID), pour le rendu de la laisse. */
    public static final List<UUID[]> bonds = new ArrayList<>();
    /** Cœurs corrompus persistants du joueur local (sync serveur), pour le HUD. */
    public static int corruptedHearts = 0;

    public static void update(long[] r, long[] n) {
        reinforced.clear();
        for (long l : r) reinforced.add(l);
        noDrop.clear();
        for (long l : n) noDrop.add(l);
    }

    public static void updateBonds(List<UUID[]> b) {
        bonds.clear();
        bonds.addAll(b);
    }
}
