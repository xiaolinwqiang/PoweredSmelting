package io.github.xiaolinwqiang.createpoweredsmelting.content.molten;

import io.github.xiaolinwqiang.createpoweredsmelting.register.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;

/**
 * A molten source solidifies only where water touches it. The source is replaced in place with a
 * condensed block worth exactly one bucket (1000 mB); flowing metal disappears without creating a
 * recoverable block, so a spreading stream cannot be farmed one block at a time.
 */
public class MoltenLiquidBlock extends LiquidBlock {

    private final String metal;

    public MoltenLiquidBlock(FlowingFluid fluid, Properties properties, String metal) {
        super(fluid, properties);
        this.metal = metal;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        tryCondense(level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                   BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        tryCondense(level, pos);
    }

    private void tryCondense(Level level, BlockPos pos) {
        if (level.isClientSide)
            return;
        FluidState state = level.getFluidState(pos);
        if (!state.isSource()) {
            if (touchesWater(level, pos))
                level.removeBlock(pos, false);
            return;
        }
        if (!touchesWater(level, pos))
            return;
        Block condensed = ModBlocks.condensedFor(metal);
        if (condensed == null)
            return;
        if (level.setBlockAndUpdate(pos, condensed.defaultBlockState()))
            level.levelEvent(1501, pos, 0);
    }

    private boolean touchesWater(BlockGetter level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (level.getFluidState(pos.relative(direction)).is(FluidTags.WATER))
                return true;
        }
        return false;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    /**
     * Lava-like ignition: molten metal only sets neighbours alight when the world's fire tick rule
     * allows it, so /gamerule doFireTick false is respected. The fluid itself is not a fire block.
     */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random);
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK))
            return;
        for (Direction direction : Direction.values()) {
            BlockPos target = pos.relative(direction);
            if (!level.isEmptyBlock(target))
                continue;
            BlockPos below = target.below();
            if (level.getBlockState(below).isFlammable(level, below, Direction.UP))
                level.setBlockAndUpdate(target, BaseFireBlock.getState(level, target));
        }
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        if (!level.isClientSide && !entity.fireImmune())
            entity.lavaHurt();
    }
}
