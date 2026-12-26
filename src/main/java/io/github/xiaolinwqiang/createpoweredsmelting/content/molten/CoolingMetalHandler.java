package io.github.xiaolinwqiang.createpoweredsmelting.content.molten;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModDataComponents;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Stable, legible residue. New leaks become a fixed-metal lump carrying the exact mB stored in the
 * machine; the old timed drop is no longer produced. Legacy drops and component lumps are migrated
 * in place without applying the old 40% discount a second time.
 */
@EventBusSubscriber(modid = CreatePoweredSmelting.MODID)
public class CoolingMetalHandler {

    /** Kept only so old code and saved tooltips have a named lifecycle value. */
    @Deprecated
    public static final int COOLING_TICKS = 200;

    /** Legacy constant, no longer applied to new residue. */
    @Deprecated
    public static final float LUMP_RECOVERY = 0.4F;

    public static void leak(Level level, BlockPos pos, FluidStack fluid) {
        if (level.isClientSide || fluid.isEmpty() || fluid.getAmount() <= 0)
            return;
        ItemStack stack = ModItems.lumpStack(fluid.getFluid(), fluid.getAmount());
        if (stack.isEmpty())
            return;
        ItemEntity entity = new ItemEntity(level,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ItemEntity item) || item.level().isClientSide)
            return;
        ItemStack replaced = migrated(item.getItem());
        if (replaced != item.getItem())
            item.setItem(replaced);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerEvent.PlayerLoggedInEvent event) {
        if (!event.getEntity().level().isClientSide)
            migrateInventory(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!event.getEntity().level().isClientSide)
            migrateInventory(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().level().isClientSide || event.getEntity().tickCount % 20 != 0)
            return;
        migrateInventory(event.getEntity());
    }

    private static void migrateInventory(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            ItemStack replaced = migrated(stack);
            if (replaced != stack)
                player.getInventory().setItem(slot, replaced);
        }
    }

    private static ItemStack migrated(ItemStack stack) {
        if (!stack.is(ModItems.COOLING_METAL_DROP.get()) && !stack.is(ModItems.COOLING_METAL_LUMP.get()))
            return stack;
        MoltenMetal carried = stack.get(ModDataComponents.MOLTEN_METAL.get());
        if (carried == null || carried.amount() <= 0)
            return stack;
        FluidStack fluid = carried.toFluidStack();
        if (fluid.isEmpty())
            return stack;
        ItemStack replacement = ModItems.lumpStack(fluid.getFluid(), fluid.getAmount());
        if (replacement.isEmpty())
            return stack;
        replacement.setCount(stack.getCount());
        return replacement;
    }
}
