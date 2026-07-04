package com.nexus;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public class ElectionMenu extends AbstractContainerMenu {
    /** votes = -1 tant que l'élection est ouverte (vote secret). */
    public record Cand(UUID id, String name, int votes) {}

    public final boolean open;
    public final List<Cand> candidates = new ArrayList<>();
    public final int participation;
    public final UUID myVote;
    public final boolean iAmCandidate;
    public final String mayorName;
    public final int minutesLeft;

    /** Serveur : pas besoin des données (juste pour stillValid). */
    public ElectionMenu(int id, Inventory inv) {
        super(NexusMod.ELECTION_MENU.get(), id);
        this.open = false; this.participation = 0; this.myVote = null; this.iAmCandidate = false;
        this.mayorName = ""; this.minutesLeft = -1;
    }

    /** Client : lit l'instantané envoyé par l'urne. */
    public ElectionMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(NexusMod.ELECTION_MENU.get(), id);
        this.open = buf.readBoolean();
        int n = buf.readVarInt();
        for (int i = 0; i < n; i++) {
            UUID cid = buf.readUUID();
            String name = buf.readUtf();
            int votes = buf.readVarInt();
            candidates.add(new Cand(cid, name, votes));
        }
        this.participation = buf.readVarInt();
        this.myVote = buf.readBoolean() ? buf.readUUID() : null;
        this.iAmCandidate = buf.readBoolean();
        this.mayorName = buf.readUtf();
        this.minutesLeft = buf.readVarInt();
    }

    @Override public boolean stillValid(Player player) { return true; }
    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
