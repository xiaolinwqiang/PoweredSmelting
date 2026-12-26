package io.github.xiaolinwqiang.createpoweredsmelting.content.casting;

import io.github.xiaolinwqiang.createpoweredsmelting.register.ModBlockEntities;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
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

public class CastingTableBlock extends Block implements IBE<CastingTableBlockEntity>, IWrenchable {

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 5, 2, 5),
            Block.box(1, 2, 1, 4, 8, 4),
            Block.box(11, 0, 0, 16, 2, 5),
            Block.box(12, 2, 1, 15, 8, 4),
            Block.box(0, 0, 11, 5, 2, 16),
            Block.box(1, 2, 12, 4, 8, 15),
            Block.box(11, 0, 11, 16, 2, 16),
            Block.box(12, 2, 12, 15, 8, 15),
            Block.box(4, 5, 4, 12, 8, 12),
            Block.box(0, 8, 0, 16, 9, 16),
            Block.box(0, 9, 0, 16, 10.5, 16),
            Block.box(0, 10.5, 0, 3, 13, 3),
            Block.box(13, 10.5, 0, 16, 13, 3),
            Block.box(0, 10.5, 13, 3, 13, 16),
            Block.box(13, 10.5, 13, 16, 13, 16),
            Block.box(3, 10.5, 1, 13, 12.5, 3),
            Block.box(3, 10.5, 13, 13, 12.5, 15),
            Block.box(1, 10.5, 3, 3, 12.5, 13),
            Block.box(13, 10.5, 3, 15, 12.5, 13));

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
        if (stack.getItem() instanceof WrenchItem)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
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
        // Multi-use containers own their transfer. Never replace a copper bucket with an iron one.
        if (stack.getItem() instanceof net.minecraft.world.item.BucketItem)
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
