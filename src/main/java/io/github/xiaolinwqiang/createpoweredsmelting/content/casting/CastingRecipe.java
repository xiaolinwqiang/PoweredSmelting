package io.github.xiaolinwqiang.createpoweredsmelting.content.casting;

import io.github.xiaolinwqiang.createpoweredsmelting.register.ModRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;

/**
 * Mold + molten metal -> cast item. The mold is an item ingredient that the casting table
 * deliberately never consumes, so one mold keeps producing.
 */
public class CastingRecipe extends StandardProcessingRecipe<RecipeInput> {

    public CastingRecipe(ProcessingRecipeParams params) {
        super(ModRecipeTypes.CASTING, params);
    }

    @Override
    protected int getMaxInputCount() {
        return 1;
    }

    @Override
    protected int getMaxOutputCount() {
        return 1;
    }

    @Override
    protected int getMaxFluidInputCount() {
        return 1;
    }

    @Override
    protected int getMaxFluidOutputCount() {
        return 0;
    }

    @Override
    protected boolean canRequireHeat() {
        return true;
    }

    @Override
    protected boolean canSpecifyDuration() {
        return true;
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        if (input.size() != 1 || ingredients.isEmpty())
            return false;
        return ingredients.get(0).test(input.getItem(0));
    }
}
