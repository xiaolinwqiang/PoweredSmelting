package io.github.xiaolinwqiang.createpoweredsmelting.register;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import io.github.xiaolinwqiang.createpoweredsmelting.content.molten.CoolingMetalItem;
import io.github.xiaolinwqiang.createpoweredsmelting.content.molten.MetalLumpItem;
import io.github.xiaolinwqiang.createpoweredsmelting.content.molten.MoltenMetal;
import io.github.xiaolinwqiang.createpoweredsmelting.content.molten.MoltenMetalFilterItem;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.ItemEntry;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.LinkedHashMap;
import java.util.Map;

public class ModItems {

    private static final CreateRegistrate REGISTRATE = CreatePoweredSmelting.registrate();
    private static final Map<String, ItemEntry<MetalLumpItem>> LUMPS = new LinkedHashMap<>();

    /** Legacy drop: retained for old saves, no longer produced and hidden from the creative tab. */
    public static final ItemEntry<CoolingMetalItem> COOLING_METAL_DROP =
            REGISTRATE.item("cooling_metal_drop", p -> new CoolingMetalItem(p.stacksTo(1), true))
                    .lang("Cooling Metal Drop (Legacy)")
                    .register();

    /** Legacy component lump: old stacks are migrated to a fixed-metal lump when they are seen. */
    public static final ItemEntry<CoolingMetalItem> COOLING_METAL_LUMP =
            REGISTRATE.item("cooling_metal_lump", p -> new CoolingMetalItem(p.stacksTo(1), false))
                    .lang("Cooling Metal Lump (Legacy)")
                    .register();

    public static final ItemEntry<MetalLumpItem> COOLING_COPPER_LUMP =
            lump("copper", "Cooling Copper Lump", ModFluids.MOLTEN_COPPER::getSource);
    public static final ItemEntry<MetalLumpItem> COOLING_IRON_LUMP =
            lump("iron", "Cooling Iron Lump", ModFluids.MOLTEN_IRON::getSource);
    public static final ItemEntry<MetalLumpItem> COOLING_GOLD_LUMP =
            lump("gold", "Cooling Gold Lump", ModFluids.MOLTEN_GOLD::getSource);
    public static final ItemEntry<MetalLumpItem> COOLING_ZINC_LUMP =
            lump("zinc", "Cooling Zinc Lump", ModFluids.MOLTEN_ZINC::getSource);
    public static final ItemEntry<MetalLumpItem> COOLING_BRASS_LUMP =
            lump("brass", "Cooling Brass Lump", ModFluids.MOLTEN_BRASS::getSource);

    public static final ItemEntry<Item> INGOT_MOLD = mold("ingot_mold", "Ingot Mold");
    public static final ItemEntry<Item> NUGGET_MOLD = mold("nugget_mold", "Nugget Mold");
    public static final ItemEntry<Item> PLATE_MOLD = mold("plate_mold", "Plate Mold");

    public static final ItemEntry<MoltenMetalFilterItem> MOLTEN_METAL_FILTER =
            REGISTRATE.item("molten_metal_filter", MoltenMetalFilterItem::new)
                    .lang("Molten Metal Filter")
                    .register();

    private static ItemEntry<MetalLumpItem> lump(String metal, String name, java.util.function.Supplier<Fluid> fluid) {
        ItemEntry<MetalLumpItem> entry = REGISTRATE.item("cooling_" + metal + "_lump",
                        p -> new MetalLumpItem(p.stacksTo(64), fluid))
                .lang(name)
                .register();
        LUMPS.put(metal, entry);
        return entry;
    }

    private static ItemEntry<Item> mold(String id, String name) {
        return REGISTRATE.item(id, Item::new)
                .lang(name)
                .tag(ModTags.Items.CASTING_MOLDS)
                .register();
    }

    public static ItemEntry<MetalLumpItem> lumpFor(Fluid fluid) {
        for (ItemEntry<MetalLumpItem> entry : LUMPS.values())
            if (entry.get().getFluid() == fluid)
                return entry;
        return null;
    }

    public static ItemStack lumpStack(Fluid fluid, int amount) {
        ItemEntry<MetalLumpItem> entry = lumpFor(fluid);
        if (entry == null || amount <= 0)
            return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(entry.get());
        stack.set(ModDataComponents.MOLTEN_METAL.get(), MoltenMetal.of(new FluidStack(fluid, amount), 0));
        return stack;
    }

    public static void register() {
    }
}
