package io.github.xiaolinwqiang.createpoweredsmelting.register;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import io.github.xiaolinwqiang.createpoweredsmelting.content.casting.CastingTableBlockEntity;
import io.github.xiaolinwqiang.createpoweredsmelting.content.crucible.PoweredCrucibleBlockEntity;
import io.github.xiaolinwqiang.createpoweredsmelting.infrastructure.client.CastingTableRenderer;
import io.github.xiaolinwqiang.createpoweredsmelting.infrastructure.client.PoweredCrucibleRenderer;
import com.tterrag.registrate.util.entry.BlockEntityEntry;

public class ModBlockEntities {

    public static final BlockEntityEntry<PoweredCrucibleBlockEntity> POWERED_CRUCIBLE =
            CreatePoweredSmelting.registrate()
                    .blockEntity("powered_crucible", PoweredCrucibleBlockEntity::new)
                    .validBlocks(ModBlocks.POWERED_CRUCIBLE)
                    .renderer(() -> PoweredCrucibleRenderer::new)
                    .register();

    public static final BlockEntityEntry<CastingTableBlockEntity> CASTING_TABLE =
            CreatePoweredSmelting.registrate()
                    .blockEntity("casting_table", CastingTableBlockEntity::new)
                    .validBlocks(ModBlocks.CASTING_TABLE)
                    .renderer(() -> CastingTableRenderer::new)
                    .register();

    public static void register() {
    }
}
