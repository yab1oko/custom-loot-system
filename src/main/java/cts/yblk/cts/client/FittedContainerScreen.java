package cts.yblk.cts.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Keep logical slots and widgets in vanilla coordinates. Transform both drawing and input about the same centre. */
abstract class FittedContainerScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
    protected FittedContainerScreen(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private float fit() {
        return Math.max(.01F, Math.min(1F, Math.min((width-20F)/imageWidth, (height-28F)/imageHeight)));
    }

    private double local(double value, int span) {
        return span * .5 + (value - span * .5) / fit();
    }

    @Override public final void render(GuiGraphics g, int x, int y, float tick) {
        renderBackground(g);
        var pose = g.pose();
        pose.pushPose();
        try {
            float scale = fit();
            pose.translate(width*(1-scale)*.5, height*(1-scale)*.5, 0);
            pose.scale(scale,scale,1);
            renderContent(g,(int)Math.floor(local(x,width)),(int)Math.floor(local(y,height)),tick);
        } finally {
            pose.popPose();
        }
    }

    protected void renderContent(GuiGraphics g, int x, int y, float tick) { super.render(g,x,y,tick); }
    @Override public final boolean mouseClicked(double x,double y,int button) {
        return contentClicked(local(x,width),local(y,height),button);
    }
    protected boolean contentClicked(double x,double y,int button) { return super.mouseClicked(x,y,button); }
    @Override public final boolean mouseReleased(double x,double y,int button) {
        return contentReleased(local(x,width),local(y,height),button);
    }
    protected boolean contentReleased(double x,double y,int button) { return super.mouseReleased(x,y,button); }
    @Override public final boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        return contentDragged(local(x,width),local(y,height),button,dx/fit(),dy/fit());
    }
    protected boolean contentDragged(double x,double y,int button,double dx,double dy) {
        return super.mouseDragged(x,y,button,dx,dy);
    }
    @Override public final boolean mouseScrolled(double x,double y,double amount) {
        return contentScrolled(local(x,width),local(y,height),amount);
    }
    protected boolean contentScrolled(double x,double y,double amount) { return super.mouseScrolled(x,y,amount); }
    @Override public void mouseMoved(double x,double y) { super.mouseMoved(local(x,width),local(y,height)); }
}
