package io.github.xiaolinwqiang.createpoweredsmelting.content.molten;

import io.github.xiaolinwqiang.createpoweredsmelting.register.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A leaked drop or a set lump. Both carry {@link MoltenMetal}, so the item has to name its own
 * metal: two drops of different metals are otherwise indistinguishable in the inventory, and the
 * only thing that matters about them is which metal they hold and how much.
 */
public class CoolingMetalItem extends Item {

    private static final String NAMESPACE = "item.createpoweredsmelting.";

    /** True for the drop (still liquid), false once it has set into a lump. */
    private final boolean molten;

    public CoolingMetalItem(Properties properties, boolean molten) {
        super(properties);
        this.molten = molten;
    }

    @Override
    public Component getName(ItemStack stack) {
        Component metal = metalName(stack);
        return metal == null ? super.getName(stack)
                : Component.translatable(getDescriptionId() + ".named", metal);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        MoltenMetal carried = stack.get(ModDataComponents.MOLTEN_METAL.get());
        if (carried == null)
            return;
        tooltip.add(Component.translatable(NAMESPACE + "cooling_metal.amount.legacy", carried.amount())
                .withStyle(ChatFormatting.GRAY));
        if (molten) {
            tooltip.add(Component.translatable(NAMESPACE + "cooling_metal_drop.sets_in",
                            Mth.ceil(carried.coolingTicks() / 20F))
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable(NAMESPACE + "cooling_metal_lump.recovery",
                            Math.round(CoolingMetalHandler.LUMP_RECOVERY * 100F))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private Component metalName(ItemStack stack) {
        MoltenMetal carried = stack.get(ModDataComponents.MOLTEN_METAL.get());
        if (carried == null)
            return null;
        // Same accessor Create's goggles use, so the name always matches the fluid in the tank.
        return carried.toFluidStack().getHoverName();
    }
}
