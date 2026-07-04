package com.nexus;

import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

public class StandPacket {
    private final String name;
    private final int profession;
    private final int skin;
    public StandPacket(String name, int profession, int skin) { this.name = name; this.profession = profession; this.skin = skin; }
    public void encode(FriendlyByteBuf b) { b.writeUtf(name); b.writeInt(profession); b.writeInt(skin); }
    public static StandPacket decode(FriendlyByteBuf b) { return new StandPacket(b.readUtf(), b.readInt(), b.readInt()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null || !p.hasPermissions(2)) return;
            if (!(p.containerMenu instanceof StandMenu m) || m.be == null) return;
            m.be.merchantName = name.isBlank() ? "Marchand" : name.trim();
            m.be.profession = profession;
            m.be.skinIndex = skin;
            m.be.setChanged();
            if (p.level() instanceof ServerLevel sl) m.be.onRemovedFromWorld(sl);
            p.displayClientMessage(Component.translatable("message.nexus.stand_saved").withStyle(ChatFormatting.GREEN), false);
        });
        ctx.get().setPacketHandled(true);
    }
}
