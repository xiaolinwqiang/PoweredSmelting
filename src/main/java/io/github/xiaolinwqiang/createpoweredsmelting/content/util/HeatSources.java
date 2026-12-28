package io.github.xiaolinwqiang.createpoweredsmelting.content.util;

import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Heat comes from a blaze burner directly below, exactly like Create's own heated machines. Any
 * block carrying Create's {@code HEAT_LEVEL} property counts, so addon burners work too. No custom
 * temperature system.
 */
public final class HeatSources {

    private HeatSources() {
    }

    public static BlazeBurnerBlock.HeatLevel below(Level level, BlockPos pos) {
        if (level == null)
            return BlazeBurnerBlock.HeatLevel.NONE;
        // Duck-typed on purpose. getHeatLevelOf only asks whether the state carries Create's
        // HEAT_LEVEL property, so it also reads addon burners that extend something other than
        // BlazeBurnerBlock -- Create Crafts & Additions' liquid blaze burner is one, and an
        // instanceof check here read it as NONE and left the machine cold with no error anywhere.
        // Create's own BasinBlockEntity reads heat the same way.
        return BlazeBurnerBlock.getHeatLevelOf(level.getBlockState(pos.below()));
    }
}
