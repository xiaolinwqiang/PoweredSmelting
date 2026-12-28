package io.github.xiaolinwqiang.createpoweredsmelting.content.crucible;

import com.yision.fluidlogistics.content.fluids.multiFluidTank.SharedCapacityFluidHandler;
import com.yision.fluidlogistics.content.fluids.multiFluidTank.SmartMultiFluidTank;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

/** Loaded only with Fluid Logistics. Keep the crucible save format and drain-only capability. */
final class LogisticsMoltenTank extends MoltenMetalTank implements SharedCapacityFluidHandler {
    private final SmartMultiFluidTank storage;

    static MoltenMetalTank createTank(int capacity) {
        return new LogisticsMoltenTank(new SmartMultiFluidTank(capacity, SLOT_COUNT, ignored -> {}));
    }

    private LogisticsMoltenTank(SmartMultiFluidTank storage) {
        // 1.3.3 exposes its live slots. NBT and rendering must see the same array as the handler.
        super(storage.getCapacity(), storage.getFluids());
        this.storage = storage;
    }

    @Override
    public boolean canFillAll(List<FluidStack> fluids) {
        // External access ports must never promise to accept a package.
        return fluids.isEmpty();
    }

    @Override
    public boolean canAcceptAll(List<FluidStack> results) {
        return storage.canFillAll(results);
    }

    @Override
    public boolean insertAll(List<FluidStack> results) {
        if (!canAcceptAll(results))
            return false;
        for (FluidStack result : results)
            storage.fill(result, FluidAction.EXECUTE);
        changed.run();
        return true;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return notifyDrain(storage.drain(resource, action), action);
    }

    @Override
    public FluidStack drain(int limit, FluidAction action) {
        return notifyDrain(storage.drain(limit, action), action);
    }

    private FluidStack notifyDrain(FluidStack drained, FluidAction action) {
        if (action.execute() && !drained.isEmpty())
            changed.run();
        return drained;
    }
}
