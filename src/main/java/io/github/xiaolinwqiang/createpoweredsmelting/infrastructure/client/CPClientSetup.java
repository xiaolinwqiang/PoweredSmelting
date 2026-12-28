package io.github.xiaolinwqiang.createpoweredsmelting.infrastructure.client;

import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import io.github.xiaolinwqiang.createpoweredsmelting.compat.ponder.CPPonderPlugin;
import net.createmod.ponder.foundation.PonderIndex;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = CreatePoweredSmelting.MODID, value = Dist.CLIENT)
public class CPClientSetup {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // Ponder scenes are client-only, and Create reads its own plugin list at this point.
        PonderIndex.addPlugin(new CPPonderPlugin());
    }
}
