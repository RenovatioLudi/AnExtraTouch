package gtnhqol.anextratouch.client;

import gtnhqol.anextratouch.AnExtraTouch;
import gtnhqol.anextratouch.Settings;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
//#if 1.20.1
import net.minecraft.client.gui.GuiGraphics;
//#endif
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Every switch and number, a page at a time. The lists of ids are edited in the file. */
public final class ConfigScreen extends Screen {

    private static final int ROW = 22;

    private final Screen parent;
    private final List<Field> options = new ArrayList<>();
    private int page;
    private boolean changed;

    public ConfigScreen(Screen parent) {
        super(Component.translatable("anextratouch.config.title"));
        this.parent = parent;
        // the lists are edited in the file, so take what it says now before anything here saves over it
        AnExtraTouch.reload();
        for (Field f : Settings.fields()) {
            if (f.getType() != String[].class) options.add(f);
        }
    }

    @Override
    protected void init() {
        Settings settings = AnExtraTouch.settings();
        int rows = Math.max(3, (height - 80) / ROW);
        int pages = (options.size() + rows - 1) / rows;
        page = Math.min(page, pages - 1);
        int left = width / 2 - 150;
        label(title, width / 2 - 150, 10, 300);
        int y = 26;
        for (int i = page * rows; i < Math.min(options.size(), (page + 1) * rows); i++) {
            Field f = options.get(i);
            label(Component.translatable("anextratouch.option." + f.getName()), left, y + 5, 220);
            if (f.getType() == boolean.class) {
                addRenderableWidget(Button.builder(onOff(settings.text(f)), button -> {
                    settings.set(f, String.valueOf(!Boolean.parseBoolean(settings.text(f))));
                    changed = true;
                    button.setMessage(onOff(settings.text(f)));
                }).bounds(left + 224, y, 76, 20).build());
            } else {
                EditBox box = new EditBox(font, left + 225, y + 1, 74, 18,
                        Component.translatable("anextratouch.option." + f.getName()));
                box.setValue(settings.text(f));
                box.setResponder(text -> {
                    // a half-typed number is left alone until it reads as one
                    if (settings.set(f, text)) changed = true;
                });
                addRenderableWidget(box);
            }
            y += ROW;
        }
        Button back = Button.builder(Component.literal("<"), b -> turn(-1)).bounds(left, height - 26, 40, 20).build();
        back.active = page > 0;
        addRenderableWidget(back);
        Button next = Button.builder(Component.literal(">"), b -> turn(1))
                .bounds(left + 260, height - 26, 40, 20).build();
        next.active = page < pages - 1;
        addRenderableWidget(next);
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(width / 2 - 75, height - 26, 150, 20).build());
        label(Component.translatable("anextratouch.config.lists"), left, height - 44, 300);
    }

    private void label(Component text, int x, int y, int w) {
        StringWidget widget = new StringWidget(x, y, w, 10, text, font);
        //#if <=1.21.1
        widget.alignLeft();
        //#endif
        addRenderableWidget(widget);
    }

    private static Component onOff(String value) {
        return Component.translatable(value.equals("true") ? "options.on" : "options.off");
    }

    private void turn(int by) {
        page += by;
        rebuildWidgets();
    }

    //#if 1.20.1
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partial);
    }

    //#endif
    @Override
    public void onClose() {
        //#if <=26.1.2
        Minecraft.getInstance().setScreen(parent);
        //#else
        Minecraft.getInstance().gui.setScreen(parent);
        //#endif
    }

    @Override
    public void removed() {
        if (changed) {
            changed = false;
            AnExtraTouch.settingsChanged();
        }
    }
}
