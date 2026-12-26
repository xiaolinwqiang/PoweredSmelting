package io.github.xiaolinwqiang.createpoweredsmelting.content.casting;

import com.simibubi.create.api.behaviour.spouting.BlockSpoutingBehaviour;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Lets Create's own spout pour molten metal into our casting table, so we do not ship a
 * pouring machine of our own.
 */
public class CastingSpoutingBehaviour implements BlockSpoutingBehaviour {

    public static final CastingSpoutingBehaviour INSTANCE = new CastingSpoutingBehaviour();

    @Override
    public int fillBlock(Level level, BlockPos pos, SpoutBlockEntity spout, FluidStack fluid, boolean simulate) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof CastingTableBlockEntity table))
            return 0;
        return table.acceptFluid(fluid, simulate);
    }
}
