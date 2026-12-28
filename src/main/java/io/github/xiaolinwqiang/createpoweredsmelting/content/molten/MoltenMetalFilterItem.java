package io.github.xiaolinwqiang.createpoweredsmelting.content.molten;

import io.github.xiaolinwqiang.createpoweredsmelting.register.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

import java.util.List;

/**
 * A reusable sample tool for Create smart-pipe filters. It carries one fluid in a data component
 * and exposes a standard item fluid handler, so {@code FilterItemStack} can resolve it without
 * needing a bucket for Create's virtual molten fluids.
 */
public class MoltenMetalFilterItem extends Item {

    public static final int CAPACITY = 90;

    public MoltenMetalFilterItem(Properties properties) {
        super(properties);
    }

    public static FluidStack getSample(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.FLUID_SAMPLE.get(), FluidStack.EMPTY);
    }

    public static void setSample(ItemStack stack, FluidStack fluid) {
        if (fluid.isEmpty())
            stack.remove(ModDataComponents.FLUID_SAMPLE.get());
        else
            stack.set(ModDataComponents.FLUID_SAMPLE.get(),
                    fluid.copyWithAmount(Math.min(CAPACITY, fluid.getAmount())));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        FluidStack sample = getSample(stack);
        if (sample.isEmpty())
            tooltip.add(Component.translatable("item.createpoweredsmelting.molten_metal_filter.empty")
                    .withStyle(ChatFormatting.GRAY));
        else
            tooltip.add(Component.translatable("item.createpoweredsmelting.molten_metal_filter.sample",
                            sample.getHoverName(), sample.getAmount())
                    .withStyle(ChatFormatting.GRAY));
    }

    /** Item capability used by Create's filter resolution. */
    public static class Handler implements IFluidHandlerItem {

        private final ItemStack container;

        public Handler(ItemStack container) {
            this.container = container;
        }

        @Override
        public ItemStack getContainer() {
            return container;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank == 0 ? getSample(container) : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            // Legacy samples may hold more than one new ingot. Never refill that excess.
            return tank == 0 ? Math.max(CAPACITY, getSample(container).getAmount()) : 0;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 0 && !stack.isEmpty();
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty())
                return 0;
            FluidStack current = getSample(container);
            if (!current.isEmpty() && !FluidStack.isSameFluidSameComponents(current, resource))
                return 0;
            int amount = Math.min(resource.getAmount(), CAPACITY - current.getAmount());
            if (amount <= 0)
                return 0;
            if (action.execute())
                setSample(container, current.isEmpty()
                        ? resource.copyWithAmount(amount)
                        : current.copyWithAmount(current.getAmount() + amount));
            return amount;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack current = getSample(container);
            if (current.isEmpty() || !FluidStack.isSameFluidSameComponents(current, resource))
                return FluidStack.EMPTY;
            return drain(resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack current = getSample(container);
            if (current.isEmpty() || maxDrain <= 0)
                return FluidStack.EMPTY;
            int amount = Math.min(maxDrain, current.getAmount());
            if (action.execute()) {
                // Clamping the remainder via setSample would discard fluid on a partial drain.
                if (current.getAmount() == amount)
                    container.remove(ModDataComponents.FLUID_SAMPLE.get());
                else
                    container.set(ModDataComponents.FLUID_SAMPLE.get(),
                            current.copyWithAmount(current.getAmount() - amount));
            }
            return current.copyWithAmount(amount);
        }
    }
}
