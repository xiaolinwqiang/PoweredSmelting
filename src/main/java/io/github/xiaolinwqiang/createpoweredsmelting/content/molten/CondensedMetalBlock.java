package io.github.xiaolinwqiang.createpoweredsmelting.content.molten;

import io.github.xiaolinwqiang.createpoweredsmelting.register.ModFluids;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModItems;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/** A rough solidified source. Breaking it with the right tool returns one 1000 mB lump. */
public class CondensedMetalBlock extends Block implements IWrenchable {

    private final String metal;

    public CondensedMetalBlock(Properties properties, String metal) {
        super(properties);
        this.metal = metal;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack tool = params.getParameter(LootContextParams.TOOL);
        if (tool == null || (!tool.isCorrectToolForDrops(state) && !(tool.getItem() instanceof WrenchItem)))
            return List.of();
        Fluid fluid = ModFluids.fluid(metal);
        if (fluid == null)
            return List.of();
        return List.of(ModItems.lumpStack(fluid, 1000));
    }
}
