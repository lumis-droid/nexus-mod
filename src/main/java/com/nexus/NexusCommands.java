package com.nexus;

import java.util.Set;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;

public class NexusCommands {
    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("nexus").requires(s -> s.hasPermission(2))
            .then(Commands.literal("list").executes(NexusCommands::listProtections))
            .then(Commands.literal("clear")
                .then(Commands.literal("reinforced").executes(c -> clear(c, true, false)))
                .then(Commands.literal("nodrop").executes(c -> clear(c, false, true)))
                .then(Commands.literal("all").executes(c -> clear(c, true, true))))
            .then(Commands.literal("lootbox")
                .then(Commands.literal("create").then(Commands.argument("name", StringArgumentType.word()).executes(NexusCommands::lbCreate)))
                .then(Commands.literal("delete").then(Commands.argument("name", StringArgumentType.word()).executes(NexusCommands::lbDelete)))
                .then(Commands.literal("add").then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("weight", IntegerArgumentType.integer(1)).executes(NexusCommands::lbAdd))))
                .then(Commands.literal("remove").then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("index", IntegerArgumentType.integer(0)).executes(NexusCommands::lbRemove))))
                .then(Commands.literal("rolls").then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("n", IntegerArgumentType.integer(1)).executes(NexusCommands::lbRolls))))
                .then(Commands.literal("info").then(Commands.argument("name", StringArgumentType.word()).executes(NexusCommands::lbInfo)))
                .then(Commands.literal("list").executes(NexusCommands::lbList))
                .then(Commands.literal("give").then(Commands.argument("name", StringArgumentType.word()).executes(c -> lbGive(c, 1))
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 64)).executes(c -> lbGive(c, IntegerArgumentType.getInteger(c, "count"))))))
            )
            .then(Commands.literal("stand")
                .then(Commands.literal("savestructure").executes(c -> standSave(c, 3))
                    .then(Commands.argument("radius", IntegerArgumentType.integer(1, 8)).executes(c -> standSave(c, IntegerArgumentType.getInteger(c, "radius")))))
                .then(Commands.literal("clearstructures").executes(NexusCommands::standClear))
                .then(Commands.literal("savetype").then(Commands.argument("name", StringArgumentType.word()).executes(NexusCommands::standSaveType)))
                .then(Commands.literal("givecore").then(Commands.argument("name", StringArgumentType.word()).executes(NexusCommands::standGiveCore)))
                .then(Commands.literal("types").executes(NexusCommands::standTypes)))
            .then(Commands.literal("corruption")
                .then(Commands.literal("clear").executes(NexusCommands::corruptionClear)))
            );

        d.register(Commands.literal("spawn").executes(NexusCommands::spawn));

        d.register(Commands.literal("sethome").executes(NexusCommands::setHome));
        d.register(Commands.literal("home").executes(NexusCommands::home));
        d.register(Commands.literal("delhome").executes(NexusCommands::delHome));

        d.register(Commands.literal("vanish").requires(s -> s.hasPermission(2)).executes(NexusCommands::vanish));
        d.register(Commands.literal("clearinv").requires(s -> s.hasPermission(2))
            .executes(c -> clearInv(c, c.getSource().getPlayerOrException()))
            .then(Commands.argument("cible", EntityArgument.player())
                .executes(c -> clearInv(c, EntityArgument.getPlayer(c, "cible")))));
        d.register(Commands.literal("invsee").requires(s -> s.hasPermission(2))
            .then(Commands.argument("cible", EntityArgument.player()).executes(NexusCommands::invsee)));

        d.register(Commands.literal("tpa")
            .executes(c -> { send(c, "§7Usage : §f/tpa <joueur> §7— demande à te téléporter vers lui."); return 1; })
            .then(Commands.argument("cible", EntityArgument.player()).executes(c -> tpaRequest(c, false))));
        d.register(Commands.literal("tpahere")
            .executes(c -> { send(c, "§7Usage : §f/tpahere <joueur> §7— lui demande de venir à toi."); return 1; })
            .then(Commands.argument("cible", EntityArgument.player()).executes(c -> tpaRequest(c, true))));
        d.register(Commands.literal("tpaccept").executes(c -> tpaAnswer(c, true)));
        d.register(Commands.literal("tpdeny").executes(c -> tpaAnswer(c, false)));
        d.register(Commands.literal("tpacancel").executes(NexusCommands::tpaCancel));

        d.register(Commands.literal("election")
            .then(Commands.literal("status").executes(NexusCommands::electionStatus))
            .then(Commands.literal("start").requires(s -> s.hasPermission(2)).executes(NexusCommands::electionStart))
            .then(Commands.literal("close").requires(s -> s.hasPermission(2)).executes(NexusCommands::electionClose))
            .then(Commands.literal("reset").requires(s -> s.hasPermission(2)).executes(NexusCommands::electionReset))
            .then(Commands.literal("maire").requires(s -> s.hasPermission(2))
                .then(Commands.argument("joueur", EntityArgument.player()).executes(NexusCommands::electionSetMayor))));

        d.register(Commands.literal("decret")
            .executes(NexusCommands::decretStatus)
            .then(Commands.literal("lancer").requires(s -> s.hasPermission(2))
                .then(Commands.argument("numero", IntegerArgumentType.integer(1, 11))
                .executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    NexusDecret.lance(sp.server, sp, IntegerArgumentType.getInteger(c, "numero") - 1);
                    return 1;
                })))
            .then(Commands.literal("stop").requires(s -> s.hasPermission(2)).executes(c -> {
                NexusDecret.termine(c.getSource().getServer());
                return 1;
            })));

        d.register(Commands.literal("village").requires(s -> s.hasPermission(2))
            .then(Commands.literal("caravane").executes(c -> { NexusVillage.placeChariot(c.getSource().getPlayerOrException()); return 1; }))
            .then(Commands.literal("negociant").executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                var sl = p.serverLevel();
                for (NegociantVillager n : sl.getEntitiesOfClass(NegociantVillager.class, p.getBoundingBox().inflate(16))) n.discard();
                NegociantVillager orin = NexusMod.NEGOCIANT.get().create(sl);
                if (orin == null) return 0;
                orin.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
                orin.setCustomName(Component.literal("Orin, le Négociant").withStyle(net.minecraft.ChatFormatting.GOLD));
                orin.setCustomNameVisible(true);
                sl.addFreshEntity(orin);
                send(c, "§aOrin installé ici. Clic à main vide : ses demandes du jour.");
                return 1;
            }))
            .then(Commands.literal("demo").executes(c -> { NexusVillage.demo(c.getSource().getServer()); return 1; }))
            .then(Commands.literal("jour").executes(c -> { NexusVillage.forceJour(c.getSource().getServer()); return 1; })));

        d.register(Commands.literal("minijeu")
            .then(Commands.literal("join").executes(c -> { NexusMiniJeux.join(c.getSource().getPlayerOrException()); return 1; }))
            .then(Commands.literal("leave").executes(c -> { NexusMiniJeux.leave(c.getSource().getPlayerOrException()); return 1; }))
            .then(Commands.literal("status").executes(c -> { NexusMiniJeux.status(c.getSource().getPlayerOrException()); return 1; }))
            .then(Commands.literal("start").requires(s -> s.hasPermission(2))
                .then(Commands.literal("spleef").executes(c -> { NexusMiniJeux.start(c.getSource().getPlayerOrException(), NexusMiniJeux.SPLEEF); return 1; }))
                .then(Commands.literal("traque").executes(c -> { NexusMiniJeux.start(c.getSource().getPlayerOrException(), NexusMiniJeux.TRAQUE); return 1; }))
                .then(Commands.literal("couleurs").executes(c -> { NexusMiniJeux.start(c.getSource().getPlayerOrException(), NexusMiniJeux.COULEURS); return 1; }))
                .then(Commands.literal("sumo").executes(c -> { NexusMiniJeux.start(c.getSource().getPlayerOrException(), NexusMiniJeux.SUMO); return 1; }))
                .then(Commands.literal("neige").executes(c -> { NexusMiniJeux.start(c.getSource().getPlayerOrException(), NexusMiniJeux.NEIGE); return 1; }))
                .then(Commands.literal("colline").executes(c -> { NexusMiniJeux.start(c.getSource().getPlayerOrException(), NexusMiniJeux.COLLINE); return 1; })))
            .then(Commands.literal("stop").requires(s -> s.hasPermission(2))
                .executes(c -> { NexusMiniJeux.stop(c.getSource().getServer()); return 1; })));

        d.register(Commands.literal("quete")
            .then(Commands.literal("status").executes(NexusCommands::queteStatus))
            .then(Commands.literal("spawn").requires(s -> s.hasPermission(2)).executes(NexusCommands::queteSpawn))
            .then(Commands.literal("livre").requires(s -> s.hasPermission(2)).executes(NexusCommands::queteLivre))
            .then(Commands.literal("reset").requires(s -> s.hasPermission(2)).executes(NexusCommands::queteReset))
            .then(Commands.literal("phase").requires(s -> s.hasPermission(2))
                .then(Commands.argument("n", IntegerArgumentType.integer(0, 6)).executes(NexusCommands::quetePhase))));

        d.register(Commands.literal("solde").executes(NexusCommands::balance));
        d.register(Commands.literal("argent").executes(NexusCommands::balance));
        d.register(Commands.literal("classement").executes(NexusCommands::baltop));
        d.register(Commands.literal("deposer").executes(NexusCommands::deposit));
        d.register(Commands.literal("payer").then(Commands.argument("joueur", EntityArgument.player())
            .then(Commands.argument("pieces", IntegerArgumentType.integer(0))
                .executes(c -> pay(c, IntegerArgumentType.getInteger(c, "pieces") * 100L))
                .then(Commands.argument("centimes", IntegerArgumentType.integer(0))
                    .executes(c -> pay(c, IntegerArgumentType.getInteger(c, "pieces") * 100L + IntegerArgumentType.getInteger(c, "centimes")))))));
        d.register(Commands.literal("retirer").then(Commands.argument("pieces", IntegerArgumentType.integer(0))
            .executes(c -> withdraw(c, IntegerArgumentType.getInteger(c, "pieces") * 100L))
            .then(Commands.argument("centimes", IntegerArgumentType.integer(0))
                .executes(c -> withdraw(c, IntegerArgumentType.getInteger(c, "pieces") * 100L + IntegerArgumentType.getInteger(c, "centimes"))))));
        d.register(Commands.literal("eco").requires(s -> s.hasPermission(2))
            .then(Commands.literal("give").then(Commands.argument("joueur", EntityArgument.player()).then(Commands.argument("pieces", IntegerArgumentType.integer(0))
                .executes(c -> eco(c, 0, IntegerArgumentType.getInteger(c, "pieces") * 100L))
                .then(Commands.argument("centimes", IntegerArgumentType.integer(0)).executes(c -> eco(c, 0, IntegerArgumentType.getInteger(c, "pieces") * 100L + IntegerArgumentType.getInteger(c, "centimes")))))))
            .then(Commands.literal("take").then(Commands.argument("joueur", EntityArgument.player()).then(Commands.argument("pieces", IntegerArgumentType.integer(0))
                .executes(c -> eco(c, 1, IntegerArgumentType.getInteger(c, "pieces") * 100L))
                .then(Commands.argument("centimes", IntegerArgumentType.integer(0)).executes(c -> eco(c, 1, IntegerArgumentType.getInteger(c, "pieces") * 100L + IntegerArgumentType.getInteger(c, "centimes")))))))
            .then(Commands.literal("set").then(Commands.argument("joueur", EntityArgument.player()).then(Commands.argument("pieces", IntegerArgumentType.integer(0))
                .executes(c -> eco(c, 2, IntegerArgumentType.getInteger(c, "pieces") * 100L))
                .then(Commands.argument("centimes", IntegerArgumentType.integer(0)).executes(c -> eco(c, 2, IntegerArgumentType.getInteger(c, "pieces") * 100L + IntegerArgumentType.getInteger(c, "centimes"))))))));

        d.register(Commands.literal("duel")
            .then(Commands.literal("setpos1").requires(s -> s.hasPermission(2)).executes(c -> duelSetPos(c, 1)))
            .then(Commands.literal("setpos2").requires(s -> s.hasPermission(2)).executes(c -> duelSetPos(c, 2)))
            .then(Commands.literal("arena").requires(s -> s.hasPermission(2)).executes(c -> duelArena(c, 13))
                .then(Commands.argument("taille", IntegerArgumentType.integer(5, 31)).executes(c -> duelArena(c, IntegerArgumentType.getInteger(c, "taille")))))
            .then(Commands.literal("stop").requires(s -> s.hasPermission(2)).executes(NexusCommands::duelStop))
            .then(Commands.literal("clear").requires(s -> s.hasPermission(2)).executes(NexusCommands::duelClear))
            .then(Commands.literal("status").executes(NexusCommands::duelStatus)));

        d.register(Commands.literal("leonard").executes(NexusCommands::leonard)
            .then(Commands.literal("reset").requires(s -> s.hasPermission(2)).executes(NexusCommands::leonardReset)));

        d.register(Commands.literal("microp").requires(s -> s.hasPermission(2))
            .executes(c -> summonMicrop(c, "aleatoire", "aleatoire", "aleatoire", false))
            .then(Commands.argument("couleur", StringArgumentType.word()).suggests(SUGGEST_COLORS)
                .executes(c -> summonMicrop(c, StringArgumentType.getString(c, "couleur"), "classique", "uni", false))
                .then(Commands.argument("espece", StringArgumentType.word()).suggests(SUGGEST_SPECIES)
                    .executes(c -> summonMicrop(c, StringArgumentType.getString(c, "couleur"), StringArgumentType.getString(c, "espece"), "uni", false))
                    .then(Commands.argument("motif", StringArgumentType.word()).suggests(SUGGEST_PATTERNS)
                        .executes(c -> summonMicrop(c, StringArgumentType.getString(c, "couleur"), StringArgumentType.getString(c, "espece"), StringArgumentType.getString(c, "motif"), false))
                        .then(Commands.argument("shiny", BoolArgumentType.bool())
                            .executes(c -> summonMicrop(c, StringArgumentType.getString(c, "couleur"), StringArgumentType.getString(c, "espece"), StringArgumentType.getString(c, "motif"), BoolArgumentType.getBool(c, "shiny"))))))));
    }

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_COLORS =
            (c, b) -> SharedSuggestionProvider.suggest(new String[]{ "rouge", "vert", "bleu", "jaune", "violet", "aleatoire" }, b);
    private static final SuggestionProvider<CommandSourceStack> SUGGEST_SPECIES =
            (c, b) -> SharedSuggestionProvider.suggest(new String[]{ "classique", "otarie", "luciole", "caillou", "aleatoire" }, b);
    private static final SuggestionProvider<CommandSourceStack> SUGGEST_PATTERNS =
            (c, b) -> SharedSuggestionProvider.suggest(new String[]{ "uni", "taches", "rayures", "marbre", "aleatoire" }, b);

    private static int parseColor(String s, RandomSource r) {
        return switch (s.toLowerCase()) {
            case "rouge" -> 0; case "vert" -> 1; case "bleu" -> 2; case "jaune" -> 3; case "violet" -> 4;
            default -> r.nextInt(5);
        };
    }
    private static int parsePattern(String s, RandomSource r) {
        return switch (s.toLowerCase()) {
            case "uni" -> 0; case "taches" -> 1; case "rayures" -> 2; case "marbre", "marbré" -> 3;
            default -> r.nextInt(Genome.PATTERNS);
        };
    }

    private static int summonMicrop(CommandContext<CommandSourceStack> ctx, String couleur, String espece, String motif, boolean shiny) {
        try {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            ServerLevel sl = ctx.getSource().getLevel();
            RandomSource r = sl.random;
            int color = parseColor(couleur, r);
            int traits = switch (espece.toLowerCase()) {
                case "otarie" -> Genome.T_QUEUE | Genome.T_VENTRE;
                case "luciole" -> Genome.T_LUEUR | Genome.T_LANTERNE;
                case "caillou" -> Genome.T_CARAPACE | Genome.T_ROC;
                case "classique" -> 0;
                default -> switch (r.nextInt(12)) {
                    case 0 -> Genome.T_QUEUE | Genome.T_VENTRE;
                    case 1 -> Genome.T_LUEUR | Genome.T_LANTERNE;
                    case 2 -> Genome.T_CARAPACE | Genome.T_ROC;
                    default -> 0;
                };
            };
            int pattern = parsePattern(motif, r);
            int accent = pattern == 0 ? color : r.nextInt(5);
            int temper = r.nextInt(Genome.TEMPERS);
            int gene = Genome.pack(color, shiny, pattern, accent, 3, temper, traits);

            Vec3 look = p.getEyePosition().add(p.getViewVector(1f).scale(2.0));
            Microbe m = NexusMod.MICROBE.get().create(sl);
            if (m == null) { send(ctx, "§cÉchec de l'invocation."); return 0; }
            m.moveTo(look.x, p.getY(), look.z, p.getYRot(), 0f);
            CompoundTag tag = new CompoundTag(); tag.putInt("Gene", gene);
            m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.COMMAND, null, tag);
            sl.addFreshEntity(m);
            String who = switch (Genome.species(Genome.pack(color, false, 0, 0, 3, 0, traits))) {
                case 1 -> "§bOtarie";
                case 2 -> "§eLuciole";
                case 3 -> "§7Caillou";
                default -> "§f" + MicrobeData.NAMES[color];
            };
            send(ctx, "§a✦ Microp invoqué : " + who + (shiny ? " §e✦Shiny" : "") + (pattern != 0 ? " §7" + Genome.PATTERN_NAMES[pattern] : ""));
            return 1;
        } catch (Exception e) { send(ctx, "§cRéservé aux joueurs."); return 0; }
    }

    private static final String LEONARD_KEY = "nexus_leonard";

    private static int leonardStage(ServerPlayer p) {
        return p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getInt(LEONARD_KEY);
    }
    private static void leonardStage(ServerPlayer p, int v) {
        CompoundTag persist = p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        persist.putInt(LEONARD_KEY, v);
        p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, persist);
    }
    private static void say(ServerPlayer p, String msg) {
        p.sendSystemMessage(Component.literal("§6[Leonard] §f" + msg));
    }
    private static void giveOrDrop(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) p.drop(s, false);
    }

    private static int leonard(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer p;
        try { p = ctx.getSource().getPlayerOrException(); } catch (CommandSyntaxException e) { return 0; }
        int stage = leonardStage(p);

        if (stage == 0) {
            leonardStage(p, 1);
            say(p, "Voyageur… Dieu merci. Le village est en train d'être dévoré.");
            say(p, "Une §5Corruption§f se répand : elle transforme les blocs et §5corrompt les cœurs§f de ceux qu'elle touche — des cœurs qu'on ne peut plus utiliser.");
            say(p, "Ma fille en a été frappée. Il me faut un §bSérum de Purification§f. Voici comment en fabriquer un :");
            say(p, "§71) §fPose un §bStabilisateur§f près de la corruption : il l'aspire et bloque sa propagation.");
            say(p, "§72) §fQuand il est chargé, insère un §bCœur de mer, une Perle de l'Ender ou un Diamant§f → il distille §b1 à 3 Essences Purifiantes§f (≈4 min).");
            say(p, "§73) §fAssemble §b3 Essences + 1 bouteille en verre + 1 poudre lumineuse§f à l'établi → un §bSérum§f.");
            say(p, "Reviens me voir avec un Sérum, je t'en supplie.");
            p.playNotifySound(SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, 1f, 1f);
            return 1;
        }

        if (stage == 1) {
            ItemStack found = ItemStack.EMPTY;
            var inv = p.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (s.is(NexusMod.SERUM_PURIFICATION.get())) { found = s; break; }
            }
            if (found.isEmpty()) {
                say(p, "Tu n'as pas encore de §bSérum de Purification§f… Distille des Essences au §bStabilisateur§f, puis assemble-les. Je t'attends.");
                return 0;
            }
            found.shrink(1);
            leonardStage(p, 2);
            giveOrDrop(p, new ItemStack(NexusMod.PURIFICATEUR.get()));
            giveOrDrop(p, new ItemStack(NexusMod.PIECE.get(), 8));
            p.giveExperiencePoints(60);
            say(p, "§b✦ Merci… ma fille va vivre. Tu viens de comprendre comment on repousse la Corruption.");
            say(p, "Prends ce §bPurificateur§f : clic droit sur la corruption pour la §bnettoyer§f et restaurer les blocs d'origine.");
            say(p, "Et garde ceci pour ta peine. Si un jour tu es trop corrompu, un §bSérum Majeur§f (8 Essences + 1 Sérum) soigne TOUS tes cœurs d'un coup.");
            p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.7f, 1.4f);
            return 1;
        }

        say(p, "Reste vigilant, voyageur. Tant qu'une §5source§f bat quelque part, la corruption revient. Le §bPurificateur§f en vient à bout.");
        return 1;
    }

    private static int leonardReset(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            leonardStage(p, 0);
            ctx.getSource().sendSuccess(() -> Component.literal("§7Quête de Leonard réinitialisée."), false);
        } catch (CommandSyntaxException e) { return 0; }
        return 1;
    }

    private static int duelSetPos(CommandContext<CommandSourceStack> ctx, int which) {
        try {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            NexusDuelData d = NexusDuelData.get(ctx.getSource().getServer());
            BlockPos pos = p.blockPosition();
            d.dim = p.level().dimension().location().toString();
            if (which == 1) d.pos1 = pos; else d.pos2 = pos;
            if (d.pos1 != null && d.pos2 != null) {
                d.center = new BlockPos((d.pos1.getX() + d.pos2.getX()) / 2, Math.max(d.pos1.getY(), d.pos2.getY()), (d.pos1.getZ() + d.pos2.getZ()) / 2);
                int ext = Math.max(Math.abs(d.pos1.getX() - d.pos2.getX()), Math.abs(d.pos1.getZ() - d.pos2.getZ()));
                d.radius = ext / 2 + 3;
            }
            d.setDirty();
            send(ctx, "§aPoint de spawn " + which + " de l'arène défini ici. " + (d.arenaReady() ? "§2Arène prête !" : "§7(définis l'autre point)"));
            return 1;
        } catch (Exception e) { send(ctx, "§cRéservé aux joueurs."); return 0; }
    }
    private static int duelArena(CommandContext<CommandSourceStack> ctx, int size) {
        try {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            ServerLevel lvl = ctx.getSource().getLevel();
            BlockPos c = p.blockPosition();
            int half = size / 2;
            int platY = c.getY() - 1;
            var FLOOR = net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState();
            var BARRIER = net.minecraft.world.level.block.Blocks.BARRIER.defaultBlockState();
            for (int x = c.getX() - half; x <= c.getX() + half; x++) for (int z = c.getZ() - half; z <= c.getZ() + half; z++)
                lvl.setBlock(new BlockPos(x, platY, z), FLOOR, 2);
            BlockPos r1 = new BlockPos(c.getX() - half + 1, platY, c.getZ());
            BlockPos r2 = new BlockPos(c.getX() + half - 1, platY, c.getZ());
            lvl.setBlock(r1, NexusMod.PRET.get().defaultBlockState(), 2);
            lvl.setBlock(r2, NexusMod.PRET.get().defaultBlockState(), 2);
            lvl.setBlock(new BlockPos(c.getX(), platY, c.getZ()), NexusMod.ARENE.get().defaultBlockState(), 2);
            lvl.setBlock(new BlockPos(c.getX(), platY, c.getZ() - half - 1), FLOOR, 2);
            lvl.setBlock(new BlockPos(c.getX(), platY + 1, c.getZ() - half - 1), NexusMod.SPECTATEUR.get().defaultBlockState(), 2);
            int sx = c.getX() + half + 5, sz = c.getZ(), fy = platY;
            for (int x = sx - 2; x <= sx + 2; x++) for (int z = sz - 2; z <= sz + 2; z++)
                lvl.setBlock(new BlockPos(x, fy, z), FLOOR, 2);
            for (int y = fy + 1; y <= fy + 4; y++) for (int x = sx - 2; x <= sx + 2; x++) for (int z = sz - 2; z <= sz + 2; z++) {
                boolean edge = (x == sx - 2 || x == sx + 2 || z == sz - 2 || z == sz + 2);
                boolean ceiling = (y == fy + 4);
                if (edge || ceiling) lvl.setBlock(new BlockPos(x, y, z), BARRIER, 2);
            }
            lvl.setBlock(new BlockPos(sx, fy + 1, sz - 1), NexusMod.SPECTATEUR.get().defaultBlockState(), 2);
            NexusDuelData dd = NexusDuelData.get(ctx.getSource().getServer());
            dd.dim = lvl.dimension().location().toString();
            dd.center = new BlockPos(c.getX(), c.getY(), c.getZ());
            dd.radius = half + 1;
            dd.pos1 = new BlockPos(r1.getX(), platY + 1, r1.getZ());
            dd.pos2 = new BlockPos(r2.getX(), platY + 1, r2.getZ());
            dd.ready1 = r1; dd.ready2 = r2;
            dd.spectator = new BlockPos(sx, fy + 1, sz);
            dd.setDirty();
            send(ctx, "§aÎle de duel générée (taille " + size + ") : plateforme + barrière de particules + 2 blocs Prêt aux extrémités + Arène au centre + tribune fermée. §2Configurée ✓");
            send(ctx, "§7Chaque joueur monte sur SON §cbloc Prêt§7 (→ §avert§7) ; à 2 verts → compte à rebours puis combat (face à face). Clic droit sur le §ebloc jaune§7 = tribune.");
            return 1;
        } catch (Exception e) { send(ctx, "§cRéservé aux joueurs."); return 0; }
    }
    private static int duelClear(CommandContext<CommandSourceStack> ctx) {
        NexusDuelData d = NexusDuelData.get(ctx.getSource().getServer());
        if (d.center == null && d.spectator == null) { send(ctx, "§7Aucune arène à supprimer."); return 0; }
        NexusDuel.adminStop(ctx.getSource().getServer());
        ResourceLocation rl = ResourceLocation.tryParse(d.dim);
        ServerLevel lvl = rl == null ? ctx.getSource().getLevel() : ctx.getSource().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, rl));
        if (lvl == null) { send(ctx, "§cDimension de l'arène introuvable."); return 0; }
        var AIR = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        int n = 0;
        if (d.center != null) {
            int r = d.radius + 2, cy = d.center.getY();
            for (int x = d.center.getX() - r; x <= d.center.getX() + r; x++)
                for (int z = d.center.getZ() - r; z <= d.center.getZ() + r; z++)
                    for (int y = cy - 2; y <= cy + 5; y++) { lvl.setBlock(new BlockPos(x, y, z), AIR, 2); n++; }
        }
        if (d.spectator != null) {
            BlockPos s = d.spectator;
            for (int x = s.getX() - 3; x <= s.getX() + 3; x++)
                for (int z = s.getZ() - 3; z <= s.getZ() + 3; z++)
                    for (int y = s.getY() - 2; y <= s.getY() + 6; y++) { lvl.setBlock(new BlockPos(x, y, z), AIR, 2); n++; }
        }
        d.center = null; d.radius = 0; d.pos1 = null; d.pos2 = null; d.ready1 = null; d.ready2 = null; d.spectator = null;
        d.setDirty();
        send(ctx, "§aArène supprimée (" + n + " blocs effacés) et configuration réinitialisée.");
        return 1;
    }
    private static int duelStop(CommandContext<CommandSourceStack> ctx) {
        NexusDuel.adminStop(ctx.getSource().getServer());
        send(ctx, "§aTous les duels en cours ont été arrêtés (inventaires restaurés).");
        return 1;
    }
    private static int duelStatus(CommandContext<CommandSourceStack> ctx) {
        NexusDuelData d = NexusDuelData.get(ctx.getSource().getServer());
        send(ctx, d.arenaReady() ? "§aArène configurée (dim " + d.dim + ")." : "§cArène non configurée — /duel setpos1 et /duel setpos2.");
        send(ctx, "§7Utilise la §fBorne de duel§7 pour entrer dans la file.");
        return 1;
    }

    private static String fmt(long c) {
        long p = c / 100, r = c % 100;
        if (p > 0 && r > 0) return p + " pièces et " + r + " centimes";
        if (p > 0) return p + (p > 1 ? " pièces" : " pièce");
        return r + (r > 1 ? " centimes" : " centime");
    }
    private static int countItem(ServerPlayer p, net.minecraft.world.item.Item item) {
        int n = 0; var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) n += inv.getItem(i).getCount();
        return n;
    }
    private static void removeItem(ServerPlayer p, net.minecraft.world.item.Item item, int amount) {
        int left = amount; var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            var s = inv.getItem(i);
            if (s.is(item)) { int take = Math.min(left, s.getCount()); s.shrink(take); left -= take; }
        }
    }
    private static void giveItem(ServerPlayer p, net.minecraft.world.item.Item item, int amount) {
        int left = amount;
        while (left > 0) {
            int n = Math.min(64, left);
            net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(item, n);
            if (!p.getInventory().add(st)) p.drop(st, false);
            left -= n;
        }
    }
    private static int balance(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        long bal = NexusEconomyData.get(p.server).get(p.getUUID());
        send(ctx, "§6Porte-monnaie : §e" + fmt(bal));
        send(ctx, "§7En poche : §f" + countItem(p, NexusMod.PIECE.get()) + " pièces §7et §f" + countItem(p, NexusMod.CENTIME.get()) + " centimes  §8(/deposit)");
        return 1;
    }
    private static int pay(CommandContext<CommandSourceStack> ctx, long amount) throws CommandSyntaxException {
        ServerPlayer from = ctx.getSource().getPlayerOrException();
        ServerPlayer to = EntityArgument.getPlayer(ctx, "joueur");
        if (amount <= 0) { send(ctx, "§cMontant nul."); return 0; }
        if (to == from) { send(ctx, "§cTu ne peux pas te payer toi-même."); return 0; }
        NexusEconomyData ed = NexusEconomyData.get(from.server);
        if (ed.get(from.getUUID()) < amount) { send(ctx, "§cFonds insuffisants (" + fmt(ed.get(from.getUUID())) + ")."); return 0; }
        ed.add(from.getUUID(), -amount, from.getScoreboardName());
        ed.add(to.getUUID(), amount, to.getScoreboardName());
        send(ctx, "§aTu as payé §e" + fmt(amount) + " §aà §f" + to.getScoreboardName());
        to.sendSystemMessage(Component.literal("§aTu as reçu §e" + fmt(amount) + " §ade §f" + from.getScoreboardName()));
        return 1;
    }
    private static int deposit(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        int pc = countItem(p, NexusMod.PIECE.get()), cc = countItem(p, NexusMod.CENTIME.get());
        long total = pc * 100L + cc;
        if (total <= 0) { send(ctx, "§cTu n'as aucune monnaie en poche."); return 0; }
        removeItem(p, NexusMod.PIECE.get(), pc); removeItem(p, NexusMod.CENTIME.get(), cc);
        NexusEconomyData ed = NexusEconomyData.get(p.server);
        ed.add(p.getUUID(), total, p.getScoreboardName());
        send(ctx, "§aDéposé §e" + fmt(total) + "§a. Solde : §e" + fmt(ed.get(p.getUUID())));
        return 1;
    }
    private static int withdraw(CommandContext<CommandSourceStack> ctx, long amount) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        if (amount <= 0) { send(ctx, "§cMontant nul."); return 0; }
        NexusEconomyData ed = NexusEconomyData.get(p.server);
        if (ed.get(p.getUUID()) < amount) { send(ctx, "§cSolde insuffisant (" + fmt(ed.get(p.getUUID())) + ")."); return 0; }
        ed.add(p.getUUID(), -amount, p.getScoreboardName());
        int pieces = (int) (amount / 100), centimes = (int) (amount % 100);
        if (pieces > 0) giveItem(p, NexusMod.PIECE.get(), pieces);
        if (centimes > 0) giveItem(p, NexusMod.CENTIME.get(), centimes);
        send(ctx, "§aRetiré §e" + fmt(amount) + " §a(en poche). Solde : §e" + fmt(ed.get(p.getUUID())));
        return 1;
    }
    private static int baltop(CommandContext<CommandSourceStack> ctx) {
        NexusEconomyData ed = NexusEconomyData.get(ctx.getSource().getServer());
        var top = ed.top(10);
        if (top.isEmpty()) { send(ctx, "§7Aucun compte pour l'instant."); return 1; }
        send(ctx, "§6── Les plus fortunés ──");
        int r = 1;
        for (var e : top) send(ctx, "§e" + (r++) + ". §f" + ed.names.getOrDefault(e.getKey(), "?") + " §7: §e" + fmt(e.getValue()));
        return 1;
    }
    private static int eco(CommandContext<CommandSourceStack> ctx, int mode, long amount) throws CommandSyntaxException {
        ServerPlayer t = EntityArgument.getPlayer(ctx, "joueur");
        NexusEconomyData ed = NexusEconomyData.get(t.server);
        if (mode == 0) ed.add(t.getUUID(), amount, t.getScoreboardName());
        else if (mode == 1) ed.add(t.getUUID(), -amount, t.getScoreboardName());
        else ed.set(t.getUUID(), amount, t.getScoreboardName());
        send(ctx, "§aSolde de §f" + t.getScoreboardName() + " §a= §e" + fmt(ed.get(t.getUUID())));
        return 1;
    }

    private static int electionStart(CommandContext<CommandSourceStack> ctx) {
        NexusElection.start(ctx.getSource().getServer(), false);
        return 1;
    }
    private static int electionClose(CommandContext<CommandSourceStack> ctx) {
        NexusElection.close(ctx.getSource().getServer());
        return 1;
    }
    private static int electionReset(CommandContext<CommandSourceStack> ctx) {
        NexusElectionData d = NexusElectionData.get(ctx.getSource().getServer());
        d.resetAll(); d.mayor = null; d.mayorName = null;
        NexusElection.clearTitle(ctx.getSource().getServer());
        d.setDirty();
        send(ctx, "§aÉlection réinitialisée (candidats, votes et titre de maire effacés).");
        return 1;
    }
    private static int electionStatus(CommandContext<CommandSourceStack> ctx) {
        NexusElectionData d = NexusElectionData.get(ctx.getSource().getServer());
        send(ctx, d.open ? "§a● Élection OUVERTE" : "§7● Élection fermée");
        if (d.mayorName != null) send(ctx, "§6Maire actuel : §e" + d.mayorName);
        if (d.candidates.isEmpty()) { send(ctx, "§7Aucun candidat."); return 1; }
        if (d.open) {
            send(ctx, "§6Candidats §7(" + d.votes.size() + " bulletins dans l'urne, scores secrets) :");
            for (var e : d.results()) send(ctx, "§7 - §f" + d.candidates.get(e.getKey()));
        } else {
            send(ctx, "§6Derniers résultats :");
            for (var e : d.results())
                send(ctx, "§7 - §f" + d.candidates.get(e.getKey()) + " §7: §e" + e.getValue() + " voix");
        }
        return 1;
    }

    /** /election maire <joueur> : nomme le maire par décision administrative (mandat complet). */
    private static int electionSetMayor(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer cible = EntityArgument.getPlayer(ctx, "joueur");
        var server = ctx.getSource().getServer();
        NexusElectionData d = NexusElectionData.get(server);
        NexusElection.clearTitle(server);
        d.mayor = cible.getUUID();
        d.mayorName = cible.getScoreboardName();
        d.mandatEnd = System.currentTimeMillis() + NexusConfig.ELECTION_MANDAT_JOURS.get() * 86400_000L;
        d.setDirty();
        NexusElection.reapplyMayorTitle(server);
        NexusElection.broadcast(server, Component.literal("👑 " + cible.getScoreboardName()
                + " est nommé maire par décision administrative ! Mandat de "
                + NexusConfig.ELECTION_MANDAT_JOURS.get() + " jours.").withStyle(net.minecraft.ChatFormatting.GOLD));
        send(ctx, "§aMaire défini : §e" + cible.getScoreboardName()
                + (d.open ? " §7(l'élection en cours reste ouverte et pourra le remplacer)" : ""));
        return 1;
    }

    /** /decret : état + liste numérotée des 12 folies municipales. */
    private static int decretStatus(CommandContext<CommandSourceStack> ctx) {
        NexusElectionData d = NexusElectionData.get(ctx.getSource().getServer());
        long now = System.currentTimeMillis();
        if (d.decret >= 0) {
            var def = NexusDecret.DEFS.get(d.decret);
            send(ctx, "§a● En vigueur : " + def.emoji() + " §e" + def.nom() + " §7(encore "
                    + NexusDecret.fmtMs(d.decretFin - now) + ") §8— par " + d.decretPar);
        } else if (d.decretProchain > now) {
            send(ctx, "§7● Aucun décret actif. Prochain possible dans §e" + NexusDecret.fmtMs(d.decretProchain - now));
        } else {
            send(ctx, "§7● Aucun décret actif — le maire a la main.");
        }
        if (d.consulName != null && !d.consulName.isEmpty()) send(ctx, "§d👑 Consul du jour : " + d.consulName);
        send(ctx, "§6Décrets §7(/decret lancer <n°>, ou clique au Pupitre) :");
        for (int i = 0; i < NexusDecret.DEFS.size(); i++) {
            var def = NexusDecret.DEFS.get(i);
            send(ctx, "§7 " + (i + 1) + ". " + def.emoji() + " §f" + def.nom());
        }
        return 1;
    }

    private static final String[] QUETE_PHASES = {
            "§7en attente : parlez à Kaelen", "§eoffrande : 1 Étoile du Nether", "§3offrande : 1 Nyxite",
            "§elui confier le Journal (TOUT le village présent)", "§d§lTRANSFORMATION EN COURS…",
            "§c§lBOSS : L'Écho de Kaelen", "§aterminée : l'Acte I est accompli" };

    private static int queteStatus(CommandContext<CommandSourceStack> ctx) {
        NexusQueteData d = NexusQueteData.get(ctx.getSource().getServer());
        send(ctx, "§5● Quête « L'Assistant » : " + QUETE_PHASES[Math.min(d.phase, 6)]);
        if (d.phase >= 1 && d.phase <= 3) send(ctx, "§7Kaelen attend au village — clic droit pour lui parler.");
        return 1;
    }

    private static int queteSpawn(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer p;
        try { p = ctx.getSource().getPlayerOrException(); } catch (CommandSyntaxException e) { return 0; }
        net.minecraft.server.level.ServerLevel sl = p.serverLevel();
        NexusQueteData d = NexusQueteData.get(p.server);
        if (d.assistant != null) {
            net.minecraft.world.entity.Entity ancien = sl.getEntity(d.assistant);
            if (ancien != null) ancien.discard();
        }
        AssistantVillager a = NexusMod.ASSISTANT.get().create(sl);
        if (a == null) return 0;
        a.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
        a.setCustomName(Component.literal("Kaelen").withStyle(net.minecraft.ChatFormatting.DARK_PURPLE));
        a.setCustomNameVisible(true);
        sl.addFreshEntity(a);
        d.assistant = a.getUUID();
        d.setDirty();
        send(ctx, "§aKaelen est apparu ici (phase actuelle : " + d.phase + "). Les joueurs peuvent lui parler.");
        return 1;
    }

    /** Donne le journal du laboratoire = le guide Patchouli « Notes du laboratoire » (à lire ET à remettre à Kaelen). */
    private static int queteLivre(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer p;
        try { p = ctx.getSource().getPlayerOrException(); } catch (CommandSyntaxException e) { return 0; }
        ItemStack livre = NexusQuete.fabriqueJournal();
        if (livre == null) { send(ctx, "§cPatchouli est introuvable — impossible de fabriquer le journal."); return 0; }
        giveOrDrop(p, livre);
        send(ctx, "§aJournal du laboratoire donné (clic droit pour le lire, ou remets-le à Kaelen).");
        return 1;
    }

    private static int queteReset(CommandContext<CommandSourceStack> ctx) {
        var server = ctx.getSource().getServer();
        NexusQueteData d = NexusQueteData.get(server);
        net.minecraft.server.level.ServerLevel sl = server.overworld();
        if (d.assistant != null) {
            net.minecraft.world.entity.Entity e = sl.getEntity(d.assistant);
            if (e != null) e.discard();
        }
        if (d.boss != null) {
            net.minecraft.world.entity.Entity e = sl.getEntity(d.boss);
            if (e != null) e.discard();
        }
        d.phase = 0; d.assistant = null; d.boss = null; d.transformTick = 0; d.pagePity = 0;
        d.demolCentre = 0;
        d.recompenses.clear();
        d.setDirty();
        NexusQuete.arreterMusique(server);
        send(ctx, "§7Quête « L'Assistant » réinitialisée (PNJ et boss retirés). Refais /quete spawn.");
        return 1;
    }

    private static int quetePhase(CommandContext<CommandSourceStack> ctx) {
        NexusQueteData d = NexusQueteData.get(ctx.getSource().getServer());
        d.phase = IntegerArgumentType.getInteger(ctx, "n");
        d.setDirty();
        send(ctx, "§7Phase forcée : " + QUETE_PHASES[Math.min(d.phase, 6)]);
        return 1;
    }

    private record TpaReq(UUID from, boolean here, long at) {}
    private static final Map<UUID, TpaReq> TPA = new HashMap<>();
    private static final long TPA_EXPIRE = 60 * 20L;

    private static int tpaRequest(CommandContext<CommandSourceStack> ctx, boolean here) throws CommandSyntaxException {
        ServerPlayer from = ctx.getSource().getPlayerOrException();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "cible");
        if (target == from) { send(ctx, "§cTu ne peux pas te cibler toi-même."); return 0; }
        TPA.put(target.getUUID(), new TpaReq(from.getUUID(), here, from.level().getGameTime()));
        com.mojang.logging.LogUtils.getLogger().info("[NexusTP] demande {} -> {} (here={})", from.getScoreboardName(), target.getScoreboardName(), here);
        send(ctx, "§aDemande envoyée à §f" + target.getScoreboardName() + " §a(expire dans 60 s).");
        String quoi = here ? "§7te demande de §ele rejoindre" : "§7veut §ese téléporter vers toi";
        Component btns = Component.literal("§a§l[✔ Accepter]").withStyle(st -> st.withClickEvent(
                        new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/tpaccept")))
                .copy().append(Component.literal("  "))
                .append(Component.literal("§c§l[✘ Refuser]").withStyle(st -> st.withClickEvent(
                        new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/tpdeny"))));
        target.sendSystemMessage(Component.literal("§e" + from.getScoreboardName() + " " + quoi + "§7 :"));
        target.sendSystemMessage(Component.literal("   ").copy().append(btns));
        target.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1f, 1.4f);
        return 1;
    }

    private static int tpaAnswer(CommandContext<CommandSourceStack> ctx, boolean accept) throws CommandSyntaxException {
        ServerPlayer me = ctx.getSource().getPlayerOrException();
        TpaReq req = TPA.remove(me.getUUID());
        com.mojang.logging.LogUtils.getLogger().info("[NexusTP] réponse de {} : accept={} (demande présente : {})", me.getScoreboardName(), accept, req != null);
        if (req == null) { send(ctx, "§cAucune demande de téléportation en attente."); return 0; }
        if (me.level().getGameTime() - req.at() > TPA_EXPIRE) { send(ctx, "§cLa demande a expiré (60 s) — redemande."); return 0; }
        ServerPlayer from = me.getServer().getPlayerList().getPlayer(req.from());
        if (from == null) { send(ctx, "§cLe demandeur n'est plus connecté."); return 0; }
        if (!accept) {
            send(ctx, "§cDemande refusée.");
            from.sendSystemMessage(Component.literal("§c" + me.getScoreboardName() + " a refusé ta demande de téléportation."));
            return 1;
        }
        ServerPlayer mover = req.here() ? me : from;
        ServerPlayer dest  = req.here() ? from : me;
        boolean ok = NexusTeleport.request(mover, (ServerLevel) dest.level(),
                dest.getX(), dest.getY(), dest.getZ(), dest.getYRot(), dest.getXRot(), "tpa");
        send(ctx, ok ? "§aDemande acceptée — §f" + mover.getScoreboardName() + " §adoit rester immobile 3 s."
                     : "§eAcceptée, mais §f" + mover.getScoreboardName() + " §eest en récupération de téléportation.");
        from.sendSystemMessage(Component.literal("§a" + me.getScoreboardName() + " a accepté ta demande de téléportation."));
        return 1;
    }

    private static int tpaCancel(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer me = ctx.getSource().getPlayerOrException();
        boolean removed = TPA.values().removeIf(r -> r.from().equals(me.getUUID()));
        send(ctx, removed ? "§aDemande annulée." : "§7Tu n'as aucune demande en cours.");
        return 1;
    }

    private static int setHome(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            NexusHomeData d = NexusHomeData.get(ctx.getSource().getServer());
            d.homes.put(p.getUUID(), new NexusHomeData.Home(
                    p.level().dimension().location().toString(),
                    p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot()));
            d.setDirty();
            send(ctx, "§aMaison enregistrée ici. Reviens-y avec §f/home"); return 1;
        } catch (Exception e) { send(ctx, "§cRéservé aux joueurs."); return 0; }
    }
    private static int home(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            NexusHomeData d = NexusHomeData.get(ctx.getSource().getServer());
            NexusHomeData.Home h = d.homes.get(p.getUUID());
            if (h == null) { send(ctx, "§cAucune maison. Pose-en une avec §f/sethome"); return 0; }
            ResourceLocation rl = ResourceLocation.tryParse(h.dim);
            ServerLevel lvl = rl == null ? null : ctx.getSource().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, rl));
            if (lvl == null) { send(ctx, "§cDimension de la maison introuvable."); return 0; }
            NexusTeleport.request(p, lvl, h.x, h.y, h.z, h.yaw, h.pitch, "home");
            return 1;
        } catch (Exception e) { send(ctx, "§cErreur."); return 0; }
    }
    private static int delHome(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            NexusHomeData d = NexusHomeData.get(ctx.getSource().getServer());
            if (d.homes.remove(p.getUUID()) != null) { d.setDirty(); send(ctx, "§aMaison supprimée."); }
            else send(ctx, "§7Tu n'avais pas de maison.");
            return 1;
        } catch (Exception e) { send(ctx, "§cRéservé aux joueurs."); return 0; }
    }

    private static int vanish(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        if (NexusVanish.isVanished(p.getUUID())) { NexusVanish.disable(p); send(ctx, "§7Vanish §cdésactivé§7 — tu es de nouveau visible."); }
        else { NexusVanish.enable(p); send(ctx, "§7Vanish §aactivé§7 — invisible pour les autres joueurs."); }
        return 1;
    }
    private static int clearInv(CommandContext<CommandSourceStack> ctx, ServerPlayer target) {
        target.getInventory().clearContent();
        target.inventoryMenu.broadcastChanges();
        send(ctx, "§aInventaire vidé : §f" + target.getScoreboardName());
        if (target != ctx.getSource().getEntity())
            target.displayClientMessage(Component.literal("§cTon inventaire a été vidé par un administrateur."), false);
        return 1;
    }
    private static int invsee(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer admin = ctx.getSource().getPlayerOrException();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "cible");
        InvSeeContainer view = new InvSeeContainer(target);
        admin.openMenu(new SimpleMenuProvider(
                (id, inv, pl) -> new ChestMenu(MenuType.GENERIC_9x5, id, inv, view, 5),
                Component.literal("Inventaire : " + target.getScoreboardName())));
        return 1;
    }

    private static int spawn(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            ServerLevel overworld = ctx.getSource().getServer().overworld();
            BlockPos sp = overworld.getSharedSpawnPos();
            NexusTeleport.request(p, overworld, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, overworld.getSharedSpawnAngle(), 0f, "spawn");
            return 1;
        } catch (Exception e) { send(ctx, "§cCette commande est réservée aux joueurs."); return 0; }
    }

    private static int corruptionClear(CommandContext<CommandSourceStack> ctx) {
        ServerLevel sl = ctx.getSource().getLevel();
        NexusSavedData d = NexusSavedData.get(sl);
        int n = 0;
        for (var e : new java.util.ArrayList<>(d.corrupted.entrySet())) {
            sl.setBlock(BlockPos.of(e.getKey()), PurificateurItem.originalState(e.getValue()), 3); n++;
        }
        d.corrupted.clear();
        for (long key : new java.util.ArrayList<>(d.corruptionSources)) {
            BlockPos p = BlockPos.of(key);
            if (sl.getBlockState(p).is(NexusMod.CORRUPTION.get())) sl.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        }
        d.corruptionSources.clear();
        d.setDirty();
        send(ctx, "§aCorruption purgée de cette dimension (" + n + " blocs restaurés).");
        return 1;
    }

    private static int listProtections(CommandContext<CommandSourceStack> ctx) {
        ServerLevel sl = ctx.getSource().getLevel();
        NexusSavedData data = NexusSavedData.get(sl);
        send(ctx, "§6Renforcés: §f" + data.reinforced.size() + "  §dDématérialisés: §f" + data.noDrop.size());
        listSome(ctx, "§6Renforcés", data.reinforced);
        listSome(ctx, "§dDématérialisés", data.noDrop);
        return 1;
    }
    private static void listSome(CommandContext<CommandSourceStack> ctx, String label, Set<Long> set) {
        if (set.isEmpty()) return;
        int i = 0; StringBuilder sb = new StringBuilder(label + ": ");
        for (long k : set) { if (i++ >= 8) { sb.append("…"); break; } BlockPos p = BlockPos.of(k); sb.append("[").append(p.getX()).append(",").append(p.getY()).append(",").append(p.getZ()).append("] "); }
        send(ctx, "§7" + sb);
    }
    private static int clear(CommandContext<CommandSourceStack> ctx, boolean r, boolean n) {
        ServerLevel sl = ctx.getSource().getLevel();
        NexusSavedData data = NexusSavedData.get(sl);
        if (r) data.reinforced.clear();
        if (n) data.noDrop.clear();
        data.setDirty(); NexusNetwork.syncDimension(sl);
        send(ctx, "§aProtections effacées."); return 1;
    }

    private static int lbCreate(CommandContext<CommandSourceStack> ctx) {
        var d = NexusLootData.get(ctx.getSource().getServer());
        String name = StringArgumentType.getString(ctx, "name");
        d.types.putIfAbsent(name, new LootboxType()); d.setDirty();
        send(ctx, "§aType de lootbox créé: §f" + name); return 1;
    }
    private static int lbDelete(CommandContext<CommandSourceStack> ctx) {
        var d = NexusLootData.get(ctx.getSource().getServer());
        d.types.remove(StringArgumentType.getString(ctx, "name")); d.setDirty();
        send(ctx, "§cType supprimé."); return 1;
    }
    private static int lbAdd(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            ItemStack held = p.getMainHandItem();
            if (held.isEmpty()) { send(ctx, "§cTiens un item en main."); return 0; }
            var d = NexusLootData.get(ctx.getSource().getServer());
            LootboxType lt = d.types.get(StringArgumentType.getString(ctx, "name"));
            if (lt == null) { send(ctx, "§cType inconnu (crée-le avec /nexus lootbox create)."); return 0; }
            int w = IntegerArgumentType.getInteger(ctx, "weight");
            lt.items.add(held.copy()); lt.weights.add(w); d.setDirty();
            send(ctx, "§aAjouté §f" + held.getCount() + "x " + held.getHoverName().getString() + " §a(poids " + w + ")"); return 1;
        } catch (Exception e) { send(ctx, "§cErreur."); return 0; }
    }
    private static int lbRemove(CommandContext<CommandSourceStack> ctx) {
        var d = NexusLootData.get(ctx.getSource().getServer());
        LootboxType lt = d.types.get(StringArgumentType.getString(ctx, "name"));
        if (lt == null) { send(ctx, "§cType inconnu."); return 0; }
        int i = IntegerArgumentType.getInteger(ctx, "index");
        if (i < 0 || i >= lt.items.size()) { send(ctx, "§cIndex invalide."); return 0; }
        lt.items.remove(i); lt.weights.remove(i); d.setDirty();
        send(ctx, "§aEntrée " + i + " retirée."); return 1;
    }
    private static int lbRolls(CommandContext<CommandSourceStack> ctx) {
        var d = NexusLootData.get(ctx.getSource().getServer());
        LootboxType lt = d.types.get(StringArgumentType.getString(ctx, "name"));
        if (lt == null) { send(ctx, "§cType inconnu."); return 0; }
        lt.rolls = IntegerArgumentType.getInteger(ctx, "n"); d.setDirty();
        send(ctx, "§aTirages par ouverture: §f" + lt.rolls); return 1;
    }
    private static int lbInfo(CommandContext<CommandSourceStack> ctx) {
        var d = NexusLootData.get(ctx.getSource().getServer());
        String name = StringArgumentType.getString(ctx, "name");
        LootboxType lt = d.types.get(name);
        if (lt == null) { send(ctx, "§cType inconnu."); return 0; }
        int total = 0; for (int w : lt.weights) total += Math.max(1, w);
        send(ctx, "§6Lootbox §f" + name + " §7(tirages: " + lt.rolls + ", entrées: " + lt.items.size() + ")");
        for (int i = 0; i < lt.items.size(); i++) {
            int w = Math.max(1, lt.weights.get(i));
            int pct = total > 0 ? Math.round(w * 100f / total) : 0;
            send(ctx, "§7  #" + i + " §f" + lt.items.get(i).getCount() + "x " + lt.items.get(i).getHoverName().getString() + " §7poids " + w + " (~" + pct + "%)");
        }
        return 1;
    }
    private static int lbList(CommandContext<CommandSourceStack> ctx) {
        var d = NexusLootData.get(ctx.getSource().getServer());
        if (d.types.isEmpty()) { send(ctx, "§7Aucun type de lootbox."); return 1; }
        send(ctx, "§6Types: §f" + String.join(", ", d.types.keySet())); return 1;
    }
    private static int lbGive(CommandContext<CommandSourceStack> ctx, int count) {
        try {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            var d = NexusLootData.get(ctx.getSource().getServer());
            String name = StringArgumentType.getString(ctx, "name");
            if (!d.types.containsKey(name)) { send(ctx, "§cType inconnu."); return 0; }
            ItemStack box = new ItemStack(NexusMod.LOOTBOX.get(), count);
            box.getOrCreateTag().putString("type", name);
            if (!p.getInventory().add(box)) p.drop(box, false);
            send(ctx, "§aReçu §f" + count + " §alootbox(s) §f" + name); return 1;
        } catch (Exception e) { send(ctx, "§cErreur."); return 0; }
    }

    private static void send(CommandContext<CommandSourceStack> ctx, String msg) {
        ctx.getSource().sendSuccess(() -> Component.literal(msg).withStyle(ChatFormatting.RESET), false);
    }

    private static int standSave(CommandContext<CommandSourceStack> ctx, int radius) {
        try {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            ServerLevel sl = ctx.getSource().getLevel();
            BlockPos pp = p.blockPosition(), core = null; double best = 1e9;
            for (int dx=-8; dx<=8; dx++) for (int dy=-5; dy<=5; dy++) for (int dz=-8; dz<=8; dz++) {
                BlockPos b = pp.offset(dx,dy,dz);
                if (sl.getBlockState(b).getBlock() == NexusMod.STAND_CORE.get()) {
                    double d = dx*dx+dy*dy+dz*dz; if (d<best) { best=d; core=b; }
                }
            }
            if (core == null) { send(ctx, "§cAucun Coeur de Stand a proximite (pose-en un dans la structure)."); return 0; }
            Map<Long,String> shape = new HashMap<>();
            for (int dx=-radius; dx<=radius; dx++) for (int dy=-radius; dy<=radius; dy++) for (int dz=-radius; dz<=radius; dz++) {
                BlockState st = sl.getBlockState(core.offset(dx,dy,dz));
                if (st.isAir()) continue;
                shape.put(BlockPos.asLong(dx,dy,dz), BuiltInRegistries.BLOCK.getKey(st.getBlock()).toString());
            }
            NexusStandData d = NexusStandData.get(ctx.getSource().getServer());
            d.shapes.add(shape); d.setDirty();
            send(ctx, "§aStructure enregistree (" + shape.size() + " blocs). Reproduis-la avec un Coeur de Stand pour faire apparaitre un marchand.");
            return 1;
        } catch (Exception e) { send(ctx, "§cErreur."); return 0; }
    }
    private static int standClear(CommandContext<CommandSourceStack> ctx) {
        NexusStandData d = NexusStandData.get(ctx.getSource().getServer());
        d.shapes.clear(); d.setDirty();
        send(ctx, "§aStructures de stand effacees (les coeurs feront apparaitre un marchand partout).");
        return 1;
    }

    private static StandCoreBlockEntity nearestCore(net.minecraft.server.level.ServerLevel sl, BlockPos pp) {
        StandCoreBlockEntity be = null; double best = 1e9;
        for (int dx=-8; dx<=8; dx++) for (int dy=-5; dy<=5; dy++) for (int dz=-8; dz<=8; dz++) {
            BlockPos b = pp.offset(dx,dy,dz);
            if (sl.getBlockState(b).getBlock() == NexusMod.STAND_CORE.get() && sl.getBlockEntity(b) instanceof StandCoreBlockEntity c) {
                double d = dx*dx+dy*dy+dz*dz; if (d<best) { best=d; be=c; }
            }
        }
        return be;
    }
    private static int standSaveType(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            StandCoreBlockEntity be = nearestCore(ctx.getSource().getLevel(), p.blockPosition());
            if (be == null) { send(ctx, "§cAucun Coeur de Stand a proximite."); return 0; }
            CompoundTag cfg = new CompoundTag();
            cfg.put("trades", be.trades.serializeNBT());
            cfg.putString("name", be.merchantName);
            cfg.putInt("prof", be.profession);
            cfg.putInt("skin", be.skinIndex);
            String name = StringArgumentType.getString(ctx, "name");
            NexusStandData d = NexusStandData.get(ctx.getSource().getServer());
            d.types.put(name, cfg); d.setDirty();
            send(ctx, "§aType de marchand §f" + name + " §asauvegarde. Deploie-le avec /nexus stand givecore " + name);
            return 1;
        } catch (Exception e) { send(ctx, "§cErreur."); return 0; }
    }
    private static int standGiveCore(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            String name = StringArgumentType.getString(ctx, "name");
            NexusStandData d = NexusStandData.get(ctx.getSource().getServer());
            if (!d.types.containsKey(name)) { send(ctx, "§cType inconnu."); return 0; }
            net.minecraft.world.item.ItemStack core = new net.minecraft.world.item.ItemStack(NexusMod.STAND_CORE_ITEM.get());
            core.getOrCreateTag().put("BlockEntityTag", d.types.get(name).copy());
            core.setHoverName(net.minecraft.network.chat.Component.literal("Coeur de Stand: " + name));
            if (!p.getInventory().add(core)) p.drop(core, false);
            send(ctx, "§aRecu un Coeur de Stand pre-configure (" + name + "). Pose-le pour deployer le marchand.");
            return 1;
        } catch (Exception e) { send(ctx, "§cErreur."); return 0; }
    }
    private static int standTypes(CommandContext<CommandSourceStack> ctx) {
        NexusStandData d = NexusStandData.get(ctx.getSource().getServer());
        send(ctx, d.types.isEmpty() ? "§7Aucun type de marchand." : "§6Types: §f" + String.join(", ", d.types.keySet()));
        return 1;
    }
}
