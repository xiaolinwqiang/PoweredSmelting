package io.github.xiaolinwqiang.createpoweredsmelting.infrastructure.config;

import net.createmod.catnip.config.ConfigBase;

public class CrucibleConfigs extends ConfigBase {

    public final ConfigInt fluidCapacity = i(4000, 1, "fluidCapacity", Comments.fluidCapacity);
    public final ConfigFloat minimumSpeed = f(16, 0, "minimumSpeed", Comments.minimumSpeed);

    @Override
    public String getName() {
        return "Powered Crucible";
    }

    private static class Comments {
        static String fluidCapacity = "Internal molten metal buffer of the powered crucible, in mB.";
        static String minimumSpeed = "Minimum rotational speed, in RPM, before the crucible melts anything.";
    }
}
