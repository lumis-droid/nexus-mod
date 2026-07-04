package com.nexus;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Bulletin de vote : pris à l'Urne, clic droit pour choisir son candidat, puis JETÉ (Q) dans l'Urne. */
public class BulletinItem extends Item {
    public BulletinItem(Properties p) { super(p.stacksTo(1)); }

    /** Crée un bulletin au nom du votant, pour l'élection en cours. */
    public static ItemStack pour(ServerPlayer sp, int electionId) {
        ItemStack st = new ItemStack(NexusMod.BULLETIN.get());
        var t = st.getOrCreateTag();
        t.putUUID("Voter", sp.getUUID());
        t.putString("VoterName", sp.getScoreboardName());
        t.putInt("Election", electionId);
        return st;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            NexusElectionData d = NexusElectionData.get(sp.server);
            if (!d.open) sp.displayClientMessage(Component.literal("§cAucune élection en cours — ce bulletin ne sert plus à rien.").withStyle(ChatFormatting.RED), true);
            else if (st.hasTag() && st.getTag().getInt("Election") != d.electionId)
                sp.displayClientMessage(Component.literal("§cBulletin périmé : reprends-en un à l'Urne.").withStyle(ChatFormatting.RED), true);
            else if (d.candidates.isEmpty())
                sp.displayClientMessage(Component.literal("§eAucun candidat pour l'instant… présente-toi à l'Urne !").withStyle(ChatFormatting.YELLOW), true);
            else if (d.candidates.size() == 1 && d.candidates.containsKey(sp.getUUID()))
                sp.displayClientMessage(Component.literal("§eTu es le seul candidat — et on ne vote pas pour soi-même !").withStyle(ChatFormatting.YELLOW), true);
            else NexusNetwork.openBulletin(sp);
        }
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }

    @Override public boolean isFoil(ItemStack st) { return st.hasTag() && st.getTag().contains("Cand"); }

    @Override
    public void appendHoverText(ItemStack st, Level level, List<Component> tooltip, TooltipFlag flag) {
        var t = st.getTag();
        if (t != null && t.contains("Cand")) {
            tooltip.add(Component.literal("§6✔ Pour : §e§l" + t.getString("CandName")));
            tooltip.add(Component.literal("§7Jette-le (§ftouche Q§7) §7dans l'§6Urne de vote§7 !"));
        } else {
            tooltip.add(Component.literal("§7Clic droit : §fchoisir ton candidat§7."));
            tooltip.add(Component.literal("§8Puis jette-le dans l'Urne de vote."));
        }
        if (t != null && t.contains("VoterName"))
            tooltip.add(Component.literal("§8Électeur : " + t.getString("VoterName")));
    }
}
