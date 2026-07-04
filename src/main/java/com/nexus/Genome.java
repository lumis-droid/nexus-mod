package com.nexus;

import net.minecraft.util.RandomSource;

/**
 * Génome d'un Microp encodé dans un seul {@code int} (bitfield).
 * <p><b>Le système est simple :</b> chaque Microp a une COULEUR (5 possibles, qui se mélangent
 * à la reproduction) et peut porter des TRAITS physiques indépendants et cumulables :
 * queue d'otarie, ventre & oreilles d'otarie, lueur de luciole.
 * Motif, taille, caractère et shiny s'appliquent par-dessus, pareil pour tous.
 * <p>Un génome n'est jamais négatif ; les conteneurs utilisent {@code -1} comme « vide ».
 */
public final class Genome {
    public static final int PATTERNS = 4;
    public static final int TEMPERS = 5;
    public static final int SIZE_STEPS = 7;

    public static final int T_QUEUE = 1;
    public static final int T_VENTRE = 2;
    public static final int T_LUEUR = 4;
    public static final int T_LANTERNE = 8;
    public static final int T_CARAPACE = 16;
    public static final int T_ROC = 32;
    public static final int TRAITS_ALL = 63;
    private static final int[] TRAIT_BITS = { T_QUEUE, T_VENTRE, T_LUEUR, T_LANTERNE, T_CARAPACE, T_ROC };

    public static final String[] PATTERN_NAMES = { "Uni", "Taches", "Rayures", "Marbré" };
    public static final String[] TEMPER_NAMES  = { "Calme", "Joueur", "Glouton", "Timide", "Vif" };
    public static final String[] SIZE_NAMES     = { "Nain", "Très petit", "Petit", "Normal", "Grand", "Très grand", "Géant" };
    public static final String[] TRAIT_NAMES    = { "Queue d'otarie", "Ventre d'otarie", "Lueur de luciole",
                                                    "Lanterne de luciole", "Carapace de caillou", "Cornes de roche" };
    public static final String[] RARITY_NAMES   = { "Commun", "Peu commun", "Rare", "Épique", "Légendaire" };
    /** Codes couleur (§) pour afficher la rareté. */
    public static final String[] RARITY_COLORS  = { "§7", "§a", "§b", "§d", "§6" };
    /** RGB des 5 couleurs de base (partagé rendu / GUI / teintes). */
    public static final int[] RGB = { 0xE0413A, 0x49C24A, 0x3A78E0, 0xE8D23A, 0xC44AE0 };

    private static final int S_COLOR = 0, S_SHINY = 3, S_PATTERN = 4, S_ACCENT = 6, S_SIZE = 9, S_TEMPER = 12,
            S_LEGACY_SPECIES = 15, S_TRAITS = 17;

    private Genome() {}

    private static int clamp(int v, int max) { return v < 0 ? 0 : (v > max ? max : v); }

    public static int pack(int color, boolean shiny, int pattern, int accent, int size, int temper) {
        return pack(color, shiny, pattern, accent, size, temper, 0);
    }
    /** Le 7e paramètre est le masque de TRAITS (T_QUEUE | T_VENTRE | T_LUEUR). */
    public static int pack(int color, boolean shiny, int pattern, int accent, int size, int temper, int traits) {
        return (clamp(color, 4) << S_COLOR)
             | ((shiny ? 1 : 0) << S_SHINY)
             | (clamp(pattern, PATTERNS - 1) << S_PATTERN)
             | (clamp(accent, 4) << S_ACCENT)
             | (clamp(size, SIZE_STEPS - 1) << S_SIZE)
             | (clamp(temper, TEMPERS - 1) << S_TEMPER)
             | ((traits & TRAITS_ALL) << S_TRAITS);
    }

    public static int color(int g)   { return (g >> S_COLOR) & 7; }
    public static boolean shiny(int g){ return ((g >> S_SHINY) & 1) != 0; }
    public static int pattern(int g) { return (g >> S_PATTERN) & 3; }
    public static int accent(int g)  { return (g >> S_ACCENT) & 7; }
    public static int size(int g)    { return (g >> S_SIZE) & 7; }
    public static int temper(int g)  { return (g >> S_TEMPER) & 7; }
    /** Masque de traits — migre automatiquement les anciens génomes « espèce Otarie ». */
    public static int traits(int g) {
        int t = (g >> S_TRAITS) & TRAITS_ALL;
        int legacy = (g >> S_LEGACY_SPECIES) & 3;
        if (legacy == 1) t |= T_QUEUE | T_VENTRE;
        if (legacy == 2) t |= T_LUEUR | T_LANTERNE;
        return t;
    }
    public static boolean hasTrait(int g, int trait) { return (traits(g) & trait) != 0; }
    /** Ajoute des traits à un génome (migrations). */
    public static int addTraits(int g, int mask) {
        return pack(color(g), shiny(g), pattern(g), accent(g), size(g), temper(g), traits(g) | mask);
    }
    /** Microp à part entière : 0 = classique, 1 = Otarie (queue+ventre), 2 = Luciole (lueur+lanterne), 3 = Caillou (carapace+roc). */
    public static int species(int g) {
        int t = traits(g);
        if ((t & (T_QUEUE | T_VENTRE)) == (T_QUEUE | T_VENTRE)) return 1;
        if ((t & (T_LUEUR | T_LANTERNE)) == (T_LUEUR | T_LANTERNE)) return 2;
        if ((t & (T_CARAPACE | T_ROC)) == (T_CARAPACE | T_ROC)) return 3;
        return 0;
    }

    /** Recompose un génome en forçant le bit shiny (utilisé par la reproduction). */
    public static int withShiny(int g, boolean shiny) {
        return pack(color(g), shiny, pattern(g), accent(g), size(g), temper(g), traits(g));
    }

    /** Facteur d'échelle visuel : 0.73 (nain) .. 1.27 (géant), taille 3 = 1.0. */
    public static float sizeMul(int size) { return 1.0f + (clamp(size, SIZE_STEPS - 1) - 3) * 0.09f; }

    /** Migration d'une ancienne valeur (couleur + shiny*10) vers un génome complet. */
    public static int fromLegacy(int v) { return pack(v % 10, v >= 10, 0, 0, 3, 0); }

    /** Libellé des traits : « Otarie », « Luciole » et « Caillou » sont de vrais Microps à part. */
    public static String traitsLabel(int g) {
        java.util.List<String> l = new java.util.ArrayList<>();
        boolean q = hasTrait(g, T_QUEUE), v = hasTrait(g, T_VENTRE);
        if (q && v) l.add("Otarie");
        else { if (q) l.add("queue d'otarie"); if (v) l.add("ventre d'otarie"); }
        boolean lu = hasTrait(g, T_LUEUR), la = hasTrait(g, T_LANTERNE);
        if (lu && la) l.add("Luciole");
        else { if (lu) l.add("lueur de luciole"); if (la) l.add("lanterne de luciole"); }
        boolean ca = hasTrait(g, T_CARAPACE), ro = hasTrait(g, T_ROC);
        if (ca && ro) l.add("Caillou");
        else { if (ca) l.add("carapace"); if (ro) l.add("cornes de roche"); }
        return String.join(", ", l);
    }


    /** Phénotype exprimé par une paire d'allèles (déterministe, aucun aléatoire). */
    public static int express(int a, int b) {
        int color = blendColor(color(a), color(b));
        boolean shiny = shiny(a) || shiny(b);
        int pattern = 0, accent = color;
        if (pattern(a) != 0 && pattern(b) != 0) {
            pattern = Math.max(pattern(a), pattern(b));
            accent = pattern(a) >= pattern(b) ? accent(a) : accent(b);
        }
        int size = Math.round((size(a) + size(b)) / 2f);
        int temper = temper(a);
        int traits = traits(a) | traits(b);
        return pack(color, shiny, pattern, accent, size, temper, traits);
    }
    /** Mélange déterministe des couleurs : R+B=Violet, B+J=Vert, R+V=Jaune, sinon la 1re domine. */
    private static int blendColor(int a, int b) {
        if (a == b) return a;
        int lo = Math.min(a, b), hi = Math.max(a, b);
        if (lo == 0 && hi == 2) return 4;
        if (lo == 2 && hi == 3) return 1;
        if (lo == 0 && hi == 1) return 3;
        return a;
    }

    /** Chance qu'un petit hérite d'un trait selon le nombre de parents qui l'ont (0, 1 ou 2). */
    public static double traitChance(int parentsAvec) {
        return parentsAvec >= 2 ? 0.80 : parentsAvec == 1 ? 0.40 : 0.05;
    }
    /** Tire les traits du petit à partir des traits des 2 parents. */
    public static int rollTraits(int traitsA, int traitsB, RandomSource r) {
        int out = 0;
        for (int bit : TRAIT_BITS) {
            int avec = ((traitsA & bit) != 0 ? 1 : 0) + ((traitsB & bit) != 0 ? 1 : 0);
            if (r.nextDouble() < traitChance(avec)) out |= bit;
        }
        return out;
    }

    public static int[] wildPair(RandomSource r) { return wildPair(r, false, false, false); }
    public static int[] wildPair(RandomSource r, boolean nuit) { return wildPair(r, nuit, false, false); }
    /** Paire d'allèles d'un Microp sauvage. À l'état naturel il n'existe QUE des Microps purs :
     *  les 5 couleurs, l'OTARIE complète, la LUCIOLE (la nuit) ou le CAILLOU (pluie / grottes) —
     *  jamais de trait partiel. Les hybrides (« Bleu à queue d'otarie ») ne naissent que par élevage. */
    public static int[] wildPair(RandomSource r, boolean nuit, boolean pluie, boolean grotte) {
        int a = wildAllele(r), b = wildAllele(r);
        if (pattern(a) != 0 && pattern(b) == 0 && r.nextInt(10) < 7)
            b = pack(color(b), false, pattern(a), accent(a), size(b), temper(b), 0);
        if (r.nextInt(300) == 0)
            a = withShiny(a, true);
        int traits = 0;
        int roll = r.nextInt(100);
        if (grotte) { if (roll < 45) traits = T_CARAPACE | T_ROC; }
        else if (pluie && roll < 30) traits = T_CARAPACE | T_ROC;
        else if (nuit) { if (roll < 8) traits = T_LUEUR | T_LANTERNE; else if (roll < 13) traits = T_QUEUE | T_VENTRE; }
        else if (roll < 6) traits = T_QUEUE | T_VENTRE;
        a = pack(color(a), shiny(a), pattern(a), accent(a), size(a), temper(a), traits);
        b = pack(color(b), shiny(b), pattern(b), accent(b), size(b), temper(b), traits);
        return new int[] { a, b };
    }
    /** Un allèle sauvage : couleur/caractère toujours tirés, ~12% motif ou taille marquée. */
    private static int wildAllele(RandomSource r) {
        int color = r.nextInt(5);
        int temper = r.nextInt(TEMPERS);
        int size = 3, pattern = 0, accent = color;
        if (r.nextInt(100) < 12) {
            if (r.nextBoolean()) { pattern = specialPattern(r); accent = r.nextInt(5); }
            else size = extremeSize(r);
        }
        return pack(color, false, pattern, accent, size, temper, 0);
    }
    private static int specialPattern(RandomSource r) { int x = r.nextInt(10); return x < 6 ? 1 : x < 9 ? 2 : 3; }
    private static int extremeSize(RandomSource r) { int[] s = { 0, 1, 2, 4, 5, 6 }; return s[r.nextInt(s.length)]; }

    /** Les 2 allèles de l'enfant : un gamète de chaque parent + traits tirés à part.
     *  {@code mutMulA/B} multiplie le taux de mutation du gamète (2 si le parent est consanguin). */
    public static int[] inheritPair(int pa1, int pa2, int pb1, int pb2, RandomSource r, int mutMulA, int mutMulB) {
        int ga = gamete(pa1, pa2, r, mutMulA);
        int gb = gamete(pb1, pb2, r, mutMulB);
        int traits = rollTraits(traits(pa1) | traits(pa2), traits(pb1) | traits(pb2), r);
        ga = pack(color(ga), false, pattern(ga), accent(ga), size(ga), temper(ga), traits);
        gb = pack(color(gb), false, pattern(gb), accent(gb), size(gb), temper(gb), traits);
        return new int[] { ga, gb };
    }
    /** Gamète : pour chaque gène, un des 2 allèles du parent au hasard (recombinaison), + petites mutations. */
    private static int gamete(int a, int b, RandomSource r, int mutMul) {
        int color   = mutate(pick(color(a), color(b), r), 5, 20, mutMul, r);
        int pattern = mutate(pick(pattern(a), pattern(b), r), PATTERNS, 12, mutMul, r);
        int accent  = mutate(pick(accent(a), accent(b), r), 5, 12, mutMul, r);
        int size    = driftSize(pick(size(a), size(b), r), r);
        int temper  = mutate(pick(temper(a), temper(b), r), TEMPERS, 8, mutMul, r);
        return pack(color, false, pattern, accent, size, temper, 0);
    }
    private static int pick(int a, int b, RandomSource r) { return r.nextBoolean() ? a : b; }
    private static int mutate(int v, int count, int oneIn, int mul, RandomSource r) {
        return r.nextInt(Math.max(1, oneIn / mul)) == 0 ? r.nextInt(count) : v;
    }
    private static int driftSize(int v, RandomSource r) {
        int d = r.nextInt(5) == 0 ? (r.nextBoolean() ? 1 : -1) : 0;
        return clamp(v + d, SIZE_STEPS - 1);
    }

    /** Traits portés (sur 1 allèle) mais non exprimés — pour l'affichage du scan. Vide si rien de caché. */
    public static java.util.List<String> carried(int a, int b) {
        java.util.List<String> out = new java.util.ArrayList<>();
        int phe = express(a, b);
        if (pattern(phe) == 0) {
            int p = Math.max(pattern(a), pattern(b));
            if (p != 0) out.add(PATTERN_NAMES[p]);
        }
        int hiddenTemper = temper(b);
        if (hiddenTemper != temper(phe)) out.add(TEMPER_NAMES[hiddenTemper]);
        return out;
    }

    public static int rarity(int g) {
        int pts = 0;
        int p = pattern(g);
        if (p == 1) pts += 1; else if (p == 2) pts += 2; else if (p == 3) pts += 3;
        if (p != 0 && accent(g) != color(g)) pts += 1;
        int sz = size(g);
        if (sz == 0 || sz == 6) pts += 2; else if (sz == 1 || sz == 5) pts += 1;
        int t = traits(g);
        if ((t & T_QUEUE) != 0) pts += 1;
        if ((t & T_VENTRE) != 0) pts += 1;
        if ((t & T_LUEUR) != 0) pts += 2;
        if ((t & T_LANTERNE) != 0) pts += 1;
        if ((t & T_CARAPACE) != 0) pts += 1;
        if ((t & T_ROC) != 0) pts += 1;
        if (shiny(g)) pts += 5;
        return pts >= 8 ? 4 : pts >= 5 ? 3 : pts >= 3 ? 2 : pts >= 1 ? 1 : 0;
    }
    public static String rarityLabel(int g) {
        int t = rarity(g);
        return RARITY_COLORS[t] + RARITY_NAMES[t];
    }
}
