package com.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** ANCIEN bloc portail : au premier clic, il se transforme en la nouvelle ARCHE (entité)
 *  en transférant les expéditions en cours. Conservé uniquement pour la migration des mondes. */
public class PortailMicropsBlock extends BaseEntityBlock {

    public PortailMicropsBlock(Properties p) { super(p); }

    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PortailBlockEntity(pos, state); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;

        PortailEntity e = NexusMod.PORTAIL_ENTITE.get().create(sl);
        if (e != null) {
            e.moveTo(pos.getX() + 0.5, pos.getY() + 0.02, pos.getZ() + 0.5, 0, 0);
            if (level.getBlockEntity(pos) instanceof PortailBlockEntity be) {
                for (CompoundTag t : be.collectAll()) e.addExpedition(t);
            }
            level.removeBlockEntity(pos);
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            sl.addFreshEntity(e);
            sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 1.4f);
            if (player instanceof ServerPlayer sp)
                sp.displayClientMessage(Component.literal("§d✦ Portail modernisé en arche ! §7(déplaçable à la pince)").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
        for (int i = 0; i < 2; i++)
            l.addParticle(ParticleTypes.PORTAL,
                    p.getX() + 0.5 + (r.nextDouble() - 0.5), p.getY() + 0.8 + r.nextDouble() * 0.6, p.getZ() + 0.5 + (r.nextDouble() - 0.5),
                    (r.nextDouble() - 0.5) * 0.3, r.nextDouble() * 0.2, (r.nextDouble() - 0.5) * 0.3);
    }
}
