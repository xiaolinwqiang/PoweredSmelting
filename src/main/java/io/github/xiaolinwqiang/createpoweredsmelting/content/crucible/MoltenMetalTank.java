package io.github.xiaolinwqiang.createpoweredsmelting.content.crucible;

import net.neoforged.fml.ModList;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Four isolated molten-metal slots sharing one total capacity. Results from a recipe are inserted
 * as one transaction: if any result does not fit, none of them are committed.
 *
 * <p>External {@link #fill} is always zero. The crucible only produces metal; pipes may drain it.
 * Slots are stable: a slot keeps its fluid until drained, and an empty slot is reused only after
 * all existing matching slots have been considered.
 */
public class MoltenMetalTank implements IFluidHandler {

    public static final int SLOT_COUNT = 4;

    private final int capacity;
    private final FluidStack[] fluids;
    protected Runnable changed = () -> {};

    public MoltenMetalTank(int capacity) {
        this(capacity, new FluidStack[SLOT_COUNT]);
    }

    static MoltenMetalTank create(int capacity) {
        if (ModList.get().isLoaded("fluidlogistics"))
            return LogisticsMoltenTank.createTank(capacity);
        return new MoltenMetalTank(capacity);
    }

    MoltenMetalTank(int capacity, FluidStack[] storage) {
        this.capacity = capacity;
        fluids = storage;
        for (int i = 0; i < SLOT_COUNT; i++)
            fluids[i] = FluidStack.EMPTY;
    }

    public void setChanged(Runnable changed) {
        this.changed = changed;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getTotalAmount() {
        int total = 0;
        for (FluidStack fluid : fluids)
            total += fluid.getAmount();
        return total;
    }

    /** Copies of non-empty slots, in stable slot order. */
    public List<FluidStack> getFluids() {
        List<FluidStack> result = new ArrayList<>();
        for (FluidStack fluid : fluids)
            if (!fluid.isEmpty())
                result.add(fluid.copy());
        return result;
    }

    /** The first non-empty slot, for the static renderer fallback and legacy callers. */
    public FluidStack getFirstFluid() {
        for (FluidStack fluid : fluids)
            if (!fluid.isEmpty())
                return fluid.copy();
        return FluidStack.EMPTY;
    }

    /** True only if every result can be inserted together without exceeding the shared capacity. */
    public boolean canAcceptAll(List<FluidStack> results) {
        return plan(results) != null;
    }

    public boolean insertAll(List<FluidStack> results) {
        FluidStack[] next = plan(results);
        if (next == null)
            return false;
        System.arraycopy(next, 0, fluids, 0, SLOT_COUNT);
        changed.run();
        return true;
    }

    // Copy only the slots that change. Never mutate stacks shared with the live array.
    private FluidStack[] plan(List<FluidStack> results) {
        FluidStack[] next = fluids.clone();
        int space = capacity - getTotalAmount();
        for (FluidStack stack : results) {
            if (stack.isEmpty() || stack.getAmount() > space)
                return null;
            int target = -1;
            for (int i = 0; i < SLOT_COUNT; i++) {
                if (FluidStack.isSameFluidSameComponents(next[i], stack)) {
                    target = i;
                    break;
                }
                if (target < 0 && next[i].isEmpty())
                    target = i;
            }
            if (target < 0)
                return null;
            space -= stack.getAmount();
            next[target] = stack.copyWithAmount(next[target].getAmount() + stack.getAmount());
        }
        return next;
    }

    public void clear() {
        for (int i = 0; i < SLOT_COUNT; i++)
            fluids[i] = FluidStack.EMPTY;
        changed.run();
    }

    /** Legacy single-tank data: the old behaviour wrote a list under a key ending in "Tanks". */
    public void readLegacy(HolderLookup.Provider registries, CompoundTag tag) {
        for (String key : tag.getAllKeys()) {
            if (!key.endsWith("Tanks") || !(tag.get(key) instanceof ListTag list))
                continue;
            int slot = 0;
            for (Tag entry : list) {
                if (slot >= SLOT_COUNT || !(entry instanceof CompoundTag compound))
                    continue;
                CompoundTag content = compound.contains("TankContent")
                        ? compound.getCompound("TankContent") : compound;
                FluidStack stack = FluidStack.parseOptional(registries, content);
                if (!stack.isEmpty())
                    fluids[slot++] = stack.copy();
            }
            return;
        }
    }

    public CompoundTag serializeNBT(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (FluidStack fluid : fluids)
            list.add(fluid.isEmpty() ? new CompoundTag() : fluid.save(registries));
        tag.put("Tanks", list);
        tag.putInt("Capacity", capacity);
        return tag;
    }

    public void deserializeNBT(HolderLookup.Provider registries, CompoundTag tag) {
        for (int i = 0; i < SLOT_COUNT; i++)
            fluids[i] = FluidStack.EMPTY;
        ListTag list = tag.getList("Tanks", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(SLOT_COUNT, list.size()); i++) {
            FluidStack stack = FluidStack.parseOptional(registries, list.getCompound(i));
            if (!stack.isEmpty())
                fluids[i] = stack.copy();
        }
    }

    @Override
    public int getTanks() {
        return SLOT_COUNT;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return tank >= 0 && tank < SLOT_COUNT ? fluids[tank].copy() : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        // The four slots share one capacity; calling code must not add these numbers together.
        return tank >= 0 && tank < SLOT_COUNT ? capacity : 0;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        // External handlers must never fill this tank; only the crucible's own recipes insert.
        return false;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return 0;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty())
            return FluidStack.EMPTY;
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!FluidStack.isSameFluidSameComponents(fluids[i], resource))
                continue;
            return drainSlot(i, resource.getAmount(), action);
        }
        return FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (maxDrain <= 0)
            return FluidStack.EMPTY;
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (fluids[i].isEmpty())
                continue;
            return drainSlot(i, maxDrain, action);
        }
        return FluidStack.EMPTY;
    }

    private FluidStack drainSlot(int slot, int limit, FluidAction action) {
        FluidStack stored = fluids[slot];
        int amount = Math.min(limit, stored.getAmount());
        FluidStack result = stored.copyWithAmount(amount);
        if (action.execute()) {
            fluids[slot] = stored.copyWithAmount(stored.getAmount() - amount);
            changed.run();
        }
        return result;
    }
}
