package com.nexus;

import java.util.List;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Intégration JEI : les recettes d'établi (Stabilisateur, Purificateur, Sérum…) apparaissent automatiquement.
 * On ajoute en plus une catégorie « Distillation » qui explique le procédé du Stabilisateur
 * (Stabilisateur chargé + catalyseur → 1 à 3 Essences Purifiantes).
 */
@JeiPlugin
public class NexusJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = new ResourceLocation(NexusMod.MODID, "jei");
    public static final RecipeType<DistillationRecipe> DISTILLATION =
            RecipeType.create(NexusMod.MODID, "distillation", DistillationRecipe.class);
    public static final RecipeType<CrocsRecipe> CROCS =
            RecipeType.create(NexusMod.MODID, "crocs", CrocsRecipe.class);

    @Override public ResourceLocation getPluginUid() { return UID; }

    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        reg.addRecipeCategories(new DistillationCategory(reg.getJeiHelpers().getGuiHelper()));
        reg.addRecipeCategories(new CrocsCategory(reg.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        DistillationRecipe r = new DistillationRecipe(
                new ItemStack(NexusMod.STABILISATEUR_CHARGE.get()),
                List.of(new ItemStack(Items.HEART_OF_THE_SEA), new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.DIAMOND)),
                new ItemStack(NexusMod.ESSENCE_PURIFIANTE.get(), 3));
        reg.addRecipes(DISTILLATION, List.of(r));

        reg.addRecipes(CROCS, List.of(new CrocsRecipe(new ItemStack(NexusMod.HERBE_CROCS.get()), new ItemStack(NexusMod.CROCS.get(), 10))));
        reg.addItemStackInfo(new ItemStack(NexusMod.TABLE_CROCS_ITEM.get()),
                Component.literal("Tout se fait SUR la table, à la Pince de cuisine : pose l'herbe sur la planche, tapote la planche pour couper (4), verse au bol, tapote le bol pour piler (7, + miel / pépite / poisson), moule, ajoute l'eau — puis porte le Moule garni au Four."));
        reg.addItemStackInfo(new ItemStack(NexusMod.PINCE_CUISINE.get()),
                Component.literal("L'ustensile de la Table à crocs : tapote les postes (planche, bol, moule) pour cuisiner, et porte le Moule garni jusqu'au Four. porte ensuite le Moule garni jusqu'au Four (maintiens le clic droit)."));
        reg.addItemStackInfo(new ItemStack(NexusMod.FOUR_CROCS_ITEM.get()),
                Component.literal("Glisse un Moule garni (à la pince) dans sa bouche : 2 minutes de cuisson, et la fournée revient à son artisan."));

        reg.addItemStackInfo(new ItemStack(NexusMod.SERUM_PURIFICATION.get()),
                Component.translatable("jei.nexus.serum.info"));

        reg.addItemStackInfo(new ItemStack(NexusMod.EPUISETTE.get()),
                Component.literal("Clic droit sur un Microp sauvage pour le capturer dans un Pot en verre (et le noter au Carnet)."));
        reg.addItemStackInfo(new ItemStack(NexusMod.VIVARIUM_ITEM.get()),
                Component.literal("Habitat des Microps. Colle-en plusieurs (jusqu'à 6) pour l'agrandir, puis vide un Pot dedans. Les Microps n'y disparaissent jamais."));
        reg.addItemStackInfo(new ItemStack(NexusMod.PINCE.get()),
                Component.literal("Maintiens le clic droit pour attraper et déplacer un Microp ; relâche-le au-dessus d'un Vivarium ou d'un Emballeur chargé."));
        reg.addItemStackInfo(new ItemStack(NexusMod.OEUF_MICROP.get()),
                Component.literal("Pondu par 2 Microps heureux, nourris et amoureux dans un Vivarium. Hérite des gènes des parents (avec mutations). Clic droit pour le faire éclore."));
        reg.addItemStackInfo(new ItemStack(NexusMod.TABLE_SCAN_ITEM.get()),
                Component.literal("Pose une Caisse pleine dessus pour ouvrir la fiche du Microp : couleur, motif, taille, caractère, rareté, niveau et bonheur."));
        reg.addItemStackInfo(new ItemStack(NexusMod.TABLE_DECO_ITEM.get()),
                Component.literal("Maj+clic pour choisir une déco, clic droit avec une Pièce gluante pour la fabriquer. Les décos rendent les Microps plus heureux."));
        reg.addItemStackInfo(new ItemStack(NexusMod.CROCS.get()),
                Component.literal("Nourriture des Microps. Dépose-les dans une Gamelle : les Microps viennent manger, gagnent des niveaux et peuvent se reproduire."));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        reg.addRecipeCatalysts(DISTILLATION, NexusMod.STABILISATEUR.get(), NexusMod.STABILISATEUR_CHARGE.get());
        reg.addRecipeCatalysts(CROCS, NexusMod.TABLE_CROCS_ITEM.get());
    }

    /** Donnée d'une recette de distillation (purement pour l'affichage JEI). */
    public record DistillationRecipe(ItemStack input, List<ItemStack> catalysts, ItemStack output) {}

    /** Donnée d'une recette « Table à Crocs » (Blé -> Crocs). */
    public record CrocsRecipe(ItemStack input, ItemStack output) {}

    /** Catégorie JEI « Table à Crocs ». */
    public static class CrocsCategory implements IRecipeCategory<CrocsRecipe> {
        private final IDrawable background;
        private final IDrawable icon;
        private final IDrawable arrow;

        public CrocsCategory(IGuiHelper g) {
            this.background = g.createBlankDrawable(124, 28);
            this.icon = g.createDrawableItemLike(NexusMod.TABLE_CROCS_ITEM.get());
            this.arrow = g.getRecipeArrow();
        }

        @Override public RecipeType<CrocsRecipe> getRecipeType() { return CROCS; }
        @Override public Component getTitle() { return Component.literal("Table à Crocs"); }
        @Override public IDrawable getBackground() { return background; }
        @Override public IDrawable getIcon() { return icon; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, CrocsRecipe recipe, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 4, 6).addItemStack(recipe.input()).setStandardSlotBackground();
            builder.addSlot(RecipeIngredientRole.CATALYST, 30, 6).addItemStack(new ItemStack(NexusMod.TABLE_CROCS_ITEM.get())).setStandardSlotBackground();
            builder.addSlot(RecipeIngredientRole.OUTPUT, 100, 6).addItemStack(recipe.output()).setOutputSlotBackground();
        }

        @Override
        public void draw(CrocsRecipe recipe, mezz.jei.api.gui.ingredient.IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            arrow.draw(g, 60, 7);
        }
    }

    /** Catégorie JEI « Distillation ». */
    public static class DistillationCategory implements IRecipeCategory<DistillationRecipe> {
        private final IDrawable background;
        private final IDrawable icon;
        private final IDrawable arrow;

        public DistillationCategory(IGuiHelper g) {
            this.background = g.createBlankDrawable(124, 28);
            this.icon = g.createDrawableItemLike(NexusMod.STABILISATEUR.get());
            this.arrow = g.getRecipeArrow();
        }

        @Override public RecipeType<DistillationRecipe> getRecipeType() { return DISTILLATION; }
        @Override public Component getTitle() { return Component.translatable("gui.nexus.distillation"); }
        @Override public IDrawable getBackground() { return background; }
        @Override public IDrawable getIcon() { return icon; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, DistillationRecipe recipe, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 4, 6).addItemStack(recipe.input()).setStandardSlotBackground();
            builder.addSlot(RecipeIngredientRole.CATALYST, 30, 6).addItemStacks(recipe.catalysts()).setStandardSlotBackground();
            builder.addSlot(RecipeIngredientRole.OUTPUT, 100, 6).addItemStack(recipe.output()).setOutputSlotBackground();
        }

        @Override
        public void draw(DistillationRecipe recipe, mezz.jei.api.gui.ingredient.IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            arrow.draw(g, 60, 7);
            g.drawString(net.minecraft.client.Minecraft.getInstance().font,
                    Component.literal("1-3").withStyle(ChatFormatting.AQUA), 122, 10, 0xFFFFFF, false);
        }
    }
}
