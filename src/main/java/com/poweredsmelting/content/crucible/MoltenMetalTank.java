package com.poweredsmelting.content.crucible;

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
    private final FluidStack[] fluids = new FluidStack[SLOT_COUNT];
    private Runnable changed = () -> {};

    public MoltenMetalTank(int capacity) {
        this.capacity = capacity;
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
        FluidStack[] copy = copyState();
        for (FluidStack result : results)
            if (!insertInto(copy, result))
                return false;
        return true;
    }

    /**
     * Commits all results together. Returns false and leaves the tank untouched if any result
     * cannot be inserted.
     */
    public boolean insertAll(List<FluidStack> results) {
        FluidStack[] copy = copyState();
        for (FluidStack result : results)
            if (!insertInto(copy, result))
                return false;
        System.arraycopy(copy, 0, fluids, 0, SLOT_COUNT);
        changed.run();
        return true;
    }

    private FluidStack[] copyState() {
        FluidStack[] copy = new FluidStack[SLOT_COUNT];
        for (int i = 0; i < SLOT_COUNT; i++)
            copy[i] = fluids[i].copy();
        return copy;
    }

    private boolean insertInto(FluidStack[] state, FluidStack stack) {
        if (stack.isEmpty())
            return true;
        int remaining = stack.getAmount();

        // Merge into matching material first, so repeated results do not consume extra slots.
        for (int i = 0; i < SLOT_COUNT && remaining > 0; i++) {
            if (!FluidStack.isSameFluidSameComponents(state[i], stack))
                continue;
            int space = capacity - total(state);
            int moved = Math.min(remaining, Math.max(0, space));
            if (moved < remaining)
                return false;
            state[i] = state[i].copyWithAmount(state[i].getAmount() + moved);
            remaining -= moved;
        }
        for (int i = 0; i < SLOT_COUNT && remaining > 0; i++) {
            if (!state[i].isEmpty())
                continue;
            int space = capacity - total(state);
            int moved = Math.min(remaining, Math.max(0, space));
            if (moved < remaining)
                return false;
            state[i] = stack.copyWithAmount(moved);
            remaining -= moved;
        }
        return remaining == 0;
    }

    private int total(FluidStack[] state) {
        int total = 0;
        for (FluidStack fluid : state)
            total += fluid.getAmount();
        return total;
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
            int amount = Math.min(resource.getAmount(), fluids[i].getAmount());
            if (amount <= 0)
                return FluidStack.EMPTY;
            FluidStack drained = fluids[i].copyWithAmount(amount);
            if (action.execute()) {
                fluids[i] = fluids[i].getAmount() == amount
                        ? FluidStack.EMPTY
                        : fluids[i].copyWithAmount(fluids[i].getAmount() - amount);
                changed.run();
            }
            return drained;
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
            int amount = Math.min(maxDrain, fluids[i].getAmount());
            FluidStack drained = fluids[i].copyWithAmount(amount);
            if (action.execute()) {
                fluids[i] = fluids[i].getAmount() == amount
                        ? FluidStack.EMPTY
                        : fluids[i].copyWithAmount(fluids[i].getAmount() - amount);
                changed.run();
            }
            return drained;
        }
        return FluidStack.EMPTY;
    }
}
