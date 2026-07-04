package com.nexus;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

public class LootboxType {
    public final List<ItemStack> items = new ArrayList<>();
    public final List<Integer> weights = new ArrayList<>();
    public int rolls = 3;

    public List<ItemStack> roll(RandomSource r) {
        List<ItemStack> out = new ArrayList<>();
        if (items.isEmpty()) return out;
        int total = 0;
        for (int w : weights) total += Math.max(1, w);
        for (int n = 0; n < rolls; n++) {
            int pick = r.nextInt(total), acc = 0, idx = 0;
            for (int j = 0; j < items.size(); j++) { acc += Math.max(1, weights.get(j)); if (pick < acc) { idx = j; break; } }
            out.add(items.get(idx).copy());
        }
        return out;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        ListTag list = new ListTag();
        for (int i = 0; i < items.size(); i++) {
            CompoundTag e = new CompoundTag();
            e.put("item", items.get(i).save(new CompoundTag()));
            e.putInt("w", weights.get(i));
            list.add(e);
        }
        t.put("entries", list);
        t.putInt("rolls", rolls);
        return t;
    }

    public static LootboxType load(CompoundTag t) {
        LootboxType lt = new LootboxType();
        lt.rolls = Math.max(1, t.getInt("rolls"));
        ListTag list = t.getList("entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            lt.items.add(ItemStack.of(e.getCompound("item")));
            lt.weights.add(e.getInt("w"));
        }
        return lt;
    }
}
