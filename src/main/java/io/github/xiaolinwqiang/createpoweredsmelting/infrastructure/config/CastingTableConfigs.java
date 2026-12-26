package io.github.xiaolinwqiang.createpoweredsmelting.infrastructure.config;

import net.createmod.catnip.config.ConfigBase;

public class CastingTableConfigs extends ConfigBase {

    public final ConfigInt fluidCapacity = i(2000, 1, "fluidCapacity", Comments.fluidCapacity);

    @Override
    public String getName() {
        return "Casting Table";
    }

    private static class Comments {
        static String fluidCapacity = "Internal molten metal buffer of the casting table, in mB.";
    }
}
