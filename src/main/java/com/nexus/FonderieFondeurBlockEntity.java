package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Mémoire du Fondeur ardent : ses éclats chargés, et le déclenchement de la coulée au levier. */
public class FonderieFondeurBlockEntity extends BlockEntity {
    public static final int CAP = 40, COUT = 10;

    public static final int COUT_NYOXITE = 2;

    public int eclats = 0;
    public boolean signalPrecedent = false;
    /** minerai rare en attente : la prochaine strate d'un Motif : nyoxite. */
    public net.minecraft.world.item.ItemStack catalyseur = net.minecraft.world.item.ItemStack.EMPTY;

    public FonderieFondeurBlockEntity(BlockPos pos, BlockState state) {
        super(NexusMod.FONDEUR_BE.get(), pos, state);
    }

    /** Le levier vient d'être actionné : on tente la coulée. */
    public void leverActionne(ServerLevel sl, BlockPos pos) {
        String manque = verifie(sl, pos);
        if (manque != null) {
            sl.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.01);
            sl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 0.8f);
            ServerPlayer proche = (ServerPlayer) sl.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, false);
            if (proche != null) proche.displayClientMessage(Component.literal("§6⚒ §c" + manque), true);
            return;
        }
        PorteMotifBlockEntity pm = (PorteMotifBlockEntity) sl.getBlockEntity(pos.below());
        boolean nyoxite = pm.motif.getItem() instanceof MotifItem m && m.estNyoxite();
        BlockState dessus = sl.getBlockState(pos.above());
        sl.setBlock(pos.above(), dessus.setValue(FonderieReservoirBlock.NIVEAU, dessus.getValue(FonderieReservoirBlock.NIVEAU) - 1), 3);
        if (nyoxite) {
            eclats -= COUT_NYOXITE;
            pm.strateEnCours = NexusNyoxite.id(catalyseur);
            catalyseur = net.minecraft.world.item.ItemStack.EMPTY;
        } else {
            eclats -= COUT;
        }
        setChanged();
        if (eclats == 0) sl.setBlock(pos, getBlockState().setValue(FonderieFondeurBlock.ALLUME, false), 3);
        pm.demarreCoulee(sl, pos.below());
        sl.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1f, 0.7f);
        sl.playSound(null, pos, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.5f, 0.6f);
    }

    /** null si tout est prêt, sinon ce qui manque (pour le joueur le plus proche). */
    private String verifie(ServerLevel sl, BlockPos pos) {
        BlockState dessus = sl.getBlockState(pos.above());
        if (!dessus.is(NexusMod.RESERVOIR_LAVE.get())) return "Il manque le Réservoir à lave au-dessus du fondeur.";
        if (!(sl.getBlockEntity(pos.below()) instanceof PorteMotifBlockEntity pm)) return "Il manque le Porte-motif sous le fondeur.";
        if (dessus.getValue(FonderieReservoirBlock.NIVEAU) < 1) return "Le réservoir est à sec : versez un seau de lave.";
        int etape = sl.getBlockState(pos.below()).getValue(PorteMotifBlock.ETAPE);
        if (etape == 0) return "Placez un motif dans le Porte-motif.";
        if (etape == 2) return "Une coulée refroidit déjà dans le motif.";
        if (etape == 3) return "Récupérez d'abord la pièce refroidie du motif.";
        if (pm.motif.getItem() instanceof MotifItem m && m.estNyoxite()) {
            if (catalyseur.isEmpty()) return "Le Motif : nyoxite attend un minerai rare (diamant, émeraude, débris, améthyste, quartz, nyxite).";
            if (eclats < COUT_NYOXITE) return "Pas assez d'éclats ardents pour lier la strate (" + eclats + "/" + COUT_NYOXITE + ").";
        } else if (eclats < COUT) {
            return "Pas assez d'éclats ardents (" + eclats + "/" + COUT + ").";
        }
        return null;
    }

    /** État lisible pour un clic à vide sur le fondeur. */
    public String statut(ServerLevel sl, BlockPos pos) {
        String manque = verifie(sl, pos);
        BlockState dessus = sl.getBlockState(pos.above());
        int lave = dessus.is(NexusMod.RESERVOIR_LAVE.get()) ? dessus.getValue(FonderieReservoirBlock.NIVEAU) : 0;
        String base = "§7Fondeur : §6" + eclats + "/" + CAP + "§7 éclats · lave §6" + lave + "/4"
                + (catalyseur.isEmpty() ? "" : " §7· strate : §d" + catalyseur.getHoverName().getString()) + "§7. ";
        return base + (manque == null ? "§aPrêt : actionnez le levier !" : "§c" + manque);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        eclats = tag.getInt("eclats");
        signalPrecedent = tag.getBoolean("signal");
        catalyseur = net.minecraft.world.item.ItemStack.of(tag.getCompound("catalyseur"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("eclats", eclats);
        tag.putBoolean("signal", signalPrecedent);
        tag.put("catalyseur", catalyseur.save(new CompoundTag()));
    }
}
