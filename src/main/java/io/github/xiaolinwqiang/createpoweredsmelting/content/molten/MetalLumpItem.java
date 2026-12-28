package io.github.xiaolinwqiang.createpoweredsmelting.content.molten;

import io.github.xiaolinwqiang.createpoweredsmelting.register.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

/**
 * A stable lump with a fixed metal identity. Five registered items make the metal legible in the
 * inventory even before the tooltip is read; the amount is still carried per stack because machine
 * residue and a condensed source are both legitimate inputs.
 */
public class MetalLumpItem extends Item {

    private final java.util.function.Supplier<Fluid> fluid;

    public MetalLumpItem(Properties properties, java.util.function.Supplier<Fluid> fluid) {
        super(properties);
        this.fluid = fluid;
    }

    public Fluid getFluid() {
        return fluid.get();
    }

    public int getAmount(ItemStack stack) {
        MoltenMetal carried = stack.get(ModDataComponents.MOLTEN_METAL.get());
        return carried == null ? 1000 : Math.max(0, carried.amount());
    }

    /** A lump without a component (creative tab, /give) is still a full 1000 mB lump. */
    public MoltenMetal getMoltenMetal(ItemStack stack) {
        MoltenMetal carried = stack.get(ModDataComponents.MOLTEN_METAL.get());
        return carried != null ? carried : MoltenMetal.of(new FluidStack(getFluid(), 1000), 0);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        FluidStack metal = new FluidStack(getFluid(), getAmount(stack));
        tooltip.add(Component.translatable("item.createpoweredsmelting.cooling_metal.amount",
                        metal.getAmount())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.createpoweredsmelting.cooling_metal_lump.remelt")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
