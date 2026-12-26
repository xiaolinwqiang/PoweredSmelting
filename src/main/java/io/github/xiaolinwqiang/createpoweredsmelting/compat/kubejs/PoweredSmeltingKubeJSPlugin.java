package io.github.xiaolinwqiang.createpoweredsmelting.compat.kubejs;

import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.recipe.component.FluidStackComponent;
import dev.latvian.mods.kubejs.recipe.component.IngredientComponent;
import dev.latvian.mods.kubejs.recipe.component.NumberComponent;
import dev.latvian.mods.kubejs.recipe.component.StringComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;

/**
 * Typed KubeJS recipe support:
 * {@code event.recipes.createpoweredsmelting.melting(input, output, time, heat)}.
 *
 * <p>The schema deliberately mirrors the JSON keys of {@code MeltingRecipe}: ingredients (one
 * item), results (one or more fluid stacks), processing_time and heat_requirement. Keeping the
 * schema here means a script can use the same fields a datapack would, and KubeJS validates the
 * recipe before it reaches the serializer.
 */
public class PoweredSmeltingKubeJSPlugin implements KubeJSPlugin {

    @Override
    public void registerRecipeSchemas(RecipeSchemaRegistry event) {
        event.namespace("createpoweredsmelting").register("melting", new RecipeSchema(
                IngredientComponent.INGREDIENT.instance().asListOrSelf().inputKey("ingredients"),
                FluidStackComponent.FLUID_STACK.instance().asListOrSelf().outputKey("results"),
                NumberComponent.INT.otherKey("processing_time").optional(200),
                StringComponent.STRING.instance().otherKey("heat_requirement").optional("heated")
        ));
    }
}
