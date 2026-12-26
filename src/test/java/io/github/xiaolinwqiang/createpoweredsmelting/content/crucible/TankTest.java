package io.github.xiaolinwqiang.createpoweredsmelting.content.crucible;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.*;

public class TankTest {
    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        Bootstrap.bootStrap();
        MoltenMetalTank tank = args.length == 0 ? new MoltenMetalTank(4000) : LogisticsMoltenTank.createTank(4000);
        int[] changes = {0};
        tank.setChanged(() -> changes[0]++);
        FluidStack water = new FluidStack(Fluids.WATER, 1000);
        FluidStack lava = new FluidStack(Fluids.LAVA, 500);
        assert tank.fill(water, EXECUTE) == 0;
        assert tank.insertAll(List.of(water, lava, water));
        assert tank.getTotalAmount() == 2500 && changes[0] == 1;
        assert !tank.insertAll(List.of(water, water));
        assert tank.getTotalAmount() == 2500 && changes[0] == 1;
        assert tank.drain(lava, SIMULATE).getAmount() == 500 && changes[0] == 1;
        assert tank.drain(2000, EXECUTE).getAmount() == 2000;
        assert tank.insertAll(List.of(lava));
        assert tank.getFluidInTank(0).isEmpty() && tank.getFluidInTank(1).getAmount() == 1000;
        assert tank.drain(lava, EXECUTE).getAmount() == 500 && changes[0] == 4;
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
                net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        var standalone = new MoltenMetalTank(4000);
        standalone.deserializeNBT(registries, tank.serializeNBT(registries));
        assert standalone.getFluidInTank(1).getAmount() == 500;
        tank.clear();
        tank.deserializeNBT(registries, standalone.serializeNBT(registries));
        assert tank.drain(lava, EXECUTE).getAmount() == 500;
        assert tank.getTotalAmount() == 0;
        assert tank.insertAll(List.of(water, lava, new FluidStack(Fluids.FLOWING_WATER, 10),
                new FluidStack(Fluids.FLOWING_LAVA, 10)));
        FluidStack named = water.copy();
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("different components"));
        assert !tank.insertAll(List.of(named));
        assert tank.getTotalAmount() == 1520;
        System.out.println("PASS " + tank.getClass());
    }
}
