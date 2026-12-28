package io.github.xiaolinwqiang.createpoweredsmelting.content.crucible;

import io.github.xiaolinwqiang.createpoweredsmelting.content.melting.MeltingRecipe;
import io.github.xiaolinwqiang.createpoweredsmelting.content.molten.CoolingMetalHandler;
import io.github.xiaolinwqiang.createpoweredsmelting.content.molten.MetalLumpItem;
import io.github.xiaolinwqiang.createpoweredsmelting.content.molten.MoltenMetal;
import io.github.xiaolinwqiang.createpoweredsmelting.content.molten.MoltenMetalFilterItem;
import io.github.xiaolinwqiang.createpoweredsmelting.content.util.HeatSources;
import io.github.xiaolinwqiang.createpoweredsmelting.infrastructure.config.CPConfigs;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModBlockEntities;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModDataComponents;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModFluids;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModRecipeTypes;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;

public class PoweredCrucibleBlockEntity extends KineticBlockEntity {

    /** Ticks to remelt a leaked drop or a cooled lump. Much quicker than a full ore recipe. */
    private static final int COOLING_MELT_TIME = 60;

    protected final MoltenMetalTank tank;

    private final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            sendData();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            // Whoever is filling the slot -- a player, a chute or an arm -- only something the
            // crucible can melt gets in. ItemStackHandler.insertItem does call isItemValid(), but
            // this override is the single place that applies the same rule to every insert path.
            return canMelt(stack) ? super.insertItem(slot, stack, simulate) : stack;
        }
    };

    private int progress;
    private ItemStack activeInput = ItemStack.EMPTY;
    private ResourceLocation activeRecipe;

    public PoweredCrucibleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        tank = MoltenMetalTank.create(CPConfigs.common().crucible.fluidCapacity.get());
        tank.setChanged(() -> {
            setChanged();
            sendData();
        });
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide)
            return;
        melt();
    }

    private void melt() {
        ItemStack input = inventory.getStackInSlot(0);
        if (input.isEmpty()) {
            resetProgress();
            activeInput = ItemStack.EMPTY;
            activeRecipe = null;
            return;
        }

        if (!ItemStack.isSameItemSameComponents(input, activeInput)) {
            progress = 0;
            activeInput = input.copy();
            activeRecipe = null;
        }

        MetalLumpItem lump = input.getItem() instanceof MetalLumpItem item ? item : null;
        if (lump != null) {
            meltCoolingMetal(input, lump.getMoltenMetal(input));
            return;
        }

        MoltenMetal carried = input.get(ModDataComponents.MOLTEN_METAL.get());
        if (carried != null) {
            meltCoolingMetal(input, carried);
            return;
        }

        RecipeHolder<MeltingRecipe> holder = findRecipe(input);
        if (holder == null) {
            resetProgress();
            activeRecipe = null;
            return;
        }
        MeltingRecipe recipe = holder.value();
        if (!holder.id().equals(activeRecipe)) {
            progress = 0;
            activeRecipe = holder.id();
        }

        if (Math.abs(getSpeed()) < CPConfigs.common().crucible.minimumSpeed.get() || isOverStressed()) {
            resetProgress();
            return;
        }

        if (!heatSatisfied(recipe)) {
            resetProgress();
            return;
        }

        if (!canOutput(recipe)) {
            resetProgress();
            return;
        }

        progress += getProcessingSpeed();
        if (progress >= Math.max(1, recipe.getProcessingDuration())) {
            if (applyRecipe(recipe)) {
                progress = 0;
                activeInput = ItemStack.EMPTY;
                activeRecipe = null;
            } else {
                resetProgress();
            }
        }
        setChanged();
        sendData();
    }

    /**
     * Recipe ticks per tick, the way Create's own kinetic machines measure it: the millstone runs
     * {@code Mth.clamp((int) Math.abs(getSpeed() / 16f), 1, 512)} off its timer, so 16 RPM is the
     * 1x reference and extra speed buys throughput. 16 is also this crucible's minimum speed, so a
     * crucible that turns at all turns at least at the reference.
     *
     * <p>The stress side needs nothing here: KineticNetwork multiplies the block's impact by
     * |speed| itself, so a faster shaft already draws proportionally more of the budget.
     */
    private int getProcessingSpeed() {
        return Mth.clamp((int) Math.abs(getSpeed() / 16f), 1, 512);
    }

    private void resetProgress() {
        if (progress == 0)
            return;
        progress = 0;
        setChanged();
        sendData();
    }

    private RecipeHolder<MeltingRecipe> findRecipe(ItemStack input) {
        if (level == null)
            return null;
        RecipeType<MeltingRecipe> type = ModRecipeTypes.MELTING.getType();
        return level.getRecipeManager()
                .getRecipeFor(type, new SingleItemInput(input), level)
                .orElse(null);
    }

    private boolean heatSatisfied(MeltingRecipe recipe) {
        return heatSatisfied(recipe.getRequiredHeat());
    }

    private boolean heatSatisfied(HeatCondition condition) {
        return condition.testBlazeBurner(HeatSources.below(level, worldPosition));
    }

    /**
     * A leaked drop or a cooled lump melts straight back into its stored metal. The lump already
     * only carries the discounted amount, so nothing extra is created here.
     */
    private void meltCoolingMetal(ItemStack input, MoltenMetal carried) {
        FluidStack result = carried.toFluidStack();
        if (result.isEmpty()
                || Math.abs(getSpeed()) < CPConfigs.common().crucible.minimumSpeed.get()
                || isOverStressed()
                || !heatSatisfied(HeatCondition.HEATED)
                || !tank.canAcceptAll(List.of(result))) {
            resetProgress();
            return;
        }

        progress += getProcessingSpeed();
        if (progress >= COOLING_MELT_TIME) {
            if (tank.insertAll(List.of(result))) {
                inventory.extractItem(0, 1, false);
                progress = 0;
                activeInput = ItemStack.EMPTY;
            } else {
                resetProgress();
            }
        }
        setChanged();
        sendData();
    }

    /**
     * Everything still inside when this block is broken: every stored material becomes a stable
     * fixed-metal lump carrying its exact amount, and whatever sat in the input slot falls out as
     * itself. No timed cooling drop is created any more.
     */
    public void dropContents() {
        if (level == null || level.isClientSide)
            return;
        for (FluidStack stored : tank.getFluids())
            CoolingMetalHandler.leak(level, worldPosition, stored);
        tank.clear();
        ItemStack input = inventory.extractItem(0, Integer.MAX_VALUE, false);
        if (!input.isEmpty())
            Block.popResource(level, worldPosition, input);
    }

    /** The renderer's view of the tank: the first stored material, and total fill (0..1). */
    public FluidStack getStoredFluid() {
        return tank.getFirstFluid();
    }

    public List<FluidStack> getStoredFluids() {
        return tank.getFluids();
    }

    public float getFillRatio() {
        int capacity = tank.getCapacity();
        return capacity <= 0 ? 0 : Mth.clamp(tank.getTotalAmount() / (float) capacity, 0F, 1F);
    }

    public int getTankCapacity() {
        return tank.getCapacity();
    }

    /**
     * Takes the whole held stack, up to whatever the slot can hold. An item the crucible has no use
     * for is declined rather than parked, so the machine cannot fill up with things it can never
     * melt.
     */
    public ItemInteractionResult insertInput(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() || !canMelt(held))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        ItemStack remainder = ItemHandlerHelper.insertItem(inventory, held, false);
        if (remainder.getCount() == held.getCount())
            // Full. FAIL, not PASS_TO_DEFAULT: that value hands the interaction on to
            // useWithoutItem, which is how a full crucible used to tip its whole stack onto the
            // player the moment the slot had no room left.
            return ItemInteractionResult.FAIL;

        if (!player.isCreative())
            player.setItemInHand(hand, remainder);
        return ItemInteractionResult.SUCCESS;
    }

    /** Hands the input slot back, merging into the player's stacks where it can. */
    public ItemInteractionResult extractInput(Player player) {
        if (inventory.getStackInSlot(0).isEmpty())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        player.getInventory()
                .placeItemBackInInventory(inventory.extractItem(0, Integer.MAX_VALUE, false));
        return ItemInteractionResult.SUCCESS;
    }

    /**
     * Fills the reusable filter sample from the first stored material, or from the material it
     * already carries. Shift-right-click clears it. The sample is a display/filter aid, not a
     * storage bypass: it can only take what the crucible already produced.
     */
    public ItemInteractionResult fillFilter(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level == null)
            return ItemInteractionResult.FAIL;
        if (level.isClientSide)
            return ItemInteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            held.remove(ModDataComponents.FLUID_SAMPLE.get());
            return ItemInteractionResult.SUCCESS;
        }
        List<FluidStack> fluids = tank.getFluids();
        if (fluids.isEmpty())
            return ItemInteractionResult.FAIL;

        FluidStack current = MoltenMetalFilterItem.getSample(held);
        FluidStack source = null;
        if (!current.isEmpty())
            for (FluidStack fluid : fluids)
                if (FluidStack.isSameFluidSameComponents(fluid, current)) {
                    source = fluid;
                    break;
                }
        if (source == null && !current.isEmpty())
            return ItemInteractionResult.FAIL;
        if (source == null)
            source = fluids.get(0);
        int space = MoltenMetalFilterItem.CAPACITY - current.getAmount();
        if (space <= 0)
            return ItemInteractionResult.FAIL;
        FluidStack drained = tank.drain(source.copyWithAmount(Math.min(space, source.getAmount())),
                IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty())
            return ItemInteractionResult.FAIL;
        MoltenMetalFilterItem.setSample(held, current.isEmpty()
                ? drained : current.copyWithAmount(current.getAmount() + drained.getAmount()));
        return ItemInteractionResult.SUCCESS;
    }

    /**
     * Whether the crucible has any use for this item: something it can melt, or a leaked drop it
     * can remelt. This is the whole rule for mixed-material items -- a compound item either has a
     * recipe saying what it yields, or it is refused. Nothing is separated at runtime.
     */
    private boolean canMelt(ItemStack stack) {
        return stack.getItem() instanceof MetalLumpItem
                || stack.get(ModDataComponents.MOLTEN_METAL.get()) != null
                || findRecipe(stack) != null;
    }

    private boolean canOutput(MeltingRecipe recipe) {
        List<FluidStack> results = scaledResults(recipe, inventory.getStackInSlot(0));
        return !results.isEmpty() && tank.canAcceptAll(results);
    }

    private boolean applyRecipe(MeltingRecipe recipe) {
        List<FluidStack> results = scaledResults(recipe, inventory.getStackInSlot(0));
        if (results.isEmpty() || !tank.insertAll(results))
            return false;
        inventory.extractItem(0, 1, false);
        return true;
    }

    /**
     * Tool and armor recipes store the full-durability budget. Only the already-audited, positive
     * metal shares are scaled here; an item with no remaining durability is refused rather than
     * turned into the 1 mB floor.
     */
    private List<FluidStack> scaledResults(MeltingRecipe recipe, ItemStack input) {
        List<FluidStack> results = recipe.getFluidResults();
        if (!input.isDamageableItem() || input.getMaxDamage() <= 0)
            return results;
        int remaining = input.getMaxDamage() - Math.min(input.getDamageValue(), input.getMaxDamage());
        if (remaining <= 0)
            return List.of();
        List<FluidStack> scaled = new java.util.ArrayList<>();
        for (FluidStack result : results) {
            long amount = (long) result.getAmount() * remaining / input.getMaxDamage();
            if (result.getAmount() > 0)
                scaled.add(result.copyWithAmount((int) Math.max(1, amount)));
        }
        return scaled;
    }

    /**
     * Empty bucket: take one full 1000 mB share of the first stored material. A filled bucket is
     * not accepted back, because the crucible is a producer rather than a general fluid input.
     */
    public ItemInteractionResult fillBucket(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level == null || !held.is(net.minecraft.world.item.Items.BUCKET))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide)
            return ItemInteractionResult.SUCCESS;
        for (FluidStack stored : tank.getFluids()) {
            if (stored.getAmount() < 1000 || !stored.isComponentsPatchEmpty())
                continue;
            FluidStack portion = stored.copyWithAmount(1000);
            ItemStack filled = ModFluids.filledBucket(portion);
            if (filled.isEmpty())
                continue;
            tank.drain(portion, IFluidHandler.FluidAction.EXECUTE);
            player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(held, player, filled));
            return ItemInteractionResult.SUCCESS;
        }
        return ItemInteractionResult.FAIL;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        tooltip.add(Component.translatable("createpoweredsmelting.goggles.molten_tank")
                .withStyle(ChatFormatting.GOLD));
        List<FluidStack> fluids = tank.getFluids();
        if (fluids.isEmpty()) {
            tooltip.add(Component.translatable("createpoweredsmelting.goggles.molten_tank.empty")
                    .withStyle(ChatFormatting.GRAY));
            return true;
        }
        for (FluidStack fluid : fluids)
            tooltip.add(Component.translatable("createpoweredsmelting.goggles.molten_tank.entry",
                            fluid.getHoverName(), fluid.getAmount(), tank.getCapacity())
                    .withStyle(ChatFormatting.GRAY));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.put("MoltenTank", tank.serializeNBT(registries));
        tag.putInt("Progress", progress);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        if (tag.contains("MoltenTank"))
            tank.deserializeNBT(registries, tag.getCompound("MoltenTank"));
        else
            tank.readLegacy(registries, tag);
        // Progress is deliberately not resumed across a reload: an old recipe must not finish
        // against a changed input or a datapack-reloaded result set.
        progress = 0;
        activeInput = ItemStack.EMPTY;
        activeRecipe = null;
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // The shaft face is power only, so it hands out no metal; a null side is a side-agnostic
        // query and still goes through the same handler. fill() is always zero, so exposing the
        // handler cannot let a pipe push metal back in.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.POWERED_CRUCIBLE.get(),
                (be, side) -> side == be.getBlockState().getValue(PoweredCrucibleBlock.HORIZONTAL_FACING).getOpposite()
                        ? null
                        : be.tank);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.POWERED_CRUCIBLE.get(),
                (be, side) -> be.inventory);
    }

    private record SingleItemInput(ItemStack stack) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? stack : ItemStack.EMPTY;
        }

        @Override
        public int size() {
            return 1;
        }
    }
}
