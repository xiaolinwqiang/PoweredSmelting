package io.github.xiaolinwqiang.createpoweredsmelting.compat.jei;

import com.mojang.math.Axis;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.compat.jei.category.animations.AnimatedBlazeBurner;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.utility.CreateLang;
import io.github.xiaolinwqiang.createpoweredsmelting.content.casting.CastingTableBlockEntity;
import io.github.xiaolinwqiang.createpoweredsmelting.register.ModBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;

/** The center column is reserved for machinery. Slots and their tooltips stay outside it. */
final class FoundryAnimation extends AnimatedKinetics {
    static final int WIDTH = 177;
    static final int HEIGHT = 104;
    private final boolean casting;
    private final AnimatedBlazeBurner burner = new AnimatedBlazeBurner();

    FoundryAnimation(boolean casting) {
        this.casting = casting;
    }

    static void addHeatSlots(IRecipeLayoutBuilder builder, HeatCondition heat) {
        if (heat != HeatCondition.NONE)
            builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 134, 83).addItemStack(AllBlocks.BLAZE_BURNER.asStack());
        if (heat == HeatCondition.SUPERHEATED)
            builder.addSlot(RecipeIngredientRole.CATALYST, 153, 83).addItemStack(AllItems.BLAZE_CAKE.asStack());
    }

    void drawRecipe(GuiGraphics graphics, HeatCondition heat) {
        var pose = graphics.pose();
        boolean heated = heat != HeatCondition.NONE;
        pose.pushPose();
        pose.scale(0.5f, 1, 1);
        AllGuiTextures.JEI_ARROW.render(graphics, 79, 36);
        AllGuiTextures.JEI_ARROW.render(graphics, 231, 36);
        pose.popPose();

        (heated ? AllGuiTextures.JEI_LIGHT : AllGuiTextures.JEI_SHADOW).render(graphics, 62, 66);
        // GuiGameElement uses a block corner as origin. Center each projected
        // model separately and leave room for the retracting rod above the press.
        if (!casting && heated)
            burner.withHeat(heat.visualizeAsBlazeBurner()).draw(graphics, 73, 25);
        if (casting)
            draw(graphics, 76, 36);
        else
            draw(graphics, 70, heated ? 34 : 56);
        (heated ? AllGuiTextures.JEI_HEAT_BAR : AllGuiTextures.JEI_NO_HEAT_BAR).render(graphics, 4, 82);
        graphics.drawString(Minecraft.getInstance().font, CreateLang.translateDirect(heat.getTranslationKey()),
                9, 88, heat.getColor(), false);
    }

    @Override
    public void draw(GuiGraphics graphics, int x, int y) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 200);
        pose.mulPose(Axis.XP.rotationDegrees(-15.5f));
        pose.mulPose(Axis.YP.rotationDegrees(22.5f));
        if (casting) {
            int scale = 19;
            float tick = AnimationTickHolder.getRenderTime() % 32;
            float down = Math.min(tick / 12, 1);
            float stroke = tick < 16 ? down * down * down : Math.max(0, (24 - tick) / 8);
            blockElement(shaft(Direction.Axis.Z)).rotateBlock(0, 0, getCurrentAngle())
                    .scale(scale).render(graphics);
            blockElement(AllBlocks.MECHANICAL_PRESS.getDefaultState()).scale(scale).render(graphics);
            blockElement(AllPartialModels.MECHANICAL_PRESS_HEAD)
                    .atLocal(0, stroke * CastingTableBlockEntity.PRESS_TRAVEL, 0).scale(scale).render(graphics);
            blockElement(ModBlocks.CASTING_TABLE.getDefaultState()).atLocal(0, 2, 0)
                    .scale(scale).render(graphics);
        } else {
            blockElement(ModBlocks.POWERED_CRUCIBLE.getDefaultState()).scale(27).render(graphics);
            blockElement(AllPartialModels.SHAFT_HALF).rotateBlock(0, 180, getCurrentAngle())
                    .scale(27).render(graphics);
        }
        pose.popPose();
    }
}
