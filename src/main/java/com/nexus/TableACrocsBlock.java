package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Table à crocs SANS interface : tout se fait À LA MAIN sur la table, à la Pince de cuisine.
 *  1) pose l'Herbe sur la PLANCHE   2) tapote la planche pour COUPER (4 coups, en rythme !)
 *  3) pince sur le BOL pour verser  4) tapote le bol pour PILER (7 coups + bonus miel/pépite/poisson)
 *  5) pince sur le MOULE pour mouler  6) verse l'EAU sur le moule -> Moule garni à porter au Four.
 *  L'avancement se VOIT sur la table (herbe, morceaux, pâte, moule rempli). */
public class TableACrocsBlock extends BaseEntityBlock {
    /** 0 vide, 1 herbe posée, 2 herbe coupée, 3 morceaux au bol, 4 pâte au bol, 5 pâte au moule. */
    public static final IntegerProperty ETAPE = IntegerProperty.create("etape", 0, 5);
    private static final VoxelShape FORME = Block.box(0, 0, 0, 16, 14, 16);
    private static final int PLANCHE = 1, BOL = 2, MOULE = 3, SAC = 4;

    public TableACrocsBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(ETAPE, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ETAPE); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new TableCrocsBlockEntity(pos, state); }
    @Override public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return FORME; }

    /** Quel poste vise le clic ? (coordonnées locales du point d'impact) */
    private static int poste(BlockHitResult hit, BlockPos pos) {
        double lx = (hit.getLocation().x - pos.getX()) * 16;
        double lz = (hit.getLocation().z - pos.getZ()) * 16;
        if (lx >= 1.5 && lx <= 9.5 && lz >= 1.5 && lz <= 8.5) return PLANCHE;
        if (lx >= 10 && lx <= 15 && lz >= 10 && lz <= 15) return BOL;
        if (lx >= 9.5 && lx <= 15.5 && lz >= 2.5 && lz <= 7.5) return MOULE;
        if (lx >= 1.5 && lx <= 6.5 && lz >= 10.5 && lz <= 15.5) return SAC;
        return 0;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)
                || !(level.getBlockEntity(pos) instanceof TableCrocsBlockEntity be)) return InteractionResult.SUCCESS;

        ItemStack held = player.getItemInHand(hand);
        boolean cuisine = held.getItem() instanceof PinceCuisineItem;
        int etape = state.getValue(ETAPE);
        int posteVise = poste(hit, pos);

        if (cuisine && player.isShiftKeyDown()) {
            if (etape > 0) {
                rendre(sp, new ItemStack(NexusMod.HERBE_CROCS.get()));
                if (be.variety > 0) rendre(sp, new ItemStack(bonusItem(be.variety)));
                be.reset();
                sl.setBlock(pos, state.setValue(ETAPE, 0), 3);
                bulle(sp, "§7Préparation annulée — ingrédients rendus.");
            }
            return InteractionResult.CONSUME;
        }

        switch (etape) {
            case 0 -> {
                if (held.is(NexusMod.HERBE_CROCS.get()) && (posteVise == PLANCHE || posteVise == 0)) {
                    if (!sp.isCreative()) held.shrink(1);
                    demarre(sl, pos, state, be, sp);
                } else if (cuisine && posteVise == SAC) {
                    ItemStack herbe = trouve(sp, NexusMod.HERBE_CROCS.get());
                    if (herbe.isEmpty()) { bulle(sp, "§eIl te faut de l'§aHerbe à crocs§e dans l'inventaire."); return InteractionResult.CONSUME; }
                    if (!sp.isCreative()) herbe.shrink(1);
                    demarre(sl, pos, state, be, sp);
                } else {
                    bulle(sp, "§7Pose une §aHerbe à crocs§7 sur la §fplanche§7 (ou pince de cuisine sur le §fsac§7).");
                }
            }
            case 1 -> {
                if (cuisine && posteVise == PLANCHE) {
                    be.coupes++;
                    be.setChanged();
                    sl.playSound(null, pos, SoundEvents.BAMBOO_HIT, SoundSource.BLOCKS, 0.8f, 1.2f + be.coupes * 0.12f);
                    particules(sl, pos, 5.5, 5.0);
                    if (be.coupes >= 4) {
                        sl.setBlock(pos, state.setValue(ETAPE, 2), 3);
                        bulle(sp, "§a✔ Herbe coupée ! §7Pince sur le §fbol§7 pour verser les morceaux.");
                    } else bulle(sp, "§f🔪 " + be.coupes + "/4");
                } else guide(sp, etape);
            }
            case 2 -> {
                if (cuisine && posteVise == BOL) {
                    sl.setBlock(pos, state.setValue(ETAPE, 3), 3);
                    be.setChanged();
                    sl.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
                    bulle(sp, "§7Pile ! Tapote le §fbol§7 (7 coups). §8Bonus : miel / pépite / poisson dans le bol.");
                } else guide(sp, etape);
            }
            case 3 -> {
                int bonusVar = varieteDe(held);
                if (bonusVar > 0 && posteVise == BOL) {
                    if (be.variety != 0) { bulle(sp, "§eLa pâte est déjà parfumée (" + GamelleEntity.TYPE_NOMS[be.variety] + ")."); return InteractionResult.CONSUME; }
                    if (!sp.isCreative()) held.shrink(1);
                    be.variety = bonusVar; be.setChanged();
                    sl.playSound(null, pos, SoundEvents.HONEY_DRINK, SoundSource.BLOCKS, 0.8f, 1.3f);
                    bulle(sp, "§6✦ Pâte parfumée : Crocs " + GamelleEntity.TYPE_NOMS[bonusVar] + " !");
                } else if (cuisine && posteVise == BOL) {
                    be.pilons++;
                    be.setChanged();
                    sl.playSound(null, pos, SoundEvents.GRAVEL_STEP, SoundSource.BLOCKS, 0.9f, 0.8f + be.pilons * 0.1f);
                    particules(sl, pos, 12.5, 12.5);
                    if (be.pilons >= 7) {
                        sl.setBlock(pos, state.setValue(ETAPE, 4), 3);
                        bulle(sp, "§a✔ Pâte prête ! §7Pince sur le §fmoule§7 pour mouler.");
                    } else bulle(sp, "§f🥣 " + be.pilons + "/7");
                } else guide(sp, etape);
            }
            case 4 -> {
                if (cuisine && posteVise == MOULE) {
                    sl.setBlock(pos, state.setValue(ETAPE, 5), 3);
                    sl.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.8f, 1.1f);
                    bulle(sp, "§7Verse de l'§beau§7 sur le moule (seau ou fiole) !");
                } else guide(sp, etape);
            }
            case 5 -> {
                boolean seau = held.is(Items.WATER_BUCKET);
                boolean fiole = held.is(Items.POTION) && PotionUtils.getPotion(held) == Potions.WATER;
                if ((seau || fiole) && (posteVise == MOULE || posteVise == 0)) {
                    if (!sl.getEntitiesOfClass(MouleEntity.class, new net.minecraft.world.phys.AABB(pos.above()).inflate(0.5)).isEmpty()) {
                        bulle(sp, "§eEmporte d'abord le Moule garni qui attend sur la table !"); return InteractionResult.CONSUME;
                    }
                    if (!sp.isCreative()) {
                        held.shrink(1);
                        rendre(sp, new ItemStack(seau ? Items.BUCKET : Items.GLASS_BOTTLE));
                    }
                    int count = 10;
                    MouleEntity moule = NexusMod.MOULE_ENTITE.get().create(sl);
                    if (moule != null) {
                        moule.setBatch(sp.getUUID(), sp.getScoreboardName(), be.variety, count);
                        moule.moveTo(pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5, sl.random.nextFloat() * 360f, 0);
                        sl.addFreshEntity(moule);
                    }
                    sl.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.7f, 1.4f);
                    bulle(sp, "§a✦ Moule garni (" + count + " crocs) ! §7Porte-le au §6Four§7 à la pince de cuisine.");
                    be.reset();
                    sl.setBlock(pos, state.setValue(ETAPE, 0), 3);
                } else guide(sp, etape);
            }
        }
        return InteractionResult.CONSUME;
    }

    private void demarre(ServerLevel sl, BlockPos pos, BlockState state, TableCrocsBlockEntity be, ServerPlayer sp) {
        be.reset();
        sl.setBlock(pos, state.setValue(ETAPE, 1), 3);
        sl.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.8f, 1.1f);
        bulle(sp, "§7Coupe ! Tapote la §fplanche§7 avec la §fPince de cuisine§7 (4 coups).");
    }

    /** La consigne de l'étape en cours (mauvais outil ou mauvais poste). */
    private static void guide(ServerPlayer sp, int etape) {
        String[] c = {
                "Pose une §aHerbe à crocs§7 sur la §fplanche§7.",
                "Tapote la §fplanche§7 avec la §fPince de cuisine§7 pour couper (4 coups).",
                "Pince de cuisine sur le §fbol§7 pour y verser les morceaux.",
                "Tapote le §fbol§7 avec la pince pour piler (7 coups).",
                "Pince de cuisine sur le §fmoule§7 pour verser la pâte.",
                "Verse de l'§beau§7 (seau ou fiole) sur le §fmoule§7." };
        bulle(sp, "§7➤ " + c[etape]);
    }

    private static void bulle(ServerPlayer sp, String s) { sp.displayClientMessage(Component.literal(s).withStyle(ChatFormatting.RESET), true); }
    private static void rendre(ServerPlayer sp, ItemStack st) { if (!sp.getInventory().add(st)) sp.drop(st, false); }
    private static ItemStack trouve(ServerPlayer sp, net.minecraft.world.item.Item it) {
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++)
            if (sp.getInventory().getItem(i).is(it)) return sp.getInventory().getItem(i);
        return ItemStack.EMPTY;
    }
    private static int varieteDe(ItemStack st) {
        if (st.is(Items.HONEYCOMB)) return 1;
        if (st.is(Items.GOLD_NUGGET)) return 2;
        if (st.is(Items.COD) || st.is(Items.SALMON)) return 3;
        return 0;
    }
    private static net.minecraft.world.item.Item bonusItem(int variety) {
        return switch (variety) { case 1 -> Items.HONEYCOMB; case 2 -> Items.GOLD_NUGGET; case 3 -> Items.COD; default -> Items.AIR; };
    }
    private static void particules(ServerLevel sl, BlockPos pos, double lx, double lz) {
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.COMPOSTER,
                pos.getX() + lx / 16.0, pos.getY() + 1.05, pos.getZ() + lz / 16.0, 4, 0.08, 0.05, 0.08, 0.01);
    }
}
