package io.github.xiaolinwqiang.createpoweredsmelting.compat.jei;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public class CPJEIPlugin implements IModPlugin {

    private final MeltingCategory melting = new MeltingCategory();
    private final CastingCategory casting = new CastingCategory();

    @Override
    public ResourceLocation getPluginUid() {
        return CreatePoweredSmelting.asResource("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(melting, casting);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        melting.registerRecipes(registration);
        casting.registerRecipes(registration);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        melting.registerCatalysts(registration);
        casting.registerCatalysts(registration);
    }
}
