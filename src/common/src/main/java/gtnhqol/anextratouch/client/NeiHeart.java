package gtnhqol.anextratouch.client;

import gtnhqol.anextratouch.logic.Heartbeat;
//#if <=1.21.1
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
//#elif 26.4
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
//#elif 26.3
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
//#else
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
//#endif

/** The heart that beats over a bookmark just added: NEI's own favorite heart, in its "favorited" green. */
final class NeiHeart {

    // recipe_icons.png is a column of 24 x 24 icons drawn at half size; the third is the green heart
    private static final int SIZE = 12;
    private static final int CELL = 24;
    private static final int GREEN = 2 * CELL;
    private static final int SHEET = 21 * CELL;
    //#if 26.4
    private static final GuiPipeline TEXTURED = GuiPipeline.TEXTURED;
    //#elif >=26.1.2
    private static final RenderPipeline TEXTURED = RenderPipelines.GUI_TEXTURED;
    //#endif

    private NeiHeart() {
    }

    //#if <=1.21.1
    static void draw(GuiGraphics g, int x, int y, int slot, long age) {
        if (age >= Heartbeat.DURATION) return;
        float scale = Heartbeat.scale(age);
        PoseStack pose = g.pose();
        pose.pushPose();
        // above the items and their amounts, below tooltips
        pose.translate(x + slot / 2F, y + slot / 2F, 300);
        pose.scale(scale, scale, 1);
        pose.translate(-SIZE / 2F, -SIZE / 2F, 0);
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, Heartbeat.alpha(age));
        g.blit(Ids.nei("textures/gui/recipe_icons.png"), 0, 0, SIZE, SIZE, 0, GREEN, CELL, CELL, CELL, SHEET);
        g.setColor(1, 1, 1, 1);
        pose.popPose();
    }
    //#else
    static void draw(GuiGraphicsExtractor g, int x, int y, int slot, long age) {
        if (age >= Heartbeat.DURATION) return;
        float scale = Heartbeat.scale(age);
        int color = Math.round(Heartbeat.alpha(age) * 255) << 24 | 0xFFFFFF;
        g.pose().pushMatrix();
        g.pose().translate(x + slot / 2F, y + slot / 2F);
        g.pose().scale(scale, scale);
        g.pose().translate(-SIZE / 2F, -SIZE / 2F);
        g.blit(TEXTURED, Ids.nei("textures/gui/recipe_icons.png"), 0, 0, 0, GREEN, SIZE, SIZE,
                CELL, CELL, CELL, SHEET, color);
        g.pose().popMatrix();
    }
    //#endif
}
