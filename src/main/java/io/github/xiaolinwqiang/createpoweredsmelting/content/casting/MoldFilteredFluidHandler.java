package io.github.xiaolinwqiang.createpoweredsmelting.content.casting;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Narrows the casting table's tank to metals the inserted mold can actually cast. The spout already
 * goes through {@link CastingTableBlockEntity#acceptFluid}, but a pipe pushing straight into the
 * capability would otherwise bypass that and stall the table with the wrong metal.
 */
public class MoldFilteredFluidHandler implements IFluidHandler {

    private final CastingTableBlockEntity table;

    public MoldFilteredFluidHandler(CastingTableBlockEntity table) {
        this.table = table;
    }

    private IFluidHandler inner() {
        return table.getTankHandler();
    }

    @Override
    public int getTanks() {
        return inner().getTanks();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return inner().getFluidInTank(tank);
    }

    @Override
    public int getTankCapacity(int tank) {
        return inner().getTankCapacity(tank);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return table.canAccept(stack) && inner().isFluidValid(tank, stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return table.canAccept(resource) ? inner().fill(resource, action) : 0;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return inner().drain(resource, action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return inner().drain(maxDrain, action);
    }
}
