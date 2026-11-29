package com.poweredsmelting.register;

import com.poweredsmelting.CreatePoweredSmelting;
import com.poweredsmelting.content.casting.CastingTableBlockEntity;
import com.poweredsmelting.content.crucible.PoweredCrucibleBlockEntity;
import com.poweredsmelting.infrastructure.client.CastingTableRenderer;
import com.poweredsmelting.infrastructure.client.PoweredCrucibleRenderer;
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
