package com.poweredsmelting.content.casting;

import com.poweredsmelting.register.ModBlockEntities;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CastingTableBlock extends Block implements IBE<CastingTableBlockEntity> {

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 11, 16),
            Block.box(0, 11, 0, 16, 13, 2),
            Block.box(0, 11, 14, 16, 13, 16),
            Block.box(0, 11, 2, 2, 13, 14),
            Block.box(14, 11, 2, 16, 13, 14));

    public CastingTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        // Empty hand takes the finished cast first, then the mold: the product is what a player
        // comes back for, and a second click is the natural way to try to get the mold back.
        //
        // This lives here rather than in useWithoutItem, the way Create's own millstone does it.
        // useWithoutItem also runs when this method declines with PASS_TO_DEFAULT_BLOCK_INTERACTION,
        // so keeping the extraction there let any right-click with an unrelated item pull the mold
        // and the finished cast straight back out of the table.
        if (stack.isEmpty())
            return onBlockEntityUseItemOn(level, pos, be -> {
                ItemInteractionResult output = be.extractOutput(player);
                return output == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                        ? be.extractMold(player) : output;
            });
        if (stack.is(net.minecraft.world.item.Items.BUCKET)
                || net.neoforged.neoforge.fluids.FluidUtil.getFluidContained(stack).isPresent())
            return onBlockEntityUseItemOn(level, pos, be -> be.interactBucket(player, hand));
        return onBlockEntityUseItemOn(level, pos, be -> be.insertMold(player, hand));
    }

    @Override
    public Class<CastingTableBlockEntity> getBlockEntityClass() {
        return CastingTableBlockEntity.class;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CastingTableBlockEntity be)
            be.dropContents();
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public BlockEntityType<? extends CastingTableBlockEntity> getBlockEntityType() {
        return ModBlockEntities.CASTING_TABLE.get();
    }
}
