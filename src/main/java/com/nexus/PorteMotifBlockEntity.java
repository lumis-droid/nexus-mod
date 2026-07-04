package com.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Mémoire du Porte-motif : le motif posé, et le refroidissement de la coulée. */
public class PorteMotifBlockEntity extends BlockEntity {
    public static final int COULE_TICKS = 100;
    public static final int REFROIDIT_TICKS = 900;

    public ItemStack motif = ItemStack.EMPTY;
    public int refroidit = 0;
    /** Motif : nyoxite — les strates déjà figées (ids d'items) et celle en cours de coulée. */
    public final java.util.List<String> strates = new java.util.ArrayList<>();
    public String strateEnCours = "";

    public PorteMotifBlockEntity(BlockPos pos, BlockState state) {
        super(NexusMod.PORTE_MOTIF_BE.get(), pos, state);
    }

    /** Le fondeur déverse le métal en fusion : étape 2, ça brille et ça fume. */
    public void demarreCoulee(ServerLevel sl, BlockPos pos) {
        refroidit = COULE_TICKS + REFROIDIT_TICKS;
        setChanged();
        sl.setBlock(pos, getBlockState().setValue(PorteMotifBlock.ETAPE, 2), 3);
    }

    /** Trempe au seau d'eau : refroidissement instantané dans un nuage de vapeur. */
    public void trempe(ServerLevel sl, BlockPos pos) {
        refroidit = 0;
        setChanged();
        sl.setBlock(pos, sl.getBlockState(pos).setValue(PorteMotifBlock.ETAPE, 3), 3);
        sl.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 1f, 0.9f);
        sl.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.8f, 1.1f);
        sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 24, 0.3, 0.2, 0.3, 0.03);
    }

    /** La pièce est prête : on démoule — produit + motif rendu (usé d'un cran). */
    public void demoule(ServerLevel sl, BlockPos pos, Player p) {
        if (motif.getItem() instanceof MotifItem m && m.estNyoxite()) {
            demouleNyoxite(sl, pos, p);
            return;
        }
        ItemStack produit = motif.getItem() instanceof MotifItem m ? m.coule() : ItemStack.EMPTY;
        if (!produit.isEmpty() && !p.addItem(produit)) Block.popResource(sl, pos.above(), produit);

        boolean casse = motif.hurt(1, sl.random, null);
        int prochaine;
        if (casse) {
            sl.playSound(null, pos, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 0.9f, 0.8f);
            p.displayClientMessage(Component.literal("§6⚒ §fPièce démoulée ! §c…mais le motif s'est fissuré en se retirant."), false);
            motif = ItemStack.EMPTY;
            prochaine = 0;
        } else {
            p.displayClientMessage(Component.literal("§6⚒ §fPièce démoulée ! §7Le motif est encore bon ("
                    + (motif.getMaxDamage() - motif.getDamageValue()) + " coulées restantes)."), false);
            prochaine = 1;
        }
        setChanged();
        sl.setBlock(pos, sl.getBlockState(pos).setValue(PorteMotifBlock.ETAPE, prochaine), 3);
        sl.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6f, 1.4f);
        sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 10, 0.25, 0.15, 0.25, 0.02);
    }

    /** Motif : nyoxite — chaque démoulage fige UNE strate ; à la 5ᵉ, la séquence fait l'artefact. */
    private void demouleNyoxite(ServerLevel sl, BlockPos pos, Player p) {
        if (!strateEnCours.isEmpty()) strates.add(strateEnCours);
        strateEnCours = "";
        int n = strates.size();

        if (n < 5) {
            boolean prometteur = NexusNyoxite.prefixePrometteur(strates);
            sl.setBlock(pos, sl.getBlockState(pos).setValue(PorteMotifBlock.ETAPE, 1), 3);
            if (prometteur) {
                sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 0.7f + n * 0.15f);
                sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.02);
                p.displayClientMessage(Component.literal("§6⚒ §5Strate " + n + "/5 figée. §7L'alliage chante clair… la séquence tient."), false);
            } else {
                sl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 0.7f);
                sl.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 10, 0.2, 0.1, 0.2, 0.01);
                p.displayClientMessage(Component.literal("§6⚒ §5Strate " + n + "/5 figée. §8L'alliage grésille étrangement…"), false);
            }
            setChanged();
            return;
        }

        ItemStack artefact = new ItemStack(NexusNyoxite.artefact(strates));
        boolean reussi = !artefact.is(NexusMod.NYOXITE_TROUBLE.get());
        strates.clear();
        if (!p.addItem(artefact)) Block.popResource(sl, pos.above(), artefact);

        boolean casse = motif.hurt(5, sl.random, null);
        int prochaine;
        if (casse) { motif = ItemStack.EMPTY; prochaine = 0; } else prochaine = 1;
        sl.setBlock(pos, sl.getBlockState(pos).setValue(PorteMotifBlock.ETAPE, prochaine), 3);
        setChanged();

        if (reussi) {
            sl.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1f, 1.3f);
            sl.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7f, 1.5f);
            sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 40, 0.3, 0.4, 0.3, 0.06);
            p.displayClientMessage(Component.literal("§6⚒ §d✦ Les 5 strates s'éveillent : §f"
                    + artefact.getHoverName().getString() + "§d !"), false);
        } else {
            sl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1f, 0.6f);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 16, 0.25, 0.2, 0.25, 0.02);
            p.displayClientMessage(Component.literal("§6⚒ §8L'alliage a mal pris : §7Nyoxite trouble§8. La séquence n'était pas la bonne."), false);
        }
        if (casse) {
            sl.playSound(null, pos, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 0.9f, 0.8f);
            p.displayClientMessage(Component.literal("§c…et le motif s'est fissuré en libérant l'artefact."), false);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PorteMotifBlockEntity be) {
        if (!(level instanceof ServerLevel sl) || state.getValue(PorteMotifBlock.ETAPE) != 2) return;
        be.refroidit--;
        double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;

        if (be.refroidit > REFROIDIT_TICKS) {
            sl.sendParticles(ParticleTypes.FALLING_LAVA, x, y + 1.6, z, 3, 0.05, 0.2, 0.05, 0.0);
            sl.sendParticles(ParticleTypes.LAVA, x, y + 0.8, z, 1, 0.15, 0.05, 0.15, 0.0);
            if (be.refroidit % 20 == 0)
                sl.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.7f, 0.8f);
        } else {
            if (be.refroidit % 30 == 0)
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 0.85, z, 1, 0.1, 0.05, 0.1, 0.004);
            if (be.refroidit % 140 == 0)
                sl.playSound(null, pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.4f, 1.2f);
        }
        if (be.refroidit <= 0) {
            be.setChanged();
            sl.setBlock(pos, state.setValue(PorteMotifBlock.ETAPE, 3), 3);
            sl.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.5f, 1.6f);
            sl.sendParticles(ParticleTypes.END_ROD, x, y + 0.9, z, 8, 0.2, 0.1, 0.2, 0.02);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        motif = ItemStack.of(tag.getCompound("motif"));
        refroidit = tag.getInt("refroidit");
        strateEnCours = tag.getString("strateEnCours");
        strates.clear();
        for (var t : tag.getList("strates", net.minecraft.nbt.Tag.TAG_STRING)) strates.add(t.getAsString());
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("motif", motif.save(new CompoundTag()));
        tag.putInt("refroidit", refroidit);
        tag.putString("strateEnCours", strateEnCours);
        net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
        for (String s : strates) l.add(net.minecraft.nbt.StringTag.valueOf(s));
        tag.put("strates", l);
    }
}
