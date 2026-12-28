package io.github.xiaolinwqiang.createpoweredsmelting.register;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import io.github.xiaolinwqiang.createpoweredsmelting.content.casting.CastingTableBlock;
import io.github.xiaolinwqiang.createpoweredsmelting.content.crucible.PoweredCrucibleBlock;
import io.github.xiaolinwqiang.createpoweredsmelting.content.molten.CondensedMetalBlock;
import io.github.xiaolinwqiang.createpoweredsmelting.infrastructure.config.ModStress;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tterrag.registrate.util.entry.BlockEntry;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.MapColor;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.simibubi.create.foundation.data.TagGen.pickaxeOnly;

public class ModBlocks {

    private static final Map<String, BlockEntry<CondensedMetalBlock>> CONDENSED = new LinkedHashMap<>();

    public static final BlockEntry<PoweredCrucibleBlock> POWERED_CRUCIBLE =
            CreatePoweredSmelting.registrate().block("powered_crucible", PoweredCrucibleBlock::new)
                    .initialProperties(SharedProperties::stone)
                    .properties(p -> p.mapColor(MapColor.METAL))
                    .properties(p -> p.noOcclusion())
                    .transform(pickaxeOnly())
                    .transform(ModStress.setImpact(16.0))
                    .item()
                    .build()
                    .register();

    public static final BlockEntry<CastingTableBlock> CASTING_TABLE =
            CreatePoweredSmelting.registrate().block("casting_table", CastingTableBlock::new)
                    .initialProperties(SharedProperties::stone)
                    .properties(p -> p.mapColor(MapColor.METAL).noOcclusion())
                    .transform(pickaxeOnly())
                    .item()
                    .build()
                    .register();

    public static final BlockEntry<CondensedMetalBlock> CONDENSED_COPPER =
            condensed("copper", MapColor.COLOR_ORANGE);
    public static final BlockEntry<CondensedMetalBlock> CONDENSED_IRON =
            condensed("iron", MapColor.METAL);
    public static final BlockEntry<CondensedMetalBlock> CONDENSED_GOLD =
            condensed("gold", MapColor.GOLD);
    public static final BlockEntry<CondensedMetalBlock> CONDENSED_ZINC =
            condensed("zinc", MapColor.COLOR_LIGHT_GRAY);
    public static final BlockEntry<CondensedMetalBlock> CONDENSED_BRASS =
            condensed("brass", MapColor.COLOR_YELLOW);

    private static BlockEntry<CondensedMetalBlock> condensed(String metal, MapColor color) {
        BlockEntry<CondensedMetalBlock> entry = CreatePoweredSmelting.registrate()
                .block("condensed_" + metal, properties -> new CondensedMetalBlock(properties, metal))
                .initialProperties(SharedProperties::stone)
                .properties(p -> p.mapColor(color).strength(5.0F, 6.0F).requiresCorrectToolForDrops())
                .transform(pickaxeOnly())
                .item()
                .build()
                .register();
        CONDENSED.put(metal, entry);
        return entry;
    }

    public static Block condensedFor(String metal) {
        BlockEntry<CondensedMetalBlock> entry = CONDENSED.get(metal);
        return entry == null ? null : entry.get();
    }

    public static void register() {
    }
}
