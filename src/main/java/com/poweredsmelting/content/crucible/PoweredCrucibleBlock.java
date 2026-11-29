package com.poweredsmelting.content.crucible;

import com.poweredsmelting.register.ModBlockEntities;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Item in, molten metal out. Shafted from the back; the fluid buffer is drained from any other side.
 */
public class PoweredCrucibleBlock extends HorizontalKineticBlock implements IBE<PoweredCrucibleBlockEntity> {

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 3, 15),
            Block.box(1, 3, 1, 15, 14, 3),
            Block.box(1, 3, 13, 15, 5, 15),
            Block.box(1, 11, 13, 15, 14, 15),
            Block.box(1, 5, 13, 5, 11, 15),
            Block.box(11, 5, 13, 15, 11, 15),
            Block.box(1, 3, 3, 3, 14, 13),
            Block.box(13, 3, 3, 15, 14, 13),
            Block.box(1, 14, 1, 15, 15, 3),
            Block.box(1, 14, 13, 15, 15, 15),
            Block.box(1, 14, 3, 3, 15, 13),
            Block.box(13, 14, 3, 15, 15, 13),
            Block.box(5, 3, 7, 11, 12, 13),
            Block.box(5, 10, 14, 11, 11, 15),
            Block.box(5, 5, 14, 11, 6, 15),
            Block.box(5, 6, 14, 6, 10, 15),
            Block.box(10, 6, 14, 11, 10, 15),
            Block.box(6, 6, 8, 10, 10, 16));
    private static final VoxelShaper SHAPES = VoxelShaper.forHorizontal(SHAPE, Direction.NORTH);

    public PoweredCrucibleBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                  CollisionContext context) {
        return SHAPES.get(state.getValue(HORIZONTAL_FACING));
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(HORIZONTAL_FACING).getOpposite();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        // Empty hand takes the input back out. This lives here rather than in useWithoutItem, the
        // way Create's own millstone does it: useWithoutItem also runs when this method declines
        // with PASS_TO_DEFAULT_BLOCK_INTERACTION, so keeping the extraction there tipped the whole
        // crucible onto any player who right-clicked it while the input slot happened to be full.
        if (stack.isEmpty())
            return onBlockEntityUseItemOn(level, pos, be -> be.extractInput(player));
        if (stack.is(net.minecraft.world.item.Items.BUCKET))
            return onBlockEntityUseItemOn(level, pos, be -> be.fillBucket(player, hand));
        if (net.neoforged.neoforge.fluids.FluidUtil.getFluidContained(stack).isPresent())
            return ItemInteractionResult.FAIL;
        if (stack.getItem() instanceof com.poweredsmelting.content.molten.MoltenMetalFilterItem)
            return onBlockEntityUseItemOn(level, pos, be -> be.fillFilter(player, hand));
        // This block runs on rotation, so a plain right-click has to stay available to the wrench.
        if (stack.getItem() instanceof WrenchItem)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return onBlockEntityUseItemOn(level, pos, be -> be.insertInput(player, hand));
    }

    @Override
    public Class<PoweredCrucibleBlockEntity> getBlockEntityClass() {
        return PoweredCrucibleBlockEntity.class;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PoweredCrucibleBlockEntity be)
            be.dropContents();
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public BlockEntityType<? extends PoweredCrucibleBlockEntity> getBlockEntityType() {
        return ModBlockEntities.POWERED_CRUCIBLE.get();
    }
}
