package com.nexus;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

/** Urne de vote : clic droit = écran d'élection ; on y JETTE son bulletin rempli pour voter. */
public class UrneVoteBlock extends BaseEntityBlock {
    private static final VoxelShape FORME = Block.box(1, 0, 1, 15, 14, 15);

    public UrneVoteBlock(Properties p) { super(p); }

    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new UrneVoteBlockEntity(pos, state); }
    @Override public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return FORME; }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, NexusMod.URNE_BE.get(), UrneVoteBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp) openElection(sp);
        return InteractionResult.CONSUME;
    }

    /** Ouvre (ou rafraîchit) l'écran d'élection pour ce joueur avec un instantané à jour.
     *  VOTE SECRET : tant que l'élection est ouverte, les scores envoyés sont -1 (masqués). */
    public static void openElection(ServerPlayer sp) {
        NexusElectionData d = NexusElectionData.get(sp.server);
        List<Map.Entry<UUID, Integer>> res = d.results();
        MenuProvider provider = new SimpleMenuProvider(
                (id, inv, p) -> new ElectionMenu(id, inv),
                Component.literal("Urne de vote").withStyle(ChatFormatting.GOLD));
        NetworkHooks.openScreen(sp, provider, buf -> {
            buf.writeBoolean(d.open);
            buf.writeVarInt(res.size());
            for (Map.Entry<UUID, Integer> e : res) {
                buf.writeUUID(e.getKey());
                buf.writeUtf(d.candidates.getOrDefault(e.getKey(), "?"));
                buf.writeVarInt(d.open ? -1 : e.getValue());
            }
            buf.writeVarInt(d.votes.size());
            UUID myVote = d.votes.get(sp.getUUID());
            buf.writeBoolean(myVote != null);
            if (myVote != null) buf.writeUUID(myVote);
            buf.writeBoolean(d.candidates.containsKey(sp.getUUID()));
            buf.writeUtf(d.mayorName == null ? "" : d.mayorName);
            long now = System.currentTimeMillis();
            buf.writeVarInt(d.open && d.voteEnd > now ? (int) ((d.voteEnd - now) / 60000L) : -1);
        });
    }
}
