package io.github.xiaolinwqiang.createpoweredsmelting.compat.jei;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import io.github.xiaolinwqiang.createpoweredsmelting.content.melting.MeltingRecipe;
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

public class MeltingCategory extends CreateRecipeCategory<MeltingRecipe> {

    @SuppressWarnings("unchecked")
    public static final RecipeType<RecipeHolder<MeltingRecipe>> TYPE = new RecipeType<>(
            CreatePoweredSmelting.asResource("melting"),
            (Class<RecipeHolder<MeltingRecipe>>) (Class<?>) RecipeHolder.class);

    private final FoundryAnimation animation = new FoundryAnimation(false);

    public MeltingCategory() {
        super(new Info<>(
                TYPE,
                Component.translatable("createpoweredsmelting.recipe.melting"),
                new EmptyBackground(FoundryAnimation.WIDTH, FoundryAnimation.HEIGHT),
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
        FoundryAnimation.addHeatSlots(builder, recipe.getRequiredHeat());
        if (!recipe.getIngredients().isEmpty())
            builder.addInputSlot(16, 33).setBackground(getRenderedSlot(), -1, -1)
                    .addItemStacks(List.of(recipe.getIngredients().get(0).getItems()));
        int count = Math.min(4, recipe.getFluidResults().size());
        for (int i = 0; i < count; i++)
            addFluidSlot(builder, count == 1 ? 148 : 138 + i % 2 * 20,
                    count <= 2 ? 33 : 23 + i / 2 * 20,
                    recipe.getFluidResults().get(i));
    }

    @Override
    protected void draw(MeltingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics,
                        double mouseX, double mouseY) {
        animation.drawRecipe(graphics, recipe.getRequiredHeat());
    }
}
