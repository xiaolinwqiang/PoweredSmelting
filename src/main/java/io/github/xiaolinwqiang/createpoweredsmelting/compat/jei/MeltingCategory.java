package io.github.xiaolinwqiang.createpoweredsmelting.compat.jei;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import io.github.xiaolinwqiang.createpoweredsmelting.content.melting.MeltingRecipe;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModBlocks;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModRecipeTypes;
import com.simibubi.create.compat.jei.EmptyBackground;
import com.simibubi.create.compat.jei.ItemIcon;
import com.simibubi.create.compat.jei.category.animations.AnimatedBlazeBurner;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

public class MeltingCategory extends CreateRecipeCategory<MeltingRecipe> {

    @SuppressWarnings("unchecked")
    public static final RecipeType<RecipeHolder<MeltingRecipe>> TYPE = new RecipeType<>(
            CreatePoweredSmelting.asResource("melting"),
            (Class<RecipeHolder<MeltingRecipe>>) (Class<?>) RecipeHolder.class);

    private static final int INPUT_X = 20;
    private static final int FLUID_X = 100;
    private static final int ROW_Y = 20;

    private final AnimatedBlazeBurner heater = new AnimatedBlazeBurner();

    public MeltingCategory() {
        super(new Info<>(
                TYPE,
                Component.translatable("createpoweredsmelting.recipe.melting"),
                new EmptyBackground(177, 72),
                new ItemIcon(() -> ModBlocks.POWERED_CRUCIBLE.asStack()),
                MeltingCategory::recipes,
                List.of(() -> ModBlocks.POWERED_CRUCIBLE.asStack())));
    }

    private static List<RecipeHolder<MeltingRecipe>> recipes() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null)
            return List.of();
        return minecraft.level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.MELTING.getType());
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, MeltingRecipe recipe, IFocusGroup focuses) {
        if (!recipe.getIngredients().isEmpty())
            builder.addInputSlot(INPUT_X, ROW_Y)
                    .addItemStacks(List.of(recipe.getIngredients().get(0).getItems()));
        // A compound item can declare up to four material shares. Show them in a 2x2 grid;
        // single-material recipes still occupy the first slot.
        for (int i = 0; i < Math.min(4, recipe.getFluidResults().size()); i++)
            addFluidSlot(builder, FLUID_X + (i % 2) * 22, ROW_Y + (i / 2) * 22,
                    recipe.getFluidResults().get(i));
    }

    @Override
    protected void draw(MeltingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics,
                        double mouseX, double mouseY) {
        HeatCondition heat = recipe.getRequiredHeat();
        if (heat != HeatCondition.NONE)
            heater.withHeat(heat.visualizeAsBlazeBurner()).draw(graphics, 148, 38);
    }
}
