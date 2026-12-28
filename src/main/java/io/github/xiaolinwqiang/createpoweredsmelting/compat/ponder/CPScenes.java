package io.github.xiaolinwqiang.createpoweredsmelting.compat.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import io.github.xiaolinwqiang.createpoweredsmelting.content.casting.CastingTableBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Storyboards for the two machines. The structures they run against live in
 * assets/createpoweredsmelting/ponder/*.nbt.
 *
 * Text indices (text_1, text_2 ...) are assigned by the order of showText calls, so inserting a
 * call in the middle of a scene means renumbering its lang keys. The English string handed to
 * text() is only the fallback: PonderScene.registerText files it under text_&lt;n&gt; and the
 * displayed line comes from &lt;namespace&gt;.ponder.&lt;scene&gt;.text_&lt;n&gt; in the lang file.
 * Change one side without the other and the two languages drift apart.
 */
public class CPScenes {

    public static void poweredCrucible(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("powered_crucible", "Melting metal in the Powered Crucible");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);

        BlockPos burner = util.grid().at(2, 1, 2);
        BlockPos crucible = util.grid().at(2, 2, 2);
        Selection crucibleSel = util.select().position(crucible);
        Selection drive = util.select().fromTo(0, 1, 2, 1, 2, 2);
        Selection output = util.select().fromTo(3, 2, 1, 5, 2, 2);

        scene.world().showSection(util.select().position(burner), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(60)
                .attachKeyFrame()
                .text("Melting needs heat: place a blaze burner under the crucible")
                .pointAt(util.vector().topOf(burner))
                .placeNearTarget();
        scene.idle(70);

        scene.world().showSection(crucibleSel, Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(60)
                .attachKeyFrame()
                .text("The Powered Crucible turns old metal into molten fluid")
                .pointAt(util.vector().topOf(crucible))
                .placeNearTarget();
        scene.idle(70);

        scene.overlay().showControls(util.vector().topOf(crucible), Pointing.DOWN, 50)
                .rightClick()
                .withItem(new ItemStack(Items.COPPER_INGOT));
        scene.overlay().showText(60)
                .attachKeyFrame()
                .text("Right-click to feed it: the whole stack goes in, empty hand takes it back")
                .pointAt(util.vector().topOf(crucible))
                .placeNearTarget();
        scene.idle(70);

        scene.overlay().showText(70)
                .attachKeyFrame()
                .text("Alloys melt back as themselves; items with no melting recipe are refused")
                .pointAt(util.vector().topOf(crucible))
                .placeNearTarget();
        scene.idle(80);

        scene.world().showSection(drive, Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(60)
                .attachKeyFrame()
                .text("Rotational power enters the shaft on its back")
                .pointAt(util.vector().centerOf(util.grid().at(1, 2, 2)))
                .placeNearTarget();
        scene.idle(70);

        scene.world().setKineticSpeed(util.select().fromTo(0, 2, 2, 3, 2, 2), 32);
        scene.world().setKineticSpeed(util.select().fromTo(3, 2, 1, 5, 2, 1), 32);
        scene.effects().indicateSuccess(crucible);
        scene.overlay().showText(70)
                .attachKeyFrame()
                .colored(PonderPalette.GREEN)
                .text("Rotation speed only changes how fast it melts; the recipe determines the required heat")
                .pointAt(util.vector().topOf(crucible))
                .placeNearTarget();
        scene.idle(80);

        scene.world().showSection(output, Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70)
                .attachKeyFrame()
                .text("Molten metal is a fluid: a powered pump moves it into a Create fluid tank")
                .pointAt(util.vector().topOf(util.grid().at(4, 2, 2)))
                .placeNearTarget();
        scene.idle(80);

        scene.overlay().showText(70)
                .attachKeyFrame()
                .text("Water touching a molten source makes a condensed block; breaking it returns a stable lump")
                .pointAt(util.vector().topOf(crucible))
                .placeNearTarget();
        scene.idle(80);

        scene.markAsFinished();
    }

    public static void castingTable(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("casting_table", "Casting metal with a mechanical press");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);

        BlockPos table = util.grid().at(2, 1, 2);
        BlockPos press = util.grid().at(2, 3, 2);
        Selection tableSel = util.select().position(table);
        Selection tank = util.select().fromTo(0, 1, 2, 0, 2, 2);
        Selection feed = util.select().fromTo(1, 1, 1, 3, 1, 1)
                .add(util.select().position(1, 1, 2));
        Selection drive = util.select().fromTo(2, 3, 2, 2, 3, 4);

        scene.world().showSection(tank, Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(60)
                .attachKeyFrame()
                .text("Molten metal can be stored in a Create fluid tank")
                .pointAt(util.vector().topOf(util.grid().at(0, 2, 2)))
                .placeNearTarget();
        scene.idle(70);

        scene.world().showSection(feed, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(tableSel, Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70)
                .attachKeyFrame()
                .text("A mechanical pump moves molten metal into the table; a bare pipe has no flow by itself")
                .pointAt(util.vector().topOf(util.grid().at(1, 1, 2)))
                .placeNearTarget();
        scene.idle(80);

        Vec3 tableTop = util.vector().topOf(table);
        scene.overlay().showText(60)
                .attachKeyFrame()
                .text("The reusable ingot mold sits in the table with 90 mB of molten iron")
                .pointAt(tableTop)
                .placeNearTarget();
        scene.idle(70);

        scene.world().showSection(drive, Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(70)
                .attachKeyFrame()
                .text("The Create press is two blocks above the table; it must finish its full cycle to cast")
                .pointAt(util.vector().topOf(press))
                .placeNearTarget();
        scene.idle(80);

        scene.world().setKineticSpeed(drive, 32);
        // A virtual world has no server-side recipe cycle. At 32 RPM the press
        // advances four cycle units per tick, reaching the midpoint after 30 ticks.
        scene.world().modifyBlockEntity(press, MechanicalPressBlockEntity.class,
                be -> be.getPressingBehaviour().start(PressingBehaviour.Mode.WORLD));
        scene.idle(30);
        scene.world().modifyBlockEntityNBT(tableSel, CastingTableBlockEntity.class, nbt -> {
            nbt.getList("Tanks", Tag.TAG_COMPOUND).getCompound(0).put("TankContent", new CompoundTag());
            CompoundTag ingot = (CompoundTag) new ItemStack(Items.IRON_INGOT)
                    .save(scene.world().getHolderLookupProvider());
            ingot.putInt("Slot", CastingTableBlockEntity.OUTPUT_SLOT);
            nbt.getCompound("Inventory").getList("Items", Tag.TAG_COMPOUND).add(ingot);
        });
        scene.idle(32);
        scene.effects().indicateSuccess(table);
        scene.overlay().showText(80)
                .attachKeyFrame()
                .colored(PonderPalette.GREEN)
                .text("40 mB makes four nuggets; 90 mB makes one ingot or one plate")
                .pointAt(util.vector().topOf(table))
                .placeNearTarget();
        scene.idle(90);

        scene.overlay().showText(70)
                .attachKeyFrame()
                .text("The cast stays in the table's output slot; remove it before the stack reaches its limit")
                .pointAt(tableTop)
                .placeNearTarget();
        scene.idle(80);

        scene.markAsFinished();
    }
}
