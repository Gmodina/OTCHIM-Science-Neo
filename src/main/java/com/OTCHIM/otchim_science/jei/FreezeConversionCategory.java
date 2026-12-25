package com.OTCHIM.otchim_science.jei;

import com.OTCHIM.otchim_science.ModItems;
import com.OTCHIM.otchim_science.OtchimScience;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Port of 1.12.2 {@code jei/FreezeConversionCategory} for JEI 19.x
 * (1.21.1): shows the HBM fluid tank -&gt; Anthracene freeze conversion with a
 * hint text below the slots.
 */
public class FreezeConversionCategory extends AbstractRecipeCategory<FreezeConversionRecipe> {
    public static final RecipeType<FreezeConversionRecipe> RECIPE_TYPE =
            RecipeType.create(OtchimScience.MODID, "freeze_conversion", FreezeConversionRecipe.class);

    private final IDrawable arrow;

    public FreezeConversionCategory(IGuiHelper guiHelper) {
        // Canvas 160x90: slots on top, hint text below
        super(
                RECIPE_TYPE,
                Component.literal("Кристаллизация антрацена"),
                guiHelper.createDrawableItemStack(new ItemStack(ModItems.ANTHRACENE.get())),
                160,
                90
        );
        // Progress arrow from the vanilla furnace GUI
        this.arrow = guiHelper.drawableBuilder(
                ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png"),
                79, 35, 24, 17).build();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, FreezeConversionRecipe recipe, IFocusGroup focuses) {
        // Input slot (HBM tank): may be empty when HBM is not installed
        IRecipeSlotBuilder inputSlot = builder.addInputSlot(0, 0).setStandardSlotBackground();
        if (!recipe.input().isEmpty()) {
            inputSlot.addItemStack(recipe.input());
        }
        // Output slot (anthracene): JEI finds this recipe when pressing R on anthracene
        builder.addOutputSlot(48, 0).setStandardSlotBackground().addItemStack(recipe.output());
    }

    @Override
    public void draw(FreezeConversionRecipe recipe, IRecipeSlotsView recipeSlotsView,
                     GuiGraphics guiGraphics, double mouseX, double mouseY) {
        this.arrow.draw(guiGraphics, 23, 2);

        // Text hint below the slots
        Font font = Minecraft.getInstance().font;
        List<FormattedCharSequence> lines = font.split(
                Component.literal(OtchimJEIPlugin.ANTHRACENE_INFO), this.getWidth() - 4);
        int y = 24;
        for (FormattedCharSequence line : lines) {
            guiGraphics.drawString(font, line, 0, y, 0xFF404040, false);
            y += 10;
        }
    }
}
