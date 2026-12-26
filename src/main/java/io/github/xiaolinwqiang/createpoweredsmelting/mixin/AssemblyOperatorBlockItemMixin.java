package io.github.xiaolinwqiang.createpoweredsmelting.mixin;

import io.github.xiaolinwqiang.createpoweredsmelting.content.casting.CastingTableBlock;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlock;
import com.simibubi.create.content.processing.AssemblyOperatorBlockItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AssemblyOperatorBlockItem.class)
abstract class AssemblyOperatorBlockItemMixin extends BlockItem {
    private AssemblyOperatorBlockItemMixin(Block block, Properties properties) {
        super(block, properties);
    }

    @Shadow protected abstract BlockPlaceContext adjustContext(BlockPlaceContext context, BlockPos placedOnPos);

    // Sneaking bypasses the table's useItemOn. Handle placement on the press item instead.
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void poweredSmelting$placePress(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (!(getBlock() instanceof MechanicalPressBlock) || context.getClickedFace() != Direction.UP
                || !context.isSecondaryUseActive() || context.replacingClickedOnBlock())
            return;
        Level level = context.getLevel();
        BlockPos gap = context.getClickedPos();
        BlockPos table = gap.below();
        if (!(level.getBlockState(table).getBlock() instanceof CastingTableBlock))
            return;

        BlockPos target = table.above(2);
        if (!level.isEmptyBlock(gap) || level.isOutsideBuildHeight(target)
                || !level.getBlockState(target).canBeReplaced()
                || context.getPlayer() == null || !level.mayInteract(context.getPlayer(), target)) {
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }
        // Use Create's assembly placement context and vanilla placement checks and item consumption.
        BlockPlaceContext adjusted = adjustContext(context, table);
        cir.setReturnValue(target.equals(adjusted.getClickedPos()) ? super.place(adjusted) : InteractionResult.FAIL);
    }
}
