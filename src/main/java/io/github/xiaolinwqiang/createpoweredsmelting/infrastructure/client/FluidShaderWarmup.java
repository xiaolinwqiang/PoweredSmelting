package io.github.xiaolinwqiang.createpoweredsmelting.infrastructure.client;

import com.simibubi.create.content.fluids.FluidMesh;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.engine_room.flywheel.api.event.ReloadLevelRendererEvent;
import dev.engine_room.flywheel.api.visual.Effect;
import dev.engine_room.flywheel.api.visual.EffectVisual;
import dev.engine_room.flywheel.api.visualization.VisualManager;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import io.github.xiaolinwqiang.createpoweredsmelting.CreatePoweredSmelting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Prepare the two transparent draw paths used by Create's glass pipes during renderer startup. */
@EventBusSubscriber(modid = CreatePoweredSmelting.MODID, value = Dist.CLIENT)
public final class FluidShaderWarmup {
    private FluidShaderWarmup() {}

    // Flywheel replaces the level's visualization manager at normal priority.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRendererReload(ReloadLevelRendererEvent event) {
        ClientLevel level = event.level();
        if (level == null || level != Minecraft.getInstance().level)
            return;
        VisualizationManager manager = VisualizationManager.get(level);
        if (manager != null)
            manager.effects().queueAdd(new PipeEffect(level, manager.effects()));
    }

    private record PipeEffect(ClientLevel level, VisualManager<Effect> effects) implements Effect {
        @Override
        public EffectVisual<?> visualize(VisualizationContext context, float partialTick) {
            var sprites = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
            var stream = FluidMesh.stream(sprites.apply(CreatePoweredSmelting.asResource("fluid/molten_iron_flow")));
            var cap = FluidMesh.surface(sprites.apply(CreatePoweredSmelting.asResource("fluid/molten_iron_still")),
                    FluidMesh.PIPE_RADIUS);
            var instances = context.instancerProvider();
            return new PipeVisual(this, instances.instancer(AllInstanceTypes.FLUID, stream).createInstance(),
                    instances.instancer(InstanceTypes.TRANSFORMED, cap).createInstance());
        }
    }

    // The program key depends on instance type and material, not on metal. Degenerate geometry
    // submits both types without painting pixels or adding any blocks to the world.
    private record PipeVisual(PipeEffect effect, TransformedInstance stream, TransformedInstance cap)
            implements EffectVisual<PipeEffect>, SimpleDynamicVisual {
        PipeVisual {
            stream.scale(0, 0, 0).setChanged();
            cap.scale(0, 0, 0).setChanged();
        }

        @Override
        public void beginFrame(Context context) {
            // Transactions are processed before beginFrame, so removal runs on the next frame.
            effect.effects().queueRemove(effect);
        }

        @Override
        public void update(float partialTick) {}

        @Override
        public void delete() {
            stream.delete();
            cap.delete();
        }
    }
}
