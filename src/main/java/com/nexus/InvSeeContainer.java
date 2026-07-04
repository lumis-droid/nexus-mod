package com.nexus;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Vue editable de l'inventaire d'un joueur cible, exposee comme un coffre 9x5 (45 cases).
 * Les cases 0..40 reflètent l'inventaire reel (36 principal + 4 armures + main gauche) ;
 * les 4 dernieres sont vides/inertes (45 = multiple de 9 requis par le menu).
 */
public class InvSeeContainer implements Container {
    private static final int SIZE = 45;
    private final ServerPlayer target;

    public InvSeeContainer(ServerPlayer target) { this.target = target; }

    private int real() { return target.getInventory().getContainerSize(); }

    @Override public int getContainerSize() { return SIZE; }

    @Override public boolean isEmpty() {
        for (int i = 0; i < real(); i++) if (!target.getInventory().getItem(i).isEmpty()) return false;
        return true;
    }

    @Override public ItemStack getItem(int i) {
        return i < real() ? target.getInventory().getItem(i) : ItemStack.EMPTY;
    }

    @Override public ItemStack removeItem(int i, int n) {
        return i < real() ? target.getInventory().removeItem(i, n) : ItemStack.EMPTY;
    }

    @Override public ItemStack removeItemNoUpdate(int i) {
        return i < real() ? target.getInventory().removeItemNoUpdate(i) : ItemStack.EMPTY;
    }

    @Override public void setItem(int i, ItemStack s) {
        if (i < real()) target.getInventory().setItem(i, s);
    }

    @Override public int getMaxStackSize() { return 64; }

    @Override public void setChanged() { target.getInventory().setChanged(); }

    @Override public boolean stillValid(Player p) { return target.isAlive(); }

    @Override public void clearContent() { /* on ne vide pas via cette vue */ }
}
