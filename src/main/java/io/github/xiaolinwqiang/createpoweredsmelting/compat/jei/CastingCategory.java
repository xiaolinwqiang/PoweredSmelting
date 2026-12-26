package io.github.xiaolinwqiang.createpoweredsmelting.compat.jei;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import io.github.xiaolinwqiang.createpoweredsmelting.content.casting.CastingRecipe;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModBlocks;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModRecipeTypes;
import com.simibubi.create.compat.jei.EmptyBackground;
import com.simibubi.create.compat.jei.ItemIcon;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

public class CastingCategory extends CreateRecipeCategory<CastingRecipe> {

    @SuppressWarnings("unchecked")
    public static final RecipeType<RecipeHolder<CastingRecipe>> TYPE = new RecipeType<>(
            CreatePoweredSmelting.asResource("casting"),
            (Class<RecipeHolder<CastingRecipe>>) (Class<?>) RecipeHolder.class);

    private static final int MOLD_X = 10;
    private static final int FLUID_X = 45;
    private static final int OUTPUT_X = 120;
    private static final int ROW_Y = 20;

    public CastingCategory() {
        super(new Info<>(
                TYPE,
                Component.translatable("createpoweredsmelting.recipe.casting"),
                new EmptyBackground(177, 60),
                new ItemIcon(() -> ModBlocks.CASTING_TABLE.asStack()),
                CastingCategory::recipes,
                List.of(() -> ModBlocks.CASTING_TABLE.asStack())));
    }

    private static List<RecipeHolder<CastingRecipe>> recipes() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null)
            return List.of();
        return minecraft.level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CASTING.getType());
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, CastingRecipe recipe, IFocusGroup focuses) {
        if (!recipe.getIngredients().isEmpty())
            builder.addInputSlot(MOLD_X, ROW_Y)
                    .addItemStacks(List.of(recipe.getIngredients().get(0).getItems()));
        if (!recipe.getFluidIngredients().isEmpty())
            addFluidSlot(builder, FLUID_X, ROW_Y, recipe.getFluidIngredients().get(0));
        if (!recipe.getRollableResults().isEmpty())
            builder.addOutputSlot(OUTPUT_X, ROW_Y)
                    .addItemStack(recipe.getRollableResults().get(0).getStack());
    }

    @Override
    protected void draw(CastingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics,
                        double mouseX, double mouseY) {
        // The mold is never consumed, so there is nothing extra to draw.
    }
}
