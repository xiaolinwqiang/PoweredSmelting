package io.github.xiaolinwqiang.createpoweredsmelting.register;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import io.github.xiaolinwqiang.createpoweredsmelting.content.molten.MoltenMetal;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModDataComponents {

    private static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, CreatePoweredSmelting.MODID);

    /** What metal a leaked drop or a cooled lump is carrying. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MoltenMetal>> MOLTEN_METAL =
            DATA_COMPONENTS.register("molten_metal", () -> DataComponentType.<MoltenMetal>builder()
                    .persistent(MoltenMetal.CODEC)
                    .networkSynchronized(MoltenMetal.STREAM_CODEC)
                    .build());

    /** A fluid sample carried by the filter tool; used to teach Create smart pipes a molten metal. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FluidStack>> FLUID_SAMPLE =
            DATA_COMPONENTS.register("fluid_sample", () -> DataComponentType.<FluidStack>builder()
                    .persistent(FluidStack.OPTIONAL_CODEC)
                    .networkSynchronized(FluidStack.OPTIONAL_STREAM_CODEC)
                    .build());

    public static void register(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);
    }
}
