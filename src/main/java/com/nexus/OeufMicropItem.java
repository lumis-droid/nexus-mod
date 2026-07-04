package com.nexus;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Œuf de Microp : pondu par 2 Microps amoureux. Clic droit pour le faire éclore (génome complet dans le NBT). */
public class OeufMicropItem extends Item {
    /** Couleurs d'affichage (teinte de la coquille), alignées sur MicrobeData. */
    public static final int[] RGB = Genome.RGB;

    public OeufMicropItem(Properties p) { super(p); }

    /** Crée un œuf portant un génome simple (les 2 allèles = ce gène). */
    public static ItemStack make(int gene) {
        ItemStack s = new ItemStack(NexusMod.OEUF_MICROP.get());
        CompoundTag t = s.getOrCreateTag();
        t.putInt("Gene", gene); t.putInt("AlA", gene); t.putInt("AlB", gene);
        return s;
    }
    /** Crée un œuf portant une paire d'allèles (le Gene affiché = phénotype exprimé). */
    public static ItemStack make(int[] pair) {
        ItemStack s = new ItemStack(NexusMod.OEUF_MICROP.get());
        CompoundTag t = s.getOrCreateTag();
        t.putInt("Gene", Genome.express(pair[0], pair[1]));
        t.putInt("AlA", pair[0]); t.putInt("AlB", pair[1]);
        return s;
    }
    /** Crée un œuf pondu : allèles + lignée complète (génomes ET IDs des parents, génération, consanguinité, grands-parents). */
    public static ItemStack make(int[] pair, int parentA, int parentB, int pAId, int pBId, int gen, boolean inbred, int[] grands) {
        ItemStack s = make(pair);
        CompoundTag t = s.getOrCreateTag();
        t.putInt("ParentA", parentA); t.putInt("ParentB", parentB);
        t.putInt("PAId", pAId); t.putInt("PBId", pBId);
        t.putInt("Gen", gen); t.putBoolean("Inbred", inbred);
        t.putIntArray("Grands", grands);
        return s;
    }
    /** Applique la lignée de l'œuf au Microp éclos. */
    static void applyLineage(ItemStack egg, Microbe m) {
        CompoundTag t = egg.getTag();
        if (t == null) return;
        int pA = t.contains("ParentA") ? t.getInt("ParentA") : -1;
        int pB = t.contains("ParentB") ? t.getInt("ParentB") : -1;
        m.setLineage(pA, pB, t.getInt("Gen"), t.getBoolean("Inbred"));
        m.setIdentity(0, t.getInt("PAId"), t.getInt("PBId"));
        int[] g = t.getIntArray("Grands");
        if (g.length == 4) m.setGrands(g);
    }
    /** Génome (phénotype) de l'œuf (compatible ancien format Color/Shiny). */
    public static int gene(ItemStack s) {
        CompoundTag t = s.getTag();
        if (t == null) return Genome.pack(0, false, 0, 0, 3, 0);
        if (t.contains("Gene")) return t.getInt("Gene");
        return Genome.pack(t.getInt("Color"), t.getBoolean("Shiny"), 0, 0, 3, 0);
    }
    /** Tag génome (allèles si présents) pour finalizeSpawn. */
    private static CompoundTag geneTag(ItemStack s) {
        CompoundTag t = new CompoundTag();
        CompoundTag e = s.getTag();
        if (e != null && e.contains("AlA")) { t.putInt("AlA", e.getInt("AlA")); t.putInt("AlB", e.getInt("AlB")); }
        else t.putInt("Gene", gene(s));
        return t;
    }
    public static int color(ItemStack s) { return Genome.color(gene(s)); }
    public static boolean shiny(ItemStack s) { return Genome.shiny(gene(s)); }
    public static int tint(ItemStack s) { int c = color(s); return c >= 0 && c < RGB.length ? RGB[c] : 0xFFFFFF; }

    @Override public boolean isFoil(ItemStack s) { return shiny(s); }

    public static final int INCUB_TIME = 600;

    /** Couvaison d'un œuf au sol (appelée par un Microp adulte proche dans un vivarium).
     *  Renvoie true quand l'œuf éclot en bébé. */
    public static boolean incubate(ServerLevel sl, net.minecraft.world.entity.item.ItemEntity ie, int add) {
        ItemStack egg = ie.getItem();
        CompoundTag t = egg.getOrCreateTag();
        int incub = t.getInt("Incub") + add;
        if (incub < INCUB_TIME) {
            t.putInt("Incub", incub);
            if (sl.random.nextInt(5) == 0)
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, ie.getX(), ie.getY() + 0.3, ie.getZ(), 1, 0.1, 0.1, 0.1, 0.0);
            return false;
        }
        t.putInt("Incub", 0);
        Microbe m = NexusMod.MICROBE.get().create(sl);
        if (m != null) {
            m.moveTo(ie.getX(), ie.getY() + 0.05, ie.getZ(), sl.random.nextFloat() * 360f, 0);
            m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.BREEDING, null, geneTag(egg));
            m.setMicropLevel(1);
            m.setBaby(Microbe.BABY_TICKS);
            applyLineage(egg, m);
            boolean placed = false;
            for (int dy = 0; dy >= -2 && !placed; dy--) {
                BlockPos bp = ie.blockPosition().offset(0, dy, 0);
                if (sl.getBlockState(bp).getBlock() instanceof VivariumBlock viv) placed = viv.accept(sl, bp, m, null);
            }
            if (!placed) m.setHome(ie.blockPosition(), 2);
            sl.addFreshEntity(m);
        }
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, ie.getX(), ie.getY() + 0.3, ie.getZ(), 6, 0.2, 0.2, 0.2, 0.0);
        sl.playSound(null, ie.blockPosition(), SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 0.8f, 1.5f);
        if (sl.getNearestPlayer(ie, 12) instanceof net.minecraft.server.level.ServerPlayer sp) {
            Objectifs.inc(sp, "hatch", 1);
            if (t.getInt("Gen") >= 3) Objectifs.inc(sp, "gen3", 1);
        }
        egg.shrink(1);
        if (egg.isEmpty()) ie.discard();
        return true;
    }

    /** Clic droit : POSE délicatement l'œuf au sol — il n'éclot QUE près d'un Incubateur. */
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level lvl = ctx.getLevel();
        if (lvl.isClientSide || !(lvl instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        ItemStack stack = ctx.getItemInHand();
        BlockPos spawn = ctx.getClickedPos().relative(ctx.getClickedFace());
        ItemStack un = stack.copy(); un.setCount(1);
        net.minecraft.world.entity.item.ItemEntity ie = new net.minecraft.world.entity.item.ItemEntity(
                sl, spawn.getX() + 0.5, spawn.getY() + 0.15, spawn.getZ() + 0.5, un);
        ie.setDeltaMovement(0, 0, 0);
        ie.setDefaultPickUpDelay();
        sl.addFreshEntity(ie);
        sl.playSound(null, spawn, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
        boolean incubProche = !sl.getEntitiesOfClass(UtilityEntity.class,
                new net.minecraft.world.phys.AABB(spawn).inflate(4), u -> u.kind() == UtilityEntity.INCUBATEUR).isEmpty();
        if (ctx.getPlayer() instanceof net.minecraft.server.level.ServerPlayer sp && !incubProche)
            sp.displayClientMessage(Component.literal("§eL'œuf n'éclora que près d'un §fIncubateur §e(à poser à côté de l'enclos)."), true);
        if (ctx.getPlayer() == null || !ctx.getPlayer().isCreative()) stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        int g = gene(stack);
        int c = Genome.color(g);
        String name = c >= 0 && c < MicrobeData.NAMES.length ? MicrobeData.NAMES[c] : "?";
        String tr = Genome.traitsLabel(g);
        tooltip.add(Component.literal("§7Éclot en : §f" + name + (tr.isEmpty() ? "" : " §b(" + tr + ")") + (Genome.shiny(g) ? " §e✦ Shiny" : "")));
        if (Genome.pattern(g) != 0) tooltip.add(Component.literal("§7Motif : §f" + Genome.PATTERN_NAMES[Genome.pattern(g)]));
        tooltip.add(Component.literal("§7Rareté : " + Genome.rarityLabel(g)));
        tooltip.add(Component.literal("§8Clic droit : pose l'œuf. Il n'éclot QUE près"));
        tooltip.add(Component.literal("§8d'un §fIncubateur§8 posé (à côté de l'enclos)."));
    }
}
