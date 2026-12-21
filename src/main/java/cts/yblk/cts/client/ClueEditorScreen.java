package cts.yblk.cts.client;

import cts.yblk.cts.client.ui.ThemedButton;
import cts.yblk.cts.client.ui.ThemedEditBox;
import cts.yblk.cts.clue.Clue;
import cts.yblk.cts.network.CluePacket;
import cts.yblk.cts.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.math.BigDecimal;

public final class ClueEditorScreen extends Screen {
    private final BlockPos pos;
    private final boolean existing;
    private final Clue initial;
    private EditBox name, sources, group, chance, radius, count, days;
    private MultiLineEditBox body;
    private Button save;
    private boolean locked, confirm;
    private int x, y;

    private Component problem;

    public static void receive(CluePacket packet) {
        var mc = Minecraft.getInstance();
        if (packet.status() == CluePacket.Status.EDIT) {
            mc.setScreen(new ClueEditorScreen(packet.pos(), packet.clue()));
        } else if (mc.screen instanceof ClueEditorScreen editor && editor.pos.equals(packet.pos())) {
            switch (packet.status()) {
                case SAVED, REMOVED -> editor.onClose();
                case CONFIGURE -> editor.problem = tr("configure");
                case CONFLICT -> editor.problem = tr("conflict");
            }
        }
    }

    private static Component tr(String id) { return Component.translatable("gui.cts.clue." + id); }

    private ClueEditorScreen(BlockPos pos, Clue clue) {
        super(tr("editor"));
        this.pos = pos;
        existing = clue != null;
        initial = existing ? clue : Clue.DEFAULT;
        locked = initial.locked();
    }

    private EditBox field(int dx, int dy, int w, String key, String value, int limit) {
        var box = new ThemedEditBox(font, x+dx, y+dy, w, 16, tr(key));
        box.setMaxLength(limit);
        box.setValue(value);
        box.setTooltip(Tooltip.create(tr(key + "_hint")));
        return addRenderableWidget(box);
    }

    @Override protected void init() {
        x = (width - 310) / 2;
        y = (height - 238) / 2;
        confirm = false;
        name = field(10, 34, 290, "name", name == null ? initial.title() : name.getValue(), 48);
        var text = body == null ? initial.text() : body.getValue();
        body = addRenderableWidget(new MultiLineEditBox(font, x+10, y+65, 290, 45, tr("hint"), tr("body")) {
            @Override protected void renderDecorations(GuiGraphics g) {}
        });
        body.setCharacterLimit(512);
        body.setValue(text);
        sources = field(10, 126, 290, "sources", sources == null ? initial.sources() : sources.getValue(), 256);
        chance = field(10, 158, 66, "chance", chance == null ?
                BigDecimal.valueOf(initial.chance(), 2).stripTrailingZeros().toPlainString() : chance.getValue(), 6);
        radius = field(82, 158, 83, "radius", radius == null ? ""+initial.radius() : radius.getValue(), 8);
        var lock = addRenderableWidget(ThemedButton.create(tr(locked ? "locked" : "free"), b -> {
            locked = !locked;
            b.setMessage(tr(locked ? "locked" : "free"));
        }).bounds(x+171,y+156,129,19).build());
        lock.setTooltip(Tooltip.create(tr("lock_hint")));
        group = field(10, 190, 155, "group", group == null ? initial.group() : group.getValue(), 32);
        count = field(171, 190, 61, "count", count == null ? ""+initial.count() : count.getValue(), 3);
        days = field(238, 190, 62, "days", days == null ? ""+initial.days() : days.getValue(), 3);
        save = addRenderableWidget(ThemedButton.create(tr("save"), b -> {
            var value = value();
            if (value != null) submit(value);
        }).bounds(x+10,y+213,107,19).build());
        if (existing) addRenderableWidget(ThemedButton.create(tr("unlink"), b -> {
            if (confirm) submit(null);
            else { confirm = true; b.setMessage(tr("confirm")); }
        }).bounds(x+122,y+213,90,19).build());
        addRenderableWidget(ThemedButton.create(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(x+217,y+213,83,19).build());
        setInitialFocus(name);
    }

    private void submit(Clue clue) {
        problem = null;
        ModNetwork.CHANNEL.sendToServer(new CluePacket(pos, clue));
    }

    private Clue value() {
        try {
            int odds = new BigDecimal(chance.getValue().replace(',', '.')).movePointRight(2).intValueExact();
            var value = new Clue(name.getValue().trim(), body.getValue().trim(), sources.getValue().trim(),
                    odds, Integer.parseInt(radius.getValue()), group.getValue().trim(),
                    Integer.parseInt(count.getValue()), Integer.parseInt(days.getValue()), locked);
            return value.valid() ? value : null;
        } catch (NumberFormatException | ArithmeticException ignored) {
            return null;
        }
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() { body.tick(); }

    private void label(GuiGraphics g, int dx, int dy, String id) {
        g.drawString(font, tr(id), x+dx, y+dy, 0xFFE7DDC1, false);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        g.fill(x+2, y+3, x+313, y+241, 0x99000000);
        g.fill(x, y, x+310, y+238, 0xFF131814);
        g.fill(x+1, y+1, x+309, y+237, 0xFF888870);
        g.fill(x+2, y+2, x+308, y+236, 0xFF353931);
        g.fill(x+2, y+2, x+308, y+20, 0xFF23261F);
        g.renderItem(new ItemStack(Items.WRITABLE_BOOK), x+7,y+3);
        g.drawString(font,title,x+28,y+7,0xFFFFDC91,false);
        String location = pos.toShortString();
        g.drawString(font,location,x+299-font.width(location),y+7,0xFFADB399,false);
        label(g,10,24,"name"); label(g,10,55,"body"); label(g,10,116,"sources");
        label(g,10,148,"chance"); label(g,82,148,"radius"); label(g,171,148,"access");
        label(g,10,180,"group"); label(g,171,180,"count"); label(g,238,180,"days");
        String size = body.getValue().length()+"/512";
        g.drawString(font,size,x+300-font.width(size),y+55,0xFFADB399,false);
        save.active = value() != null;
        super.render(g,mx,my,partial);
        if (problem != null) {
            g.fill(x+2,y+2,x+308,y+20,0xFF44211F);
            g.drawCenteredString(font,problem,x+155,y+7,0xFFFFEEE0);
        }
        if (!save.active && save.isHovered()) g.renderTooltip(font,tr("invalid"),mx,my);
    }
}
