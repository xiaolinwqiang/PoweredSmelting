package io.github.xiaolinwqiang.createpoweredsmelting.infrastructure.config;

import net.createmod.catnip.config.ConfigBase;

/**
 * Gameplay settings registered as a COMMON config: one global file, not one copy per world.
 * The class keeps its historical name; {@link CPConfigs#common()} is the entry point.
 */
public class CPConfigServer extends ConfigBase {

    public final CrucibleConfigs crucible = nested(0, CrucibleConfigs::new, "Powered Crucible");
    public final CastingTableConfigs castingTable = nested(0, CastingTableConfigs::new, "Casting Table");

    public final ModStress stressValues = nested(0, ModStress::new, "Stress values");

    @Override
    public String getName() {
        return "common";
    }
}
