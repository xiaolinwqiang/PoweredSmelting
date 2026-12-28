package io.github.xiaolinwqiang.createpoweredsmelting.content.casting;

import io.github.xiaolinwqiang.createpoweredsmelting.content.molten.CoolingMetalHandler;
import io.github.xiaolinwqiang.createpoweredsmelting.content.util.HeatSources;
import io.github.xiaolinwqiang.createpoweredsmelting.infrastructure.config.CPConfigs;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModBlockEntities;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModFluids;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModRecipeTypes;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModTags;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;
import java.util.Optional;

/**
 * Holds a reusable mold and receives molten metal. It no longer forms a cast by itself: the
 * Create mechanical press above it must complete a real press cycle. The press adapter calls
 * {@link #requestPressCycle()} and {@link #commitPress()}; a pipe, bucket or spout only fills it.
 */
public class CastingTableBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

    public static final int MOLD_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    public static final float CONTACT_HEIGHT = 12 / 16f;
    public static final float PRESS_TRAVEL = 2 - CONTACT_HEIGHT;

    protected SmartFluidTankBehaviour tank;

    private boolean pressCycleActive;
    private boolean pressCommitted;

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == MOLD_SLOT && stack.is(ModTags.Items.CASTING_MOLDS);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == MOLD_SLOT ? 1 : super.getSlotLimit(slot);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            sendData();
        }
    };

    public CastingTableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        tank = SmartFluidTankBehaviour.single(this, CPConfigs.common().castingTable.fluidCapacity.get());
        tank.allowInsertion();
        behaviours.add(tank);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide)
            return;
        // Intentionally no autonomous progress: the press owns the cycle. If the press above was
        // removed, replaced, or has already stopped, release the table so a new press can start.
        if (pressCycleActive) {
            BlockEntity above = level.getBlockEntity(worldPosition.above(2));
            if (!(above instanceof com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity press)
                    || !press.pressingBehaviour.running)
                finishPressCycle();
        }
    }

    /** Called by the press adapter before it starts a real press cycle. */
    public boolean requestPressCycle() {
        if (level == null || level.isClientSide || pressCycleActive)
            return false;
        if (!canCastNow())
            return false;
        pressCycleActive = true;
        pressCommitted = false;
        setChanged();
        sendData();
        return true;
    }

    /** Called once on the press's real hit. The whole transaction is revalidated first. */
    public void commitPress() {
        if (level == null || level.isClientSide || !pressCycleActive || pressCommitted)
            return;
        pressCommitted = true;
        ItemStack mold = inventory.getStackInSlot(MOLD_SLOT);
        FluidStack stored = tank.getPrimaryHandler().getFluid();
        CastingRecipe recipe = findRecipe(mold, stored);
        if (recipe == null || !recipe.getRequiredHeat().testBlazeBurner(HeatSources.below(level, worldPosition))
                || !canOutput(recipe)) {
            setChanged();
            sendData();
            return;
        }
        applyRecipe(recipe);
        // Create plays the impact sound. Emit only for a successfully committed cast.
        if (level instanceof ServerLevel server) {
            double x = worldPosition.getX() + 0.5;
            double y = worldPosition.getY() + CONTACT_HEIGHT;
            double z = worldPosition.getZ() + 0.5;
            server.sendParticles(ParticleTypes.LAVA, x, y, z, 3, 0.22, 0, 0.22, 0);
            server.sendParticles(ParticleTypes.POOF, x, y, z, 5, 0.25, 0.02, 0.25, 0.025);
        }
        setChanged();
        sendData();
    }

    /** Called when the press finishes or loses its cycle, so the table can accept another one. */
    public void finishPressCycle() {
        if (!pressCycleActive && !pressCommitted)
            return;
        pressCycleActive = false;
        pressCommitted = false;
        setChanged();
        sendData();
    }

    private boolean canCastNow() {
        if (level == null)
            return false;
        ItemStack mold = inventory.getStackInSlot(MOLD_SLOT);
        FluidStack stored = tank.getPrimaryHandler().getFluid();
        if (mold.isEmpty() || stored.isEmpty())
            return false;
        CastingRecipe recipe = findRecipe(mold, stored);
        return recipe != null
                && recipe.getRequiredHeat().testBlazeBurner(HeatSources.below(level, worldPosition))
                && canOutput(recipe);
    }

    private CastingRecipe findRecipe(ItemStack mold, FluidStack fluid) {
        return findRecipe(mold, fluid, true);
    }

    /** The one recipe lookup for this table. */
    private CastingRecipe findRecipe(ItemStack mold, FluidStack fluid, boolean requireAmount) {
        if (level == null || mold.isEmpty())
            return null;
        RecipeType<CastingRecipe> type = ModRecipeTypes.CASTING.getType();
        SingleItemInput input = new SingleItemInput(mold);
        for (RecipeHolder<CastingRecipe> holder : level.getRecipeManager().getAllRecipesFor(type)) {
            CastingRecipe recipe = holder.value();
            if (!recipe.matches(input, level) || recipe.getFluidIngredients().isEmpty())
                continue;
            SizedFluidIngredient ingredient = recipe.getFluidIngredients().get(0);
            if (requireAmount ? ingredient.test(fluid) : ingredient.ingredient().test(fluid))
                return recipe;
        }
        return null;
    }

    private boolean canOutput(CastingRecipe recipe) {
        if (recipe.getRollableResults().isEmpty())
            return false;
        ItemStack simulated = inventory.getStackInSlot(OUTPUT_SLOT).copy();
        for (var output : recipe.getRollableResults()) {
            ItemStack result = output.getStack();
            if (result.isEmpty())
                return false;
            if (simulated.isEmpty()) {
                simulated = result.copy();
            } else {
                if (!ItemStack.isSameItemSameComponents(simulated, result)
                        || simulated.getCount() + result.getCount() > simulated.getMaxStackSize())
                    return false;
                simulated.grow(result.getCount());
            }
        }
        return true;
    }

    private void applyRecipe(CastingRecipe recipe) {
        for (var output : recipe.getRollableResults()) {
            ItemStack result = output.getStack().copy();
            ItemStack current = inventory.getStackInSlot(OUTPUT_SLOT);
            if (current.isEmpty())
                inventory.setStackInSlot(OUTPUT_SLOT, result);
            else
                current.grow(result.getCount());
        }
        int amount = recipe.getFluidIngredients().get(0).amount();
        tank.getPrimaryHandler().drain(amount, IFluidHandler.FluidAction.EXECUTE);
    }

    /** Called by {@link CastingSpoutingBehaviour} when Create's spout pours onto this block. */
    public int acceptFluid(FluidStack fluid, boolean simulate) {
        if (fluid.isEmpty() || !canAccept(fluid))
            return 0;
        return tank.getPrimaryHandler().fill(fluid,
                simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
    }

    /** Only take metal the currently inserted mold can actually cast, so the tank never jams. */
    public boolean canAccept(FluidStack fluid) {
        if (fluid.isEmpty() || !fluid.isComponentsPatchEmpty())
            return false;
        return findRecipe(inventory.getStackInSlot(MOLD_SLOT), fluid, false) != null;
    }

    /**
     * Empty bucket fills from the table; a filled bucket pours one standard 1000 mB share in.
     * Both directions check the mold/recipe first, and a partial transfer is never committed.
     */
    public ItemInteractionResult interactBucket(Player player, InteractionHand hand) {
        if (level == null)
            return ItemInteractionResult.FAIL;
        if (level.isClientSide)
            return ItemInteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        Optional<FluidStack> contained = FluidUtil.getFluidContained(held);
        if (contained.isPresent()) {
            FluidStack fluid = contained.get();
            if (fluid.getAmount() < 1000)
                return ItemInteractionResult.FAIL;
            FluidStack share = fluid.copyWithAmount(1000);
            if (acceptFluid(share, true) != 1000)
                return ItemInteractionResult.FAIL;
            acceptFluid(share, false);
            player.setItemInHand(hand, new ItemStack(Items.BUCKET));
            return ItemInteractionResult.SUCCESS;
        }
        if (!held.is(Items.BUCKET))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        FluidStack stored = tank.getPrimaryHandler().getFluid();
        if (stored.getAmount() < 1000 || !stored.isComponentsPatchEmpty())
            return ItemInteractionResult.FAIL;
        FluidStack portion = stored.copyWithAmount(1000);
        ItemStack filled = ModFluids.filledBucket(portion);
        if (filled.isEmpty())
            return ItemInteractionResult.FAIL;
        tank.getPrimaryHandler().drain(portion, IFluidHandler.FluidAction.EXECUTE);
        player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(held, player, filled));
        return ItemInteractionResult.SUCCESS;
    }

    public ItemStack getMold() {
        return inventory.getStackInSlot(MOLD_SLOT).copy();
    }

    public ItemStack getOutput() {
        return inventory.getStackInSlot(OUTPUT_SLOT).copy();
    }

    public FluidStack getStoredFluid() {
        return tank.getPrimaryHandler().getFluid().copy();
    }

    public float getFillRatio() {
        return tank.getPrimaryHandler().getFluidAmount() / (float) tank.getPrimaryHandler().getCapacity();
    }

    public boolean isPressCycleActive() {
        return pressCycleActive;
    }

    IFluidHandler getTankHandler() {
        return tank.getPrimaryHandler();
    }

    public ItemInteractionResult insertMold(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() || !held.is(ModTags.Items.CASTING_MOLDS))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!inventory.getStackInSlot(MOLD_SLOT).isEmpty())
            return ItemInteractionResult.FAIL;
        if (level == null)
            return ItemInteractionResult.FAIL;
        if (level.isClientSide)
            return ItemInteractionResult.SUCCESS;
        ItemStack remainder = inventory.insertItem(MOLD_SLOT, held.copyWithCount(1), false);
        if (!remainder.isEmpty())
            return ItemInteractionResult.FAIL;
        if (!player.isCreative())
            held.shrink(1);
        return ItemInteractionResult.SUCCESS;
    }

    public ItemInteractionResult extractOutput(Player player) {
        if (inventory.getStackInSlot(OUTPUT_SLOT).isEmpty())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level == null)
            return ItemInteractionResult.FAIL;
        if (level.isClientSide)
            return ItemInteractionResult.SUCCESS;
        player.getInventory()
                .placeItemBackInInventory(inventory.extractItem(OUTPUT_SLOT, Integer.MAX_VALUE, false));
        return ItemInteractionResult.SUCCESS;
    }

    public ItemInteractionResult extractMold(Player player) {
        if (inventory.getStackInSlot(MOLD_SLOT).isEmpty())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level == null)
            return ItemInteractionResult.FAIL;
        if (level.isClientSide)
            return ItemInteractionResult.SUCCESS;
        player.getInventory().placeItemBackInInventory(inventory.extractItem(MOLD_SLOT, 1, false));
        return ItemInteractionResult.SUCCESS;
    }

    /** Everything still inside when this block is broken becomes stable, legible residue. */
    public void dropContents() {
        if (level == null || level.isClientSide)
            return;
        FluidStack stored = tank.getPrimaryHandler().getFluid();
        if (!stored.isEmpty()) {
            CoolingMetalHandler.leak(level, worldPosition, stored.copy());
            tank.getPrimaryHandler().drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        }
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.extractItem(slot, Integer.MAX_VALUE, false);
            if (!stack.isEmpty())
                net.minecraft.world.level.block.Block.popResource(level, worldPosition, stack);
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        boolean shown = containedFluidTooltip(tooltip, isPlayerSneaking, tank.getPrimaryHandler());
        if (pressCycleActive)
            tooltip.add(Component.translatable("createpoweredsmelting.goggles.casting_table.pressing")
                    .withStyle(net.minecraft.ChatFormatting.GOLD));
        else if (level != null && !(level.getBlockState(worldPosition.above(2)).getBlock() instanceof MechanicalPressBlock))
            tooltip.add(Component.translatable("createpoweredsmelting.goggles.casting_table.no_press")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        else if (tank.getPrimaryHandler().getFluid().isEmpty())
            tooltip.add(Component.translatable("createpoweredsmelting.goggles.casting_table.no_fluid")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        return shown;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Inventory", inventory.serializeNBT(registries));
        if (clientPacket)
            tag.putBoolean("PressCycleActive", pressCycleActive);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        // Sync the animation to goggles, but never resume an old hit from disk.
        pressCycleActive = clientPacket && tag.getBoolean("PressCycleActive");
        pressCommitted = false;
    }

    private final IFluidHandler fluidHandler = new MoldFilteredFluidHandler(this);

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.CASTING_TABLE.get(),
                (be, side) -> be.fluidHandler);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.CASTING_TABLE.get(),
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
