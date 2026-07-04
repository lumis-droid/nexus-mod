package com.nexus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Vivarium : terrarium en verre creux. Les Microps relâchés vivent ENFERMÉS dedans (parois de collision).
 *  Collés côte à côte (≤6), les parois communes s'ouvrent : un seul habitat. Capacité = 1 Microp par bloc.
 *  Chaque bloc peut recevoir un SOL thématique (Kit de sol) avec un effet de gameplay. */
public class VivariumBlock extends Block {
    public static final int MAX_CLUSTER = 6;
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty SOL =
            net.minecraft.world.level.block.state.properties.IntegerProperty.create("floor", 0, 4);
    public static final int SOL_PRAIRIE = 0, SOL_SABLE = 1, SOL_BASSIN = 2, SOL_COPEAUX = 3, SOL_FLEURI = 4;
    public static final String[] SOL_NOMS = { "Prairie", "Sable fin", "Bassin", "Copeaux douillets", "Pré fleuri" };

    private static final VoxelShape FLOOR = Block.box(0, 0, 0, 16, 2, 16);
    private static final VoxelShape WN = Block.box(0, 0, 0, 16, 16, 1), WS = Block.box(0, 0, 15, 16, 16, 16),
            WW = Block.box(0, 0, 0, 1, 16, 16), WE = Block.box(15, 0, 0, 16, 16, 16);
    private static final VoxelShape CN = Block.box(0, 0, 0, 16, 48, 1), CS = Block.box(0, 0, 15, 16, 48, 16),
            CW = Block.box(0, 0, 0, 1, 48, 16), CE = Block.box(15, 0, 0, 16, 48, 16);
    private static final VoxelShape CTOP = Block.box(0, 15, 0, 16, 16, 16);

    public VivariumBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(SOUTH, false).setValue(EAST, false).setValue(WEST, false).setValue(SOL, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(NORTH, SOUTH, EAST, WEST, SOL); }

    private VoxelShape outline(BlockState s) {
        VoxelShape v = FLOOR;
        if (!s.getValue(NORTH)) v = Shapes.or(v, WN);
        if (!s.getValue(SOUTH)) v = Shapes.or(v, WS);
        if (!s.getValue(EAST)) v = Shapes.or(v, WE);
        if (!s.getValue(WEST)) v = Shapes.or(v, WW);
        return v;
    }
    private VoxelShape barrier(BlockState s) {
        VoxelShape v = Shapes.or(FLOOR, CTOP);
        if (!s.getValue(NORTH)) v = Shapes.or(v, CN);
        if (!s.getValue(SOUTH)) v = Shapes.or(v, CS);
        if (!s.getValue(EAST)) v = Shapes.or(v, CE);
        if (!s.getValue(WEST)) v = Shapes.or(v, CW);
        return v;
    }

    /** Tente de placer un Microp (relâché à la pince) dans ce vivarium. False + message si plein. */
    public boolean accept(ServerLevel sl, BlockPos vivPos, Microbe m, net.minecraft.world.entity.player.Player notify) {
        List<BlockPos> group = cluster(sl, vivPos);
        int cap = group.size();
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE, y = vivPos.getY();
        double cxs = 0, czs = 0;
        for (BlockPos b : group) { cxs += b.getX(); czs += b.getZ(); minX = Math.min(minX, b.getX()); maxX = Math.max(maxX, b.getX()); minZ = Math.min(minZ, b.getZ()); maxZ = Math.max(maxZ, b.getZ()); }
        AABB box = new AABB(minX, y, minZ, maxX + 1, y + 1, maxZ + 1);
        long others = sl.getEntitiesOfClass(Microbe.class, box).stream().filter(e -> e != m).count();
        if (others >= cap) {
            if (notify instanceof ServerPlayer sp) sp.displayClientMessage(Component.literal("§eHabitat plein (" + cap + " bloc(s) = " + cap + " Microp(s)).").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        BlockPos center = new BlockPos((int) Math.round(cxs / group.size()), y, (int) Math.round(czs / group.size()));
        int radius = Math.max(maxX - minX, maxZ - minZ) + 1;
        BlockPos in = group.get(sl.random.nextInt(group.size()));
        m.setHome(center, radius);
        m.setVivarium(minX, minZ, maxX, maxZ);
        m.setNoGravity(false);
        m.moveTo(in.getX() + 0.5, in.getY() + 0.2, in.getZ() + 0.5, m.getYRot(), 0);
        sl.playSound(null, vivPos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.7f, 1.5f);
        if (notify instanceof ServerPlayer sp) sp.displayClientMessage(Component.literal("§a✦ Microp placé dans le vivarium.").withStyle(ChatFormatting.GREEN), true);
        return true;
    }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return outline(s); }
    @Override public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        if (c instanceof net.minecraft.world.phys.shapes.EntityCollisionContext ec && ec.getEntity() instanceof Microbe) return barrier(s);
        return outline(s);
    }

    private boolean conn(LevelAccessor l, BlockPos p, Direction d) { return l.getBlockState(p.relative(d)).is(this); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        LevelAccessor l = ctx.getLevel(); BlockPos p = ctx.getClickedPos();
        return defaultBlockState()
                .setValue(NORTH, conn(l, p, Direction.NORTH)).setValue(SOUTH, conn(l, p, Direction.SOUTH))
                .setValue(EAST, conn(l, p, Direction.EAST)).setValue(WEST, conn(l, p, Direction.WEST));
    }

    @Override
    public BlockState updateShape(BlockState st, Direction dir, BlockState neighbor, LevelAccessor l, BlockPos pos, BlockPos nPos) {
        if (dir == Direction.NORTH) return st.setValue(NORTH, neighbor.is(this));
        if (dir == Direction.SOUTH) return st.setValue(SOUTH, neighbor.is(this));
        if (dir == Direction.EAST) return st.setValue(EAST, neighbor.is(this));
        if (dir == Direction.WEST) return st.setValue(WEST, neighbor.is(this));
        return st;
    }

    /** Taille de l'habitat relié (nombre de vivariums). */
    public int clusterSize(Level l, BlockPos start) { return cluster(l, start).size(); }

    private List<BlockPos> cluster(Level l, BlockPos start) {
        List<BlockPos> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        Deque<BlockPos> q = new ArrayDeque<>();
        q.add(start); seen.add(start.asLong());
        while (!q.isEmpty() && out.size() < MAX_CLUSTER) {
            BlockPos p = q.poll();
            if (!l.getBlockState(p).is(this)) continue;
            out.add(p);
            for (Direction d : Direction.Plane.HORIZONTAL) { BlockPos n = p.relative(d); if (seen.add(n.asLong())) q.add(n); }
        }
        return out;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof KitSolItem) return InteractionResult.PASS;
        if (held.isEmpty()) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                if (player.isShiftKeyDown()) bilan(level, pos, sp);
                else guideOuAstuce(level, pos, sp);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!held.is(NexusMod.POT_MICROPS_ITEM.get())) {
            if (!level.isClientSide && player instanceof ServerPlayer sp)
                sp.displayClientMessage(Component.literal("§7Pot = relâcher · main vide = infos · sneak+clic = bilan.").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.SUCCESS;
        }
        java.util.List<net.minecraft.nbt.CompoundTag> pot = PotMicropsItem.getMicrops(held);
        if (pot.isEmpty()) {
            if (!level.isClientSide && player instanceof ServerPlayer sp)
                sp.displayClientMessage(Component.literal("§7Ce pot est vide.").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.SUCCESS;
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ServerLevel sl = (ServerLevel) level;

        List<BlockPos> group = cluster(level, pos);
        int cap = group.size();
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        double cxs = 0, czs = 0; int y = pos.getY();
        for (BlockPos b : group) { cxs += b.getX(); czs += b.getZ(); minX = Math.min(minX, b.getX()); maxX = Math.max(maxX, b.getX()); minZ = Math.min(minZ, b.getZ()); maxZ = Math.max(maxZ, b.getZ()); }
        BlockPos center = new BlockPos((int) Math.round(cxs / group.size()), y, (int) Math.round(czs / group.size()));
        int radius = Math.max(maxX - minX, maxZ - minZ) + 1;

        AABB box = new AABB(minX, y, minZ, maxX + 1, y + 1, maxZ + 1);
        int existing = sl.getEntitiesOfClass(Microbe.class, box).size();
        int free = cap - existing;
        if (free <= 0) {
            if (player instanceof ServerPlayer sp)
                sp.displayClientMessage(Component.literal("§eHabitat plein (" + cap + " bloc(s) = " + cap + " Microp(s) max).").withStyle(ChatFormatting.YELLOW), true);
            return InteractionResult.CONSUME;
        }

        java.util.List<net.minecraft.nbt.CompoundTag> remaining = new ArrayList<>();
        int released = 0;
        for (net.minecraft.nbt.CompoundTag snap : pot) {
            if (released < free) {
                BlockPos in = group.get(sl.random.nextInt(group.size()));
                Microbe m = MicropSnapshot.spawn(sl, snap, in.getX() + 0.5, in.getY() + 0.12, in.getZ() + 0.5);
                if (m != null) {
                    m.setHome(center, radius);
                    m.setVivarium(minX, minZ, maxX, maxZ);
                    released++;
                } else remaining.add(snap);
            } else remaining.add(snap);
        }
        PotMicropsItem.setMicrops(held, remaining);
        sl.playSound(null, pos, SoundEvents.BUCKET_EMPTY_FISH, SoundSource.BLOCKS, 0.8f, 1.4f);
        if (player instanceof ServerPlayer sp)
            sp.displayClientMessage(Component.literal("§a✦ " + released + " Microp(s) relâché(s). §7Habitat : " + cap + " bloc(s).").withStyle(ChatFormatting.GREEN), true);
        return InteractionResult.CONSUME;
    }

    /** BILAN de l'enclos : tout ce qui est invisible devient lisible (sneak + clic main vide). */
    private void bilan(Level level, BlockPos pos, ServerPlayer sp) {
        List<BlockPos> group = cluster(level, pos);
        int cap = group.size();
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE, y = pos.getY();
        for (BlockPos b : group) { minX = Math.min(minX, b.getX()); maxX = Math.max(maxX, b.getX()); minZ = Math.min(minZ, b.getZ()); maxZ = Math.max(maxZ, b.getZ()); }
        AABB box = new AABB(minX, y, minZ, maxX + 1, y + 1, maxZ + 1);
        List<Microbe> microps = level.getEntitiesOfClass(Microbe.class, box);

        int sick = 0, hungry = 0, ready = 0, babies = 0, happySum = 0, hungerSum = 0;
        for (Microbe m : microps) {
            if (m.isSick()) sick++;
            if (m.isHungry()) hungry++;
            if (m.isReadyToBreed()) ready++;
            if (m.isBaby()) babies++;
            happySum += m.getHappiness(); hungerSum += m.getHunger();
        }
        int[] sols = new int[SOL_NOMS.length];
        boolean bassin = false;
        for (BlockPos b : group) {
            int f = level.getBlockState(b).getValue(SOL);
            sols[f]++;
            if (f == SOL_BASSIN) bassin = true;
        }
        boolean eau = bassin;
        if (!eau) {
            for (BlockPos b : BlockPos.betweenClosed(minX - 3, y - 1, minZ - 3, maxX + 3, y + 1, maxZ + 3))
                if (level.getFluidState(b).is(net.minecraft.tags.FluidTags.WATER)) { eau = true; break; }
        }
        List<DecorationEntity> decos = level.getEntitiesOfClass(DecorationEntity.class, box.inflate(6, 2, 6));
        BlockPos center = new BlockPos((minX + maxX) / 2, y, (minZ + maxZ) / 2);
        decos.sort(java.util.Comparator.comparingDouble(d -> d.distanceToSqr(center.getX() + 0.5, center.getY(), center.getZ() + 0.5)));
        String[] decoNoms = { "Maison", "Arbre", "Rocher", "Plage", "Tapis", "Étang", "Chemin", "Fontaine", "Toboggan", "Champignon" };
        StringBuilder decoTxt = new StringBuilder();
        int active = Math.min(4, decos.size());
        for (int i = 0; i < active; i++) decoTxt.append(i > 0 ? "§7, " : "").append("§f").append(decoNoms[decos.get(i).getVariant() % decoNoms.length]);
        if (!eau) for (int i = 0; i < active; i++) { int v = decos.get(i).getVariant(); if (v == 3 || v == 5 || v == 7) { eau = true; break; } }

        sp.sendSystemMessage(Component.literal("§b═══ Bilan de l'enclos ═══"));
        sp.sendSystemMessage(Component.literal("§7Habitat : §f" + microps.size() + "§7/§f" + cap + " Microps §8(" + cap + " bloc(s))"
                + (babies > 0 ? "  §d" + babies + " bébé(s)" : "")));
        if (!microps.isEmpty())
            sp.sendSystemMessage(Component.literal("§7Bonheur moyen : §d" + (happySum / microps.size()) + "%   §7Faim moyenne : §6" + (hungerSum / microps.size()) + "%"));
        StringBuilder solTxt = new StringBuilder();
        for (int i = 0; i < sols.length; i++) if (sols[i] > 0) solTxt.append(solTxt.length() > 0 ? "§7, " : "").append("§f").append(SOL_NOMS[i]).append(sols[i] > 1 ? " ×" + sols[i] : "");
        sp.sendSystemMessage(Component.literal("§7Sols : " + solTxt + "   §7Eau : " + (eau ? "§aoui" : "§8non §8(les Otaries en veulent)")));
        sp.sendSystemMessage(Component.literal("§7Décos actives : §f" + active + "§7/4" + (active > 0 ? " §8→ " + decoTxt : " §8(pose des décos !)")));
        StringBuilder etat = new StringBuilder();
        if (sick > 0) etat.append("§2☠ ").append(sick).append(" malade(s)   ");
        if (hungry > 0) etat.append("§6🍖 ").append(hungry).append(" affamé(s)   ");
        if (ready >= 2) etat.append("§d❤ couple prêt à pondre");
        if (etat.length() > 0) sp.sendSystemMessage(Component.literal(etat.toString()));
        else if (!microps.isEmpty()) sp.sendSystemMessage(Component.literal("§a✔ Tout va bien dans cet enclos."));
    }

    /** Enclos vide : mini-guide. Enclos habité : rappel du bilan. */
    private void guideOuAstuce(Level level, BlockPos pos, ServerPlayer sp) {
        List<BlockPos> group = cluster(level, pos);
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE, y = pos.getY();
        for (BlockPos b : group) { minX = Math.min(minX, b.getX()); maxX = Math.max(maxX, b.getX()); minZ = Math.min(minZ, b.getZ()); maxZ = Math.max(maxZ, b.getZ()); }
        boolean vide = level.getEntitiesOfClass(Microbe.class, new AABB(minX, y, minZ, maxX + 1, y + 1, maxZ + 1)).isEmpty();
        if (vide) {
            sp.sendSystemMessage(Component.literal("§b— Guide de l'enclos —"));
            sp.sendSystemMessage(Component.literal("§7• Relâche des Microps ici : clic droit avec le §fPot§7, ou dépose-les à la §fPince§7."));
            sp.sendSystemMessage(Component.literal("§7• Nourris-les avec une §fGamelle§7 + §fCrocs§7. Décore pour le bonheur, change le sol avec un §fKit de sol§7."));
            sp.sendSystemMessage(Component.literal("§7• §fSneak+clic§7 sur l'enclos = bilan complet · §fSneak+pince§7 = déplacer le mobilier."));
        } else {
            sp.displayClientMessage(Component.literal("§7Astuce : §fSneak+clic§7 = bilan complet de l'enclos.").withStyle(ChatFormatting.GRAY), true);
        }
    }
}
