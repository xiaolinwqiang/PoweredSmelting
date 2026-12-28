package io.github.xiaolinwqiang.createpoweredsmelting.register;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import com.simibubi.create.AllCreativeModeTabs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {

    private static final DeferredRegister<CreativeModeTab> TAB_REGISTER =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreatePoweredSmelting.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = TAB_REGISTER.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + CreatePoweredSmelting.MODID))
                    .withTabsBefore(AllCreativeModeTabs.PALETTES_CREATIVE_TAB.getId())
                    .icon(() -> new ItemStack(ModBlocks.POWERED_CRUCIBLE.get()))
                    .displayItems((params, output) -> CreatePoweredSmelting.registrate()
                            .getAll(Registries.ITEM)
                            .forEach(entry -> {
                                // Legacy migration-only containers stay registered but are not
                                // offered as a fresh gameplay item.
                                if (entry.get() == ModItems.COOLING_METAL_DROP.get()
                                        || entry.get() == ModItems.COOLING_METAL_LUMP.get())
                                    return;
                                output.accept(entry.get());
                            }))
                    .build());

    public static void register(IEventBus modEventBus) {
        TAB_REGISTER.register(modEventBus);
    }
}
