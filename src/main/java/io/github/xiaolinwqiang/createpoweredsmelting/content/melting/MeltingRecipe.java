package io.github.xiaolinwqiang.createpoweredsmelting.content.melting;

import io.github.xiaolinwqiang.createpoweredsmelting.register.ModRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;

/**
 * One item in, one molten metal out. Heat and duration come from Create's own recipe params, so
 * datapacks tune melting without touching code.
 */
public class MeltingRecipe extends StandardProcessingRecipe<RecipeInput> {

    public MeltingRecipe(ProcessingRecipeParams params) {
        super(ModRecipeTypes.MELTING, params);
    }

    @Override
    protected int getMaxInputCount() {
        return 1;
    }

    @Override
    protected int getMaxOutputCount() {
        return 0;
    }

    @Override
    protected int getMaxFluidOutputCount() {
        return 4;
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
