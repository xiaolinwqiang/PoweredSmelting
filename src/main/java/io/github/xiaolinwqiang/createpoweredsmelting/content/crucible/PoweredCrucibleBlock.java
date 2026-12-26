package io.github.xiaolinwqiang.createpoweredsmelting.content.crucible;

import io.github.xiaolinwqiang.createpoweredsmelting.register.ModBlockEntities;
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
            Block.box(1, 0, 1, 15, 2, 15),
            Block.box(0, 2, 0, 16, 3, 16),
            Block.box(0, 3, 0, 3, 12, 3),
            Block.box(13, 3, 0, 16, 12, 3),
            Block.box(0, 3, 13, 3, 12, 16),
            Block.box(13, 3, 13, 16, 12, 16),
            Block.box(3, 3, 1, 13, 12, 3),
            Block.box(5, 9, 0, 11, 10, 1),
            Block.box(5, 6, 0, 11, 7, 1),
            Block.box(5, 7, 0, 6, 9, 1),
            Block.box(10, 7, 0, 11, 9, 1),
            Block.box(1, 3, 3, 3, 12, 13),
            Block.box(13, 3, 3, 15, 12, 13),
            Block.box(3, 3, 13, 13, 5, 14),
            Block.box(3, 11, 13, 13, 12, 14),
            Block.box(3, 5, 13, 5, 11, 14),
            Block.box(11, 5, 13, 13, 11, 14),
            Block.box(5, 3, 7.5, 11, 11, 13),
            Block.box(5, 11, 7.5, 11, 12, 13),
            Block.box(4, 11, 14, 12, 12, 15.5),
            Block.box(4, 4, 14, 12, 5, 15.5),
            Block.box(4, 5, 14, 5, 11, 15.5),
            Block.box(11, 5, 14, 12, 11, 15.5),
            Block.box(0, 8, 5, 1, 10, 11),
            Block.box(15, 8, 5, 16, 10, 11),
            Block.box(0, 12, 0, 16, 14, 3),
            Block.box(0, 12, 13, 16, 14, 16),
            Block.box(0, 12, 3, 3, 14, 13),
            Block.box(13, 12, 3, 16, 14, 13),
            Block.box(0, 14, 0, 6, 15, 3),
            Block.box(10, 14, 0, 16, 15, 3),
            Block.box(0, 14, 13, 16, 15, 16),
            Block.box(0, 14, 3, 3, 15, 13),
            Block.box(13, 14, 3, 16, 15, 13),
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
        if (stack.getItem() instanceof io.github.xiaolinwqiang.createpoweredsmelting.content.molten.MoltenMetalFilterItem)
            return onBlockEntityUseItemOn(level, pos, be -> be.fillFilter(player, hand));
        if (stack.getItem() instanceof net.minecraft.world.item.BucketItem)
            return ItemInteractionResult.FAIL;
        // Leave useOn to Create's wrench and Fluid Logistics' reusable copper bucket.
        if (stack.getItem() instanceof WrenchItem
                || stack.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM) != null)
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
