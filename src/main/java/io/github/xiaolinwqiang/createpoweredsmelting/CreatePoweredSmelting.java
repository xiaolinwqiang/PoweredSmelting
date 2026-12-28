package io.github.xiaolinwqiang.createpoweredsmelting;

import io.github.xiaolinwqiang.createpoweredsmelting.content.casting.CastingSpoutingBehaviour;
import io.github.xiaolinwqiang.createpoweredsmelting.content.casting.CastingTableBlockEntity;
import io.github.xiaolinwqiang.createpoweredsmelting.content.crucible.PoweredCrucibleBlockEntity;
import io.github.xiaolinwqiang.createpoweredsmelting.content.molten.MoltenMetalFilterItem;
import io.github.xiaolinwqiang.createpoweredsmelting.infrastructure.config.CPConfigs;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModBlockEntities;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModBlocks;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModCreativeTabs;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModDataComponents;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModFluids;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModItems;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModRecipeTypes;
import com.simibubi.create.api.behaviour.spouting.BlockSpoutingBehaviour;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(CreatePoweredSmelting.MODID)
public class CreatePoweredSmelting {

    public static final String MODID = "createpoweredsmelting";
    public static final String DISPLAY_NAME = "Create: Powered Smelting";
    public static final Logger LOGGER = LogManager.getLogger(DISPLAY_NAME);

    public static final CreateRegistrate REGISTRATE =
            CreateRegistrate.create(MODID)
                    .defaultCreativeTab((ResourceKey<CreativeModeTab>) null);

    static {
        REGISTRATE.setTooltipModifierFactory(item ->
                new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                        .andThen(TooltipModifier.mapNull(KineticStats.create(item))));
    }

    public CreatePoweredSmelting(IEventBus modEventBus, ModContainer modContainer) {
        REGISTRATE.registerEventListeners(modEventBus);

        // Blocks before configs. ModStress collects each block's stress impact into its defaults
        // while the block builders run, and CPConfigs snapshots those defaults when it builds the
        // spec. The other way round the defaults are still empty, every id is missing from the
        // impact table, BlockStressValues.getImpact() answers 0 and the machine silently runs for
        // free -- no error anywhere, just a crucible that never appears in the stress budget.
        ModBlocks.register();

        CPConfigs.register(modContainer);

        ModCreativeTabs.register(modEventBus);
        ModRecipeTypes.register(modEventBus);
        ModDataComponents.register(modEventBus);
        ModFluids.register();
        ModItems.register();
        ModBlockEntities.register();

        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::commonSetup);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        PoweredCrucibleBlockEntity.registerCapabilities(event);
        CastingTableBlockEntity.registerCapabilities(event);
        event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, context) -> new MoltenMetalFilterItem.Handler(stack),
                ModItems.MOLTEN_METAL_FILTER);
        // Standard bucket capability, explicit so it does not depend on the exact BucketItem
        // subclass check in NeoForge's vanilla fallback.
        ModFluids.all().values().forEach(entry -> entry.getBucket().ifPresent(bucket ->
                event.registerItem(Capabilities.FluidHandler.ITEM,
                        (stack, context) -> new net.neoforged.neoforge.fluids.capability.wrappers.FluidBucketWrapper(stack),
                        bucket)));
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> BlockSpoutingBehaviour.BY_BLOCK.register(
                ModBlocks.CASTING_TABLE.get(), CastingSpoutingBehaviour.INSTANCE));
    }

    public static CreateRegistrate registrate() {
        return REGISTRATE;
    }

    public static ResourceLocation asResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
