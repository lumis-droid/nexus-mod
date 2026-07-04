package com.nexus;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Client -> serveur : choisit la décoration sur la Table de décoration (et la fabrique si demandé). */
public class DecoSelectPacket {
    private final BlockPos pos;
    private final int variant;
    private final boolean fabriquer;

    public DecoSelectPacket(BlockPos pos, int variant) { this(pos, variant, false); }
    public DecoSelectPacket(BlockPos pos, int variant, boolean fabriquer) { this.pos = pos; this.variant = variant; this.fabriquer = fabriquer; }

    public void encode(FriendlyByteBuf b) { b.writeBlockPos(pos); b.writeVarInt(variant); b.writeBoolean(fabriquer); }
    public static DecoSelectPacket decode(FriendlyByteBuf b) { return new DecoSelectPacket(b.readBlockPos(), b.readVarInt(), b.readBoolean()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null) return;
            if (p.level().getBlockEntity(pos) instanceof TableDecorationBlockEntity be
                    && p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 64) {
                be.setSelected(variant);
                if (fabriquer && p.level() instanceof ServerLevel sl)
                    TableDecorationBlock.fabriquer(sl, pos, p, be.getSelected());
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
