package cts.yblk.cts.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import java.util.List;

public final class ClueNoteScreen extends Screen {
    private final String body;
    private final boolean locked;
    private List<FormattedCharSequence> lines;
    private static final int PAGE = 10;
    private int page;

    public static void open(ItemStack stack) {
        Minecraft.getInstance().setScreen(new ClueNoteScreen(stack));
    }

    private ClueNoteScreen(ItemStack stack) {
        super(stack.getHoverName());
        body = stack.getTag().getString("Text");
        locked = stack.getTag().getBoolean("Locked");
    }

    @Override protected void init() { lines = font.split(Component.literal(body), 190); }
    @Override public boolean isPauseScreen() { return false; }

    @Override public boolean mouseScrolled(double x, double y, double direction) {
        if (direction < 0 && (page+1)*PAGE < lines.size()) page++;
        if (direction > 0 && page > 0) page--;
        return true;
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == 262 || key == 263) return mouseScrolled(0,0,key == 262 ? -1 : 1);
        if (minecraft.options.keyInventory.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, 0x77090503);
        int x = (width-236)/2, y = (height-192)/2;
        g.fill(x+4,y+5,x+240,y+197,0x90000000);
        g.fill(x-1,y-1,x+237,y+193,0xFF674F37);
        g.fill(x,y,x+236,y+192,0xFFDFCA96);
        g.fill(x+2,y+2,x+234,y+190,0xFFF3E7C3);
        for (int i=0; i<10; i++) g.fill(x+10,y+52+i*12,x+226,y+53+i*12,0x30678285);
        g.fill(x+18,y+3,x+19,y+190,0x80C07B68);
        g.fill(x+13,y+22,x+223,y+23,0x60705C41);
        g.fill(x+94,y-4,x+142,y+6,0xCAB7AC83);
        g.fill(x+96,y-3,x+141,y-2,0xAAE2D9B6);
        g.drawString(font,Component.translatable("item.cts.clue_note"),x+26,y+11,0xFF835036,false);
        String num = (page+1)+" / "+Math.max(1,(lines.size()+PAGE-1)/PAGE);
        g.drawString(font,num,x+217-font.width(num),y+11,0xFF75664C,false);
        String name = title.getString();
        if (font.width(name)>190) name = font.plainSubstrByWidth(name,181)+"…";
        g.drawString(font,name,x+26,y+29,0xFF392A1C,false);
        for (int i = 0; i<PAGE && page*PAGE+i<lines.size(); i++)
            g.drawString(font,lines.get(page*PAGE+i),x+26,y+43+i*12,0xFF363831,false);
        if (locked) g.drawString(font,Component.translatable("gui.cts.clue.keep"),x+26,y+168,0xFF893B25,false);
        g.drawString(font,Component.translatable(lines.size()>PAGE ? "gui.cts.clue.pages" : "gui.cts.clue.close"),
                x+26,y+180,0xFF73624B,false);
    }
}
