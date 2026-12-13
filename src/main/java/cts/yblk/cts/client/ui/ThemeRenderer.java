package cts.yblk.cts.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ThemeRenderer {
    private ThemeRenderer() {
    }

    private static final ResourceLocation CHEST = new ResourceLocation("textures/gui/container/generic_54.png");

    public static void panel(GuiGraphics graphics, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) {
            return;
        }
        graphics.blit(CHEST, x, y, w, h, 0, 4, 176, 12, 256, 256);
    }

    public static void inset(GuiGraphics graphics, int x, int y, int w, int h) {
        CtsTheme theme = CtsTheme.current();
        graphics.fill(x, y, x + w, y + h, theme.inset());
        graphics.fill(x, y, x + w, y + 1, theme.bevelDark());
        graphics.fill(x, y, x + 1, y + h, theme.bevelDark());
        graphics.fill(x, y + h - 1, x + w, y + h, theme.bevelLight());
        graphics.fill(x + w - 1, y, x + w, y + h, theme.bevelLight());
    }

    public static void slot(GuiGraphics graphics, int x, int y) {
        graphics.blit(CHEST, x, y, 18, 18, 7, 17, 18, 18, 256, 256);
    }

    public static void listRow(GuiGraphics graphics, int x, int y, int w, int h, boolean selected) {
        CtsTheme theme = CtsTheme.current();
        if (selected) {
            graphics.fill(x, y, x + w, y + h, theme.rowSelected());
            graphics.fill(x, y, x + w, y + 1, theme.slotEdge());
            graphics.fill(x, y + h - 1, x + w, y + h, theme.slotEdge());
            graphics.fill(x, y, x + 1, y + h, theme.slotEdge());
            graphics.fill(x + w - 1, y, x + w, y + h, theme.slotEdge());
        }
    }

    public static void scrollbar(GuiGraphics graphics, int x, int y, int h, int thumbY, int thumbH) {
        CtsTheme theme = CtsTheme.current();
        graphics.fill(x, y, x + 6, y + h, theme.inset());
        graphics.fill(x, y, x + 6, y + 1, theme.bevelDark());
        int thumb = Math.max(8, thumbH);
        int top = Math.max(y, Math.min(y + h - thumb, thumbY));
        graphics.fill(x + 1, top, x + 5, top + thumb, theme.bevelLight());
    }

    public static void tab(GuiGraphics graphics, int x, int y, int w, int h, boolean selected) {
        CtsTheme theme = CtsTheme.current();
        int fill = selected ? theme.panel() : theme.inset();
        graphics.fill(x, y, x + w, y + h, fill);
        graphics.fill(x, y, x + w, y + 1, theme.bevelLight());
        graphics.fill(x, y, x + 1, y + h, theme.bevelLight());
        graphics.fill(x + w - 1, y, x + w, y + h, theme.bevelDark());
        if (!selected) {
            graphics.fill(x, y + h - 1, x + w, y + h, theme.bevelDark());
        }
    }

    public static void searchField(GuiGraphics graphics, int x, int y, int w, int h, boolean focused) {
        CtsTheme theme = CtsTheme.current();
        graphics.fill(x, y, x + w, y + h, theme.inset());
        int edge = focused ? theme.bevelLight() : theme.bevelDark();
        graphics.fill(x, y, x + w, y + 1, edge);
        graphics.fill(x, y, x + 1, y + h, edge);
        graphics.fill(x, y + h - 1, x + w, y + h, theme.bevelDark());
        graphics.fill(x + w - 1, y, x + w, y + h, theme.bevelDark());
    }

    public static void tooltip(GuiGraphics graphics, int x, int y, int w, int h) {
        CtsTheme theme = CtsTheme.current();
        int bg = 0xF0100010;
        graphics.fill(x, y, x + w, y + h, bg);
        graphics.fill(x, y, x + w, y + 1, theme.bevelLight());
        graphics.fill(x, y + h - 1, x + w, y + h, theme.bevelDark());
        graphics.fill(x, y, x + 1, y + h, theme.bevelLight());
        graphics.fill(x + w - 1, y, x + w, y + h, theme.bevelDark());
    }

    public static void button(GuiGraphics graphics, int x, int y, int w, int h, boolean hovered, boolean pressed, boolean active) {
        CtsTheme theme = CtsTheme.current();
        int fill = !active ? theme.buttonDisabled() : pressed ? theme.buttonPressed() : hovered ? theme.buttonHover() : theme.button();
        graphics.fill(x, y, x + w, y + h, fill);
        int light = pressed ? theme.bevelDark() : theme.bevelLight();
        int dark = pressed ? theme.bevelLight() : theme.bevelDark();
        graphics.fill(x, y, x + w, y + 1, light);
        graphics.fill(x, y, x + 1, y + h, light);
        graphics.fill(x, y + h - 1, x + w, y + h, dark);
        graphics.fill(x + w - 1, y, x + w, y + h, dark);
    }

    /** Soft survival backdrop. Alpha stays low on purpose. */
    public static void softBackdrop(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, 0x40000000);
        graphics.fill(x, y, x + w, y + 1, 0x18000000);
        graphics.fill(x, y + h - 1, x + w, y + h, 0x18000000);
    }
}
