package io.github.xiaolinwqiang.createpoweredsmelting.register;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import io.github.xiaolinwqiang.createpoweredsmelting.content.molten.MoltenLiquidBlock;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.FluidEntry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Molten metals as ordinary flowing fluids. The source ids stay {@code molten_<metal>} so old
 * tanks, filter samples and saved FluidStacks keep resolving; unlike the old VirtualFluid they now
 * also have a flowing counterpart, a world block and a standard 1000 mB bucket.
 */
public class ModFluids {

    private static final Map<String, FluidEntry<BaseFlowingFluid.Flowing>> MOLTEN = new LinkedHashMap<>();

    public static final FluidEntry<BaseFlowingFluid.Flowing> MOLTEN_COPPER = molten("copper", "Molten Copper");
    public static final FluidEntry<BaseFlowingFluid.Flowing> MOLTEN_IRON = molten("iron", "Molten Iron");
    public static final FluidEntry<BaseFlowingFluid.Flowing> MOLTEN_GOLD = molten("gold", "Molten Gold");
    public static final FluidEntry<BaseFlowingFluid.Flowing> MOLTEN_ZINC = molten("zinc", "Molten Zinc");
    public static final FluidEntry<BaseFlowingFluid.Flowing> MOLTEN_BRASS = molten("brass", "Molten Brass");

    private static FluidEntry<BaseFlowingFluid.Flowing> molten(String metal, String name) {
        ResourceLocation still = CreatePoweredSmelting.asResource("fluid/molten_" + metal + "_still");
        ResourceLocation flowing = CreatePoweredSmelting.asResource("fluid/molten_" + metal + "_flow");
        FluidEntry<BaseFlowingFluid.Flowing> entry = CreatePoweredSmelting.registrate()
                .fluid("molten_" + metal, still, flowing, CreateRegistrate::defaultFluidType)
                .lang(name)
                .source(BaseFlowingFluid.Source::new)
                .fluidProperties(properties -> properties
                        .tickRate(30)
                        .levelDecreasePerBlock(2)
                        .slopeFindDistance(2))
                .block((fluid, properties) -> new MoltenLiquidBlock(fluid, properties, metal))
                .properties(properties -> properties
                        .mapColor(net.minecraft.world.level.material.MapColor.METAL)
                        .lightLevel(state -> 8)
                        .strength(100.0F))
                .build()
                .bucket()
                .lang(name + " Bucket")
                .build()
                .register();
        MOLTEN.put(metal, entry);
        return entry;
    }

    public static FluidEntry<BaseFlowingFluid.Flowing> get(String metal) {
        return MOLTEN.get(metal);
    }

    public static Fluid fluid(String metal) {
        FluidEntry<BaseFlowingFluid.Flowing> entry = MOLTEN.get(metal);
        return entry == null ? null : entry.getSource();
    }

    public static Item bucket(Fluid fluid) {
        for (FluidEntry<BaseFlowingFluid.Flowing> entry : MOLTEN.values())
            if (entry.getSource() == fluid)
                return entry.getBucket().orElse(null);
        return null;
    }

    public static ItemStack filledBucket(FluidStack fluid) {
        // A bucket can only express fluid type + 1000 mB. Refuse component-carrying stacks rather
        // than silently dropping their payload on the way into the world.
        if (fluid.isEmpty() || !fluid.isComponentsPatchEmpty())
            return ItemStack.EMPTY;
        return FluidUtil.getFilledBucket(fluid);
    }

    public static boolean isMolten(Fluid fluid) {
        for (FluidEntry<BaseFlowingFluid.Flowing> entry : MOLTEN.values())
            if (entry.getSource() == fluid)
                return true;
        return false;
    }

    public static Map<String, FluidEntry<BaseFlowingFluid.Flowing>> all() {
        return java.util.Collections.unmodifiableMap(MOLTEN);
    }

    public static void register() {
    }
}
