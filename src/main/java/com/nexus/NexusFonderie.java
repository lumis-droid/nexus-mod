package com.nexus;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** L'auto-fonte de la Pioche ardente : ce qu'elle mine ressort déjà passé au four
 *  (minerai de fer -> lingot, sable -> verre…). Priorité LOW pour laisser les protections
 *  (blocs renforcés, mini-jeux) annuler la casse avant nous. */
@Mod.EventBusSubscriber(modid = NexusMod.MODID)
public class NexusFonderie {

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel sl)) return;
        if (!(e.getPlayer() instanceof ServerPlayer sp) || sp.isCreative()) return;
        ItemStack outil = sp.getMainHandItem();
        if (!outil.is(NexusMod.PIOCHE_ARDENTE.get())) return;
        BlockState st = sl.getBlockState(e.getPos());
        if (st.requiresCorrectToolForDrops() && !outil.isCorrectToolForDrops(st)) return;

        List<ItemStack> sortie = new ArrayList<>();
        boolean fondu = false;
        for (ItemStack drop : Block.getDrops(st, sl, e.getPos(), sl.getBlockEntity(e.getPos()), sp, outil)) {
            var recette = sl.getServer().getRecipeManager()
                    .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(drop), sl);
            if (recette.isPresent()) {
                ItemStack cuit = recette.get().getResultItem(sl.registryAccess()).copy();
                cuit.setCount(cuit.getCount() * drop.getCount());
                sortie.add(cuit);
                fondu = true;
            } else sortie.add(drop);
        }
        if (!fondu) return;

        e.setCanceled(true);
        sl.destroyBlock(e.getPos(), false, sp);
        for (ItemStack s : sortie) Block.popResource(sl, e.getPos(), s);
        if (e.getExpToDrop() > 0) ExperienceOrb.award(sl, Vec3.atCenterOf(e.getPos()), e.getExpToDrop());
        outil.hurtAndBreak(1, sp, pl -> pl.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        sl.sendParticles(ParticleTypes.FLAME, e.getPos().getX() + 0.5, e.getPos().getY() + 0.5, e.getPos().getZ() + 0.5,
                6, 0.25, 0.25, 0.25, 0.01);
        sl.playSound(null, e.getPos(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.35f, 1.5f);
    }
}
